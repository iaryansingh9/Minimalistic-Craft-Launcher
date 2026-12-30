package com.minimalistic.craftlauncher.data.repository

import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.AppShortcutInfo
import com.minimalistic.craftlauncher.data.model.DeviceContactMatch
import com.minimalistic.craftlauncher.data.model.DeviceFileMatch
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.SearchEngine
import kotlinx.coroutines.flow.Flow

enum class SwipeLaunchDirection {
    NONE,
    FROM_LEFT,
    FROM_RIGHT,
    BOTTOM_TO_TOP,
    TOP_TO_BOTTOM,
}

/**
 * Offline source of truth for launchable apps, device search providers, shortcuts, media controls, and launcher intents.
 */
interface AppsRepository {
    suspend fun getInstalledApps(): List<AppInfo>

    fun observePackageChanges(): Flow<Unit>

    fun launchApp(app: AppInfo): Boolean

    fun launchAppWithSlide(
        app: AppInfo,
        slideDirection: SwipeLaunchDirection = SwipeLaunchDirection.NONE,
    ): Boolean = launchApp(app)

    fun launchPackage(packageName: String): Boolean

    fun launchPackageWithSlide(
        packageName: String,
        slideDirection: SwipeLaunchDirection = SwipeLaunchDirection.NONE,
    ): Boolean = launchPackage(packageName)

    fun openAppInfo(packageName: String): Boolean

    fun openOwnAppInfo(): Boolean = false

    fun requestUninstall(packageName: String): Boolean

    fun isDefaultLauncher(): Boolean

    fun openHomeSettings(): Boolean

    fun openWallpaperPicker(): Boolean

    fun openColorCorrectionSettings(): Boolean = openAccessibilitySettings()

    fun hasWriteSecureSettingsPermission(): Boolean = false

    fun setSystemGrayscaleIfPermitted(enabled: Boolean): Boolean = false

    fun applyMatchingLockScreenWallpaper(preferences: LauncherPreferences): Boolean = false

    fun openClockApp(customPackage: String? = null): Boolean

    fun openCalendarApp(): Boolean

    fun openDialerApp(customPackage: String? = null): Boolean

    fun openCameraApp(customPackage: String? = null): Boolean

    fun expandNotificationsPanel(): Boolean

    fun openDeviceSettings(): Boolean

    fun openLanguageSettings(): Boolean = openDeviceSettings()

    fun openUsageAccessSettings(): Boolean

    fun openOverlayPermissionSettings(): Boolean

    fun openAccessibilitySettings(): Boolean

    fun openNotificationListenerSettings(): Boolean

    fun openBatteryOptimizationSettings(): Boolean

    // Unified Search & Launcher Actions
    fun hasContactsPermission(): Boolean = false

    fun hasFilesPermission(): Boolean = false

    fun hasAllFilesAccess(): Boolean = hasFilesPermission()

    fun openAllFilesAccessSettings(): Boolean = openDeviceSettings()

    fun hasAudioPermission(): Boolean = false

    suspend fun searchContacts(query: String, limit: Int = 6): List<DeviceContactMatch> = emptyList()

    suspend fun searchLocalFiles(query: String, limit: Int = 18): List<DeviceFileMatch> = emptyList()

    suspend fun listLocalFolderChildren(folder: DeviceFileMatch): List<DeviceFileMatch> = emptyList()

    fun invalidateFileSearchCache() {}

    suspend fun searchAppShortcuts(query: String, apps: List<AppInfo>, limit: Int = 6): List<AppShortcutInfo> = emptyList()

    fun getShortcutsForPackage(packageName: String): List<AppShortcutInfo> = emptyList()

    fun launchAppShortcut(packageName: String, shortcutId: String): Boolean = false

    fun openWebSearch(query: String, engine: SearchEngine): Boolean = false

    fun openGeminiAssistant(initialPrompt: String? = null): Boolean = false

    fun openContact(lookupUri: String): Boolean = false

    fun openLocalFile(contentUri: String, mimeType: String): Boolean = false

    fun openLocalFile(file: DeviceFileMatch): Boolean = openLocalFile(file.contentUri, file.mimeType)

    fun openFolderInSystemFiles(folder: DeviceFileMatch): Boolean = openLocalFile(folder.contentUri, folder.mimeType)

    fun dispatchMediaKey(keyCode: Int): Boolean = false
}
