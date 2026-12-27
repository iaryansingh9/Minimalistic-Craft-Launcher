package com.minimalistic.craftlauncher.data.model

enum class ThemeMode(val label: String) {
    AURORA_DARK("Aurora Dark"),
    AURORA_LIGHT("Aurora Light"),
    OLED_BLACK("Pure Native Black"),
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
    NOTHING_DOT("Nothing Dot (5×7)"),
    SANS_SERIF("Minimal Sans"),
    CONDENSED("Sleek Condensed"),
    MONOSPACE("Technical Mono"),
    SERIF("Editorial Serif"),
    ULTRA_LIGHT("Airy Light"),
}

/**
 * Local launcher & digital-wellbeing preferences persisted offline via Jetpack DataStore.
 */
data class LauncherPreferences(
    val onboardingCompleted: Boolean = false,
    val pinnedPackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val gridColumns: Int = DEFAULT_GRID_COLUMNS,
    val drawerLayoutMode: DrawerLayoutMode = DrawerLayoutMode.CLASSIC_TEXT_LIST,
    val drawerIconSizeDp: Int = 34,
    val showDrawerRecentApps: Boolean = true,
    val showDrawerFavoriteApps: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.AURORA_DARK,
    val wallpaperPreset: WallpaperPreset = WallpaperPreset.AURORA_DARK,
    val liveWallpaperEnabled: Boolean = true,
    val glassBlurIntensity: Float = 0.65f,
    val dimWallpaperAmount: Float = 0f,
    val hideStatusBarOnHome: Boolean = false,
    val hideNavBarOnHome: Boolean = false,
    val customBgColorArgb: Long = 0xFF0A0D10L,
    val customAccentColorArgb: Long = 0xFFA9E6C4L,
    val customWallpaperPath: String? = null,
    val glassEffectEnabled: Boolean = true,
    val monochromeMode: Boolean = false,
    val showDrawerAppIcons: Boolean = false,
    // Icon Pack & Per-App Customizations
    val iconPackMode: IconPackMode = IconPackMode.SYSTEM_DEFAULT,
    val forceOutlineIcons: Boolean = false,
    val renamedApps: Map<String, String> = emptyMap(),
    val customAppIconOverrides: Map<String, AppIconOverride> = emptyMap(),
    val appFolders: List<AppFolderRecord> = emptyList(),
    val folderPlacement: FolderDrawerPlacement = FolderDrawerPlacement.OWN_SECTION,
    val folderIconStyle: FolderIconStyle = FolderIconStyle.MINI_GRID,
    val folderOpenStyle: FolderOpenStyle = FolderOpenStyle.BOTTOM_SHEET,
    // App Lock / Private Space
    val lockedPackages: Set<String> = emptySet(),
    val appLockPinHash: String = "",
    val useBiometricAppLock: Boolean = true,
    val hideLockedAppsInDrawer: Boolean = false,
    // Typography & Clock
    val fontSizeScale: FontSizeScale = FontSizeScale.MEDIUM,
    val fontFamily: FontFamilyOption = FontFamilyOption.NOTHING_DOT,
    val homeFontSizeMultiplier: Float = 1.0f,
    val drawerFontSizeMultiplier: Float = 1.0f,
    val clockFormat: ClockFormat = ClockFormat.SYSTEM,
    val clockStyle: ClockStyle = ClockStyle.MINIMAL_RING,
    val clockRingShape: ClockRingShape = ClockRingShape.CIRCLE,
    val clockWeight: ClockWeightOption = ClockWeightOption.BOLD,
    val clockFontFamily: FontFamilyOption? = null,
    val clockHidden: Boolean = false,
    val clockOffsetXFraction: Float = 0f,
    val clockOffsetYFraction: Float = 0f,
    val homeRingMode: HomeRingMode = HomeRingMode.BATTERY,
    val showBatteryRing: Boolean = true,
    val showDayRemainingRing: Boolean = false,
    val showGoalRing: Boolean = false,
    val showHomeGoalDots: Boolean = false,
    val chargingAnimationStyle: ChargingAnimationStyle = ChargingAnimationStyle.BREATHING_GLOW,
    val dateFormat: DateFormatStyle = DateFormatStyle.FULL_ORDINAL,
    val showDockLabels: Boolean = true,
    val autoFocusSearch: Boolean = false,
    val showChargingAnimation: Boolean = true,
    val matchingLockScreenBackground: Boolean = true,
    // Home Search Bar, Engine & Voice / Gemini
    val searchBarMode: SearchBarMode = SearchBarMode.UNIFIED_SEARCH,
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val homeSearchPlacement: HomeSearchPlacement = HomeSearchPlacement.BELOW_CLOCK,
    val drawerSearchPlacement: DrawerSearchPlacement = DrawerSearchPlacement.TOP,
    val searchContactsEnabled: Boolean = true,
    val searchFilesEnabled: Boolean = true,
    val searchShortcutsEnabled: Boolean = true,
    val searchWebEnabled: Boolean = true,
    // Home Favorites & Widgets Experience
    val showHomeFavorites: Boolean = true,
    val favoritesDisplayMode: FavoritesDisplayMode = FavoritesDisplayMode.TEXT_ONLY,
    val favoritesOffsetXFraction: Float = 0f,
    val favoritesOffsetYFraction: Float = 0f,
    val showMediaWidgetOnHome: Boolean = false,
    val showHomeNotificationBanner: Boolean = true,
    val showQuickChipsOnHome: Boolean = true,
    val showWidgetCarouselOnHome: Boolean = false,
    val showCalendarStripOnHome: Boolean = false,
    val displayedCalendarIds: Set<String> = emptySet(),
    val widgetsInSwipeUpDrawerOnly: Boolean = false,
    val quickButtonAction: QuickButtonAction = QuickButtonAction.DRAWER,
    // Alphabet Rail Settings (strictly no Left-hand mode)
    val alphabetRailBothSides: Boolean = false,
    val showAlphabetBarOnHome: Boolean = false,
    val alphabetBarPosition: Float = 0.5f,
    // Gestures & Shortcuts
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
    // Punch-Hole Display & Floating Bar Unification
    val cameraRingVisibility: CameraRingVisibility = CameraRingVisibility.AUTO_HIDE,
    val cameraRingOffsetX: Int = 0,
    val cameraRingOffsetY: Int = 0,
    val cameraRingScale: Float = 1.0f,
    val unifyDetailsIntoPunchHoleWhenBarOff: Boolean = true,
    // Mindful Launch Delay / In-App Time Reminder
    val inAppReminderActive: Boolean = true,
    val floatingProgressBar: Boolean = true,
    val floatingBarStyle: FloatingBarStyle = FloatingBarStyle.SLIM_EDGE_LINE,
    val floatingProgressBarAllApps: Boolean = false,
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
    // Notification Filter & Badges
    val notificationFilterEnabled: Boolean = false,
    val notificationOngoingSummary: Boolean = true,
    val filteredNotificationPackages: Set<String> = emptySet(),
    val showNotificationBadges: Boolean = true,
    val showBadgesOnFavorites: Boolean = true,
    val showBadgesOnFolders: Boolean = true,
    val showBadgesOnAppList: Boolean = true,
    // Goal Tracker & Resizable Home Widgets
    val habits: List<HabitEntry> = defaultHabits(),
    val showHomeWidgets: Boolean = true,
    val enabledBuiltInWidgets: Set<BuiltInWidgetType> = emptySet(),
    val builtInWidgetSizes: Map<BuiltInWidgetType, WidgetSize> = emptyMap(),
    val builtInWidgetWidths: Map<BuiltInWidgetType, Float> = emptyMap(),
    val builtInWidgetHeights: Map<BuiltInWidgetType, Int> = emptyMap(),
    val hostedWidgets: List<HostedWidgetRecord> = emptyList(),
    // System Locale tag
    val appLanguageTag: String = "",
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
