package com.minimalistic.craftlauncher.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.minimalistic.craftlauncher.data.model.AppFolderRecord
import com.minimalistic.craftlauncher.data.model.AppIconOverride
import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.BlockingSchedule
import com.minimalistic.craftlauncher.data.model.BuiltInWidgetType
import com.minimalistic.craftlauncher.data.model.CameraRingVisibility
import com.minimalistic.craftlauncher.data.model.ChargingAnimationStyle
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.ClockRingShape
import com.minimalistic.craftlauncher.data.model.ClockStyle
import com.minimalistic.craftlauncher.data.model.ClockWeightOption
import com.minimalistic.craftlauncher.data.model.DateFormatStyle
import com.minimalistic.craftlauncher.data.model.DrawerLayoutMode
import com.minimalistic.craftlauncher.data.model.DrawerSearchPlacement
import com.minimalistic.craftlauncher.data.model.FavoritesDisplayMode
import com.minimalistic.craftlauncher.data.model.FloatingBarStyle
import com.minimalistic.craftlauncher.data.model.FolderDrawerPlacement
import com.minimalistic.craftlauncher.data.model.FolderIconStyle
import com.minimalistic.craftlauncher.data.model.FolderOpenStyle
import com.minimalistic.craftlauncher.data.model.FontFamilyOption
import com.minimalistic.craftlauncher.data.model.FontSizeScale
import com.minimalistic.craftlauncher.data.model.GestureAction
import com.minimalistic.craftlauncher.data.model.HabitEntry
import com.minimalistic.craftlauncher.data.model.HomeRingMode
import com.minimalistic.craftlauncher.data.model.HomeSearchPlacement
import com.minimalistic.craftlauncher.data.model.HostedWidgetRecord
import com.minimalistic.craftlauncher.data.model.IconPackMode
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.QuickButtonAction
import com.minimalistic.craftlauncher.data.model.SearchBarMode
import com.minimalistic.craftlauncher.data.model.SearchEngine
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.model.TimeOverAction
import com.minimalistic.craftlauncher.data.model.WallpaperPreset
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
        val DRAWER_LAYOUT_MODE = stringPreferencesKey("drawer_layout_mode")
        val DRAWER_ICON_SIZE_DP = intPreferencesKey("drawer_icon_size_dp")
        val SHOW_DRAWER_RECENT_APPS = booleanPreferencesKey("show_drawer_recent_apps")
        val SHOW_DRAWER_FAVORITE_APPS = booleanPreferencesKey("show_drawer_favorite_apps")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val LIVE_WALLPAPER_ENABLED = booleanPreferencesKey("live_wallpaper_enabled")
        val GLASS_BLUR_INTENSITY = floatPreferencesKey("glass_blur_intensity")
        val DIM_WALLPAPER_AMOUNT = floatPreferencesKey("dim_wallpaper_amount")
        val HIDE_STATUS_BAR_HOME = booleanPreferencesKey("hide_status_bar_home")
        val HIDE_NAV_BAR_HOME = booleanPreferencesKey("hide_nav_bar_home")
        val CUSTOM_BG_COLOR = longPreferencesKey("custom_bg_color_argb")
        val CUSTOM_ACCENT_COLOR = longPreferencesKey("custom_accent_color_argb")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val GLASS_EFFECT_ENABLED = booleanPreferencesKey("glass_effect_enabled")
        val MONOCHROME_MODE = booleanPreferencesKey("monochrome_mode")
        val SHOW_DRAWER_APP_ICONS = booleanPreferencesKey("show_drawer_app_icons")

        val ICON_PACK_MODE = stringPreferencesKey("icon_pack_mode")
        val FORCE_OUTLINE_ICONS = booleanPreferencesKey("force_outline_icons")
        val RENAMED_APPS = stringPreferencesKey("renamed_apps_map")
        val CUSTOM_ICON_OVERRIDES = stringPreferencesKey("custom_icon_overrides_map")
        val APP_FOLDERS = stringPreferencesKey("app_folders_records")
        val FOLDER_PLACEMENT = stringPreferencesKey("folder_placement")
        val FOLDER_ICON_STYLE = stringPreferencesKey("folder_icon_style")
        val FOLDER_OPEN_STYLE = stringPreferencesKey("folder_open_style")

        val LOCKED_PACKAGES = stringPreferencesKey("locked_packages")
        val APP_LOCK_PIN_HASH = stringPreferencesKey("app_lock_pin_hash")
        val USE_BIOMETRIC_APP_LOCK = booleanPreferencesKey("use_biometric_app_lock")
        val HIDE_LOCKED_IN_DRAWER = booleanPreferencesKey("hide_locked_in_drawer")

        val FONT_SIZE_SCALE = stringPreferencesKey("font_size_scale")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val HOME_FONT_MULTIPLIER = floatPreferencesKey("home_font_multiplier")
        val DRAWER_FONT_MULTIPLIER = floatPreferencesKey("drawer_font_multiplier")
        val CLOCK_FORMAT = stringPreferencesKey("clock_format")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val CLOCK_RING_SHAPE = stringPreferencesKey("clock_ring_shape")
        val CLOCK_WEIGHT = stringPreferencesKey("clock_weight")
        val CLOCK_FONT_FAMILY = stringPreferencesKey("clock_font_family")
        val CLOCK_HIDDEN = booleanPreferencesKey("clock_hidden")
        val CLOCK_OFFSET_X = floatPreferencesKey("clock_offset_x")
        val CLOCK_OFFSET_Y = floatPreferencesKey("clock_offset_y")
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

        val SEARCH_BAR_MODE = stringPreferencesKey("search_bar_mode")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val HOME_SEARCH_PLACEMENT = stringPreferencesKey("home_search_placement")
        val DRAWER_SEARCH_PLACEMENT = stringPreferencesKey("drawer_search_placement")
        val SEARCH_CONTACTS_ENABLED = booleanPreferencesKey("search_contacts_enabled")
        val SEARCH_FILES_ENABLED = booleanPreferencesKey("search_files_enabled")
        val SEARCH_SHORTCUTS_ENABLED = booleanPreferencesKey("search_shortcuts_enabled")
        val SEARCH_WEB_ENABLED = booleanPreferencesKey("search_web_enabled")

        val SHOW_HOME_FAVORITES = booleanPreferencesKey("show_home_favorites")
        val FAVORITES_DISPLAY_MODE = stringPreferencesKey("favorites_display_mode")
        val FAVORITES_OFFSET_X = floatPreferencesKey("favorites_offset_x")
        val FAVORITES_OFFSET_Y = floatPreferencesKey("favorites_offset_y")
        val SHOW_MEDIA_WIDGET_HOME = booleanPreferencesKey("show_media_widget_home")
        val SHOW_HOME_NOTIF_BANNER = booleanPreferencesKey("show_home_notif_banner")
        val SHOW_QUICK_CHIPS_HOME = booleanPreferencesKey("show_quick_chips_home")
        val SHOW_WIDGET_CAROUSEL_HOME = booleanPreferencesKey("show_widget_carousel_home")
        val SHOW_CALENDAR_STRIP_HOME = booleanPreferencesKey("show_calendar_strip_home")
        val DISPLAYED_CALENDAR_IDS = stringPreferencesKey("displayed_calendar_ids")
        val WIDGETS_SWIPE_UP_ONLY = booleanPreferencesKey("widgets_swipe_up_only")
        val QUICK_BUTTON_ACTION = stringPreferencesKey("quick_button_action")

        val ALPHABET_RAIL_BOTH_SIDES = booleanPreferencesKey("alphabet_rail_both_sides")
        val SHOW_ALPHABET_BAR_HOME = booleanPreferencesKey("show_alphabet_bar_home")
        val ALPHABET_BAR_POSITION = floatPreferencesKey("alphabet_bar_position")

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

        val CAMERA_RING_VISIBILITY = stringPreferencesKey("camera_ring_visibility")
        val CAMERA_RING_OFFSET_X = intPreferencesKey("camera_ring_offset_x")
        val CAMERA_RING_OFFSET_Y = intPreferencesKey("camera_ring_offset_y")
        val CAMERA_RING_SCALE = floatPreferencesKey("camera_ring_scale")
        val UNIFY_PUNCH_HOLE_WHEN_BAR_OFF = booleanPreferencesKey("unify_punch_hole_when_bar_off")

        val IN_APP_REMINDER_ACTIVE = booleanPreferencesKey("in_app_reminder_active")
        val FLOATING_PROGRESS_BAR = booleanPreferencesKey("floating_progress_bar")
        val FLOATING_BAR_STYLE = stringPreferencesKey("floating_bar_style")
        val FLOATING_PROGRESS_BAR_ALL_APPS = booleanPreferencesKey("floating_progress_bar_all_apps_v23")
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
        val SHOW_NOTIF_BADGES = booleanPreferencesKey("show_notif_badges")
        val SHOW_BADGES_FAVS = booleanPreferencesKey("show_badges_favs")
        val SHOW_BADGES_FOLDERS = booleanPreferencesKey("show_badges_folders")
        val SHOW_BADGES_LIST = booleanPreferencesKey("show_badges_list")

        val HABIT_RECORDS = stringPreferencesKey("habit_tracker_records")
        val SHOW_HOME_WIDGETS = booleanPreferencesKey("show_home_widgets")
        val ENABLED_BUILT_IN_WIDGETS = stringPreferencesKey("enabled_builtin_widgets")
        val BUILT_IN_WIDGET_SIZES = stringPreferencesKey("builtin_widget_sizes")
        val BUILT_IN_WIDGET_WIDTHS = stringPreferencesKey("builtin_widget_widths")
        val BUILT_IN_WIDGET_HEIGHTS = stringPreferencesKey("builtin_widget_heights")
        val HOSTED_WIDGET_RECORDS = stringPreferencesKey("hosted_widget_records")
        val APP_LANGUAGE_TAG = stringPreferencesKey("app_language_tag")
    }

    override val preferences: Flow<LauncherPreferences> = context.launcherDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            val now = System.currentTimeMillis()
            val pinned = decodePinnedPackages(prefs[Keys.PINNED_PACKAGES])
            val hidden = LocalRecordsCodec.decodeStringSet(prefs[Keys.HIDDEN_PACKAGES])
            val gridColumns = (prefs[Keys.GRID_COLUMNS] ?: LauncherPreferences.DEFAULT_GRID_COLUMNS)
                .coerceIn(LauncherPreferences.MIN_GRID_COLUMNS, LauncherPreferences.MAX_GRID_COLUMNS)
            val drawerLayoutMode = enumOrDefault(prefs[Keys.DRAWER_LAYOUT_MODE], DrawerLayoutMode.CLASSIC_TEXT_LIST)
            val drawerIconSizeDp = (prefs[Keys.DRAWER_ICON_SIZE_DP] ?: 34).coerceIn(20, 52)
            val themeMode = enumOrDefault(prefs[Keys.THEME_MODE], ThemeMode.AURORA_DARK)
            val customWall = prefs[Keys.CUSTOM_WALLPAPER_PATH]?.takeIf { it.isNotBlank() }
            val defaultPreset = if (customWall != null) WallpaperPreset.CUSTOM_IMAGE else WallpaperPreset.AURORA_DARK
            val wallpaperPreset = enumOrDefault(prefs[Keys.WALLPAPER_PRESET], defaultPreset)

            val iconPackMode = enumOrDefault(prefs[Keys.ICON_PACK_MODE], IconPackMode.SYSTEM_DEFAULT)
            val forceOutlineIcons = prefs[Keys.FORCE_OUTLINE_ICONS] ?: (iconPackMode == IconPackMode.FORCE_OUTLINE)
            val renamedApps = LocalRecordsCodec.decodeStringMap(prefs[Keys.RENAMED_APPS])
            val iconOverrides = LocalRecordsCodec.decodeAppIconOverrides(prefs[Keys.CUSTOM_ICON_OVERRIDES])
            val folders = LocalRecordsCodec.decodeAppFolders(prefs[Keys.APP_FOLDERS])
            val folderPlacement = enumOrDefault(prefs[Keys.FOLDER_PLACEMENT], FolderDrawerPlacement.OWN_SECTION)
            val folderIconStyle = enumOrDefault(prefs[Keys.FOLDER_ICON_STYLE], FolderIconStyle.MINI_GRID)
            val folderOpenStyle = enumOrDefault(prefs[Keys.FOLDER_OPEN_STYLE], FolderOpenStyle.BOTTOM_SHEET)

            val lockedPackages = LocalRecordsCodec.decodeStringSet(prefs[Keys.LOCKED_PACKAGES])

            val fontScale = enumOrDefault(prefs[Keys.FONT_SIZE_SCALE], FontSizeScale.MEDIUM)
            val fontFamily = enumOrDefault(prefs[Keys.FONT_FAMILY], FontFamilyOption.NOTHING_DOT)
            val clockFormat = enumOrDefault(prefs[Keys.CLOCK_FORMAT], ClockFormat.SYSTEM)
            val clockStyle = enumOrDefault(prefs[Keys.CLOCK_STYLE], ClockStyle.MINIMAL_RING)
            val clockRingShape = enumOrDefault(prefs[Keys.CLOCK_RING_SHAPE], ClockRingShape.CIRCLE)
            val clockWeight = enumOrDefault(prefs[Keys.CLOCK_WEIGHT], ClockWeightOption.BOLD)
            val clockFontFamily = prefs[Keys.CLOCK_FONT_FAMILY]?.takeIf { it.isNotBlank() }
                ?.let { runCatching { FontFamilyOption.valueOf(it) }.getOrNull() }
            val homeRingMode = enumOrDefault(prefs[Keys.HOME_RING_MODE], HomeRingMode.BATTERY)
            val chargingAnimStyle = enumOrDefault(
                prefs[Keys.CHARGING_ANIM_STYLE],
                ChargingAnimationStyle.BREATHING_GLOW,
            )
            val dateFormat = enumOrDefault(prefs[Keys.DATE_FORMAT], DateFormatStyle.FULL_ORDINAL)
            val timeOverAction = enumOrDefault(prefs[Keys.TIME_OVER_ACTION], TimeOverAction.EXIT_AND_BLOCK)
            val cameraRingVisibility = enumOrDefault(
                prefs[Keys.CAMERA_RING_VISIBILITY],
                CameraRingVisibility.AUTO_HIDE,
            )
            val floatingBarStyle = enumOrDefault(
                prefs[Keys.FLOATING_BAR_STYLE],
                FloatingBarStyle.SLIM_EDGE_LINE,
            )

            val searchBarMode = enumOrDefault(prefs[Keys.SEARCH_BAR_MODE], SearchBarMode.UNIFIED_SEARCH)
            val searchEngine = enumOrDefault(prefs[Keys.SEARCH_ENGINE], SearchEngine.DUCKDUCKGO)
            val homeSearchPlacement = enumOrDefault(prefs[Keys.HOME_SEARCH_PLACEMENT], HomeSearchPlacement.BELOW_CLOCK)
            val drawerSearchPlacement = enumOrDefault(prefs[Keys.DRAWER_SEARCH_PLACEMENT], DrawerSearchPlacement.TOP)
            val favoritesDisplayMode = enumOrDefault(prefs[Keys.FAVORITES_DISPLAY_MODE], FavoritesDisplayMode.TEXT_ONLY)
            val quickButtonAction = enumOrDefault(prefs[Keys.QUICK_BUTTON_ACTION], QuickButtonAction.DRAWER)

            val showBatteryRing = prefs[Keys.SHOW_BATTERY_RING] ?: (homeRingMode == HomeRingMode.BATTERY)
            val showDayRing = prefs[Keys.SHOW_DAY_RING] ?: (
                homeRingMode == HomeRingMode.DAY_REMAINING || homeRingMode == HomeRingMode.DAY_NIGHT_CYCLE
                )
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
            val builtInWidgetWidths = LocalRecordsCodec.decodeBuiltInWidgetWidths(prefs[Keys.BUILT_IN_WIDGET_WIDTHS])
            val builtInWidgetHeights = LocalRecordsCodec.decodeBuiltInWidgetHeights(prefs[Keys.BUILT_IN_WIDGET_HEIGHTS])
            val hostedWidgets = LocalRecordsCodec.decodeHostedWidgets(prefs[Keys.HOSTED_WIDGET_RECORDS])

            LauncherPreferences(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                pinnedPackages = pinned,
                hiddenPackages = hidden,
                gridColumns = gridColumns,
                drawerLayoutMode = drawerLayoutMode,
                drawerIconSizeDp = drawerIconSizeDp,
                showDrawerRecentApps = prefs[Keys.SHOW_DRAWER_RECENT_APPS] ?: true,
                showDrawerFavoriteApps = prefs[Keys.SHOW_DRAWER_FAVORITE_APPS] ?: true,
                themeMode = themeMode,
                wallpaperPreset = wallpaperPreset,
                liveWallpaperEnabled = prefs[Keys.LIVE_WALLPAPER_ENABLED] ?: true,
                glassBlurIntensity = (prefs[Keys.GLASS_BLUR_INTENSITY] ?: 0.65f).coerceIn(0f, 1f),
                dimWallpaperAmount = (prefs[Keys.DIM_WALLPAPER_AMOUNT] ?: 0f).coerceIn(0f, 0.85f),
                hideStatusBarOnHome = prefs[Keys.HIDE_STATUS_BAR_HOME] ?: false,
                hideNavBarOnHome = prefs[Keys.HIDE_NAV_BAR_HOME] ?: false,
                customBgColorArgb = prefs[Keys.CUSTOM_BG_COLOR] ?: 0xFF0A0D10L,
                customAccentColorArgb = prefs[Keys.CUSTOM_ACCENT_COLOR] ?: 0xFFA9E6C4L,
                customWallpaperPath = customWall,
                glassEffectEnabled = prefs[Keys.GLASS_EFFECT_ENABLED] ?: true,
                monochromeMode = prefs[Keys.MONOCHROME_MODE] ?: false,
                showDrawerAppIcons = prefs[Keys.SHOW_DRAWER_APP_ICONS] ?: false,
                iconPackMode = iconPackMode,
                forceOutlineIcons = forceOutlineIcons,
                renamedApps = renamedApps,
                customAppIconOverrides = iconOverrides,
                appFolders = folders,
                folderPlacement = folderPlacement,
                folderIconStyle = folderIconStyle,
                folderOpenStyle = folderOpenStyle,
                lockedPackages = lockedPackages,
                appLockPinHash = prefs[Keys.APP_LOCK_PIN_HASH].orEmpty(),
                useBiometricAppLock = prefs[Keys.USE_BIOMETRIC_APP_LOCK] ?: true,
                hideLockedAppsInDrawer = prefs[Keys.HIDE_LOCKED_IN_DRAWER] ?: false,
                fontSizeScale = fontScale,
                fontFamily = fontFamily,
                homeFontSizeMultiplier = (prefs[Keys.HOME_FONT_MULTIPLIER] ?: 1.0f).coerceIn(0.75f, 1.45f),
                drawerFontSizeMultiplier = (prefs[Keys.DRAWER_FONT_MULTIPLIER] ?: 1.0f).coerceIn(0.75f, 1.45f),
                clockFormat = clockFormat,
                clockStyle = clockStyle,
                clockRingShape = clockRingShape,
                clockWeight = clockWeight,
                clockFontFamily = clockFontFamily,
                clockHidden = prefs[Keys.CLOCK_HIDDEN] ?: false,
                clockOffsetXFraction = (prefs[Keys.CLOCK_OFFSET_X] ?: 0f).coerceIn(-0.25f, 0.25f),
                clockOffsetYFraction = (prefs[Keys.CLOCK_OFFSET_Y] ?: 0f).coerceIn(-0.18f, 0.42f),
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
                searchBarMode = searchBarMode,
                searchEngine = searchEngine,
                homeSearchPlacement = homeSearchPlacement,
                drawerSearchPlacement = drawerSearchPlacement,
                searchContactsEnabled = prefs[Keys.SEARCH_CONTACTS_ENABLED] ?: true,
                searchFilesEnabled = prefs[Keys.SEARCH_FILES_ENABLED] ?: true,
                searchShortcutsEnabled = prefs[Keys.SEARCH_SHORTCUTS_ENABLED] ?: true,
                searchWebEnabled = prefs[Keys.SEARCH_WEB_ENABLED] ?: true,
                showHomeFavorites = prefs[Keys.SHOW_HOME_FAVORITES] ?: true,
                favoritesDisplayMode = favoritesDisplayMode,
                favoritesOffsetXFraction = (prefs[Keys.FAVORITES_OFFSET_X] ?: 0f).coerceIn(-0.15f, 0.65f),
                favoritesOffsetYFraction = (prefs[Keys.FAVORITES_OFFSET_Y] ?: 0f).coerceIn(-0.20f, 0.60f),
                showMediaWidgetOnHome = prefs[Keys.SHOW_MEDIA_WIDGET_HOME] ?: false,
                showHomeNotificationBanner = prefs[Keys.SHOW_HOME_NOTIF_BANNER] ?: true,
                showQuickChipsOnHome = prefs[Keys.SHOW_QUICK_CHIPS_HOME] ?: true,
                showWidgetCarouselOnHome = prefs[Keys.SHOW_WIDGET_CAROUSEL_HOME] ?: false,
                showCalendarStripOnHome = prefs[Keys.SHOW_CALENDAR_STRIP_HOME] ?: false,
                displayedCalendarIds = LocalRecordsCodec.decodeStringSet(prefs[Keys.DISPLAYED_CALENDAR_IDS]),
                widgetsInSwipeUpDrawerOnly = prefs[Keys.WIDGETS_SWIPE_UP_ONLY] ?: false,
                quickButtonAction = quickButtonAction,
                alphabetRailBothSides = prefs[Keys.ALPHABET_RAIL_BOTH_SIDES] ?: false,
                showAlphabetBarOnHome = prefs[Keys.SHOW_ALPHABET_BAR_HOME] ?: false,
                alphabetBarPosition = (prefs[Keys.ALPHABET_BAR_POSITION] ?: 0.5f).coerceIn(0f, 1f),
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
                cameraRingVisibility = cameraRingVisibility,
                cameraRingOffsetX = (prefs[Keys.CAMERA_RING_OFFSET_X] ?: 0).coerceIn(-140, 140),
                cameraRingOffsetY = (prefs[Keys.CAMERA_RING_OFFSET_Y] ?: 0).coerceIn(-36, 96),
                cameraRingScale = (prefs[Keys.CAMERA_RING_SCALE] ?: 1.0f).coerceIn(0.65f, 1.85f),
                unifyDetailsIntoPunchHoleWhenBarOff = prefs[Keys.UNIFY_PUNCH_HOLE_WHEN_BAR_OFF] ?: true,
                inAppReminderActive = prefs[Keys.IN_APP_REMINDER_ACTIVE] ?: true,
                floatingProgressBar = prefs[Keys.FLOATING_PROGRESS_BAR] ?: true,
                floatingBarStyle = floatingBarStyle,
                floatingProgressBarAllApps = prefs[Keys.FLOATING_PROGRESS_BAR_ALL_APPS] ?: false,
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
                showNotificationBadges = prefs[Keys.SHOW_NOTIF_BADGES] ?: true,
                showBadgesOnFavorites = prefs[Keys.SHOW_BADGES_FAVS] ?: true,
                showBadgesOnFolders = prefs[Keys.SHOW_BADGES_FOLDERS] ?: true,
                showBadgesOnAppList = prefs[Keys.SHOW_BADGES_LIST] ?: true,
                habits = habits,
                showHomeWidgets = prefs[Keys.SHOW_HOME_WIDGETS] ?: true,
                enabledBuiltInWidgets = builtInWidgets,
                builtInWidgetSizes = builtInWidgetSizes,
                builtInWidgetWidths = builtInWidgetWidths,
                builtInWidgetHeights = builtInWidgetHeights,
                hostedWidgets = hostedWidgets,
                appLanguageTag = prefs[Keys.APP_LANGUAGE_TAG].orEmpty(),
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

    override suspend fun setPinnedPackagesOrder(orderedPackages: List<String>) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.PINNED_PACKAGES] = encodePinnedPackages(orderedPackages)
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

    override suspend fun setDrawerLayoutMode(mode: DrawerLayoutMode) {
        context.launcherDataStore.edit {
            it[Keys.DRAWER_LAYOUT_MODE] = mode.name
            if (mode == DrawerLayoutMode.LIST_WITH_ICONS || mode == DrawerLayoutMode.GRID_COLUMNS) {
                it[Keys.SHOW_DRAWER_APP_ICONS] = true
            }
        }
    }

    override suspend fun setDrawerIconSizeDp(sizeDp: Int) {
        context.launcherDataStore.edit { it[Keys.DRAWER_ICON_SIZE_DP] = sizeDp.coerceIn(20, 52) }
    }

    override suspend fun setShowDrawerRecentApps(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_DRAWER_RECENT_APPS] = show }
    }

    override suspend fun setShowDrawerFavoriteApps(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_DRAWER_FAVORITE_APPS] = show }
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        context.launcherDataStore.edit {
            it[Keys.THEME_MODE] = themeMode.name
            when (themeMode) {
                ThemeMode.AURORA_DARK -> it[Keys.WALLPAPER_PRESET] = WallpaperPreset.AURORA_DARK.name
                ThemeMode.AURORA_LIGHT -> it[Keys.WALLPAPER_PRESET] = WallpaperPreset.AURORA_LIGHT.name
                ThemeMode.OLED_BLACK -> {
                    if (it[Keys.WALLPAPER_PRESET] != WallpaperPreset.CUSTOM_IMAGE.name) {
                        it[Keys.WALLPAPER_PRESET] = WallpaperPreset.PURE_BLACK.name
                    }
                }
                else -> Unit
            }
        }
    }

    override suspend fun setWallpaperPreset(preset: WallpaperPreset) {
        context.launcherDataStore.edit {
            it[Keys.WALLPAPER_PRESET] = preset.name
            when (preset) {
                WallpaperPreset.AURORA_DARK -> it[Keys.THEME_MODE] = ThemeMode.AURORA_DARK.name
                WallpaperPreset.AURORA_LIGHT -> it[Keys.THEME_MODE] = ThemeMode.AURORA_LIGHT.name
                WallpaperPreset.PURE_BLACK -> it[Keys.THEME_MODE] = ThemeMode.OLED_BLACK.name
                WallpaperPreset.CUSTOM_IMAGE -> Unit
            }
        }
    }

    override suspend fun setLiveWallpaperEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.LIVE_WALLPAPER_ENABLED] = enabled }
    }

    override suspend fun setGlassBlurIntensity(intensity: Float) {
        context.launcherDataStore.edit { it[Keys.GLASS_BLUR_INTENSITY] = intensity.coerceIn(0f, 1f) }
    }

    override suspend fun setDimWallpaperAmount(dimAmount: Float) {
        context.launcherDataStore.edit { it[Keys.DIM_WALLPAPER_AMOUNT] = dimAmount.coerceIn(0f, 0.85f) }
    }

    override suspend fun setHideStatusBarOnHome(hide: Boolean) {
        context.launcherDataStore.edit { it[Keys.HIDE_STATUS_BAR_HOME] = hide }
    }

    override suspend fun setHideNavBarOnHome(hide: Boolean) {
        context.launcherDataStore.edit { it[Keys.HIDE_NAV_BAR_HOME] = hide }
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
                if (it[Keys.WALLPAPER_PRESET] == WallpaperPreset.CUSTOM_IMAGE.name) {
                    it[Keys.WALLPAPER_PRESET] = WallpaperPreset.AURORA_DARK.name
                }
            } else {
                it[Keys.CUSTOM_WALLPAPER_PATH] = path
                it[Keys.WALLPAPER_PRESET] = WallpaperPreset.CUSTOM_IMAGE.name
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
        context.launcherDataStore.edit {
            it[Keys.SHOW_DRAWER_APP_ICONS] = show
            val currentMode = enumOrDefault(it[Keys.DRAWER_LAYOUT_MODE], DrawerLayoutMode.CLASSIC_TEXT_LIST)
            if (show && currentMode == DrawerLayoutMode.CLASSIC_TEXT_LIST) {
                it[Keys.DRAWER_LAYOUT_MODE] = DrawerLayoutMode.LIST_WITH_ICONS.name
            } else if (!show && currentMode == DrawerLayoutMode.LIST_WITH_ICONS) {
                it[Keys.DRAWER_LAYOUT_MODE] = DrawerLayoutMode.CLASSIC_TEXT_LIST.name
            }
        }
    }

    override suspend fun setIconPackMode(mode: IconPackMode) {
        context.launcherDataStore.edit {
            it[Keys.ICON_PACK_MODE] = mode.name
            if (mode == IconPackMode.FORCE_OUTLINE) {
                it[Keys.FORCE_OUTLINE_ICONS] = true
            }
        }
    }

    override suspend fun setForceOutlineIcons(force: Boolean) {
        context.launcherDataStore.edit {
            it[Keys.FORCE_OUTLINE_ICONS] = force
            if (force) {
                it[Keys.ICON_PACK_MODE] = IconPackMode.FORCE_OUTLINE.name
            }
        }
    }

    override suspend fun setAppRename(packageName: String, customName: String?) {
        context.launcherDataStore.edit { prefs ->
            val map = LocalRecordsCodec.decodeStringMap(prefs[Keys.RENAMED_APPS]).toMutableMap()
            val cleaned = customName?.trim().orEmpty()
            if (cleaned.isEmpty()) map.remove(packageName) else map[packageName] = cleaned
            prefs[Keys.RENAMED_APPS] = LocalRecordsCodec.encodeStringMap(map)
        }
    }

    override suspend fun setAppIconOverride(packageName: String, override: AppIconOverride) {
        context.launcherDataStore.edit { prefs ->
            val map = LocalRecordsCodec.decodeAppIconOverrides(prefs[Keys.CUSTOM_ICON_OVERRIDES]).toMutableMap()
            if (override == AppIconOverride.FOLLOW_PACK) map.remove(packageName) else map[packageName] = override
            prefs[Keys.CUSTOM_ICON_OVERRIDES] = LocalRecordsCodec.encodeAppIconOverrides(map)
        }
    }

    override suspend fun upsertFolder(folder: AppFolderRecord) {
        context.launcherDataStore.edit { prefs ->
            val current = LocalRecordsCodec.decodeAppFolders(prefs[Keys.APP_FOLDERS]).toMutableList()
            val idx = current.indexOfFirst { it.id == folder.id }
            if (idx >= 0) current[idx] = folder else current.add(folder)
            prefs[Keys.APP_FOLDERS] = LocalRecordsCodec.encodeAppFolders(current)
        }
    }

    override suspend fun deleteFolder(folderId: String) {
        context.launcherDataStore.edit { prefs ->
            val updated = LocalRecordsCodec.decodeAppFolders(prefs[Keys.APP_FOLDERS])
                .filterNot { it.id == folderId }
            prefs[Keys.APP_FOLDERS] = LocalRecordsCodec.encodeAppFolders(updated)
        }
    }

    override suspend fun setFolderPlacement(placement: FolderDrawerPlacement) {
        context.launcherDataStore.edit { it[Keys.FOLDER_PLACEMENT] = placement.name }
    }

    override suspend fun setFolderIconStyle(style: FolderIconStyle) {
        context.launcherDataStore.edit { it[Keys.FOLDER_ICON_STYLE] = style.name }
    }

    override suspend fun setFolderOpenStyle(style: FolderOpenStyle) {
        context.launcherDataStore.edit { it[Keys.FOLDER_OPEN_STYLE] = style.name }
    }

    override suspend fun toggleLockedApp(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val set = LocalRecordsCodec.decodeStringSet(prefs[Keys.LOCKED_PACKAGES]).toMutableSet()
            if (!set.add(packageName)) set.remove(packageName)
            prefs[Keys.LOCKED_PACKAGES] = LocalRecordsCodec.encodeStringSet(set)
        }
    }

    override suspend fun setAppLockPinHash(pinHash: String) {
        context.launcherDataStore.edit { it[Keys.APP_LOCK_PIN_HASH] = pinHash }
    }

    override suspend fun setUseBiometricAppLock(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.USE_BIOMETRIC_APP_LOCK] = enabled }
    }

    override suspend fun setHideLockedAppsInDrawer(hide: Boolean) {
        context.launcherDataStore.edit { it[Keys.HIDE_LOCKED_IN_DRAWER] = hide }
    }

    override suspend fun setFontSizeScale(scale: FontSizeScale) {
        context.launcherDataStore.edit { it[Keys.FONT_SIZE_SCALE] = scale.name }
    }

    override suspend fun setFontFamily(fontFamily: FontFamilyOption) {
        context.launcherDataStore.edit { it[Keys.FONT_FAMILY] = fontFamily.name }
    }

    override suspend fun setHomeFontSizeMultiplier(multiplier: Float) {
        context.launcherDataStore.edit { it[Keys.HOME_FONT_MULTIPLIER] = multiplier.coerceIn(0.75f, 1.45f) }
    }

    override suspend fun setDrawerFontSizeMultiplier(multiplier: Float) {
        context.launcherDataStore.edit { it[Keys.DRAWER_FONT_MULTIPLIER] = multiplier.coerceIn(0.75f, 1.45f) }
    }

    override suspend fun setClockFormat(clockFormat: ClockFormat) {
        context.launcherDataStore.edit { it[Keys.CLOCK_FORMAT] = clockFormat.name }
    }

    override suspend fun setClockStyle(clockStyle: ClockStyle) {
        context.launcherDataStore.edit { it[Keys.CLOCK_STYLE] = clockStyle.name }
    }

    override suspend fun setClockRingShape(shape: ClockRingShape) {
        context.launcherDataStore.edit { it[Keys.CLOCK_RING_SHAPE] = shape.name }
    }

    override suspend fun setClockWeight(weight: ClockWeightOption) {
        context.launcherDataStore.edit { it[Keys.CLOCK_WEIGHT] = weight.name }
    }

    override suspend fun setClockFontFamily(fontFamily: FontFamilyOption?) {
        context.launcherDataStore.edit {
            if (fontFamily == null) it.remove(Keys.CLOCK_FONT_FAMILY) else it[Keys.CLOCK_FONT_FAMILY] = fontFamily.name
        }
    }

    override suspend fun setClockHidden(hidden: Boolean) {
        context.launcherDataStore.edit { it[Keys.CLOCK_HIDDEN] = hidden }
    }

    override suspend fun setClockPosition(offsetXFraction: Float, offsetYFraction: Float) {
        context.launcherDataStore.edit {
            it[Keys.CLOCK_OFFSET_X] = offsetXFraction.coerceIn(-0.25f, 0.25f)
            it[Keys.CLOCK_OFFSET_Y] = offsetYFraction.coerceIn(-0.18f, 0.42f)
        }
    }

    override suspend fun setHomeRingMode(mode: HomeRingMode) {
        context.launcherDataStore.edit {
            it[Keys.HOME_RING_MODE] = mode.name
            it[Keys.SHOW_BATTERY_RING] = mode == HomeRingMode.BATTERY
            it[Keys.SHOW_DAY_RING] = mode == HomeRingMode.DAY_REMAINING || mode == HomeRingMode.DAY_NIGHT_CYCLE
            it[Keys.SHOW_GOAL_RING] = mode == HomeRingMode.HABIT_GOAL
        }
    }

    override suspend fun setShowBatteryRing(show: Boolean) {
        context.launcherDataStore.edit {
            it[Keys.SHOW_BATTERY_RING] = show
            if (show) {
                it[Keys.HOME_RING_MODE] = HomeRingMode.BATTERY.name
                it[Keys.SHOW_DAY_RING] = false
                it[Keys.SHOW_GOAL_RING] = false
            }
        }
    }

    override suspend fun setShowDayRemainingRing(show: Boolean) {
        context.launcherDataStore.edit {
            it[Keys.SHOW_DAY_RING] = show
            if (show) {
                it[Keys.HOME_RING_MODE] = HomeRingMode.DAY_REMAINING.name
                it[Keys.SHOW_BATTERY_RING] = false
                it[Keys.SHOW_GOAL_RING] = false
            }
        }
    }

    override suspend fun setShowGoalRing(show: Boolean) {
        context.launcherDataStore.edit {
            it[Keys.SHOW_GOAL_RING] = show
            if (show) {
                it[Keys.HOME_RING_MODE] = HomeRingMode.HABIT_GOAL.name
                it[Keys.SHOW_BATTERY_RING] = false
                it[Keys.SHOW_DAY_RING] = false
            }
        }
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

    override suspend fun setSearchBarMode(mode: SearchBarMode) {
        context.launcherDataStore.edit { it[Keys.SEARCH_BAR_MODE] = mode.name }
    }

    override suspend fun setSearchEngine(engine: SearchEngine) {
        context.launcherDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    override suspend fun setHomeSearchPlacement(placement: HomeSearchPlacement) {
        context.launcherDataStore.edit { it[Keys.HOME_SEARCH_PLACEMENT] = placement.name }
    }

    override suspend fun setDrawerSearchPlacement(placement: DrawerSearchPlacement) {
        context.launcherDataStore.edit { it[Keys.DRAWER_SEARCH_PLACEMENT] = placement.name }
    }

    override suspend fun setSearchContactsEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.SEARCH_CONTACTS_ENABLED] = enabled }
    }

    override suspend fun setSearchFilesEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.SEARCH_FILES_ENABLED] = enabled }
    }

    override suspend fun setSearchShortcutsEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.SEARCH_SHORTCUTS_ENABLED] = enabled }
    }

    override suspend fun setSearchWebEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.SEARCH_WEB_ENABLED] = enabled }
    }

    override suspend fun setShowHomeFavorites(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_HOME_FAVORITES] = show }
    }

    override suspend fun setFavoritesDisplayMode(mode: FavoritesDisplayMode) {
        context.launcherDataStore.edit { it[Keys.FAVORITES_DISPLAY_MODE] = mode.name }
    }

    override suspend fun setFavoritesPosition(offsetXFraction: Float, offsetYFraction: Float) {
        context.launcherDataStore.edit {
            it[Keys.FAVORITES_OFFSET_X] = offsetXFraction.coerceIn(-0.15f, 0.65f)
            it[Keys.FAVORITES_OFFSET_Y] = offsetYFraction.coerceIn(-0.20f, 0.60f)
        }
    }

    override suspend fun setShowMediaWidgetOnHome(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_MEDIA_WIDGET_HOME] = show }
    }

    override suspend fun setShowHomeNotificationBanner(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_HOME_NOTIF_BANNER] = show }
    }

    override suspend fun setShowQuickChipsOnHome(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_QUICK_CHIPS_HOME] = show }
    }

    override suspend fun setShowWidgetCarouselOnHome(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_WIDGET_CAROUSEL_HOME] = show }
    }

    override suspend fun setShowCalendarStripOnHome(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_CALENDAR_STRIP_HOME] = show }
    }

    override suspend fun setDisplayedCalendarIds(ids: Set<String>) {
        context.launcherDataStore.edit { it[Keys.DISPLAYED_CALENDAR_IDS] = LocalRecordsCodec.encodeStringSet(ids) }
    }

    override suspend fun setWidgetsInSwipeUpDrawerOnly(only: Boolean) {
        context.launcherDataStore.edit { it[Keys.WIDGETS_SWIPE_UP_ONLY] = only }
    }

    override suspend fun setQuickButtonAction(action: QuickButtonAction) {
        context.launcherDataStore.edit { it[Keys.QUICK_BUTTON_ACTION] = action.name }
    }

    override suspend fun setAlphabetRailBothSides(bothSides: Boolean) {
        context.launcherDataStore.edit { it[Keys.ALPHABET_RAIL_BOTH_SIDES] = bothSides }
    }

    override suspend fun setShowAlphabetBarOnHome(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_ALPHABET_BAR_HOME] = show }
    }

    override suspend fun setAlphabetBarPosition(position: Float) {
        context.launcherDataStore.edit { it[Keys.ALPHABET_BAR_POSITION] = position.coerceIn(0f, 1f) }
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

    override suspend fun setCameraRingVisibility(visibility: CameraRingVisibility) {
        context.launcherDataStore.edit { it[Keys.CAMERA_RING_VISIBILITY] = visibility.name }
    }

    override suspend fun setCameraRingAlignment(offsetX: Int, offsetY: Int, scale: Float) {
        context.launcherDataStore.edit {
            it[Keys.CAMERA_RING_OFFSET_X] = offsetX.coerceIn(-140, 140)
            it[Keys.CAMERA_RING_OFFSET_Y] = offsetY.coerceIn(-36, 96)
            it[Keys.CAMERA_RING_SCALE] = scale.coerceIn(0.65f, 1.85f)
        }
    }

    override suspend fun setUnifyDetailsIntoPunchHoleWhenBarOff(unify: Boolean) {
        context.launcherDataStore.edit { it[Keys.UNIFY_PUNCH_HOLE_WHEN_BAR_OFF] = unify }
    }

    override suspend fun setInAppReminderActive(active: Boolean) {
        context.launcherDataStore.edit { it[Keys.IN_APP_REMINDER_ACTIVE] = active }
    }

    override suspend fun setFloatingProgressBar(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.FLOATING_PROGRESS_BAR] = enabled }
    }

    override suspend fun setFloatingBarStyle(style: FloatingBarStyle) {
        context.launcherDataStore.edit { it[Keys.FLOATING_BAR_STYLE] = style.name }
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

    override suspend fun setShowNotificationBadges(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_NOTIF_BADGES] = show }
    }

    override suspend fun setShowBadgesOnFavorites(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_BADGES_FAVS] = show }
    }

    override suspend fun setShowBadgesOnFolders(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_BADGES_FOLDERS] = show }
    }

    override suspend fun setShowBadgesOnAppList(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_BADGES_LIST] = show }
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

    override suspend fun setBuiltInWidgetDimensions(type: BuiltInWidgetType, widthPercent: Float, heightDp: Int) {
        context.launcherDataStore.edit { prefs ->
            val widths = LocalRecordsCodec.decodeBuiltInWidgetWidths(prefs[Keys.BUILT_IN_WIDGET_WIDTHS]).toMutableMap()
            val heights = LocalRecordsCodec.decodeBuiltInWidgetHeights(prefs[Keys.BUILT_IN_WIDGET_HEIGHTS]).toMutableMap()
            widths[type] = widthPercent.coerceIn(0.55f, 1.0f)
            heights[type] = heightDp.coerceIn(72, 340)
            prefs[Keys.BUILT_IN_WIDGET_WIDTHS] = LocalRecordsCodec.encodeBuiltInWidgetWidths(widths)
            prefs[Keys.BUILT_IN_WIDGET_HEIGHTS] = LocalRecordsCodec.encodeBuiltInWidgetHeights(heights)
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
                .map { if (it.appWidgetId == appWidgetId) it.copy(size = size, customHeightDp = size.heightDp) else it }
            prefs[Keys.HOSTED_WIDGET_RECORDS] = LocalRecordsCodec.encodeHostedWidgets(updated)
        }
    }

    override suspend fun setHostedWidgetDimensions(appWidgetId: Int, widthPercent: Float, heightDp: Int) {
        context.launcherDataStore.edit { prefs ->
            val updated = LocalRecordsCodec.decodeHostedWidgets(prefs[Keys.HOSTED_WIDGET_RECORDS])
                .map {
                    if (it.appWidgetId == appWidgetId) {
                        it.copy(
                            widthPercent = widthPercent.coerceIn(0.55f, 1.0f),
                            customHeightDp = heightDp.coerceIn(72, 340),
                        )
                    } else {
                        it
                    }
                }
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

    override suspend fun setAppLanguageTag(languageTag: String) {
        context.launcherDataStore.edit { it[Keys.APP_LANGUAGE_TAG] = languageTag.trim() }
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
