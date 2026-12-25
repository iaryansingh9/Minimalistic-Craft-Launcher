package com.minimalistic.craftlauncher.ui.launcher

import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.LauncherPreferences

data class LauncherUiState(
    val installedApps: List<AppInfo> = emptyList(),
    val filteredApps: List<AppInfo> = emptyList(),
    val pinnedApps: List<AppInfo> = emptyList(),
    val pinnedPackageSet: Set<String> = emptySet(),
    val sectionIndices: Map<String, Int> = emptyMap(),
    val searchQuery: String = "",
    val preferences: LauncherPreferences = LauncherPreferences(),
    val selectedAppForMenu: AppInfo? = null,
    val isDrawerOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isDefaultLauncher: Boolean = false,
    val isLoading: Boolean = true,
)
