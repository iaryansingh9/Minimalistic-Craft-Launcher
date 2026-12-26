package com.minimalistic.craftlauncher.data.model

enum class ThemeMode(val label: String) {
    OLED_BLACK("Pure OLED Black"),
    GRAY_SLATE("Minimal Gray"),
    GREEN_TINT("Soft Forest Green"),
    DARK("Obsidian Slate"),
    LIGHT("Warm Paper"),
    SYSTEM("System Default"),
    CUSTOM("Custom Color"),
}

enum class ClockFormat {
    SYSTEM,
    H12,
    H24,
}

enum class DateFormatStyle {
    FULL_ORDINAL,
    SHORT,
    DMY_SLASH,
    MDY_SLASH,
    NONE,
}

enum class FontSizeScale(val multiplier: Float, val label: String) {
    SMALL(0.88f, "Small"),
    MEDIUM(1.0f, "Medium"),
    LARGE(1.14f, "Large"),
    EXTRA_LARGE(1.28f, "Extra large"),
}

enum class FontFamilyOption(val label: String) {
    SANS_SERIF("Sans Serif"),
    MONOSPACE("Monospace"),
    SERIF("Serif"),
}

/**
 * Local launcher & digital-wellbeing preferences persisted offline via Jetpack DataStore.
 */
data class LauncherPreferences(
    val onboardingCompleted: Boolean = false,
    val pinnedPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val gridColumns: Int = DEFAULT_GRID_COLUMNS,
    val themeMode: ThemeMode = ThemeMode.OLED_BLACK,
    val customBgColorArgb: Long = 0xFF0A0D10L,
    val customAccentColorArgb: Long = 0xFFFFFFFFL,
    val customWallpaperPath: String? = null,
    val glassEffectEnabled: Boolean = true,
    val monochromeMode: Boolean = false,
    val showDrawerAppIcons: Boolean = false,
    val fontSizeScale: FontSizeScale = FontSizeScale.MEDIUM,
    val fontFamily: FontFamilyOption = FontFamilyOption.SANS_SERIF,
    val clockFormat: ClockFormat = ClockFormat.SYSTEM,
    val clockStyle: ClockStyle = ClockStyle.MINIMAL_RING,
    val homeRingMode: HomeRingMode = HomeRingMode.BATTERY,
    val showBatteryRing: Boolean = true,
    val showDayRemainingRing: Boolean = false,
    val showGoalRing: Boolean = false,
    val showHomeGoalDots: Boolean = false,
    val chargingAnimationStyle: ChargingAnimationStyle = ChargingAnimationStyle.SNAKE_EATER,
    val dateFormat: DateFormatStyle = DateFormatStyle.FULL_ORDINAL,
    val showDockLabels: Boolean = true,
    val autoFocusSearch: Boolean = false,
    val showChargingAnimation: Boolean = true,
    val matchingLockScreenBackground: Boolean = true,
    val phoneShortcutPackage: String = SHORTCUT_SYSTEM_DEFAULT,
    val cameraShortcutPackage: String = SHORTCUT_SYSTEM_DEFAULT,
    val alarmShortcutPackage: String = SHORTCUT_SYSTEM_DEFAULT,
    val swipeUpActionPackage: String = SWIPE_UP_SEARCH,
    val swipeDownNotifications: Boolean = true,
    val swipeUpGesture: GestureAction = GestureAction.openDrawer(),
    val swipeDownGesture: GestureAction = GestureAction.expandNotifications(),
    val swipeLeftGesture: GestureAction = GestureAction.none(),
    val swipeRightGesture: GestureAction = GestureAction.none(),
    val doubleTapToLock: Boolean = true,
    // Mindful Launch Delay & In-App Time Reminder
    val inAppReminderActive: Boolean = true,
    val floatingProgressBar: Boolean = true,
    val floatingProgressBarAllApps: Boolean = true,
    val mindfulLaunchDelayEnabled: Boolean = true,
    val mindfulDelaySeconds: Int = 7,
    val reminderIntervalMinutes: Int = 5,
    val dailyHeavyUseWarningMinutes: Int = 90,
    val timeOverAction: TimeOverAction = TimeOverAction.EXIT_AND_BLOCK,
    val exitAndBlockMinutes: Int = 15,
    val mindfulMonitoredPackages: Set<String> = DEFAULT_MINDFUL_PACKAGES,
    // Block Now & Blocking Schedules
    val blockedApps: List<BlockedAppEntry> = emptyList(),
    val blockingSchedules: List<BlockingSchedule> = defaultSchedules(),
    // Short Videos / Reels Blocker
    val shortVideosMasterEnabled: Boolean = true,
    val blockInstagramReels: Boolean = true,
    val blockYoutubeShorts: Boolean = true,
    val blockFacebookReels: Boolean = true,
    val blockSnapchatSpotlight: Boolean = true,
    // Notification Filter
    val notificationFilterEnabled: Boolean = false,
    val notificationOngoingSummary: Boolean = true,
    val filteredNotificationPackages: Set<String> = emptySet(),
    // Goal Tracker & Home Widgets
    val habits: List<HabitEntry> = defaultHabits(),
    val showHomeWidgets: Boolean = true,
    val enabledBuiltInWidgets: Set<BuiltInWidgetType> = emptySet(),
    val builtInWidgetSizes: Map<BuiltInWidgetType, WidgetSize> = emptyMap(),
    val hostedWidgets: List<HostedWidgetRecord> = emptyList(),
) {
    companion object {
        const val MIN_GRID_COLUMNS = 3
        const val DEFAULT_GRID_COLUMNS = 4
        const val MAX_GRID_COLUMNS = 5
        const val SHORTCUT_SYSTEM_DEFAULT = "__system__"
        const val SHORTCUT_DISABLED = "__disabled__"
        const val SWIPE_UP_SEARCH = "__search__"

        val DEFAULT_MINDFUL_PACKAGES: Set<String> = setOf(
            "com.instagram.android",
            "com.google.android.youtube",
            "com.zhiliaoapp.musically",
            "com.facebook.katana",
            "com.snapchat.android",
            "com.reddit.frontpage",
        )

        fun defaultSchedules(): List<BlockingSchedule> = listOf(
            BlockingSchedule(
                id = "mindful_morning",
                name = "Mindful morning",
                startMinutesOfDay = 6 * 60 + 30,
                endMinutesOfDay = 8 * 60 + 30,
                daysOfWeek = setOf(1, 2, 3, 4, 5),
                packageNames = setOf("com.instagram.android", "com.google.android.youtube"),
                enabled = false,
            ),
            BlockingSchedule(
                id = "no_screen_evening",
                name = "No screen evening",
                startMinutesOfDay = 22 * 60,
                endMinutesOfDay = 7 * 60,
                daysOfWeek = setOf(1, 2, 3, 4, 5, 6, 7),
                packageNames = setOf("com.instagram.android", "com.google.android.youtube", "com.facebook.katana"),
                enabled = false,
            ),
        )

        fun defaultHabits(): List<HabitEntry> = listOf(
            HabitEntry(
                id = "digital_detox_30",
                title = "30-Day Focus Goal",
                targetDays = 30,
                completedDates = emptySet(),
                isPrimary = true,
            ),
        )
    }
}
