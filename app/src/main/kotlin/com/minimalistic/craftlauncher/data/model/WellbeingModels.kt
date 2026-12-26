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
    BATTERY("Battery level", "Full at 100%, shrinks smoothly as battery drains"),
    DAY_REMAINING("24h day countdown", "24h ring resetting daily at 12:00 AM midnight"),
    DAY_NIGHT_CYCLE("Day / Night cycle", "Day arc 6 AM–6 PM, then Night arc 6 PM–6 AM"),
    HABIT_GOAL("Goal countdown", "Counts down days remaining in active goal"),
}

enum class ClockRingShape(val label: String) {
    CIRCLE("Large Circle"),
    HORIZONTAL_CAPSULE("Slim Horizontal Capsule"),
    SMOOTH_OVAL("Smooth Oval Halo"),
    WIDE_STADIUM("Wide Stadium"),
}

enum class WallpaperPreset(val label: String, val subtitle: String) {
    AURORA_DARK("Aurora Dark", "Glowing emerald & deep ocean gradient"),
    AURORA_LIGHT("Aurora Light", "Airy frosted daylight aura"),
    PURE_BLACK("Pure Native Black", "Pitch-black OLED monochrome look"),
    CUSTOM_IMAGE("Custom 4K Photo", "Your chosen local image"),
}

enum class ChargingAnimationStyle(val label: String, val description: String) {
    BREATHING_GLOW("Circle pulse", "Gentle breathing pulse around the ring"),
    CLEAN_ORBIT("Clean orbit", "Single smooth orbital sweep without overlap"),
    NONE("Static", "Steady static ring while charging"),
}

enum class FloatingBarStyle(val label: String, val description: String) {
    SLIM_EDGE_LINE("Slim Edge Line", "Thin top bar + corner reverse countdown"),
    CORNER_PILL("Floating Corner Pill", "Compact top-right countdown chip with mini bar"),
    SEGMENTED_BLOCKS("Segmented Blocks", "Minimal step blocks turning dim over time"),
    HORIZON_FADE("Minimal Horizon Fade", "Soft glowing hairline shrinking to center"),
}

enum class CameraRingVisibility(val label: String) {
    ALWAYS("Always show"),
    AUTO_HIDE("Auto-hide (wakes on timer/alert)"),
    HIDDEN("Hidden (Off)"),
}

enum class DrawerLayoutMode(val label: String) {
    CLASSIC_TEXT_LIST("Classic Text List + A–Z"),
    LIST_WITH_ICONS("List with Icons + A–Z"),
    GRID_COLUMNS("App Grid (3 / 4 / 5 columns)"),
}

enum class ClockStyle(val label: String) {
    MINIMAL_RING("Closed Ring Clock"),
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
    HABIT_COUNTDOWN("Goal & Year Dot Matrix", "Spacious dots for 365d year, day hours, or custom goal"),
    BATTERY_AND_DAY("Battery & Day Left", "Live battery status & remaining time today"),
    SCREEN_TIME_PULSE("Screen Usage Today", "Full-day phone usage, top apps & quick block shortcut"),
}

data class HabitEntry(
    val id: String,
    val title: String,
    val targetDays: Int,
    val completedDates: Set<String> = emptySet(),
    val isPrimary: Boolean = false,
    val startDateIso: String = "",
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
    val widthPercent: Float = 1.0f,
    val customHeightDp: Int = size.heightDp,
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
    val daysOfWeek: Set<Int>,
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
