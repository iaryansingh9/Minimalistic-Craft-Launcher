package com.minimalistic.craftlauncher.ui.launcher

import com.minimalistic.craftlauncher.data.model.AppInfo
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

data class LauncherUiState(
    val installedApps: List<AppInfo> = emptyList(),
    val visibleDrawerApps: List<AppInfo> = emptyList(),
    val filteredApps: List<AppInfo> = emptyList(),
    val recentlyInstalledApps: List<AppInfo> = emptyList(),
    val pinnedApps: List<AppInfo> = emptyList(),
    val pinnedPackageSet: Set<String> = emptySet(),
    val sectionIndices: Map<String, Int> = emptyMap(),
    val searchQuery: String = "",
    val preferences: LauncherPreferences = LauncherPreferences(),
    val isPreferencesLoaded: Boolean = false,
    val selectedAppForMenu: AppInfo? = null,
    val mindfulPromptApp: AppInfo? = null,
    val blockedIntercept: LauncherUtils.ActiveBlockResult? = null,
    val isDrawerOpen: Boolean = false,
    val openDrawerWithKeyboard: Boolean = false,
    val activeSubScreen: LauncherSubScreen? = null,
    val isDefaultLauncher: Boolean = false,
    val isLoading: Boolean = true,
    val permissionStatus: PermissionStatus = PermissionStatus(),
    val usageSummary: UsageAnalyticsSummary = UsageAnalyticsSummary(),
    val filteredNotifications: List<FilteredNotificationItem> = emptyList(),
)
