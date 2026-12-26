package com.minimalistic.craftlauncher.data.repository

import com.minimalistic.craftlauncher.data.model.AppInfo
import kotlinx.coroutines.flow.Flow

/**
 * Offline source of truth for launchable apps installed on the device and system launcher intents.
 */
interface AppsRepository {
    suspend fun getInstalledApps(): List<AppInfo>

    fun observePackageChanges(): Flow<Unit>

    fun launchApp(app: AppInfo): Boolean

    fun launchPackage(packageName: String): Boolean

    fun openAppInfo(packageName: String): Boolean

    fun requestUninstall(packageName: String): Boolean

    fun isDefaultLauncher(): Boolean

    fun openHomeSettings(): Boolean

    fun openWallpaperPicker(): Boolean

    fun openClockApp(customPackage: String? = null): Boolean

    fun openCalendarApp(): Boolean

    fun openDialerApp(customPackage: String? = null): Boolean

    fun openCameraApp(customPackage: String? = null): Boolean

    fun openAiAssistant(): Boolean

    fun expandNotificationsPanel(): Boolean

    fun openDeviceSettings(): Boolean

    fun openUsageAccessSettings(): Boolean

    fun openOverlayPermissionSettings(): Boolean

    fun openAccessibilitySettings(): Boolean

    fun openNotificationListenerSettings(): Boolean

    fun openBatteryOptimizationSettings(): Boolean
}
