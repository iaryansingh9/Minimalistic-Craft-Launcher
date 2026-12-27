package com.minimalistic.craftlauncher.ui.theme

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.model.WallpaperPreset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the launcher wallpaper backdrop cleanly behind either HomeScreen OR blurred overlays:
 * - Aurora Dark / Light (smooth live drifting colors + zig-zag atmospheric folds or crisp static look)
 * - Pure Native Black OLED (#000000)
 * - User-selected 4K Custom Photo
 * - Optional Liquid Glass blur intensity (only blurs when drawer or subscreen is active, zero Home bleed)
 */
@Composable
fun LauncherWallpaperLayer(
    preferences: LauncherPreferences,
    customWallpaperBitmap: ImageBitmap?,
    applyOverlayBlur: Boolean,
    modifier: Modifier = Modifier,
) {
    val activePreset = resolveEffectiveWallpaperPreset(preferences)
    val shouldAnimate = preferences.liveWallpaperEnabled &&
        (activePreset == WallpaperPreset.AURORA_DARK || activePreset == WallpaperPreset.AURORA_LIGHT)

    val phase = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "aurora_motion")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 18_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "aurora_phase",
        )
        anim
    } else {
        0.55f
    }

    val blurRadius = if (applyOverlayBlur && preferences.glassEffectEnabled) {
        (preferences.glassBlurIntensity.coerceIn(0f, 1f) * 28f).dp
    } else {
        0.dp
    }
    val blurModifier = if (blurRadius > 0.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(blurRadius)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(blurModifier),
    ) {
        when (activePreset) {
            WallpaperPreset.CUSTOM_IMAGE -> {
                if (customWallpaperBitmap != null) {
                    Image(
                        bitmap = customWallpaperBitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    AuroraCanvasBackground(darkMode = true, phase = phase)
                }
            }
            WallpaperPreset.PURE_BLACK -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                )
            }
            WallpaperPreset.AURORA_LIGHT -> {
                AuroraCanvasBackground(darkMode = false, phase = phase)
            }
            WallpaperPreset.AURORA_DARK -> {
                AuroraCanvasBackground(darkMode = true, phase = phase)
            }
        }
        val dimAlpha = preferences.dimWallpaperAmount.coerceIn(0f, 0.85f)
        if (dimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimAlpha)),
            )
        }
    }
}

fun resolveEffectiveWallpaperPreset(preferences: LauncherPreferences): WallpaperPreset {
    if (preferences.monochromeMode) return WallpaperPreset.PURE_BLACK
    return when {
        preferences.customWallpaperPath != null && preferences.wallpaperPreset == WallpaperPreset.CUSTOM_IMAGE ->
            WallpaperPreset.CUSTOM_IMAGE
        preferences.wallpaperPreset == WallpaperPreset.CUSTOM_IMAGE ->
            WallpaperPreset.AURORA_DARK
        preferences.themeMode == ThemeMode.OLED_BLACK ->
            WallpaperPreset.PURE_BLACK
        preferences.themeMode == ThemeMode.AURORA_LIGHT && preferences.wallpaperPreset == WallpaperPreset.AURORA_DARK ->
            WallpaperPreset.AURORA_LIGHT
        else -> preferences.wallpaperPreset
    }
}

@Composable
private fun AuroraCanvasBackground(
    darkMode: Boolean,
    phase: Float,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val driftX = cos(phase) * w * 0.08f
        val driftY = sin(phase) * h * 0.06f

        if (darkMode) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF061017),
                        Color(0xFF0B1F28),
                        Color(0xFF071319),
                    ),
                ),
            )
            // Drifting emerald glow orb
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xCC247A5E),
                        Color(0x44104637),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.25f + driftX, h * 0.24f + driftY),
                    radius = w * 0.85f,
                ),
                center = Offset(w * 0.25f + driftX, h * 0.24f + driftY),
                radius = w * 0.85f,
            )
            // Deep ocean / teal counter-glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xBB185873),
                        Color(0x330C2E3F),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.80f - driftX * 0.9f, h * 0.68f - driftY * 1.1f),
                    radius = w * 0.9f,
                ),
                center = Offset(w * 0.80f - driftX * 0.9f, h * 0.68f - driftY * 1.1f),
                radius = w * 0.9f,
            )
            // Subtle zig-zag prism fold matching v2.3 signature look
            val zigY1 = h * 0.36f + driftY * 0.7f
            val zigY2 = h * 0.56f - driftY * 0.5f
            val foldPath = Path().apply {
                moveTo(0f, zigY1)
                lineTo(w * 0.36f + driftX * 0.4f, zigY1 - h * 0.08f)
                lineTo(w * 0.68f - driftX * 0.3f, zigY2)
                lineTo(w, zigY2 - h * 0.11f)
                lineTo(w, zigY2 + h * 0.12f)
                lineTo(w * 0.66f, zigY2 + h * 0.19f)
                lineTo(w * 0.34f, zigY1 + h * 0.08f)
                lineTo(0f, zigY1 + h * 0.18f)
                close()
            }
            drawPath(
                path = foldPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x38A9E6C4),
                        Color(0x2845A894),
                        Color(0x1815485C),
                    ),
                    start = Offset(0f, zigY1),
                    end = Offset(w, zigY2),
                ),
                style = Fill,
            )
        } else {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF3F8F5),
                        Color(0xFFE4EFE9),
                        Color(0xFFEEF4F1),
                    ),
                ),
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xAA9EDCC0),
                        Color(0x3376BF9F),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.24f + driftX, h * 0.26f + driftY),
                    radius = w * 0.85f,
                ),
                center = Offset(w * 0.24f + driftX, h * 0.26f + driftY),
                radius = w * 0.85f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0x99A9D4E6),
                        Color(0x2289B8D4),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.78f - driftX, h * 0.70f - driftY),
                    radius = w * 0.85f,
                ),
                center = Offset(w * 0.78f - driftX, h * 0.70f - driftY),
                radius = w * 0.85f,
            )
            val zigY1 = h * 0.38f + driftY * 0.7f
            val zigY2 = h * 0.57f - driftY * 0.5f
            val foldPath = Path().apply {
                moveTo(0f, zigY1)
                lineTo(w * 0.36f + driftX * 0.4f, zigY1 - h * 0.08f)
                lineTo(w * 0.68f - driftX * 0.3f, zigY2)
                lineTo(w, zigY2 - h * 0.11f)
                lineTo(w, zigY2 + h * 0.12f)
                lineTo(w * 0.66f, zigY2 + h * 0.19f)
                lineTo(w * 0.34f, zigY1 + h * 0.08f)
                lineTo(0f, zigY1 + h * 0.18f)
                close()
            }
            drawPath(
                path = foldPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0x55FFFFFF),
                        Color(0x407CCBA7),
                        Color(0x255AA6C0),
                    ),
                    start = Offset(0f, zigY1),
                    end = Offset(w, zigY2),
                ),
                style = Fill,
            )
        }
    }
}
