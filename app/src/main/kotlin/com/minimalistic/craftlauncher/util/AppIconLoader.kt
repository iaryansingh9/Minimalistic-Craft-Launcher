package com.minimalistic.craftlauncher.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Thread-safe, memory-bounded app icon loader and cache backed by PackageManager.
 */
class AppIconLoader(
    context: Context,
    private val iconSizePx: Int = 144,
) {
    private val packageManager: PackageManager = context.packageManager
    private val cache = LruCache<String, ImageBitmap>(MAX_CACHED_ICONS)

    fun getCachedIcon(packageName: String): ImageBitmap? = cache.get(packageName)

    suspend fun loadIcon(packageName: String, activityName: String): ImageBitmap? {
        cache.get(packageName)?.let { return it }

        return withContext(Dispatchers.IO) {
            cache.get(packageName)?.let { return@withContext it }

            val drawable = runCatching {
                packageManager.getActivityIcon(ComponentName(packageName, activityName))
            }.getOrElse {
                runCatching { packageManager.getApplicationIcon(packageName) }.getOrNull()
            } ?: return@withContext null

            val bitmap = runCatching {
                drawable.toBitmap(
                    width = iconSizePx,
                    height = iconSizePx,
                    config = Bitmap.Config.ARGB_8888,
                ).asImageBitmap()
            }.getOrNull()

            if (bitmap != null) {
                cache.put(packageName, bitmap)
            }
            bitmap
        }
    }

    fun clear() {
        cache.evictAll()
    }

    private companion object {
        const val MAX_CACHED_ICONS = 256
    }
}
