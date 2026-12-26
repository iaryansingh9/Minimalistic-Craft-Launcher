package com.minimalistic.craftlauncher.data.repository

import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.BlockingSchedule
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.DateFormatStyle
import com.minimalistic.craftlauncher.data.model.FontFamilyOption
import com.minimalistic.craftlauncher.data.model.FontSizeScale
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.model.TimeOverAction
import kotlinx.coroutines.flow.Flow

/**
 * Local storage contract for launcher settings, pinned/hidden apps, and digital wellbeing rules.
 */
interface PreferencesRepository {
    val preferences: Flow<LauncherPreferences>

    suspend fun setOnboardingCompleted(completed: Boolean)

    suspend fun togglePinApp(packageName: String)

    suspend fun removePinnedApp(packageName: String)

    suspend fun pruneMissingPackages(installedPackageNames: Set<String>)

    suspend fun toggleHiddenApp(packageName: String)

    suspend fun setGridColumns(columns: Int)

    suspend fun setThemeMode(themeMode: ThemeMode)

    suspend fun setMonochromeMode(enabled: Boolean)

    suspend fun setFontSizeScale(scale: FontSizeScale)

    suspend fun setFontFamily(fontFamily: FontFamilyOption)

    suspend fun setClockFormat(clockFormat: ClockFormat)

    suspend fun setDateFormat(dateFormat: DateFormatStyle)

    suspend fun setShowDockLabels(show: Boolean)

    suspend fun setAutoFocusSearch(autoFocus: Boolean)

    suspend fun setShowChargingAnimation(show: Boolean)

    suspend fun setMatchingLockScreenBackground(enabled: Boolean)

    suspend fun setPhoneShortcutPackage(packageName: String)

    suspend fun setCameraShortcutPackage(packageName: String)

    suspend fun setAlarmShortcutPackage(packageName: String)

    suspend fun setSwipeUpActionPackage(packageName: String)

    suspend fun setSwipeDownNotifications(enabled: Boolean)

    suspend fun setDoubleTapToLock(enabled: Boolean)

    // Mindful Launch Delay & In-App Time Reminder
    suspend fun setInAppReminderActive(active: Boolean)

    suspend fun setFloatingProgressBar(enabled: Boolean)

    suspend fun setMindfulLaunchDelayEnabled(enabled: Boolean)

    suspend fun setMindfulDelaySeconds(seconds: Int)

    suspend fun setReminderIntervalMinutes(minutes: Int)

    suspend fun setTimeOverAction(action: TimeOverAction)

    suspend fun setExitAndBlockMinutes(minutes: Int)

    suspend fun toggleMindfulMonitoredApp(packageName: String)

    // Block Now & Blocking Schedules
    suspend fun blockApps(entries: List<BlockedAppEntry>)

    suspend fun unblockApp(packageName: String)

    suspend fun pruneExpiredBlocks(nowEpochMs: Long)

    suspend fun upsertSchedule(schedule: BlockingSchedule)

    suspend fun toggleScheduleEnabled(scheduleId: String)

    suspend fun deleteSchedule(scheduleId: String)

    // Short Videos / Reels Blocker
    suspend fun setShortVideosMasterEnabled(enabled: Boolean)

    suspend fun setBlockInstagramReels(enabled: Boolean)

    suspend fun setBlockYoutubeShorts(enabled: Boolean)

    suspend fun setBlockFacebookReels(enabled: Boolean)

    suspend fun setBlockSnapchatSpotlight(enabled: Boolean)

    // Notification Filter
    suspend fun setNotificationFilterEnabled(enabled: Boolean)

    suspend fun setNotificationOngoingSummary(enabled: Boolean)

    suspend fun toggleFilteredNotificationApp(packageName: String)

    suspend fun resetPreferences()
}
