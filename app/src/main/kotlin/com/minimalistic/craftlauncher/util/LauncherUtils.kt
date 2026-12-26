package com.minimalistic.craftlauncher.util

import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.DateFormatStyle
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

object LauncherUtils {

    val BLOCK_DURATION_STEPS_HOURS: List<Int> = listOf(
        1, 2, 4, 8, 12, 24, 48, 72, 120, 168, 240, 336, 504, 720,
    )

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

    fun getRecentlyInstalledApps(
        installedApps: List<AppInfo>,
        nowMs: Long = System.currentTimeMillis(),
        maxItems: Int = 3,
    ): List<AppInfo> {
        val fourteenDaysMs = 14L * 24L * 60L * 60L * 1000L
        val recentWindow = installedApps
            .filter { !it.isSystemApp && it.firstInstallTime > 0L && (nowMs - it.firstInstallTime) <= fourteenDaysMs }
            .sortedByDescending { it.firstInstallTime }
            .take(maxItems)

        if (recentWindow.isNotEmpty()) return recentWindow

        return installedApps
            .filter { !it.isSystemApp && it.firstInstallTime > 0L }
            .sortedByDescending { it.firstInstallTime }
            .take(maxItems)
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
        val hoursText: String,
        val minutesText: String,
        val secondsText: String,
        val periodText: String?,
        val dateText: String,
        val dayProgressFraction: Float,
        val dayRemainingFraction: Float,
        val dayRemainingText: String,
    )

    fun formatClock(
        now: LocalDateTime,
        clockFormat: ClockFormat,
        systemIs24Hour: Boolean,
        dateFormat: DateFormatStyle = DateFormatStyle.FULL_ORDINAL,
        locale: Locale = Locale.getDefault(),
    ): FormattedClock {
        val use24Hour = when (clockFormat) {
            ClockFormat.SYSTEM -> systemIs24Hour
            ClockFormat.H12 -> false
            ClockFormat.H24 -> true
        }
        val timePattern = if (use24Hour) "HH:mm" else "h:mm"
        val hourPattern = if (use24Hour) "HH" else "hh"
        val timeText = now.format(DateTimeFormatter.ofPattern(timePattern, locale))
        val hoursText = now.format(DateTimeFormatter.ofPattern(hourPattern, locale))
        val minutesText = String.format(Locale.US, "%02d", now.minute)
        val secondsText = String.format(Locale.US, "%02d", now.second)
        val periodText = if (use24Hour) {
            null
        } else {
            now.format(DateTimeFormatter.ofPattern("a", locale))
        }
        val dateText = formatDate(now, dateFormat, locale)
        val elapsedMinutes = now.hour * 60 + now.minute
        val totalDayMinutes = elapsedMinutes.toFloat()
        val progress = (totalDayMinutes / 1440f).coerceIn(0.04f, 1f)
        val remainingMinutes = (1440 - elapsedMinutes).coerceIn(0, 1440)
        val remainingFraction = (remainingMinutes.toFloat() / 1440f).coerceIn(0f, 1f)
        val remH = remainingMinutes / 60
        val remM = remainingMinutes % 60
        val remainingText = when {
            remH > 0 && remM > 0 -> "${remH}h ${remM}m left"
            remH > 0 -> "${remH}h left"
            else -> "${remM}m left"
        }

        return FormattedClock(
            timeText = timeText,
            hoursText = hoursText,
            minutesText = minutesText,
            secondsText = secondsText,
            periodText = periodText,
            dateText = dateText,
            dayProgressFraction = progress,
            dayRemainingFraction = remainingFraction,
            dayRemainingText = remainingText,
        )
    }

    fun dayRemainingFraction(now: LocalDateTime = LocalDateTime.now()): Float {
        val elapsedMinutes = now.hour * 60 + now.minute
        val remainingMinutes = (1440 - elapsedMinutes).coerceIn(0, 1440)
        return (remainingMinutes.toFloat() / 1440f).coerceIn(0f, 1f)
    }

    fun formatDate(
        now: LocalDateTime,
        style: DateFormatStyle,
        locale: Locale = Locale.getDefault(),
    ): String {
        return when (style) {
            DateFormatStyle.FULL_ORDINAL -> {
                val dayName = now.format(DateTimeFormatter.ofPattern("EEEE", locale))
                val monthName = now.format(DateTimeFormatter.ofPattern("MMMM", locale))
                val ordinal = dayOrdinal(now.dayOfMonth)
                "$dayName, $ordinal $monthName"
            }
            DateFormatStyle.SHORT -> now.format(DateTimeFormatter.ofPattern("EEE, MMM d", locale))
            DateFormatStyle.DMY_SLASH -> now.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", locale))
            DateFormatStyle.MDY_SLASH -> now.format(DateTimeFormatter.ofPattern("MM/dd/yyyy", locale))
            DateFormatStyle.NONE -> ""
        }
    }

    fun dayOrdinal(day: Int): String {
        val suffix = if (day in 11..13) {
            "th"
        } else {
            when (day % 10) {
                1 -> "st"
                2 -> "nd"
                3 -> "rd"
                else -> "th"
            }
        }
        return "$day$suffix"
    }

    fun formatDurationShort(durationMs: Long): String {
        if (durationMs <= 0L) return "0m"
        val totalMinutes = (durationMs / 60_000L).coerceAtLeast(1L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return when {
            hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
            hours > 0L -> "${hours}h"
            else -> "${minutes}m"
        }
    }

    fun formatElapsedMmSs(durationMs: Long): String {
        val totalSecs = (durationMs / 1_000L).coerceAtLeast(0L)
        val mins = totalSecs / 60L
        val secs = totalSecs % 60L
        return String.format(Locale.US, "%d:%02d", mins, secs)
    }

    fun formatBlockDurationLabel(hours: Int): String {
        return if (hours < 24) {
            "${hours}h"
        } else {
            val days = hours / 24
            "${days}d"
        }
    }

    fun formatBlockStepIndexToHours(sliderPosition: Float): Int {
        val idx = sliderPosition.roundToInt().coerceIn(0, BLOCK_DURATION_STEPS_HOURS.lastIndex)
        return BLOCK_DURATION_STEPS_HOURS[idx]
    }

    fun formatMinutesOfDay(minutesOfDay: Int): String {
        val normalized = ((minutesOfDay % 1440) + 1440) % 1440
        val h = normalized / 60
        val m = normalized % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun formatEpochToBlockedUntil(epochMs: Long, locale: Locale = Locale.getDefault()): String {
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(epochMs), ZoneId.systemDefault())
        return dt.format(DateTimeFormatter.ofPattern("d MMM, h:mm a", locale))
    }

    data class ActiveBlockResult(
        val packageName: String,
        val appLabel: String,
        val blockedUntilText: String,
        val sourceName: String,
    )

    fun evaluateActiveBlock(
        packageName: String,
        appLabel: String,
        preferences: LauncherPreferences,
        nowEpochMs: Long = System.currentTimeMillis(),
        nowDateTime: LocalDateTime = LocalDateTime.now(),
    ): ActiveBlockResult? {
        val manual = preferences.blockedApps.firstOrNull {
            it.packageName == packageName && it.isActiveAt(nowEpochMs)
        }
        if (manual != null) {
            return ActiveBlockResult(
                packageName = packageName,
                appLabel = appLabel.ifBlank { manual.appLabel },
                blockedUntilText = formatEpochToBlockedUntil(manual.blockedUntilEpochMs),
                sourceName = manual.reason,
            )
        }

        val currentMinutes = nowDateTime.hour * 60 + nowDateTime.minute
        val todayDay = nowDateTime.dayOfWeek.value // 1..7
        val yesterdayDay = if (todayDay == 1) 7 else todayDay - 1

        val activeSchedule = preferences.blockingSchedules.firstOrNull { schedule ->
            if (!schedule.enabled || packageName !in schedule.packageNames) return@firstOrNull false
            val start = schedule.startMinutesOfDay
            val end = schedule.endMinutesOfDay
            when {
                start == end -> todayDay in schedule.daysOfWeek
                start < end -> todayDay in schedule.daysOfWeek && currentMinutes in start until end
                else -> {
                    (todayDay in schedule.daysOfWeek && currentMinutes >= start) ||
                        (yesterdayDay in schedule.daysOfWeek && currentMinutes < end)
                }
            }
        }

        if (activeSchedule != null) {
            return ActiveBlockResult(
                packageName = packageName,
                appLabel = appLabel,
                blockedUntilText = "${formatMinutesOfDay(activeSchedule.endMinutesOfDay)} (${activeSchedule.name})",
                sourceName = activeSchedule.name,
            )
        }

        return null
    }
}
