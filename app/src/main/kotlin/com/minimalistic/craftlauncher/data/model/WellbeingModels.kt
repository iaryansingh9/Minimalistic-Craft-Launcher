package com.minimalistic.craftlauncher.data.model

enum class TimeOverAction {
    MINDFUL_EXTENSION_DELAY,
    EXIT_AND_BLOCK,
    ONLY_REMIND,
}

data class BlockedAppEntry(
    val packageName: String,
    val appLabel: String,
    val blockedUntilEpochMs: Long,
    val reason: String = "Block now",
) {
    fun isActiveAt(nowEpochMs: Long): Boolean = blockedUntilEpochMs > nowEpochMs
}

data class BlockingSchedule(
    val id: String,
    val name: String,
    val startMinutesOfDay: Int,
    val endMinutesOfDay: Int,
    val daysOfWeek: Set<Int>, // 1 = Monday .. 7 = Sunday
    val packageNames: Set<String>,
    val enabled: Boolean,
)

data class FilteredNotificationItem(
    val id: Long = 0L,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val timestampMs: Long,
)

data class PermissionStatus(
    val usageAccess: Boolean = false,
    val overlayPermission: Boolean = false,
    val accessibilityPrecision: Boolean = false,
    val notificationListener: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false,
) {
    val grantedCount: Int
        get() = listOf(
            usageAccess,
            overlayPermission,
            accessibilityPrecision,
            notificationListener,
            batteryOptimizationIgnored,
        ).count { it }
}

data class AppUsageStat(
    val packageName: String,
    val label: String,
    val totalTimeMs: Long,
    val category: AppCategory,
)

data class DailyUsagePoint(
    val dayLabel: String,
    val totalMs: Long,
    val productivityMs: Long,
    val otherMs: Long,
)

data class UsageAnalyticsSummary(
    val dailyPoints: List<DailyUsagePoint> = emptyList(),
    val changePercentVsPast24h: Int = 0,
    val todayApps: List<AppUsageStat> = emptyList(),
    val sevenDayApps: List<AppUsageStat> = emptyList(),
    val thirtyDayApps: List<AppUsageStat> = emptyList(),
    val productivityRatio: Float = 0f,
    val hasPermission: Boolean = false,
)
