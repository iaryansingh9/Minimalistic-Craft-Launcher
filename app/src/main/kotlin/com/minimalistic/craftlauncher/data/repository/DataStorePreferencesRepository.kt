package com.minimalistic.craftlauncher.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.BlockingSchedule
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.DateFormatStyle
import com.minimalistic.craftlauncher.data.model.FontFamilyOption
import com.minimalistic.craftlauncher.data.model.FontSizeScale
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.model.TimeOverAction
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
        val MONOCHROME_MODE = booleanPreferencesKey("monochrome_mode")
        val FONT_SIZE_SCALE = stringPreferencesKey("font_size_scale")
        val FONT_FAMILY = stringPreferencesKey("font_family")
        val CLOCK_FORMAT = stringPreferencesKey("clock_format")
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
        val DOUBLE_TAP_LOCK = booleanPreferencesKey("double_tap_lock")

        val IN_APP_REMINDER_ACTIVE = booleanPreferencesKey("in_app_reminder_active")
        val FLOATING_PROGRESS_BAR = booleanPreferencesKey("floating_progress_bar")
        val MINDFUL_DELAY_ENABLED = booleanPreferencesKey("mindful_delay_enabled")
        val MINDFUL_DELAY_SECONDS = intPreferencesKey("mindful_delay_seconds")
        val REMINDER_INTERVAL_MINUTES = intPreferencesKey("reminder_interval_minutes")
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
            val dateFormat = enumOrDefault(prefs[Keys.DATE_FORMAT], DateFormatStyle.FULL_ORDINAL)
            val timeOverAction = enumOrDefault(prefs[Keys.TIME_OVER_ACTION], TimeOverAction.MINDFUL_EXTENSION_DELAY)

            val monitored = prefs[Keys.MINDFUL_MONITORED_PACKAGES]?.let {
                LocalRecordsCodec.decodeStringSet(it)
            } ?: LauncherPreferences.DEFAULT_MINDFUL_PACKAGES

            val blocked = LocalRecordsCodec.decodeBlockedApps(prefs[Keys.BLOCKED_APPS])
                .filter { it.isActiveAt(now) }

            val schedules = LocalRecordsCodec.decodeSchedules(prefs[Keys.BLOCKING_SCHEDULES])
                ?: LauncherPreferences.defaultSchedules()

            val filteredNotifPkgs = LocalRecordsCodec.decodeStringSet(prefs[Keys.FILTERED_NOTIF_PACKAGES])

            LauncherPreferences(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                pinnedPackages = pinned,
                hiddenPackages = hidden,
                gridColumns = gridColumns,
                themeMode = themeMode,
                monochromeMode = prefs[Keys.MONOCHROME_MODE] ?: false,
                fontSizeScale = fontScale,
                fontFamily = fontFamily,
                clockFormat = clockFormat,
                dateFormat = dateFormat,
                showDockLabels = prefs[Keys.SHOW_DOCK_LABELS] ?: true,
                autoFocusSearch = prefs[Keys.AUTO_FOCUS_SEARCH] ?: false,
                showChargingAnimation = prefs[Keys.CHARGING_ANIMATION] ?: true,
                matchingLockScreenBackground = prefs[Keys.MATCHING_LOCK_SCREEN] ?: true,
                phoneShortcutPackage = prefs[Keys.PHONE_SHORTCUT] ?: LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT,
                cameraShortcutPackage = prefs[Keys.CAMERA_SHORTCUT] ?: LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT,
                alarmShortcutPackage = prefs[Keys.ALARM_SHORTCUT] ?: LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT,
                swipeUpActionPackage = prefs[Keys.SWIPE_UP_ACTION] ?: LauncherPreferences.SWIPE_UP_SEARCH,
                swipeDownNotifications = prefs[Keys.SWIPE_DOWN_NOTIFS] ?: true,
                doubleTapToLock = prefs[Keys.DOUBLE_TAP_LOCK] ?: true,
                inAppReminderActive = prefs[Keys.IN_APP_REMINDER_ACTIVE] ?: true,
                floatingProgressBar = prefs[Keys.FLOATING_PROGRESS_BAR] ?: true,
                mindfulLaunchDelayEnabled = prefs[Keys.MINDFUL_DELAY_ENABLED] ?: true,
                mindfulDelaySeconds = (prefs[Keys.MINDFUL_DELAY_SECONDS] ?: 7).coerceIn(3, 30),
                reminderIntervalMinutes = (prefs[Keys.REMINDER_INTERVAL_MINUTES] ?: 15).coerceIn(1, 120),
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

    override suspend fun setMonochromeMode(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.MONOCHROME_MODE] = enabled }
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

    override suspend fun setDoubleTapToLock(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.DOUBLE_TAP_LOCK] = enabled }
    }

    override suspend fun setInAppReminderActive(active: Boolean) {
        context.launcherDataStore.edit { it[Keys.IN_APP_REMINDER_ACTIVE] = active }
    }

    override suspend fun setFloatingProgressBar(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.FLOATING_PROGRESS_BAR] = enabled }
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
