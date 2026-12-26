package com.minimalistic.craftlauncher.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.minimalistic.craftlauncher.data.model.AppCategory
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.model.WallpaperPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext

class PackageManagerAppsRepository(
    private val context: Context,
) : AppsRepository {

    private val packageManager: PackageManager = context.packageManager

    override suspend fun getInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(mainIntent, 0)
        }

        resolveInfos
            .asSequence()
            .filter { it.activityInfo != null }
            .filter { it.activityInfo.packageName != context.packageName }
            .map { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo
                val appInfo = activityInfo.applicationInfo
                val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystemApp =
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                val label = resolveInfo.loadLabel(packageManager).toString().trim()
                    .ifEmpty { activityInfo.packageName }
                val firstInstallTime = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        packageManager.getPackageInfo(
                            activityInfo.packageName,
                            PackageManager.PackageInfoFlags.of(0L),
                        ).firstInstallTime
                    } else {
                        @Suppress("DEPRECATION")
                        packageManager.getPackageInfo(activityInfo.packageName, 0).firstInstallTime
                    }
                }.getOrDefault(0L)

                AppInfo(
                    label = label,
                    packageName = activityInfo.packageName,
                    activityName = activityInfo.name,
                    isSystemApp = isSystemApp,
                    canUninstall = !isSystemApp || isUpdatedSystemApp,
                    firstInstallTime = firstInstallTime,
                    category = resolveAppCategory(appInfo),
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(
                compareBy<AppInfo> { it.label.lowercase() }
                    .thenBy { it.label }
                    .thenBy { it.packageName },
            )
            .toList()
    }

    private fun resolveAppCategory(appInfo: ApplicationInfo): AppCategory {
        if (appInfo.category == ApplicationInfo.CATEGORY_PRODUCTIVITY ||
            appInfo.category == ApplicationInfo.CATEGORY_MAPS ||
            appInfo.category == ApplicationInfo.CATEGORY_NEWS
        ) {
            return AppCategory.PRODUCTIVITY
        }
        val pkg = appInfo.packageName.lowercase()
        val productivityHints = listOf(
            "docs", "sheets", "slides", "calendar", "notes", "keep", "notion",
            "todo", "tasks", "obsidian", "mail", "gmail", "outlook", "slack",
            "teams", "zoom", "calculator", "files", "drive", "terminal",
            "termux", "github", "office", "clock", "contacts", "phone", "dialer",
        )
        return if (productivityHints.any { pkg.contains(it) }) {
            AppCategory.PRODUCTIVITY
        } else {
            AppCategory.OTHER
        }
    }

    override fun observePackageChanges(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }

        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    override fun launchApp(app: AppInfo): Boolean {
        val explicitIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        if (startActivitySafely(explicitIntent)) return true

        return launchPackage(app.packageName)
    }

    override fun launchPackage(packageName: String): Boolean {
        val fallbackIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        } ?: return false
        return startActivitySafely(fallbackIntent)
    }

    override fun openAppInfo(packageName: String): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(intent)
    }

    override fun requestUninstall(packageName: String): Boolean {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(intent)
    }

    override fun isDefaultLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.resolveActivity(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved?.activityInfo?.packageName == context.packageName
    }

    override fun openHomeSettings(): Boolean {
        val homeSettingsIntent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startActivitySafely(homeSettingsIntent)) return true

        val fallback = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(fallback)
    }

    override fun openWallpaperPicker(): Boolean {
        val intent = Intent.createChooser(
            Intent(Intent.ACTION_SET_WALLPAPER),
            null,
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(intent)
    }

    override fun openColorCorrectionSettings(): Boolean {
        val daltonizerIntent = Intent("com.android.settings.ACCESSIBILITY_COLOR_SPACE_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startActivitySafely(daltonizerIntent)) return true
        return openAccessibilitySettings()
    }

    override fun hasWriteSecureSettingsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    override fun setSystemGrayscaleIfPermitted(enabled: Boolean): Boolean {
        if (!hasWriteSecureSettingsPermission()) return false
        return runCatching {
            Settings.Secure.putInt(
                context.contentResolver,
                "accessibility_display_daltonizer_enabled",
                if (enabled) 1 else 0,
            )
            if (enabled) {
                Settings.Secure.putInt(
                    context.contentResolver,
                    "accessibility_display_daltonizer",
                    0, // Monochromacy (grayscale)
                )
            }
            true
        }.getOrDefault(false)
    }

    override fun applyMatchingLockScreenWallpaper(preferences: LauncherPreferences): Boolean {
        val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull() ?: return false
        val bmp = generateMatchingWallpaperBitmap(preferences) ?: return false
        return try {
            wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK)
            true
        } catch (_: Throwable) {
            false
        } finally {
            bmp.recycle()
        }
    }

    private fun generateMatchingWallpaperBitmap(prefs: LauncherPreferences): Bitmap? {
        val width = 1080
        val height = 2400

        if (prefs.wallpaperPreset == WallpaperPreset.CUSTOM_IMAGE && !prefs.customWallpaperPath.isNullOrBlank()) {
            val loaded = runCatching { BitmapFactory.decodeFile(prefs.customWallpaperPath) }.getOrNull()
            if (loaded != null) {
                if (!prefs.monochromeMode) return loaded
                val mono = Bitmap.createBitmap(loaded.width, loaded.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(mono)
                val paint = Paint().apply {
                    colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                }
                canvas.drawBitmap(loaded, 0f, 0f, paint)
                loaded.recycle()
                return mono
            }
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when {
            prefs.wallpaperPreset == WallpaperPreset.PURE_BLACK || prefs.themeMode == ThemeMode.OLED_BLACK -> {
                canvas.drawColor(Color.BLACK)
            }
            prefs.wallpaperPreset == WallpaperPreset.AURORA_LIGHT || prefs.themeMode == ThemeMode.AURORA_LIGHT -> {
                paint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(0xFFEEF5F1.toInt(), 0xFFE6EEF6.toInt(), 0xFFF4EDE6.toInt()),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                paint.shader = RadialGradient(
                    width * 0.25f, height * 0.22f, width * 0.72f,
                    0x9064CC9D.toInt(), 0x0064CC9D, Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(width * 0.25f, height * 0.22f, width * 0.72f, paint)
            }
            prefs.wallpaperPreset == WallpaperPreset.AURORA_DARK || prefs.themeMode == ThemeMode.AURORA_DARK -> {
                paint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(0xFF091618.toInt(), 0xFF08121D.toInt(), 0xFF0E1019.toInt()),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                paint.shader = RadialGradient(
                    width * 0.26f, height * 0.20f, width * 0.70f,
                    0xBB2C8466.toInt(), 0x002C8466, Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(width * 0.26f, height * 0.20f, width * 0.70f, paint)
                paint.shader = RadialGradient(
                    width * 0.80f, height * 0.58f, width * 0.72f,
                    0xB0245494.toInt(), 0x00245494, Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(width * 0.80f, height * 0.58f, width * 0.72f, paint)
            }
            prefs.themeMode == ThemeMode.CUSTOM -> {
                canvas.drawColor(prefs.customBgColorArgb.toInt())
            }
            prefs.themeMode == ThemeMode.GRAY_SLATE -> canvas.drawColor(0xFF15171A.toInt())
            prefs.themeMode == ThemeMode.GREEN_TINT -> canvas.drawColor(0xFF08110C.toInt())
            prefs.themeMode == ThemeMode.LIGHT -> canvas.drawColor(0xFFF6F4EE.toInt())
            else -> canvas.drawColor(Color.BLACK)
        }
        return bitmap
    }

    override fun openClockApp(customPackage: String?): Boolean {
        if (customPackage == LauncherPreferences.SHORTCUT_DISABLED) return false
        if (!customPackage.isNullOrBlank() && customPackage != LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT) {
            if (launchPackage(customPackage)) return true
        }
        val clockIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(clockIntent)
    }

    override fun openCalendarApp(): Boolean {
        val calendarIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALENDAR)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startActivitySafely(calendarIntent)) return true

        val fallback = Intent(Intent.ACTION_VIEW).apply {
            data = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(fallback)
    }

    override fun openDialerApp(customPackage: String?): Boolean {
        if (customPackage == LauncherPreferences.SHORTCUT_DISABLED) return false
        if (!customPackage.isNullOrBlank() && customPackage != LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT) {
            if (launchPackage(customPackage)) return true
        }
        val dialIntent = Intent(Intent.ACTION_DIAL).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(dialIntent)
    }

    override fun openCameraApp(customPackage: String?): Boolean {
        if (customPackage == LauncherPreferences.SHORTCUT_DISABLED) return false
        if (!customPackage.isNullOrBlank() && customPackage != LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT) {
            if (launchPackage(customPackage)) return true
        }
        val cameraIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(cameraIntent)
    }

    @SuppressLint("WrongConstant", "PrivateApi")
    override fun expandNotificationsPanel(): Boolean {
        return runCatching {
            val sbService = context.getSystemService("statusbar") ?: return false
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val expand = statusBarManager.getMethod("expandNotificationsPanel")
            expand.invoke(sbService)
            true
        }.getOrDefault(false)
    }

    override fun openDeviceSettings(): Boolean {
        return startActivitySafely(
            Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
        )
    }

    override fun openUsageAccessSettings(): Boolean {
        val withPackage = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startActivitySafely(withPackage)) return true
        return startActivitySafely(
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    override fun openOverlayPermissionSettings(): Boolean {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(intent)
    }

    override fun openAccessibilitySettings(): Boolean {
        return startActivitySafely(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    override fun openNotificationListenerSettings(): Boolean {
        return startActivitySafely(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    @SuppressLint("BatteryLife")
    override fun openBatteryOptimizationSettings(): Boolean {
        val requestIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startActivitySafely(requestIntent)) return true
        return startActivitySafely(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    private fun startActivitySafely(intent: Intent): Boolean {
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
