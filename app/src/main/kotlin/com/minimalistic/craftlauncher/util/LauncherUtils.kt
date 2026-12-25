package com.minimalistic.craftlauncher.util

import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.ClockFormat
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object LauncherUtils {

    /**
     * Filters and ranks installed apps locally by query:
     * 1. Prefix match on app label
     * 2. Word-boundary prefix match on app label
     * 3. Substring match on app label
     */
    fun filterApps(apps: List<AppInfo>, query: String): List<AppInfo> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return apps

        val lowered = trimmed.lowercase(Locale.getDefault())
        return apps
            .mapNotNull { app ->
                val labelLower = app.label.lowercase(Locale.getDefault())
                val rank = when {
                    labelLower.startsWith(lowered) -> 0
                    hasWordPrefixMatch(labelLower, lowered) -> 1
                    labelLower.contains(lowered) -> 2
                    else -> null
                }
                rank?.let { it to app }
            }
            .sortedWith(
                compareBy<Pair<Int, AppInfo>> { it.first }
                    .thenBy { it.second.label.lowercase(Locale.getDefault()) }
                    .thenBy { it.second.packageName },
            )
            .map { it.second }
    }

    private fun hasWordPrefixMatch(labelLower: String, queryLower: String): Boolean {
        val words = labelLower.split(' ', '-', '_', '.')
        return words.any { it.startsWith(queryLower) }
    }

    fun resolvePinnedApps(
        installedApps: List<AppInfo>,
        pinnedPackages: List<String>,
    ): List<AppInfo> {
        if (pinnedPackages.isEmpty() || installedApps.isEmpty()) return emptyList()
        val byPackage = installedApps.associateBy { it.packageName }
        return pinnedPackages.mapNotNull { byPackage[it] }
    }

    fun buildSectionIndices(apps: List<AppInfo>): Map<String, Int> {
        val indices = LinkedHashMap<String, Int>()
        apps.forEachIndexed { index, app ->
            val letter = app.indexLetter
            if (!indices.containsKey(letter)) {
                indices[letter] = index
            }
        }
        return indices
    }

    data class FormattedClock(
        val timeText: String,
        val periodText: String?,
        val dateText: String,
    )

    fun formatClock(
        now: LocalDateTime,
        clockFormat: ClockFormat,
        systemIs24Hour: Boolean,
        locale: Locale = Locale.getDefault(),
    ): FormattedClock {
        val use24Hour = when (clockFormat) {
            ClockFormat.SYSTEM -> systemIs24Hour
            ClockFormat.H12 -> false
            ClockFormat.H24 -> true
        }
        val timePattern = if (use24Hour) "HH:mm" else "h:mm"
        val timeText = now.format(DateTimeFormatter.ofPattern(timePattern, locale))
        val periodText = if (use24Hour) {
            null
        } else {
            now.format(DateTimeFormatter.ofPattern("a", locale))
        }
        val dateText = now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", locale))
        return FormattedClock(
            timeText = timeText,
            periodText = periodText,
            dateText = dateText,
        )
    }
}
