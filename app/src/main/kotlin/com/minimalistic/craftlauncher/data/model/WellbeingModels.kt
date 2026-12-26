package com.minimalistic.craftlauncher.data.model

enum class TimeOverAction {
    MINDFUL_EXTENSION_DELAY,
    EXIT_AND_BLOCK,
    ONLY_REMIND,
}

enum class GestureActionType(val label: String) {
    OPEN_DRAWER("App drawer"),
    OPEN_SEARCH("App search"),
    OPEN_WIDGETS("Widgets & goals panel"),
    EXPAND_NOTIFICATIONS("Expand notifications"),
    COMPLETE_HABIT("Complete today's goal"),
    LAUNCH_APP("Launch specific app"),
    NONE("Disabled"),
}

data class GestureAction(
    val type: GestureActionType,
    val packageName: String? = null,
) {
    companion object {
        fun openDrawer(): GestureAction = GestureAction(GestureActionType.OPEN_DRAWER)
        fun openSearch(): GestureAction = GestureAction(GestureActionType.OPEN_SEARCH)
        fun openWidgets(): GestureAction = GestureAction(GestureActionType.OPEN_WIDGETS)
        fun expandNotifications(): GestureAction = GestureAction(GestureActionType.EXPAND_NOTIFICATIONS)
        fun completeGoal(): GestureAction = GestureAction(GestureActionType.COMPLETE_HABIT)
        fun completeHabit(): GestureAction = completeGoal()
        fun launchApp(packageName: String): GestureAction =
            GestureAction(GestureActionType.LAUNCH_APP, packageName)
        fun none(): GestureAction = GestureAction(GestureActionType.NONE)
    }
}

enum class HomeRingMode(val label: String, val subtitle: String) {
    BATTERY("Battery level", "Full at 100%, depletes with battery"),
    DAY_REMAINING("Day countdown", "Shows remaining hours & minutes today"),
    HABIT_GOAL("Goal countdown", "Counts down days remaining in active goal"),
}

enum class ChargingAnimationStyle(val label: String, val description: String) {
    SNAKE_EATER("Snake & dots", "Slithering snake eating glowing dots along the ring"),
    ORBIT_PULSE("Orbital arc", "Rotating sleek bright highlight arc"),
    BREATHING_GLOW("Pulse wave", "Soft breathing glow along the battery ring"),
    PARTICLE_STREAM("Spark stream", "Crisp flowing dots moving clockwise"),
    NONE("Static", "No motion animation while charging"),
}

enum class ClockStyle(val label: String) {
    MINIMAL_RING("Classic Ring"),
    STACKED_BOLD("Stacked Bold"),
    EDITORIAL_SPLIT("Split Editorial"),
    PILL_DIGITAL("Framed Pill"),
    ARC_SECONDS("Live Seconds"),
    PURE_TEXT("Pure Typography"),
}

enum class WidgetSize(val label: String, val heightDp: Int) {
    COMPACT("Small", 84),
    MEDIUM("Medium", 142),
    LARGE("Large", 216),
}

enum class BuiltInWidgetType(val label: String, val description: String) {
    HABIT_COUNTDOWN("Goal Tracker", "Dot matrix progress, remaining days & 1-tap check-in"),
    BATTERY_AND_DAY("Battery & Day Left", "Live battery status & remaining time in today"),
    SCREEN_TIME_PULSE("Screen Usage Today", "Full-day phone usage, top apps & quick block shortcut"),
}

data class HabitEntry(
    val id: String,
    val title: String,
    val targetDays: Int,
    val completedDates: Set<String> = emptySet(), // ISO YYYY-MM-DD
    val isPrimary: Boolean = false,
    val startDateIso: String = "", // Optional ISO YYYY-MM-DD start anchor
) {
    val completedCount: Int
        get() = completedDates.size

    fun remainingDays(): Int = (targetDays - completedCount).coerceAtLeast(0)

    fun isCompletedOn(isoDate: String): Boolean = isoDate in completedDates

    fun remainingFraction(): Float {
        val safeTarget = targetDays.coerceAtLeast(1).toFloat()
        return (remainingDays().toFloat() / safeTarget).coerceIn(0f, 1f)
    }

    fun completedFraction(): Float {
        val safeTarget = targetDays.coerceAtLeast(1).toFloat()
        return (completedCount.toFloat() / safeTarget).coerceIn(0f, 1f)
    }
}

data class HostedWidgetRecord(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val label: String,
    val size: WidgetSize = WidgetSize.MEDIUM,
)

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
