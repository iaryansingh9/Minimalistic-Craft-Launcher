package com.minimalistic.craftlauncher.data.model

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class ClockFormat {
    SYSTEM,
    H12,
    H24,
}

/**
 * Local launcher preferences persisted offline via Jetpack DataStore.
 */
data class LauncherPreferences(
    val pinnedPackages: List<String> = emptyList(),
    val gridColumns: Int = DEFAULT_GRID_COLUMNS,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val clockFormat: ClockFormat = ClockFormat.SYSTEM,
    val showDockLabels: Boolean = true,
    val autoFocusSearch: Boolean = false,
) {
    companion object {
        const val MIN_GRID_COLUMNS = 3
        const val DEFAULT_GRID_COLUMNS = 4
        const val MAX_GRID_COLUMNS = 5
    }
}
