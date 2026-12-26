package com.minimalistic.craftlauncher.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.BlockingSchedule
import com.minimalistic.craftlauncher.data.model.BuiltInWidgetType
import com.minimalistic.craftlauncher.data.model.ChargingAnimationStyle
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.ClockStyle
import com.minimalistic.craftlauncher.data.model.DateFormatStyle
import com.minimalistic.craftlauncher.data.model.FontFamilyOption
import com.minimalistic.craftlauncher.data.model.FontSizeScale
import com.minimalistic.craftlauncher.data.model.GestureAction
import com.minimalistic.craftlauncher.data.model.HabitEntry
import com.minimalistic.craftlauncher.data.model.HomeRingMode
import com.minimalistic.craftlauncher.data.model.HostedWidgetRecord
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.model.TimeOverAction
import com.minimalistic.craftlauncher.data.model.WidgetSize
import com.minimalistic.craftlauncher.util.LocalRecordsCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "minimalistic_craft_launcher_prefs",
)

class DataStorePreferencesRepository(
    private val context: Context,
) : PreferencesRepository {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val PINNED_PACKAGES = stringPreferencesKey("pinned_packages_order")
        val HIDDEN_PACKAGES = stringPreferencesKey("hidden_packages")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val CUSTOM_BG_COLOR = longPreferencesKey("custom_bg_color_argb")
        val CUSTOM_ACCENT_COLOR = longPreferencesKey("custom_accent_color_argb")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val GLASS_EFFECT_ENABLED = booleanPreferencesKey("glass_effect_enabled")
        val MONOCHROME_MODE = booleanPreferencesKey("monochrome_mode")
        val SHOW_DRAWER_APP_ICONS = booleanPreferencesKey("show_drawer_app_icons")
        val FONT_SIZE_SCALE = stringPreferencesKey("font_size_scale")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val CLOCK_FORMAT = stringPreferencesKey("clock_format")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val HOME_RING_MODE = stringPreferencesKey("home_ring_mode")
        val SHOW_BATTERY_RING = booleanPreferencesKey("show_battery_ring")
        val SHOW_DAY_RING = booleanPreferencesKey("show_day_remaining_ring")
        val SHOW_GOAL_RING = booleanPreferencesKey("show_goal_ring")
        val SHOW_HOME_GOAL_DOTS = booleanPreferencesKey("show_home_goal_dots")
        val CHARGING_ANIM_STYLE = stringPreferencesKey("charging_anim_style")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val SHOW_DOCK_LABELS = booleanPreferencesKey("show_dock_labels")
        val AUTO_FOCUS_SEARCH = booleanPreferencesKey("auto_focus_search")
        val CHARGING_ANIMATION = booleanPreferencesKey("charging_animation")
        val MATCHING_LOCK_SCREEN = booleanPreferencesKey("matching_lock_screen")
        val PHONE_SHORTCUT = stringPreferencesKey("phone_shortcut_pkg")
        val CAMERA_SHORTCUT = stringPreferencesKey("camera_shortcut_pkg")
        val ALARM_SHORTCUT = stringPreferencesKey("alarm_shortcut_pkg")
        val SWIPE_UP_ACTION = stringPreferencesKey("swipe_up_action_pkg")
        val SWIPE_DOWN_NOTIFS = booleanPreferencesKey("swipe_down_notifs")
        val SWIPE_UP_GESTURE = stringPreferencesKey("swipe_up_gesture_v2")
        val SWIPE_DOWN_GESTURE = stringPreferencesKey("swipe_down_gesture_v2")
        val SWIPE_LEFT_GESTURE = stringPreferencesKey("swipe_left_gesture_v2")
        val SWIPE_RIGHT_GESTURE = stringPreferencesKey("swipe_right_gesture_v2")
        val DOUBLE_TAP_LOCK = booleanPreferencesKey("double_tap_lock")

        val IN_APP_REMINDER_ACTIVE = booleanPreferencesKey("in_app_reminder_active")
        val FLOATING_PROGRESS_BAR = booleanPreferencesKey("floating_progress_bar")
        val FLOATING_PROGRESS_BAR_ALL_APPS = booleanPreferencesKey("floating_progress_bar_all_apps")
        val MINDFUL_DELAY_ENABLED = booleanPreferencesKey("mindful_delay_enabled")
        val MINDFUL_DELAY_SECONDS = intPreferencesKey("mindful_delay_seconds")
        val REMINDER_INTERVAL_MINUTES = intPreferencesKey("reminder_interval_minutes")
        val DAILY_HEAVY_USE_MINUTES = intPreferencesKey("daily_heavy_use_minutes")
        val TIME_OVER_ACTION = stringPreferencesKey("time_over_action")
        val EXIT_BLOCK_MINUTES = intPreferencesKey("exit_block_minutes")
        val MINDFUL_MONITORED_PACKAGES = stringPreferencesKey("mindful_monitored_packages")

        val BLOCKED_APPS = stringPreferencesKey("blocked_apps_records")
        val BLOCKING_SCHEDULES = stringPreferencesKey("blocking_schedules_records")

        val SHORT_VIDEOS_MASTER = booleanPreferencesKey("short_videos_master")
        val BLOCK_IG_REELS = booleanPreferencesKey("block_ig_reels")
        val BLOCK_YT_SHORTS = booleanPreferencesKey("block_yt_shorts")
        val BLOCK_FB_REELS = booleanPreferencesKey("block_fb_reels")
        val BLOCK_SNAP_SPOTLIGHT = booleanPreferencesKey("block_snap_spotlight")

        val NOTIF_FILTER_ENABLED = booleanPreferencesKey("notif_filter_enabled")
        val NOTIF_ONGOING_SUMMARY = booleanPreferencesKey("notif_ongoing_summary")
        val FILTERED_NOTIF_PACKAGES = stringPreferencesKey("filtered_notif_packages")

        val HABIT_RECORDS = stringPreferencesKey("habit_tracker_records")
        val SHOW_HOME_WIDGETS = booleanPreferencesKey("show_home_widgets")
        val ENABLED_BUILT_IN_WIDGETS = stringPreferencesKey("enabled_builtin_widgets")
        val BUILT_IN_WIDGET_SIZES = stringPreferencesKey("builtin_widget_sizes")
        val HOSTED_WIDGET_RECORDS = stringPreferencesKey("hosted_widget_records")
    }

    override val preferences: Flow<LauncherPreferences> = context.launcherDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val now = System.currentTimeMillis()
            val pinned = decodePinnedPackages(prefs[Keys.PINNED_PACKAGES])
            val hidden = LocalRecordsCodec.decodeStringSet(prefs[Keys.HIDDEN_PACKAGES])
            val gridColumns = (prefs[Keys.GRID_COLUMNS] ?: LauncherPreferences.DEFAULT_GRID_COLUMNS)
                .coerceIn(LauncherPreferences.MIN_GRID_COLUMNS, LauncherPreferences.MAX_GRID_COLUMNS)
            val themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.OLED_BLACK)
            val fontScale = enumOrDefault(prefs[Keys.FONT_SIZE_SCALE], FontSizeScale.MEDIUM)
            val fontFamily = enumOrDefault(prefs[Keys.FONT_FAMILY], FontFamilyOption.SANS_SERIF)
            val clockFormat = enumOrDefault(prefs[Keys.CLOCK_FORMAT], ClockFormat.SYSTEM)
            val clockStyle = enumOrDefault(prefs[Keys.CLOCK_STYLE], ClockStyle.MINIMAL_RING)
            val homeRingMode = enumOrDefault(prefs[Keys.HOME_RING_MODE], HomeRingMode.BATTERY)
            val chargingAnimStyle = enumOrDefault(
                prefs[Keys.CHARGING_ANIM_STYLE],
                ChargingAnimationStyle.SNAKE_EATER,
            )
            val dateFormat = enumOrDefault(prefs[Keys.DATE_FORMAT], DateFormatStyle.FULL_ORDINAL)
            val timeOverAction = enumOrDefault(prefs[Keys.TIME_OVER_ACTION], TimeOverAction.EXIT_AND_BLOCK)

            val showBatteryRing = prefs[Keys.SHOW_BATTERY_RING] ?: (homeRingMode == HomeRingMode.BATTERY)
            val showDayRing = prefs[Keys.SHOW_DAY_RING] ?: (homeRingMode == HomeRingMode.DAY_REMAINING)
            val showGoalRing = prefs[Keys.SHOW_GOAL_RING] ?: (homeRingMode == HomeRingMode.HABIT_GOAL)

            val legacySwipeUp = prefs[Keys.SWIPE_UP_ACTION] ?: LauncherPreferences.SWIPE_UP_SEARCH
            val defaultSwipeUp = if (legacySwipeUp != LauncherPreferences.SWIPE_UP_SEARCH && legacySwipeUp.isNotBlank()) {
                GestureAction.launchApp(legacySwipeUp)
            } else {
                GestureAction.openDrawer()
            }
            val legacySwipeDownNotifs = prefs[Keys.SWIPE_DOWN_NOTIFS] ?: true
            val defaultSwipeDown = if (legacySwipeDownNotifs) {
                GestureAction.expandNotifications()
            } else {
                GestureAction.none()
            }

            val swipeUpGesture = prefs[Keys.SWIPE_UP_GESTURE]?.let {
                LocalRecordsCodec.decodeGestureAction(it, defaultSwipeUp)
            } ?: defaultSwipeUp
            val swipeDownGesture = prefs[Keys.SWIPE_DOWN_GESTURE]?.let {
                LocalRecordsCodec.decodeGestureAction(it, defaultSwipeDown)
            } ?: defaultSwipeDown
            val swipeLeftGesture = prefs[Keys.SWIPE_LEFT_GESTURE]?.let {
                LocalRecordsCodec.decodeGestureAction(it, GestureAction.none())
            } ?: GestureAction.none()
            val swipeRightGesture = prefs[Keys.SWIPE_RIGHT_GESTURE]?.let {
                LocalRecordsCodec.decodeGestureAction(it, GestureAction.none())
            } ?: GestureAction.none()

            val monitored = prefs[Keys.MINDFUL_MONITORED_PACKAGES]?.let {
                LocalRecordsCodec.decodeStringSet(it)
            } ?: LauncherPreferences.DEFAULT_MINDFUL_PACKAGES

            val blocked = LocalRecordsCodec.decodeBlockedApps(prefs[Keys.BLOCKED_APPS])
                .filter { it.isActiveAt(now) }

            val schedules = LocalRecordsCodec.decodeSchedules(prefs[Keys.BLOCKING_SCHEDULES])
                ?: LauncherPreferences.defaultSchedules()

            val filteredNotifPkgs = LocalRecordsCodec.decodeStringSet(prefs[Keys.FILTERED_NOTIF_PACKAGES])

            val habits = LocalRecordsCodec.decodeHabits(prefs[Keys.HABIT_RECORDS])
                ?: LauncherPreferences.defaultHabits()

            val builtInWidgets = LocalRecordsCodec.decodeBuiltInWidgets(prefs[Keys.ENABLED_BUILT_IN_WIDGETS])
            val builtInWidgetSizes = LocalRecordsCodec.decodeBuiltInWidgetSizes(prefs[Keys.BUILT_IN_WIDGET_SIZES])
            val hostedWidgets = LocalRecordsCodec.decodeHostedWidgets(prefs[Keys.HOSTED_WIDGET_RECORDS])

            LauncherPreferences(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                pinnedPackages = pinned,
                hiddenPackages = hidden,
                gridColumns = gridColumns,
                themeMode = themeMode,
                customBgColorArgb = prefs[Keys.CUSTOM_BG_COLOR] ?: 0xFF0A0D10L,
                customAccentColorArgb = prefs[Keys.CUSTOM_ACCENT_COLOR] ?: 0xFFFFFFFFL,
                customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() },
                glassEffectEnabled = prefs[Keys.GLASS_EFFECT_ENABLED] ?: true,
                monochromeMode = prefs[Keys.MONOCHROME_MODE] ?: false,
                showDrawerAppIcons = prefs[Keys.SHOW_DRAWER_APP_ICONS] ?: false,
                fontSizeScale = fontScale,
                fontFamily = fontFamily,
                clockFormat = clockFormat,
                clockStyle = clockStyle,
                homeRingMode = homeRingMode,
                showBatteryRing = showBatteryRing,
                showDayRemainingRing = showDayRing,
                showGoalRing = showGoalRing,
                showHomeGoalDots = prefs[Keys.SHOW_HOME_GOAL_DOTS] ?: false,
                chargingAnimationStyle = chargingAnimStyle,
                dateFormat = dateFormat,
                showDockLabels = prefs[Keys.SHOW_DOCK_LABELS] ?: true,
                autoFocusSearch = prefs[Keys.AUTO_FOCUS_SEARCH] ?: false,
                showChargingAnimation = prefs[Keys.CHARGING_ANIMATION] ?: true,
                matchingLockScreenBackground = prefs[Keys.MATCHING_LOCK_SCREEN] ?: true,
                phoneShortcutPackage = prefs[Keys.PHONE_SHORTCUT] ?: LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT,
                cameraShortcutPackage = prefs[Keys.CAMERA_SHORTCUT] ?: LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT,
                alarmShortcutPackage = prefs[Keys.ALARM_SHORTCUT] ?: LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT,
                swipeUpActionPackage = legacySwipeUp,
                swipeDownNotifications = legacySwipeDownNotifs,
                swipeUpGesture = swipeUpGesture,
                swipeDownGesture = swipeDownGesture,
                swipeLeftGesture = swipeLeftGesture,
                swipeRightGesture = swipeRightGesture,
                doubleTapToLock = prefs[Keys.DOUBLE_TAP_LOCK] ?: true,
                inAppReminderActive = prefs[Keys.IN_APP_REMINDER_ACTIVE] ?: true,
                floatingProgressBar = prefs[Keys.FLOATING_PROGRESS_BAR] ?: true,
                floatingProgressBarAllApps = prefs[Keys.FLOATING_PROGRESS_BAR_ALL_APPS] ?: true,
                mindfulLaunchDelayEnabled = prefs[Keys.MINDFUL_DELAY_ENABLED] ?: true,
                mindfulDelaySeconds = (prefs[Keys.MINDFUL_DELAY_SECONDS] ?: 7).coerceIn(3, 30),
                reminderIntervalMinutes = (prefs[Keys.REMINDER_INTERVAL_MINUTES] ?: 5).coerceIn(1, 120),
                dailyHeavyUseWarningMinutes = (prefs[Keys.DAILY_HEAVY_USE_MINUTES] ?: 90).coerceIn(0, 360),
                timeOverAction = timeOverAction,
                exitAndBlockMinutes = (prefs[Keys.EXIT_BLOCK_MINUTES] ?: 15).coerceIn(1, 240),
                mindfulMonitoredPackages = monitored,
                blockedApps = blocked,
                blockingSchedules = schedules,
                shortVideosMasterEnabled = prefs[Keys.SHORT_VIDEOS_MASTER] ?: true,
                blockInstagramReels = prefs[Keys.BLOCK_IG_REELS] ?: true,
                blockYoutubeShorts = prefs[Keys.BLOCK_YT_SHORTS] ?: true,
                blockFacebookReels = prefs[Keys.BLOCK_FB_REELS] ?: true,
                blockSnapchatSpotlight = prefs[Keys.BLOCK_SNAP_SPOTLIGHT] ?: true,
                notificationFilterEnabled = prefs[Keys.NOTIF_FILTER_ENABLED] ?: false,
                notificationOngoingSummary = prefs[Keys.NOTIF_ONGOING_SUMMARY] ?: true,
                filteredNotificationPackages = filteredNotifPkgs,
                habits = habits,
                showHomeWidgets = prefs[Keys.SHOW_HOME_WIDGETS] ?: true,
                enabledBuiltInWidgets = builtInWidgets,
                builtInWidgetSizes = builtInWidgetSizes,
                hostedWidgets = hostedWidgets,
            )
        }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        context.launcherDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    override suspend fun togglePinApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = decodePinnedPackages(prefs[Keys.PINNED_PACKAGES]).toMutableList()
            if (current.contains(packageName)) current.remove(packageName) else current.add(packageName)
            prefs[Keys.PINNED_PACKAGES] = encodePinnedPackages(current)
        }
    }

    override suspend fun removePinnedApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = decodePinnedPackages(prefs[Keys.PINNED_PACKAGES])
            if (current.contains(packageName)) {
                prefs[Keys.PINNED_PACKAGES] = encodePinnedPackages(current.filterNot { it == packageName })
            }
        }
    }

    override suspend fun pruneMissingPackages(installedPackageNames: Set<String>) {
        if (installedPackageNames.isEmpty()) return
        context.launcherDataStore.edit { prefs ->
            val current = decodePinnedPackages(prefs[Keys.PINNED_PACKAGES])
            val pruned = current.filter { it in installedPackageNames }
            if (pruned.size != current.size) {
                prefs[Keys.PINNED_PACKAGES] = encodePinnedPackages(pruned)
            }
        }
    }

    override suspend fun toggleHiddenApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = LocalRecordsCodec.decodeStringSet(prefs[Keys.HIDDEN_PACKAGES]).toMutableSet()
            if (!current.add(packageName)) current.remove(packageName)
            prefs[Keys.HIDDEN_PACKAGES] = LocalRecordsCodec.encodeStringSet(current)
        }
    }

    override suspend fun setGridColumns(columns: Int) {
        val clamped = columns.coerceIn(LauncherPreferences.MIN_GRID_COLUMNS, LauncherPreferences.MAX_GRID_COLUMNS)
        context.launcherDataStore.edit { it[Keys.GRID_COLUMNS] = clamped }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        context.launcherDataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    override suspend fun setCustomThemeColors(bgColorArgb: Long, accentColorArgb: Long) {
        context.launcherDataStore.edit {
            it[Keys.CUSTOM_BG_COLOR] = bgColorArgb
            it[Keys.CUSTOM_ACCENT_COLOR] = accentColorArgb
            it[Keys.THEME_MODE] = ThemeMode.CUSTOM.name
        }
    }

    override suspend fun setCustomWallpaperPath(path: String?) {
        context.launcherDataStore.edit {
            if (path.isNullOrBlank()) {
                it.remove(Keys.CUSTOM_WALLPAPER_PATH)
            } else {
                it[Keys.CUSTOM_WALLPAPER_PATH] = path
            }
        }
    }

    override suspend fun setGlassEffectEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.GLASS_EFFECT_ENABLED] = enabled }
    }

    override suspend fun setMonochromeMode(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.MONOCHROME_MODE] = enabled }
    }

    override suspend fun setShowDrawerAppIcons(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_DRAWER_APP_ICONS] = show }
    }

    override suspend fun setFontSizeScale(scale: FontSizeScale) {
        context.launcherDataStore.edit { it[Keys.FONT_SIZE_SCALE] = scale.name }
    }

    override suspend fun setFontFamily(fontFamily: FontFamilyOption) {
        context.launcherDataStore.edit { it[Keys.FONT_FAMILY] = fontFamily.name }
    }

    override suspend fun setClockFormat(clockFormat: ClockFormat) {
        context.launcherDataStore.edit { it[Keys.CLOCK_FORMAT] = clockFormat.name }
    }

    override suspend fun setClockStyle(clockStyle: ClockStyle) {
        context.launcherDataStore.edit { it[Keys.CLOCK_STYLE] = clockStyle.name }
    }

    override suspend fun setHomeRingMode(mode: HomeRingMode) {
        context.launcherDataStore.edit {
            it[Keys.HOME_RING_MODE] = mode.name
            it[Keys.SHOW_BATTERY_RING] = mode == HomeRingMode.BATTERY
            it[Keys.SHOW_DAY_RING] = mode == HomeRingMode.DAY_REMAINING
            it[Keys.SHOW_GOAL_RING] = mode == HomeRingMode.HABIT_GOAL
        }
    }

    override suspend fun setShowBatteryRing(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_BATTERY_RING] = show }
    }

    override suspend fun setShowDayRemainingRing(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_DAY_RING] = show }
    }

    override suspend fun setShowGoalRing(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_GOAL_RING] = show }
    }

    override suspend fun setShowHomeGoalDots(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_HOME_GOAL_DOTS] = show }
    }

    override suspend fun setChargingAnimationStyle(style: ChargingAnimationStyle) {
        context.launcherDataStore.edit {
            it[Keys.CHARGING_ANIM_STYLE] = style.name
            it[Keys.CHARGING_ANIMATION] = style != ChargingAnimationStyle.NONE
        }
    }

    override suspend fun setDateFormat(dateFormat: DateFormatStyle) {
        context.launcherDataStore.edit { it[Keys.DATE_FORMAT] = dateFormat.name }
    }

    override suspend fun setShowDockLabels(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_DOCK_LABELS] = show }
    }

    override suspend fun setAutoFocusSearch(autoFocus: Boolean) {
        context.launcherDataStore.edit { it[Keys.AUTO_FOCUS_SEARCH] = autoFocus }
    }

    override suspend fun setShowChargingAnimation(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.CHARGING_ANIMATION] = show }
    }

    override suspend fun setMatchingLockScreenBackground(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.MATCHING_LOCK_SCREEN] = enabled }
    }

    override suspend fun setPhoneShortcutPackage(packageName: String) {
        context.launcherDataStore.edit { it[Keys.PHONE_SHORTCUT] = packageName }
    }

    override suspend fun setCameraShortcutPackage(packageName: String) {
        context.launcherDataStore.edit { it[Keys.CAMERA_SHORTCUT] = packageName }
    }

    override suspend fun setAlarmShortcutPackage(packageName: String) {
        context.launcherDataStore.edit { it[Keys.ALARM_SHORTCUT] = packageName }
    }

    override suspend fun setSwipeUpActionPackage(packageName: String) {
        context.launcherDataStore.edit { it[Keys.SWIPE_UP_ACTION] = packageName }
    }

    override suspend fun setSwipeDownNotifications(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.SWIPE_DOWN_NOTIFS] = enabled }
    }

    override suspend fun setSwipeUpGesture(action: GestureAction) {
        context.launcherDataStore.edit { it[Keys.SWIPE_UP_GESTURE] = LocalRecordsCodec.encodeGestureAction(action) }
    }

    override suspend fun setSwipeDownGesture(action: GestureAction) {
        context.launcherDataStore.edit { it[Keys.SWIPE_DOWN_GESTURE] = LocalRecordsCodec.encodeGestureAction(action) }
    }

    override suspend fun setSwipeLeftGesture(action: GestureAction) {
        context.launcherDataStore.edit { it[Keys.SWIPE_LEFT_GESTURE] = LocalRecordsCodec.encodeGestureAction(action) }
    }

    override suspend fun setSwipeRightGesture(action: GestureAction) {
        context.launcherDataStore.edit { it[Keys.SWIPE_RIGHT_GESTURE] = LocalRecordsCodec.encodeGestureAction(action) }
    }

    override suspend fun setDoubleTapToLock(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.DOUBLE_TAP_LOCK] = enabled }
    }

    override suspend fun setInAppReminderActive(active: Boolean) {
        context.launcherDataStore.edit { it[Keys.IN_APP_REMINDER_ACTIVE] = active }
    }

    override suspend fun setFloatingProgressBar(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.FLOATING_PROGRESS_BAR] = enabled }
    }

    override suspend fun setFloatingProgressBarAllApps(allApps: Boolean) {
        context.launcherDataStore.edit { it[Keys.FLOATING_PROGRESS_BAR_ALL_APPS] = allApps }
    }

    override suspend fun setMindfulLaunchDelayEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.MINDFUL_DELAY_ENABLED] = enabled }
    }

    override suspend fun setMindfulDelaySeconds(seconds: Int) {
        context.launcherDataStore.edit { it[Keys.MINDFUL_DELAY_SECONDS] = seconds.coerceIn(3, 30) }
    }

    override suspend fun setReminderIntervalMinutes(minutes: Int) {
        context.launcherDataStore.edit { it[Keys.REMINDER_INTERVAL_MINUTES] = minutes.coerceIn(1, 120) }
    }

    override suspend fun setDailyHeavyUseWarningMinutes(minutes: Int) {
        context.launcherDataStore.edit { it[Keys.DAILY_HEAVY_USE_MINUTES] = minutes.coerceIn(0, 360) }
    }

    override suspend fun setTimeOverAction(action: TimeOverAction) {
        context.launcherDataStore.edit { it[Keys.TIME_OVER_ACTION] = action.name }
    }

    override suspend fun setExitAndBlockMinutes(minutes: Int) {
        context.launcherDataStore.edit { it[Keys.EXIT_BLOCK_MINUTES] = minutes.coerceIn(1, 240) }
    }

    override suspend fun toggleMindfulMonitoredApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val base = prefs[Keys.MINDFUL_MONITORED_PACKAGES]
                ?.let { LocalRecordsCodec.decodeStringSet(it) }
                ?: LauncherPreferences.DEFAULT_MINDFUL_PACKAGES
            val updated = base.toMutableSet()
            if (!updated.add(packageName)) updated.remove(packageName)
            prefs[Keys.MINDFUL_MONITORED_PACKAGES] = LocalRecordsCodec.encodeStringSet(updated)
        }
    }

    override suspend fun blockApps(entries: List<BlockedAppEntry>) {
        if (entries.isEmpty()) return
        context.launcherDataStore.edit { prefs ->
            val now = System.currentTimeMillis()
            val byPkg = LocalRecordsCodec.decodeBlockedApps(prefs[Keys.BLOCKED_APPS])
                .filter { it.isActiveAt(now) }
                .associateBy { it.packageName }
                .toMutableMap()
            entries.forEach { byPkg[it.packageName] = it }
            prefs[Keys.BLOCKED_APPS] = LocalRecordsCodec.encodeBlockedApps(byPkg.values.toList())
        }
    }

    override suspend fun unblockApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val updated = LocalRecordsCodec.decodeBlockedApps(prefs[Keys.BLOCKED_APPS])
                .filterNot { it.packageName == packageName }
            prefs[Keys.BLOCKED_APPS] = LocalRecordsCodec.encodeBlockedApps(updated)
        }
    }

    override suspend fun pruneExpiredBlocks(nowEpochMs: Long) {
        context.launcherDataStore.edit { prefs ->
            val current = LocalRecordsCodec.decodeBlockedApps(prefs[Keys.BLOCKED_APPS])
            val active = current.filter { it.isActiveAt(nowEpochMs) }
            if (active.size != current.size) {
                prefs[Keys.BLOCKED_APPS] = LocalRecordsCodec.encodeBlockedApps(active)
            }
        }
    }

    override suspend fun upsertSchedule(schedule: BlockingSchedule) {
        context.launcherDataStore.edit { prefs ->
            val current = (LocalRecordsCodec.decodeSchedules(prefs[Keys.BLOCKING_SCHEDULES])
                ?: LauncherPreferences.defaultSchedules()).toMutableList()
            val idx = current.indexOfFirst { it.id == schedule.id }
            if (idx >= 0) current[idx] = schedule else current.add(schedule)
            prefs[Keys.BLOCKING_SCHEDULES] = LocalRecordsCodec.encodeSchedules(current)
        }
    }

    override suspend fun toggleScheduleEnabled(scheduleId: String) {
        context.launcherDataStore.edit { prefs ->
            val current = LocalRecordsCodec.decodeSchedules(prefs[Keys.BLOCKING_SCHEDULES])
                ?: LauncherPreferences.defaultSchedules()
            val updated = current.map { if (it.id == scheduleId) it.copy(enabled = !it.enabled) else it }
            prefs[Keys.BLOCKING_SCHEDULES] = LocalRecordsCodec.encodeSchedules(updated)
        }
    }

    override suspend fun deleteSchedule(scheduleId: String) {
        context.launcherDataStore.edit { prefs ->
            val current = LocalRecordsCodec.decodeSchedules(prefs[Keys.BLOCKING_SCHEDULES])
                ?: LauncherPreferences.defaultSchedules()
            val updated = current.filterNot { it.id == scheduleId }
            prefs[Keys.BLOCKING_SCHEDULES] = LocalRecordsCodec.encodeSchedules(updated)
        }
    }

    override suspend fun setShortVideosMasterEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHORT_VIDEOS_MASTER] = enabled }
    }

    override suspend fun setBlockInstagramReels(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.BLOCK_IG_REELS] = enabled }
    }

    override suspend fun setBlockYoutubeShorts(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.BLOCK_YT_SHORTS] = enabled }
    }

    override suspend fun setBlockFacebookReels(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.BLOCK_FB_REELS] = enabled }
    }

    override suspend fun setBlockSnapchatSpotlight(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.BLOCK_SNAP_SPOTLIGHT] = enabled }
    }

    override suspend fun setNotificationFilterEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.NOTIF_FILTER_ENABLED] = enabled }
    }

    override suspend fun setNotificationOngoingSummary(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.NOTIF_ONGOING_SUMMARY] = enabled }
    }

    override suspend fun toggleFilteredNotificationApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = LocalRecordsCodec.decodeStringSet(prefs[Keys.FILTERED_NOTIF_PACKAGES]).toMutableSet()
            if (!current.add(packageName)) current.remove(packageName)
            prefs[Keys.FILTERED_NOTIF_PACKAGES] = LocalRecordsCodec.encodeStringSet(current)
        }
    }

    override suspend fun upsertHabit(habit: HabitEntry) {
        context.launcherDataStore.edit { prefs ->
            val base = (LocalRecordsCodec.decodeHabits(prefs[Keys.HABIT_RECORDS])
                ?: LauncherPreferences.defaultHabits()).toMutableList()
            val updated = if (habit.isPrimary) {
                base.map { it.copy(isPrimary = false) }.toMutableList()
            } else {
                base
            }
            val idx = updated.indexOfFirst { it.id == habit.id }
            if (idx >= 0) {
                updated[idx] = habit
            } else {
                updated.add(habit.copy(isPrimary = habit.isPrimary || updated.none { it.isPrimary }))
            }
            prefs[Keys.HABIT_RECORDS] = LocalRecordsCodec.encodeHabits(updated)
        }
    }

    override suspend fun toggleHabitDate(habitId: String, isoDate: String) {
        context.launcherDataStore.edit { prefs ->
            val current = LocalRecordsCodec.decodeHabits(prefs[Keys.HABIT_RECORDS])
                ?: LauncherPreferences.defaultHabits()
            val updated = current.map { habit ->
                if (habit.id == habitId) {
                    val dates = habit.completedDates.toMutableSet()
                    if (!dates.add(isoDate)) dates.remove(isoDate)
                    habit.copy(completedDates = dates)
                } else {
                    habit
                }
            }
            prefs[Keys.HABIT_RECORDS] = LocalRecordsCodec.encodeHabits(updated)
        }
    }

    override suspend fun setPrimaryHabit(habitId: String) {
        context.launcherDataStore.edit { prefs ->
            val current = LocalRecordsCodec.decodeHabits(prefs[Keys.HABIT_RECORDS])
                ?: LauncherPreferences.defaultHabits()
            val updated = current.map { it.copy(isPrimary = it.id == habitId) }
            prefs[Keys.HABIT_RECORDS] = LocalRecordsCodec.encodeHabits(updated)
        }
    }

    override suspend fun deleteHabit(habitId: String) {
        context.launcherDataStore.edit { prefs ->
            val current = LocalRecordsCodec.decodeHabits(prefs[Keys.HABIT_RECORDS])
                ?: LauncherPreferences.defaultHabits()
            val remaining = current.filterNot { it.id == habitId }
            val normalized = if (remaining.isNotEmpty() && remaining.none { it.isPrimary }) {
                remaining.mapIndexed { i, h -> if (i == 0) h.copy(isPrimary = true) else h }
            } else {
                remaining
            }
            prefs[Keys.HABIT_RECORDS] = LocalRecordsCodec.encodeHabits(normalized)
        }
    }

    override suspend fun setShowHomeWidgets(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_HOME_WIDGETS] = show }
    }

    override suspend fun toggleBuiltInWidget(type: BuiltInWidgetType) {
        context.launcherDataStore.edit { prefs ->
            val current = LocalRecordsCodec.decodeBuiltInWidgets(prefs[Keys.ENABLED_BUILT_IN_WIDGETS]).toMutableSet()
            if (!current.add(type)) current.remove(type)
            prefs[Keys.ENABLED_BUILT_IN_WIDGETS] = LocalRecordsCodec.encodeBuiltInWidgets(current)
        }
    }

    override suspend fun setBuiltInWidgetSize(type: BuiltInWidgetType, size: WidgetSize) {
        context.launcherDataStore.edit { prefs ->
            val map = LocalRecordsCodec.decodeBuiltInWidgetSizes(prefs[Keys.BUILT_IN_WIDGET_SIZES]).toMutableMap()
            map[type] = size
            prefs[Keys.BUILT_IN_WIDGET_SIZES] = LocalRecordsCodec.encodeBuiltInWidgetSizes(map)
        }
    }

    override suspend fun addHostedWidget(widget: HostedWidgetRecord) {
        context.launcherDataStore.edit { prefs ->
            val current = LocalRecordsCodec.decodeHostedWidgets(prefs[Keys.HOSTED_WIDGET_RECORDS])
                .filterNot { it.appWidgetId == widget.appWidgetId } + widget
            prefs[Keys.HOSTED_WIDGET_RECORDS] = LocalRecordsCodec.encodeHostedWidgets(current)
        }
    }

    override suspend fun setHostedWidgetSize(appWidgetId: Int, size: WidgetSize) {
        context.launcherDataStore.edit { prefs ->
            val updated = LocalRecordsCodec.decodeHostedWidgets(prefs[Keys.HOSTED_WIDGET_RECORDS])
                .map { if (it.appWidgetId == appWidgetId) it.copy(size = size) else it }
            prefs[Keys.HOSTED_WIDGET_RECORDS] = LocalRecordsCodec.encodeHostedWidgets(updated)
        }
    }

    override suspend fun removeHostedWidget(appWidgetId: Int) {
        context.launcherDataStore.edit { prefs ->
            val updated = LocalRecordsCodec.decodeHostedWidgets(prefs[Keys.HOSTED_WIDGET_RECORDS])
                .filterNot { it.appWidgetId == appWidgetId }
            prefs[Keys.HOSTED_WIDGET_RECORDS] = LocalRecordsCodec.encodeHostedWidgets(updated)
        }
    }

    override suspend fun resetPreferences() {
        context.launcherDataStore.edit { it.clear() }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, defaultValue: T): T {
        if (raw == null) return defaultValue
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(defaultValue)
    }

    internal companion object {
        private const val DELIMITER = ","

        fun decodePinnedPackages(raw: String?): List<String> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(DELIMITER)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .distinct()
        }

        fun encodePinnedPackages(packages: List<String>): String {
            return packages.distinct().joinToString(DELIMITER)
        }
    }
}
