package com.minimalistic.craftlauncher.data.repository

import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.BlockingSchedule
import com.minimalistic.craftlauncher.data.model.BuiltInWidgetType
import com.minimalistic.craftlauncher.data.model.CameraRingVisibility
import com.minimalistic.craftlauncher.data.model.ChargingAnimationStyle
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.ClockRingShape
import com.minimalistic.craftlauncher.data.model.ClockStyle
import com.minimalistic.craftlauncher.data.model.DateFormatStyle
import com.minimalistic.craftlauncher.data.model.DrawerLayoutMode
import com.minimalistic.craftlauncher.data.model.FloatingBarStyle
import com.minimalistic.craftlauncher.data.model.FontFamilyOption
import com.minimalistic.craftlauncher.data.model.FontSizeScale
import com.minimalistic.craftlauncher.data.model.GestureAction
import com.minimalistic.craftlauncher.data.model.HabitEntry
import com.minimalistic.craftlauncher.data.model.HomeRingMode
import com.minimalistic.craftlauncher.data.model.HostedWidgetRecord
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.model.TimeOverAction
import com.minimalistic.craftlauncher.data.model.WallpaperPreset
import com.minimalistic.craftlauncher.data.model.WidgetSize
import kotlinx.coroutines.flow.Flow

/**
 * Local storage contract for launcher settings, pinned/hidden apps, gestures, goals, widgets, and digital wellbeing rules.
 */
interface PreferencesRepository {
    val preferences: Flow<LauncherPreferences>

    suspend fun setOnboardingCompleted(completed: Boolean)

    suspend fun togglePinApp(packageName: String)

    suspend fun removePinnedApp(packageName: String)

    suspend fun pruneMissingPackages(installedPackageNames: Set<String>)

    suspend fun toggleHiddenApp(packageName: String)

    suspend fun setGridColumns(columns: Int)

    suspend fun setDrawerLayoutMode(mode: DrawerLayoutMode)

    suspend fun setDrawerIconSizeDp(sizeDp: Int)

    suspend fun setShowDrawerRecentApps(show: Boolean)

    suspend fun setShowDrawerFavoriteApps(show: Boolean)

    suspend fun setThemeMode(themeMode: ThemeMode)

    suspend fun setWallpaperPreset(preset: WallpaperPreset)

    suspend fun setLiveWallpaperEnabled(enabled: Boolean)

    suspend fun setGlassBlurIntensity(intensity: Float)

    suspend fun setCustomThemeColors(bgColorArgb: Long, accentColorArgb: Long)

    suspend fun setCustomWallpaperPath(path: String?)

    suspend fun setGlassEffectEnabled(enabled: Boolean)

    suspend fun setMonochromeMode(enabled: Boolean)

    suspend fun setShowDrawerAppIcons(show: Boolean)

    suspend fun setFontSizeScale(scale: FontSizeScale)

    suspend fun setFontFamily(fontFamily: FontFamilyOption)

    suspend fun setClockFormat(clockFormat: ClockFormat)

    suspend fun setClockStyle(clockStyle: ClockStyle)

    suspend fun setClockRingShape(shape: ClockRingShape)

    suspend fun setHomeRingMode(mode: HomeRingMode)

    suspend fun setShowBatteryRing(show: Boolean)

    suspend fun setShowDayRemainingRing(show: Boolean)

    suspend fun setShowGoalRing(show: Boolean)

    suspend fun setShowHomeGoalDots(show: Boolean)

    suspend fun setChargingAnimationStyle(style: ChargingAnimationStyle)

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

    suspend fun setSwipeUpGesture(action: GestureAction)

    suspend fun setSwipeDownGesture(action: GestureAction)

    suspend fun setSwipeLeftGesture(action: GestureAction)

    suspend fun setSwipeRightGesture(action: GestureAction)

    suspend fun setDoubleTapToLock(enabled: Boolean)

    // Camera-Hole Dynamic Ring & Mindful Launch Delay / In-App Time Reminder
    suspend fun setCameraRingVisibility(visibility: CameraRingVisibility)

    suspend fun setInAppReminderActive(active: Boolean)

    suspend fun setFloatingProgressBar(enabled: Boolean)

    suspend fun setFloatingBarStyle(style: FloatingBarStyle)

    suspend fun setFloatingProgressBarAllApps(allApps: Boolean)

    suspend fun setMindfulLaunchDelayEnabled(enabled: Boolean)

    suspend fun setMindfulDelaySeconds(seconds: Int)

    suspend fun setReminderIntervalMinutes(minutes: Int)

    suspend fun setDailyHeavyUseWarningMinutes(minutes: Int)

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

    // Goal Tracker
    suspend fun upsertHabit(habit: HabitEntry)

    suspend fun toggleHabitDate(habitId: String, isoDate: String)

    suspend fun setPrimaryHabit(habitId: String)

    suspend fun deleteHabit(habitId: String)

    // Home Widgets
    suspend fun setShowHomeWidgets(show: Boolean)

    suspend fun toggleBuiltInWidget(type: BuiltInWidgetType)

    suspend fun setBuiltInWidgetSize(type: BuiltInWidgetType, size: WidgetSize)

    suspend fun setBuiltInWidgetDimensions(type: BuiltInWidgetType, widthPercent: Float, heightDp: Int)

    suspend fun addHostedWidget(widget: HostedWidgetRecord)

    suspend fun setHostedWidgetSize(appWidgetId: Int, size: WidgetSize)

    suspend fun setHostedWidgetDimensions(appWidgetId: Int, widthPercent: Float, heightDp: Int)

    suspend fun removeHostedWidget(appWidgetId: Int)

    suspend fun resetPreferences()
}
