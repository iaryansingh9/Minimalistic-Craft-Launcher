package com.minimalistic.craftlauncher.data.model

enum class TimeOverAction {
    MINDFUL_EXTENSION_DELAY,
    EXIT_AND_BLOCK,
    ONLY_REMIND,
}

enum class GestureActionType(val label: String) {
    OPEN_DRAWER("App drawer"),
    OPEN_WIDGETS_DRAWER("Widgets & Search drawer"),
    OPEN_SEARCH("App search"),
    OPEN_WIDGETS("Widgets & goals panel"),
    EXPAND_NOTIFICATIONS("Expand notifications"),
    COMPLETE_HABIT("Complete today's goal"),
    VOICE_SEARCH("Voice search"),
    OPEN_GEMINI("Ask Gemini"),
    LAUNCH_APP("Launch specific app"),
    NONE("Disabled"),
}

data class GestureAction(
    val type: GestureActionType,
    val packageName: String? = null,
) {
    companion object {
        fun openDrawer(): GestureAction = GestureAction(GestureActionType.OPEN_DRAWER)
        fun openWidgetsDrawer(): GestureAction = GestureAction(GestureActionType.OPEN_WIDGETS_DRAWER)
        fun openSearch(): GestureAction = GestureAction(GestureActionType.OPEN_SEARCH)
        fun openWidgets(): GestureAction = GestureAction(GestureActionType.OPEN_WIDGETS)
        fun expandNotifications(): GestureAction = GestureAction(GestureActionType.EXPAND_NOTIFICATIONS)
        fun completeGoal(): GestureAction = GestureAction(GestureActionType.COMPLETE_HABIT)
        fun completeHabit(): GestureAction = completeGoal()
        fun voiceSearch(): GestureAction = GestureAction(GestureActionType.VOICE_SEARCH)
        fun openGemini(): GestureAction = GestureAction(GestureActionType.OPEN_GEMINI)
        fun launchApp(packageName: String): GestureAction =
            GestureAction(GestureActionType.LAUNCH_APP, packageName)
        fun none(): GestureAction = GestureAction(GestureActionType.NONE)
    }
}

enum class SearchBarMode(val label: String, val subtitle: String) {
    OFF("Off", "Hide search bar completely"),
    UNIFIED_SEARCH("Search Bar", "Apps, shortcuts, contacts, files & web search"),
    ASK_GEMINI("Ask Gemini", "Direct launch to Gemini text, voice & Live"),
}

enum class SearchEngine(val label: String, val searchUrlPrefix: String) {
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q="),
    GOOGLE("Google", "https://www.google.com/search?q="),
    STARTPAGE("Startpage", "https://www.startpage.com/do/search?query="),
    BRAVE("Brave Search", "https://search.brave.com/search?q="),
    KAGI("Kagi", "https://kagi.com/search?q="),
}

enum class HomeSearchPlacement(val label: String) {
    BELOW_CLOCK("Below clock"),
    BOTTOM_REPLACE_APPS("Bottom bar (replaces Apps pill)"),
}

enum class DrawerSearchPlacement(val label: String) {
    TOP("Top of drawer"),
    BOTTOM("Bottom of drawer"),
}

enum class IconPackMode(val label: String, val subtitle: String) {
    SYSTEM_DEFAULT("System Icons", "Original colorful adaptive & app icons"),
    OUTLINE_BUILTIN("Minimalist Outline", "Built-in white monochrome outline glyphs"),
    FORCE_OUTLINE("Force Outline All", "Extracts edge outlines across 1st & 3rd-party apps"),
}

enum class AppIconOverride(val label: String) {
    FOLLOW_PACK("Follow Active Icon Pack"),
    FORCE_OUTLINE("Force White Outline"),
    OUTLINE_GLYPH("Minimal Glyph Outline"),
    SYSTEM_ORIGINAL("Original System Color"),
}

enum class ClockWeightOption(val label: String) {
    LIGHT("Light"),
    NORMAL("Regular"),
    BOLD("Bold"),
}

enum class FavoritesDisplayMode(val label: String) {
    TEXT_ONLY("Minimal Text List"),
    ICON_AND_TEXT("Outline Icon + Text"),
    PILL_CHIPS("Outlined Pill Chips"),
}

enum class FolderDrawerPlacement(val label: String) {
    OWN_SECTION("Own Folders Section"),
    SORTED_WITH_APPS("Sorted Inline With Apps"),
}

enum class FolderIconStyle(val label: String) {
    MINI_GRID("2×2 Mini Preview Grid"),
    OUTLINE_FOLDER("Outlined Folder Glyph"),
    COUNT_BADGE("Text + App Count Pill"),
}

enum class FolderOpenStyle(val label: String) {
    BOTTOM_SHEET("Bottom Sheet"),
    EXPANDED_CARD("Expanded Inline Card"),
}

enum class QuickButtonAction(val label: String) {
    DRAWER("App Drawer"),
    WIDGETS_DRAWER("Widgets & Search"),
    VOICE_SEARCH("Voice Search"),
    ASK_GEMINI("Ask Gemini"),
    NOTIFICATIONS("Notifications"),
    NONE("Hidden"),
}

enum class HomeRingMode(val label: String, val subtitle: String) {
    BATTERY("Battery level", "Full at 100%, shrinks smoothly as battery drains"),
    DAY_REMAINING("24h day countdown", "24h ring resetting daily at 12:00 AM midnight"),
    DAY_NIGHT_CYCLE("Day / Night cycle", "Day arc 6 AM–6 PM, then Night arc 6 PM–6 AM"),
    HABIT_GOAL("Goal countdown", "Counts down days remaining in active goal"),
}

enum class ClockRingShape(val label: String) {
    CIRCLE("Medium Circle"),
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
    BREATHING_GLOW("Circle pulse", "Gentle breathing halo on clock & battery line"),
    CLEAN_ORBIT("Clean orbit", "Smooth kinetic orbital spark across ring or bar"),
    AURORA_WAVE("Aurora surge", "Bi-directional soft bioluminescent energy wave"),
    KINETIC_RIBBON("Kinetic ribbon", "Sleek sliding beam along battery & clock track"),
    NONE("Static", "Steady static indicator while charging"),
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
    OPEN_AZ_SECTIONS("Open A–Z Directory + Letter Bubble"),
    LIST_WITH_ICONS("List with Icons + A–Z"),
    GRID_COLUMNS("App Grid (3 / 4 / 5 columns)"),
}

enum class ClockStyle(val label: String) {
    MINIMAL_RING("Closed Ring Clock"),
    OUTLINE_BOLD("Outline Bold + Battery"),
    DUAL_SPLIT_MATRIX("Dual Split Matrix"),
    ORBITAL_CHRONO("Orbital Chrono"),
    VERTICAL_CAPSULE_MOD("Modern Capsule Card"),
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

data class AppFolderRecord(
    val id: String,
    val name: String,
    val packageNames: List<String> = emptyList(),
)

data class AppShortcutInfo(
    val id: String,
    val packageName: String,
    val label: String,
)

data class DeviceContactMatch(
    val id: String,
    val displayName: String,
    val phoneNumber: String?,
    val lookupUri: String,
)

data class DeviceFileMatch(
    val id: String,
    val displayName: String,
    val relativePath: String,
    val contentUri: String,
    val mimeType: String,
    val isDirectory: Boolean = false,
    val filePath: String? = null,
    val lastModifiedMs: Long = 0L,
    val sizeBytes: Long = 0L,
)

data class ActiveMediaSnapshot(
    val packageName: String = "",
    val appLabel: String = "",
    val title: String = "",
    val artist: String = "",
    val isPlaying: Boolean = false,
    val timestampMs: Long = 0L,
) {
    val hasMedia: Boolean get() = title.isNotBlank() || appLabel.isNotBlank()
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
    val contactsAccess: Boolean = false,
    val filesAccess: Boolean = false,
    val allFilesAccess: Boolean = false,
    val microphoneAccess: Boolean = false,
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
