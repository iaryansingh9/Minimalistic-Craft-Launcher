package com.minimalistic.craftlauncher.ui.launcher

import com.minimalistic.craftlauncher.data.model.ActiveMediaSnapshot
import com.minimalistic.craftlauncher.data.model.AppFolderRecord
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.AppShortcutInfo
import com.minimalistic.craftlauncher.data.model.DeviceContactMatch
import com.minimalistic.craftlauncher.data.model.DeviceFileMatch
import com.minimalistic.craftlauncher.data.model.FilteredNotificationItem
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.PermissionStatus
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary
import com.minimalistic.craftlauncher.util.LauncherUtils

enum class LauncherSubScreen {
    SETTINGS,
    ONBOARDING,
    MINDFUL_DELAY,
    BLOCK_NOW,
    BLOCKING_SCHEDULES,
    SHORT_VIDEOS,
    SCREEN_TIME,
    NOTIFICATION_FILTER,
    HABIT_TRACKER,
    WIDGETS_MANAGER,
}

data class FolderBrowserState(
    val folder: DeviceFileMatch,
    val children: List<DeviceFileMatch> = emptyList(),
    val isLoading: Boolean = true,
)

data class LauncherUiState(
    val installedApps: List<AppInfo> = emptyList(),
    val visibleDrawerApps: List<AppInfo> = emptyList(),
    val filteredApps: List<AppInfo> = emptyList(),
    val recentlyInstalledApps: List<AppInfo> = emptyList(),
    val pinnedApps: List<AppInfo> = emptyList(),
    val pinnedPackageSet: Set<String> = emptySet(),
    val activeFolders: List<AppFolderRecord> = emptyList(),
    val sectionIndices: Map<String, Int> = emptyMap(),
    val searchQuery: String = "",
    val contactSearchResults: List<DeviceContactMatch> = emptyList(),
    val fileSearchResults: List<DeviceFileMatch> = emptyList(),
    val shortcutSearchResults: List<AppShortcutInfo> = emptyList(),
    val folderBrowser: FolderBrowserState? = null,
    val preferences: LauncherPreferences = LauncherPreferences(),
    val isPreferencesLoaded: Boolean = false,
    val selectedAppForMenu: AppInfo? = null,
    val selectedAppShortcuts: List<AppShortcutInfo> = emptyList(),
    val pendingLockedApp: AppInfo? = null,
    val mindfulPromptApp: AppInfo? = null,
    val blockedIntercept: LauncherUtils.ActiveBlockResult? = null,
    val isDrawerOpen: Boolean = false,
    val isWidgetsDrawerOpen: Boolean = false,
    val openDrawerWithKeyboard: Boolean = false,
    val activeSubScreen: LauncherSubScreen? = null,
    val isDefaultLauncher: Boolean = false,
    val isLoading: Boolean = true,
    val permissionStatus: PermissionStatus = PermissionStatus(),
    val usageSummary: UsageAnalyticsSummary = UsageAnalyticsSummary(),
    val filteredNotifications: List<FilteredNotificationItem> = emptyList(),
    val packageNotificationCounts: Map<String, Int> = emptyMap(),
    val activeMedia: ActiveMediaSnapshot = ActiveMediaSnapshot(),
)
