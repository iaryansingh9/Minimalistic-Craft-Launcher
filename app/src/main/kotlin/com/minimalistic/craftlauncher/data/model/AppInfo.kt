package com.minimalistic.craftlauncher.data.model

/**
 * Immutable representation of a launchable application installed on the device.
 * Icons are loaded and cached separately to keep state comparisons lightweight.
 */
data class AppInfo(
    val label: String,
    val packageName: String,
    val activityName: String,
    val isSystemApp: Boolean,
    val canUninstall: Boolean,
) {
    val indexLetter: String
        get() {
            val firstChar = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
            return if (firstChar in 'A'..'Z') firstChar.toString() else "#"
        }
}
