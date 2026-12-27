package com.minimalistic.craftlauncher.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.minimalistic.craftlauncher.data.model.AppIconOverride
import com.minimalistic.craftlauncher.data.model.IconPackMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Offline LRU-cached icon decoder supporting:
 * 1) Original System Icons
 * 2) Minimalist Craft Built-in Outline Icon Pack (geometric crisp line art for core apps + silhouette outline)
 * 3) Force Outline All (Sobel/edge + adaptive foreground extraction so EVERY 1st & 3rd-party app looks cohesive!)
 */
object AppIconLoader {

    private val cache = object : LruCache<String, ImageBitmap>(260) {}

    suspend fun loadIcon(
        context: Context,
        packageName: String,
        iconPackMode: IconPackMode = IconPackMode.SYSTEM_DEFAULT,
        forceOutlineAll: Boolean = false,
        appOverride: AppIconOverride = AppIconOverride.FOLLOW_PACK,
        strokeArgb: Int = Color.WHITE,
    ): ImageBitmap? {
        val effectiveStyle = resolveEffectiveIconStyle(
            iconPackMode = iconPackMode,
            forceOutlineAll = forceOutlineAll,
            override = appOverride,
        )
        val cacheKey = "$packageName|${effectiveStyle.name}|$strokeArgb"
        cache.get(cacheKey)?.let { return it }

        return withContext(Dispatchers.IO) {
            runCatching {
                val bitmap = when (effectiveStyle) {
                    EffectiveStyle.SYSTEM_COLOR -> {
                        val drawable = context.packageManager.getApplicationIcon(packageName)
                        drawableToBitmap(drawable, sizePx = 96)
                    }
                    EffectiveStyle.OUTLINE_BUILTIN -> {
                        drawBuiltInOutlineGlyph(packageName, strokeArgb, sizePx = 96)
                            ?: convertDrawableToForcedOutline(
                                drawable = context.packageManager.getApplicationIcon(packageName),
                                strokeArgb = strokeArgb,
                                sizePx = 96,
                            )
                    }
                    EffectiveStyle.FORCE_OUTLINE -> {
                        val drawable = context.packageManager.getApplicationIcon(packageName)
                        convertDrawableToForcedOutline(
                            drawable = drawable,
                            strokeArgb = strokeArgb,
                            sizePx = 96,
                        )
                    }
                }
                bitmap.asImageBitmap().also { img ->
                    cache.put(cacheKey, img)
                }
            }.getOrNull()
        }
    }

    private enum class EffectiveStyle {
        SYSTEM_COLOR,
        OUTLINE_BUILTIN,
        FORCE_OUTLINE,
    }

    private fun resolveEffectiveIconStyle(
        iconPackMode: IconPackMode,
        forceOutlineAll: Boolean,
        override: AppIconOverride,
    ): EffectiveStyle {
        return when (override) {
            AppIconOverride.SYSTEM_ORIGINAL -> EffectiveStyle.SYSTEM_COLOR
            AppIconOverride.FORCE_OUTLINE -> EffectiveStyle.FORCE_OUTLINE
            AppIconOverride.OUTLINE_GLYPH -> EffectiveStyle.OUTLINE_BUILTIN
            AppIconOverride.FOLLOW_PACK -> when {
                forceOutlineAll || iconPackMode == IconPackMode.FORCE_OUTLINE -> EffectiveStyle.FORCE_OUTLINE
                iconPackMode == IconPackMode.OUTLINE_BUILTIN -> EffectiveStyle.OUTLINE_BUILTIN
                else -> EffectiveStyle.SYSTEM_COLOR
            }
        }
    }

    private fun convertDrawableToForcedOutline(
        drawable: Drawable,
        strokeArgb: Int,
        sizePx: Int,
    ): Bitmap {
        val isolated = if (drawable is AdaptiveIconDrawable && drawable.foreground != null) {
            drawableToBitmap(drawable.foreground!!, sizePx)
        } else {
            drawableToBitmap(drawable, sizePx)
        }
        return extractCrispOutlineBitmap(isolated, strokeArgb)
    }

    /**
     * Pure-Kotlin 3x3 luminance/alpha gradient edge detector converting any bitmap into
     * a crisp minimalist line-art outline icon with transparent background.
     */
    internal fun extractCrispOutlineBitmap(
        source: Bitmap,
        strokeArgb: Int,
    ): Bitmap {
        val w = source.width.coerceAtLeast(8)
        val h = source.height.coerceAtLeast(8)
        val pixels = IntArray(w * h)
        source.getPixels(pixels, 0, w, 0, 0, w, h)

        val luma = FloatArray(w * h)
        val alpha = FloatArray(w * h)
        for (i in pixels.indices) {
            val c = pixels[i]
            val a = Color.alpha(c) / 255f
            alpha[i] = a
            val l = (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f
            luma[i] = l * a
        }

        val edges = FloatArray(w * h)
        var maxEdge = 0.001f
        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val tl = luma[(y - 1) * w + (x - 1)]
                val t = luma[(y - 1) * w + x]
                val tr = luma[(y - 1) * w + (x + 1)]
                val l = luma[y * w + (x - 1)]
                val r = luma[y * w + (x + 1)]
                val bl = luma[(y + 1) * w + (x - 1)]
                val b = luma[(y + 1) * w + x]
                val br = luma[(y + 1) * w + (x + 1)]

                val gxL = (tr + 2f * r + br) - (tl + 2f * l + bl)
                val gyL = (bl + 2f * b + br) - (tl + 2f * t + tr)
                val magL = sqrt(gxL * gxL + gyL * gyL)

                val aCenter = alpha[y * w + x]
                val aDiff = max(
                    abs(alpha[(y - 1) * w + x] - aCenter),
                    max(
                        abs(alpha[(y + 1) * w + x] - aCenter),
                        max(abs(alpha[y * w + (x - 1)] - aCenter), abs(alpha[y * w + (x + 1)] - aCenter)),
                    ),
                )

                val combined = max(magL, aDiff * 1.4f)
                edges[y * w + x] = combined
                if (combined > maxEdge) maxEdge = combined
            }
        }

        val outPixels = IntArray(w * h)
        val rCol = Color.red(strokeArgb)
        val gCol = Color.green(strokeArgb)
        val bCol = Color.blue(strokeArgb)
        val threshold = (maxEdge * 0.24f).coerceIn(0.14f, 0.45f)
        var litCount = 0

        for (y in 1 until h - 1) {
            for (x in 1 until w - 1) {
                val m = max(
                    edges[y * w + x],
                    max(
                        edges[y * w + (x - 1)],
                        edges[(y - 1) * w + x],
                    ) * 0.72f,
                )
                if (m >= threshold) {
                    val norm = ((m - threshold) / (maxEdge - threshold).coerceAtLeast(0.05f)).coerceIn(0f, 1f)
                    val outA = (135 + norm * 120).toInt().coerceIn(0, 255)
                    outPixels[y * w + x] = Color.argb(outA, rCol, gCol, bCol)
                    litCount++
                }
            }
        }

        val outBitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        outBitmap.setPixels(outPixels, 0, w, 0, 0, w, h)

        // Subtle outer rounded squircle hairline if extracted edges were very faint
        if (litCount < (w * h * 0.04f)) {
            val canvas = Canvas(outBitmap)
            val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(115, rCol, gCol, bCol)
                style = Paint.Style.STROKE
                strokeWidth = (w * 0.042f).coerceAtLeast(2f)
            }
            val pad = w * 0.14f
            canvas.drawRoundRect(RectF(pad, pad, w - pad, h - pad), w * 0.24f, w * 0.24f, framePaint)
        }
        return outBitmap
    }

    /**
     * Built-in cohesive white-outline geometric glyph pack for popular core & utility apps.
     */
    private fun drawBuiltInOutlineGlyph(
        packageName: String,
        strokeArgb: Int,
        sizePx: Int,
    ): Bitmap? {
        val pkg = packageName.lowercase()
        val kind = when {
            pkg.contains("dialer") || pkg.contains("phone") -> "phone"
            pkg.contains("camera") -> "camera"
            pkg.contains("youtube") -> "play"
            pkg.contains("instagram") -> "insta"
            pkg.contains("whatsapp") || pkg.contains("messaging") || pkg.contains("sms") -> "chat"
            pkg.contains("chrome") || pkg.contains("browser") || pkg.contains("brave") || pkg.contains("firefox") -> "globe"
            pkg.contains("mail") || pkg.contains("gmail") -> "mail"
            pkg.contains("calendar") -> "calendar"
            pkg.contains("clock") || pkg.contains("alarm") || pkg.contains("deskclock") -> "clock"
            pkg.contains("music") || pkg.contains("spotify") -> "music"
            pkg.contains("settings") -> "gear"
            pkg.contains("contacts") -> "person"
            pkg.contains("files") || pkg.contains("gallery") || pkg.contains("photos") -> "folder"
            pkg.contains("maps") -> "pin"
            pkg.contains("notes") || pkg.contains("keep") -> "note"
            else -> return null
        }

        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = strokeArgb
            style = Paint.Style.STROKE
            strokeWidth = sizePx * 0.065f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val s = sizePx.toFloat()
        val c = s / 2f

        when (kind) {
            "play" -> {
                canvas.drawRoundRect(RectF(s * 0.14f, s * 0.24f, s * 0.86f, s * 0.76f), s * 0.16f, s * 0.16f, p)
                val tri = Path().apply {
                    moveTo(s * 0.43f, s * 0.37f)
                    lineTo(s * 0.66f, s * 0.50f)
                    lineTo(s * 0.43f, s * 0.63f)
                    close()
                }
                canvas.drawPath(tri, p)
            }
            "insta" -> {
                canvas.drawRoundRect(RectF(s * 0.18f, s * 0.18f, s * 0.82f, s * 0.82f), s * 0.18f, s * 0.18f, p)
                canvas.drawCircle(c, c, s * 0.15f, p)
                canvas.drawCircle(s * 0.69f, s * 0.31f, s * 0.025f, p)
            }
            "chat" -> {
                val path = Path().apply {
                    addRoundRect(RectF(s * 0.16f, s * 0.18f, s * 0.84f, s * 0.74f), s * 0.18f, s * 0.18f, Path.Direction.CW)
                }
                canvas.drawPath(path, p)
                canvas.drawLine(s * 0.32f, s * 0.74f, s * 0.22f, s * 0.86f, p)
                canvas.drawLine(s * 0.34f, s * 0.42f, s * 0.66f, s * 0.42f, p)
                canvas.drawLine(s * 0.34f, s * 0.55f, s * 0.56f, s * 0.55f, p)
            }
            "globe" -> {
                canvas.drawCircle(c, c, s * 0.34f, p)
                canvas.drawOval(RectF(s * 0.34f, s * 0.16f, s * 0.66f, s * 0.84f), p)
                canvas.drawLine(s * 0.16f, c, s * 0.84f, c, p)
            }
            "mail" -> {
                canvas.drawRoundRect(RectF(s * 0.14f, s * 0.24f, s * 0.86f, s * 0.76f), s * 0.10f, s * 0.10f, p)
                val flap = Path().apply {
                    moveTo(s * 0.18f, s * 0.29f)
                    lineTo(c, s * 0.54f)
                    lineTo(s * 0.82f, s * 0.29f)
                }
                canvas.drawPath(flap, p)
            }
            "calendar" -> {
                canvas.drawRoundRect(RectF(s * 0.18f, s * 0.22f, s * 0.82f, s * 0.84f), s * 0.12f, s * 0.12f, p)
                canvas.drawLine(s * 0.18f, s * 0.40f, s * 0.82f, s * 0.40f, p)
                canvas.drawLine(s * 0.34f, s * 0.14f, s * 0.34f, s * 0.28f, p)
                canvas.drawLine(s * 0.66f, s * 0.14f, s * 0.66f, s * 0.28f, p)
            }
            "clock" -> {
                canvas.drawCircle(c, c, s * 0.34f, p)
                canvas.drawLine(c, c, c, s * 0.30f, p)
                canvas.drawLine(c, c, s * 0.65f, s * 0.58f, p)
            }
            "music" -> {
                canvas.drawCircle(s * 0.35f, s * 0.68f, s * 0.10f, p)
                canvas.drawCircle(s * 0.68f, s * 0.62f, s * 0.10f, p)
                canvas.drawLine(s * 0.45f, s * 0.68f, s * 0.45f, s * 0.25f, p)
                canvas.drawLine(s * 0.78f, s * 0.62f, s * 0.78f, s * 0.20f, p)
                canvas.drawLine(s * 0.45f, s * 0.25f, s * 0.78f, s * 0.20f, p)
            }
            "camera" -> {
                canvas.drawRoundRect(RectF(s * 0.14f, s * 0.28f, s * 0.86f, s * 0.78f), s * 0.12f, s * 0.12f, p)
                canvas.drawCircle(c, s * 0.53f, s * 0.14f, p)
                canvas.drawLine(s * 0.36f, s * 0.28f, s * 0.42f, s * 0.20f, p)
                canvas.drawLine(s * 0.42f, s * 0.20f, s * 0.58f, s * 0.20f, p)
                canvas.drawLine(s * 0.58f, s * 0.20f, s * 0.64f, s * 0.28f, p)
            }
            "phone" -> {
                val ph = Path().apply {
                    moveTo(s * 0.26f, s * 0.24f)
                    quadTo(s * 0.20f, s * 0.56f, s * 0.46f, s * 0.72f)
                    quadTo(s * 0.66f, s * 0.82f, s * 0.76f, s * 0.72f)
                    lineTo(s * 0.66f, s * 0.58f)
                    lineTo(s * 0.54f, s * 0.63f)
                    quadTo(s * 0.42f, s * 0.55f, s * 0.36f, s * 0.44f)
                    lineTo(s * 0.41f, s * 0.32f)
                    close()
                }
                canvas.drawPath(ph, p)
            }
            "gear" -> {
                canvas.drawCircle(c, c, s * 0.14f, p)
                canvas.drawCircle(c, c, s * 0.31f, p)
            }
            "person" -> {
                canvas.drawCircle(c, s * 0.34f, s * 0.14f, p)
                canvas.drawArc(RectF(s * 0.22f, s * 0.54f, s * 0.78f, s * 0.92f), 190f, 160f, false, p)
            }
            "folder" -> {
                val fd = Path().apply {
                    moveTo(s * 0.16f, s * 0.26f)
                    lineTo(s * 0.42f, s * 0.26f)
                    lineTo(s * 0.50f, s * 0.34f)
                    lineTo(s * 0.84f, s * 0.34f)
                    lineTo(s * 0.84f, s * 0.78f)
                    lineTo(s * 0.16f, s * 0.78f)
                    close()
                }
                canvas.drawPath(fd, p)
            }
            "pin" -> {
                canvas.drawCircle(c, s * 0.42f, s * 0.22f, p)
                canvas.drawCircle(c, s * 0.42f, s * 0.08f, p)
                canvas.drawLine(s * 0.33f, s * 0.60f, c, s * 0.84f, p)
                canvas.drawLine(s * 0.67f, s * 0.60f, c, s * 0.84f, p)
            }
            else -> { // note
                canvas.drawRoundRect(RectF(s * 0.20f, s * 0.16f, s * 0.80f, s * 0.84f), s * 0.10f, s * 0.10f, p)
                canvas.drawLine(s * 0.32f, s * 0.36f, s * 0.68f, s * 0.36f, p)
                canvas.drawLine(s * 0.32f, s * 0.50f, s * 0.68f, s * 0.50f, p)
                canvas.drawLine(s * 0.32f, s * 0.64f, s * 0.56f, s * 0.64f, p)
            }
        }
        return bmp
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
        }
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
