package com.minimalistic.craftlauncher.data.repository

import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/**
 * Local storage contract for launcher settings and pinned apps.
 */
interface PreferencesRepository {
    val preferences: Flow<LauncherPreferences>

    suspend fun togglePinApp(packageName: String)

    suspend fun removePinnedApp(packageName: String)

    suspend fun pruneMissingPackages(installedPackageNames: Set<String>)

    suspend fun setGridColumns(columns: Int)

    suspend fun setThemeMode(themeMode: ThemeMode)

    suspend fun setClockFormat(clockFormat: ClockFormat)

    suspend fun setShowDockLabels(show: Boolean)

    suspend fun setAutoFocusSearch(autoFocus: Boolean)

    suspend fun resetPreferences()
}
