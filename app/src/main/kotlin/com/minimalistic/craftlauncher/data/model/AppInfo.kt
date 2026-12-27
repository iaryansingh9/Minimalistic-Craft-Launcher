package com.minimalistic.craftlauncher.data.model

enum class AppCategory {
    PRODUCTIVITY,
    OTHER,
}

/**
 * Immutable representation of a launchable application installed on the device.
 */
data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val isSystemApp: Boolean,
    val canUninstall: Boolean,
    val firstInstallTime: Long = 0L,
    val category: AppCategory = AppCategory.OTHER,
    val originalLabel: String = label,
) {
    val indexLetter: String
        get() {
            val firstChar = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
            return if (firstChar in 'A'..'Z') firstChar.toString() else "#"
        }
}
