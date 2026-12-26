package com.minimalistic.craftlauncher.ui.launcher

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.minimalistic.craftlauncher.data.model.AppInfo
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
import com.minimalistic.craftlauncher.data.model.FilteredNotificationItem
import com.minimalistic.craftlauncher.data.model.FloatingBarStyle
import com.minimalistic.craftlauncher.data.model.FontFamilyOption
import com.minimalistic.craftlauncher.data.model.FontSizeScale
import com.minimalistic.craftlauncher.data.model.GestureAction
import com.minimalistic.craftlauncher.data.model.GestureActionType
import com.minimalistic.craftlauncher.data.model.HabitEntry
import com.minimalistic.craftlauncher.data.model.HomeRingMode
import com.minimalistic.craftlauncher.data.model.HostedWidgetRecord
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.PermissionStatus
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.model.TimeOverAction
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary
import com.minimalistic.craftlauncher.data.model.WallpaperPreset
import com.minimalistic.craftlauncher.data.model.WidgetSize
import com.minimalistic.craftlauncher.data.repository.AppsRepository
import com.minimalistic.craftlauncher.data.repository.PreferencesRepository
import com.minimalistic.craftlauncher.data.repository.UsageStatsRepository
import com.minimalistic.craftlauncher.service.WellbeingRuntimeState
import com.minimalistic.craftlauncher.util.LauncherUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

class LauncherViewModel(
    private val appsRepository: AppsRepository,
    private val preferencesRepository: PreferencesRepository,
    private val usageStatsRepository: UsageStatsRepository? = null,
    private val filteredNotificationsFlow: Flow<List<FilteredNotificationItem>> = flowOf(emptyList()),
    private val onClearNotificationsCallback: () -> Unit = {},
) : ViewModel() {

    private val installedApps = MutableStateFlow<List<AppInfo>>(emptyList())
    private val searchQuery = MutableStateFlow("")
    private val selectedAppForMenu = MutableStateFlow<AppInfo?>(null)
    private val mindfulPromptApp = MutableStateFlow<AppInfo?>(null)
    private val blockedIntercept = MutableStateFlow<LauncherUtils.ActiveBlockResult?>(null)
    private val isDrawerOpen = MutableStateFlow(false)
    private val openDrawerWithKeyboard = MutableStateFlow(false)
    private val activeSubScreen = MutableStateFlow<LauncherSubScreen?>(null)
    private val isDefaultLauncher = MutableStateFlow(appsRepository.isDefaultLauncher())
    private val isLoading = MutableStateFlow(true)
    private val isPreferencesLoaded = MutableStateFlow(false)
    private val permissionStatus = MutableStateFlow(
        usageStatsRepository?.getPermissionStatus() ?: PermissionStatus(),
    )
    private val usageSummary = MutableStateFlow(UsageAnalyticsSummary())

    private var initialOnboardingChecked = false

    private val _events = MutableSharedFlow<LauncherEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<LauncherEvent> = _events.asSharedFlow()

    private val preferencesStream = preferencesRepository.preferences.onEach { prefs ->
        isPreferencesLoaded.value = true
        if (!initialOnboardingChecked) {
            initialOnboardingChecked = true
            if (!prefs.onboardingCompleted) {
                activeSubScreen.value = LauncherSubScreen.ONBOARDING
            }
        }
    }

    val uiState: StateFlow<LauncherUiState> = combine(
        installedApps,
        preferencesStream,
        searchQuery,
        selectedAppForMenu,
        mindfulPromptApp,
        blockedIntercept,
        isDrawerOpen,
        openDrawerWithKeyboard,
        activeSubScreen,
        isDefaultLauncher,
        isLoading,
        isPreferencesLoaded,
        permissionStatus,
        usageSummary,
        filteredNotificationsFlow,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val apps = values[0] as List<AppInfo>
        val prefs = values[1] as LauncherPreferences
        val query = values[2] as String
        val menuApp = values[3] as AppInfo?
        val mindfulApp = values[4] as AppInfo?
        val blockResult = values[5] as LauncherUtils.ActiveBlockResult?
        val drawerOpen = values[6] as Boolean
        val drawerKeyboard = values[7] as Boolean
        val subScreen = values[8] as LauncherSubScreen?
        val isDefault = values[9] as Boolean
        val loading = values[10] as Boolean
        val prefsLoaded = values[11] as Boolean
        val perms = values[12] as PermissionStatus
        val usage = values[13] as UsageAnalyticsSummary
        @Suppress("UNCHECKED_CAST")
        val notifs = values[14] as List<FilteredNotificationItem>

        val visibleDrawerApps = apps.filterNot { it.packageName in prefs.hiddenPackages }
        val filtered = LauncherUtils.filterApps(visibleDrawerApps, query)
        val recent = LauncherUtils.getRecentlyInstalledApps(visibleDrawerApps)
        val pinned = LauncherUtils.resolvePinnedApps(apps, prefs.pinnedPackages)
        val sectionIndices = LauncherUtils.buildSectionIndices(filtered)

        LauncherUiState(
            installedApps = apps,
            visibleDrawerApps = visibleDrawerApps,
            filteredApps = filtered,
            recentlyInstalledApps = recent,
            pinnedApps = pinned,
            pinnedPackageSet = prefs.pinnedPackages.toSet(),
            sectionIndices = sectionIndices,
            searchQuery = query,
            preferences = prefs,
            isPreferencesLoaded = prefsLoaded,
            selectedAppForMenu = menuApp,
            mindfulPromptApp = mindfulApp,
            blockedIntercept = blockResult,
            isDrawerOpen = drawerOpen,
            openDrawerWithKeyboard = drawerKeyboard,
            activeSubScreen = subScreen,
            isDefaultLauncher = isDefault,
            isLoading = loading,
            permissionStatus = perms,
            usageSummary = usage,
            filteredNotifications = notifs,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = LauncherUiState(isDefaultLauncher = isDefaultLauncher.value),
    )

    init {
        refreshInstalledApps()
        viewModelScope.launch {
            appsRepository.observePackageChanges().collect {
                refreshInstalledApps()
                refreshDefaultLauncherStatus()
            }
        }
    }

    fun refreshInstalledApps() {
        viewModelScope.launch {
            val apps = appsRepository.getInstalledApps()
            installedApps.value = apps
            isLoading.value = false
            val validPackages = apps.map { it.packageName }.toSet()
            if (validPackages.isNotEmpty()) {
                preferencesRepository.pruneMissingPackages(validPackages)
            }
            preferencesRepository.pruneExpiredBlocks(System.currentTimeMillis())
            refreshUsageAnalytics(apps)
        }
    }

    fun refreshPermissionsAndUsage() {
        permissionStatus.value = usageStatsRepository?.getPermissionStatus() ?: PermissionStatus()
        viewModelScope.launch {
            preferencesRepository.pruneExpiredBlocks(System.currentTimeMillis())
            refreshUsageAnalytics(installedApps.value)
        }
    }

    private suspend fun refreshUsageAnalytics(apps: List<AppInfo>) {
        val repo = usageStatsRepository ?: return
        permissionStatus.value = repo.getPermissionStatus()
        usageSummary.value = repo.getUsageSummary(apps)
    }

    fun refreshDefaultLauncherStatus() {
        isDefaultLauncher.value = appsRepository.isDefaultLauncher()
    }

    fun onSearchQueryChange(query: String) {
        searchQuery.value = query
    }

    fun clearSearch() {
        searchQuery.value = ""
    }

    fun openDrawer(focusSearch: Boolean = false) {
        openDrawerWithKeyboard.value = focusSearch || uiState.value.preferences.autoFocusSearch
        isDrawerOpen.value = true
    }

    fun closeDrawer() {
        isDrawerOpen.value = false
        openDrawerWithKeyboard.value = false
        searchQuery.value = ""
    }

    fun setDrawerOpenState(open: Boolean) {
        isDrawerOpen.value = open
        if (!open) {
            openDrawerWithKeyboard.value = false
            searchQuery.value = ""
        }
    }

    private val subScreenBackStack = ArrayDeque<LauncherSubScreen>()

    fun openSubScreen(screen: LauncherSubScreen) {
        selectedAppForMenu.value = null
        val current = activeSubScreen.value
        if (current != null && current != screen) {
            subScreenBackStack.addLast(current)
        }
        activeSubScreen.value = screen
        if (screen == LauncherSubScreen.ONBOARDING ||
            screen == LauncherSubScreen.SCREEN_TIME ||
            screen == LauncherSubScreen.BLOCK_NOW ||
            screen == LauncherSubScreen.MINDFUL_DELAY ||
            screen == LauncherSubScreen.SHORT_VIDEOS ||
            screen == LauncherSubScreen.NOTIFICATION_FILTER ||
            screen == LauncherSubScreen.WIDGETS_MANAGER
        ) {
            refreshPermissionsAndUsage()
        }
    }

    fun navigateBackFromSubScreen() {
        val current = activeSubScreen.value
        if (subScreenBackStack.isNotEmpty()) {
            activeSubScreen.value = subScreenBackStack.removeLast()
        } else {
            activeSubScreen.value = when (current) {
                LauncherSubScreen.SETTINGS,
                LauncherSubScreen.ONBOARDING,
                LauncherSubScreen.HABIT_TRACKER,
                LauncherSubScreen.WIDGETS_MANAGER,
                null -> null
                else -> LauncherSubScreen.SETTINGS
            }
        }
    }

    fun openSettings() {
        openSubScreen(LauncherSubScreen.SETTINGS)
    }

    fun closeSettings() {
        subScreenBackStack.clear()
        activeSubScreen.value = null
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
            subScreenBackStack.clear()
            activeSubScreen.value = null
        }
    }

    fun onHomeButtonPressed() {
        selectedAppForMenu.value = null
        mindfulPromptApp.value = null
        blockedIntercept.value = null
        subScreenBackStack.clear()
        activeSubScreen.value = null
        isDrawerOpen.value = false
        openDrawerWithKeyboard.value = false
        searchQuery.value = ""
    }

    fun openAppOptions(app: AppInfo) {
        selectedAppForMenu.value = app
    }

    fun dismissAppOptions() {
        selectedAppForMenu.value = null
    }

    fun launchApp(app: AppInfo) {
        val prefs = uiState.value.preferences
        // 1. Check active Block Now & Blocking Schedules
        val activeBlock = LauncherUtils.evaluateActiveBlock(
            packageName = app.packageName,
            appLabel = app.label,
            preferences = prefs,
        )
        if (activeBlock != null) {
            blockedIntercept.value = activeBlock
            return
        }

        // 2. Check Mindful Launch Delay if enabled & monitored
        if (prefs.mindfulLaunchDelayEnabled &&
            app.packageName in prefs.mindfulMonitoredPackages &&
            !WellbeingRuntimeState.isTemporarilyApproved(app.packageName)
        ) {
            mindfulPromptApp.value = app
            return
        }

        launchAppDirectly(app)
    }

    fun proceedAfterMindfulDelay(app: AppInfo) {
        mindfulPromptApp.value = null
        val prefs = uiState.value.preferences
        WellbeingRuntimeState.approveTemporaryAccess(
            app.packageName,
            durationMs = prefs.reminderIntervalMinutes * 60_000L + 60_000L,
        )
        launchAppDirectly(app)
    }

    fun cancelMindfulDelay() {
        mindfulPromptApp.value = null
        isDrawerOpen.value = false
        searchQuery.value = ""
    }

    fun dismissBlockedIntercept() {
        blockedIntercept.value = null
    }

    private fun launchAppDirectly(app: AppInfo) {
        val launched = appsRepository.launchApp(app)
        if (launched) {
            if (isDrawerOpen.value) {
                isDrawerOpen.value = false
                openDrawerWithKeyboard.value = false
                searchQuery.value = ""
            }
        } else {
            _events.tryEmit(LauncherEvent.ShowMessage("Unable to open ${app.label}"))
        }
    }

    fun launchTopSearchMatch() {
        val topMatch = uiState.value.filteredApps.firstOrNull() ?: return
        launchApp(topMatch)
    }

    fun onSwipeUpGesture() = executeGestureAction(uiState.value.preferences.swipeUpGesture)

    fun onSwipeDownGesture() = executeGestureAction(uiState.value.preferences.swipeDownGesture)

    fun onSwipeLeftGesture() = executeGestureAction(uiState.value.preferences.swipeLeftGesture)

    fun onSwipeRightGesture() = executeGestureAction(uiState.value.preferences.swipeRightGesture)

    private fun executeGestureAction(action: GestureAction) {
        when (action.type) {
            GestureActionType.OPEN_DRAWER -> openDrawer(focusSearch = false)
            GestureActionType.OPEN_SEARCH -> openDrawer(focusSearch = true)
            GestureActionType.OPEN_WIDGETS -> openSubScreen(LauncherSubScreen.WIDGETS_MANAGER)
            GestureActionType.EXPAND_NOTIFICATIONS -> {
                if (!appsRepository.expandNotificationsPanel()) {
                    WellbeingRuntimeState.requestOpenNotifications()
                }
            }
            GestureActionType.COMPLETE_HABIT -> completePrimaryHabitToday()
            GestureActionType.LAUNCH_APP -> {
                val pkg = action.packageName.orEmpty()
                val target = uiState.value.installedApps.firstOrNull { it.packageName == pkg }
                if (target != null) {
                    launchApp(target)
                } else if (pkg.isNotBlank() && appsRepository.launchPackage(pkg)) {
                    // Launched package outside launcher drawer
                } else {
                    _events.tryEmit(LauncherEvent.ShowMessage("App unavailable for gesture shortcut"))
                }
            }
            GestureActionType.NONE -> Unit
        }
    }

    fun completePrimaryHabitToday() {
        val habits = uiState.value.preferences.habits
        val primary = habits.firstOrNull { it.isPrimary } ?: habits.firstOrNull()
        if (primary == null) {
            openSubScreen(LauncherSubScreen.HABIT_TRACKER)
            return
        }
        val todayIso = LocalDate.now().toString()
        val willBeDone = !primary.isCompletedOn(todayIso)
        viewModelScope.launch {
            preferencesRepository.toggleHabitDate(primary.id, todayIso)
            val newRemaining = if (willBeDone) {
                (primary.remainingDays() - 1).coerceAtLeast(0)
            } else {
                primary.remainingDays() + 1
            }
            val msg = if (willBeDone) {
                "${primary.title}: Today's goal marked done (${newRemaining}d left)"
            } else {
                "${primary.title}: Today unchecked (${newRemaining}d left)"
            }
            _events.tryEmit(LauncherEvent.ShowMessage(msg))
        }
    }

    fun onDoubleTapHome() {
        if (!uiState.value.preferences.doubleTapToLock) return
        if (permissionStatus.value.accessibilityPrecision) {
            WellbeingRuntimeState.requestScreenLock()
        } else {
            _events.tryEmit(
                LauncherEvent.ShowMessage("Enable Precision Mode in Settings to lock screen on double-tap"),
            )
        }
    }

    fun onDialerShortcutClick() {
        val pkg = uiState.value.preferences.phoneShortcutPackage
        if (!appsRepository.openDialerApp(pkg)) {
            _events.tryEmit(LauncherEvent.ShowMessage("No dialer app available"))
        }
    }

    fun onCameraShortcutClick() {
        val pkg = uiState.value.preferences.cameraShortcutPackage
        if (!appsRepository.openCameraApp(pkg)) {
            _events.tryEmit(LauncherEvent.ShowMessage("No camera app available"))
        }
    }

    fun onClockShortcutClick() {
        val pkg = uiState.value.preferences.alarmShortcutPackage
        appsRepository.openClockApp(pkg)
    }

    fun openCalendarApp() {
        appsRepository.openCalendarApp()
    }

    fun togglePinApp(app: AppInfo) {
        viewModelScope.launch {
            val wasPinned = app.packageName in uiState.value.pinnedPackageSet
            preferencesRepository.togglePinApp(app.packageName)
            selectedAppForMenu.value = null
            _events.tryEmit(
                LauncherEvent.ShowMessage(
                    if (wasPinned) {
                        "Removed ${app.label} from Home"
                    } else {
                        "Pinned ${app.label} to Home"
                    },
                ),
            )
        }
    }

    fun toggleHiddenApp(packageName: String) {
        viewModelScope.launch {
            preferencesRepository.toggleHiddenApp(packageName)
        }
    }

    fun openAppInfo(app: AppInfo) {
        selectedAppForMenu.value = null
        if (!appsRepository.openAppInfo(app.packageName)) {
            _events.tryEmit(LauncherEvent.ShowMessage("App info unavailable"))
        }
    }

    fun requestUninstall(app: AppInfo) {
        selectedAppForMenu.value = null
        if (!app.canUninstall) {
            _events.tryEmit(LauncherEvent.ShowMessage("${app.label} is a pre-installed system app"))
            return
        }
        if (!appsRepository.requestUninstall(app.packageName)) {
            _events.tryEmit(LauncherEvent.ShowMessage("Unable to start uninstall"))
        }
    }

    // Display, Home & Gesture Preferences
    fun setGridColumns(columns: Int) = viewModelScope.launch { preferencesRepository.setGridColumns(columns) }
    fun setDrawerLayoutMode(mode: DrawerLayoutMode) = viewModelScope.launch { preferencesRepository.setDrawerLayoutMode(mode) }
    fun setDrawerIconSizeDp(sizeDp: Int) = viewModelScope.launch { preferencesRepository.setDrawerIconSizeDp(sizeDp) }
    fun setShowDrawerRecentApps(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowDrawerRecentApps(show) }
    fun setShowDrawerFavoriteApps(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowDrawerFavoriteApps(show) }
    fun setThemeMode(themeMode: ThemeMode) = viewModelScope.launch { preferencesRepository.setThemeMode(themeMode) }
    fun setWallpaperPreset(preset: WallpaperPreset) = viewModelScope.launch { preferencesRepository.setWallpaperPreset(preset) }
    fun setLiveWallpaperEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setLiveWallpaperEnabled(enabled) }
    fun setGlassBlurIntensity(intensity: Float) = viewModelScope.launch { preferencesRepository.setGlassBlurIntensity(intensity) }
    fun setCustomThemeColors(bgColorArgb: Long, accentColorArgb: Long) = viewModelScope.launch {
        preferencesRepository.setCustomThemeColors(bgColorArgb, accentColorArgb)
    }
    fun setCustomWallpaperPath(path: String?) = viewModelScope.launch {
        preferencesRepository.setCustomWallpaperPath(path)
    }
    fun setGlassEffectEnabled(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setGlassEffectEnabled(enabled)
    }
    fun setMonochromeMode(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setMonochromeMode(enabled)
        val systemApplied = appsRepository.setSystemGrayscaleIfPermitted(enabled)
        if (enabled && !systemApplied) {
            _events.tryEmit(
                LauncherEvent.ShowMessage(
                    "Launcher monochrome on. For all apps, tap Color Correction or grant WRITE_SECURE_SETTINGS via ADB.",
                ),
            )
        }
    }
    fun openColorCorrectionSettings() {
        if (!appsRepository.openColorCorrectionSettings()) {
            _events.tryEmit(LauncherEvent.ShowMessage("Open system Settings → Accessibility → Color correction"))
        }
    }
    fun hasWriteSecureSettingsPermission(): Boolean = appsRepository.hasWriteSecureSettingsPermission()
    fun setShowDrawerAppIcons(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowDrawerAppIcons(show) }
    fun setFontSizeScale(scale: FontSizeScale) = viewModelScope.launch { preferencesRepository.setFontSizeScale(scale) }
    fun setFontFamily(fontFamily: FontFamilyOption) = viewModelScope.launch { preferencesRepository.setFontFamily(fontFamily) }
    fun setClockFormat(clockFormat: ClockFormat) = viewModelScope.launch { preferencesRepository.setClockFormat(clockFormat) }
    fun setClockStyle(clockStyle: ClockStyle) = viewModelScope.launch { preferencesRepository.setClockStyle(clockStyle) }
    fun setClockRingShape(shape: ClockRingShape) = viewModelScope.launch { preferencesRepository.setClockRingShape(shape) }
    fun setHomeRingMode(mode: HomeRingMode) = viewModelScope.launch { preferencesRepository.setHomeRingMode(mode) }
    fun setShowBatteryRing(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowBatteryRing(show) }
    fun setShowDayRemainingRing(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowDayRemainingRing(show) }
    fun setShowGoalRing(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowGoalRing(show) }
    fun setShowHomeGoalDots(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowHomeGoalDots(show) }
    fun setChargingAnimationStyle(style: ChargingAnimationStyle) = viewModelScope.launch {
        preferencesRepository.setChargingAnimationStyle(style)
    }
    fun setDateFormat(dateFormat: DateFormatStyle) = viewModelScope.launch { preferencesRepository.setDateFormat(dateFormat) }
    fun setShowDockLabels(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowDockLabels(show) }
    fun setAutoFocusSearch(autoFocus: Boolean) = viewModelScope.launch { preferencesRepository.setAutoFocusSearch(autoFocus) }
    fun setShowChargingAnimation(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowChargingAnimation(show) }
    fun setMatchingLockScreenBackground(enabled: Boolean) = viewModelScope.launch {
        preferencesRepository.setMatchingLockScreenBackground(enabled)
        if (enabled) {
            val ok = withContext(Dispatchers.IO) {
                appsRepository.applyMatchingLockScreenWallpaper(uiState.value.preferences.copy(matchingLockScreenBackground = true))
            }
            if (!ok) {
                _events.tryEmit(LauncherEvent.ShowMessage("Saved preference. Some ROMs require applying via system Wallpaper picker."))
            }
        }
    }
    fun applyMatchingLockScreenWallpaperNow() = viewModelScope.launch {
        val ok = withContext(Dispatchers.IO) {
            appsRepository.applyMatchingLockScreenWallpaper(uiState.value.preferences)
        }
        _events.tryEmit(
            LauncherEvent.ShowMessage(
                if (ok) "Lock screen wallpaper synced with current theme!" else "Unable to sync directly — use system Wallpaper picker on this device.",
            ),
        )
    }
    fun setPhoneShortcutPackage(pkg: String) = viewModelScope.launch { preferencesRepository.setPhoneShortcutPackage(pkg) }
    fun setCameraShortcutPackage(pkg: String) = viewModelScope.launch { preferencesRepository.setCameraShortcutPackage(pkg) }
    fun setAlarmShortcutPackage(pkg: String) = viewModelScope.launch { preferencesRepository.setAlarmShortcutPackage(pkg) }
    fun setSwipeUpActionPackage(pkg: String) = viewModelScope.launch { preferencesRepository.setSwipeUpActionPackage(pkg) }
    fun setSwipeDownNotifications(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setSwipeDownNotifications(enabled) }
    fun setSwipeUpGesture(action: GestureAction) = viewModelScope.launch { preferencesRepository.setSwipeUpGesture(action) }
    fun setSwipeDownGesture(action: GestureAction) = viewModelScope.launch { preferencesRepository.setSwipeDownGesture(action) }
    fun setSwipeLeftGesture(action: GestureAction) = viewModelScope.launch { preferencesRepository.setSwipeLeftGesture(action) }
    fun setSwipeRightGesture(action: GestureAction) = viewModelScope.launch { preferencesRepository.setSwipeRightGesture(action) }
    fun setDoubleTapToLock(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setDoubleTapToLock(enabled) }

    // Camera Ring & Mindful Launch Delay / In-App Time Reminder
    fun setCameraRingVisibility(visibility: CameraRingVisibility) = viewModelScope.launch {
        preferencesRepository.setCameraRingVisibility(visibility)
    }
    fun setInAppReminderActive(active: Boolean) = viewModelScope.launch { preferencesRepository.setInAppReminderActive(active) }
    fun setFloatingProgressBar(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setFloatingProgressBar(enabled) }
    fun setFloatingBarStyle(style: FloatingBarStyle) = viewModelScope.launch { preferencesRepository.setFloatingBarStyle(style) }
    fun setFloatingProgressBarAllApps(allApps: Boolean) = viewModelScope.launch { preferencesRepository.setFloatingProgressBarAllApps(allApps) }
    fun setMindfulLaunchDelayEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setMindfulLaunchDelayEnabled(enabled) }
    fun setMindfulDelaySeconds(seconds: Int) = viewModelScope.launch { preferencesRepository.setMindfulDelaySeconds(seconds) }
    fun setReminderIntervalMinutes(minutes: Int) = viewModelScope.launch { preferencesRepository.setReminderIntervalMinutes(minutes) }
    fun setDailyHeavyUseWarningMinutes(minutes: Int) = viewModelScope.launch {
        preferencesRepository.setDailyHeavyUseWarningMinutes(minutes)
    }
    fun setTimeOverAction(action: TimeOverAction) = viewModelScope.launch { preferencesRepository.setTimeOverAction(action) }
    fun setExitAndBlockMinutes(minutes: Int) = viewModelScope.launch { preferencesRepository.setExitAndBlockMinutes(minutes) }
    fun toggleMindfulMonitoredApp(packageName: String) = viewModelScope.launch {
        preferencesRepository.toggleMindfulMonitoredApp(packageName)
    }

    // Block Now & Schedules
    fun blockAppsForDuration(apps: List<AppInfo>, durationHours: Int) {
        if (apps.isEmpty()) return
        val untilMs = System.currentTimeMillis() + durationHours.toLong() * 3_600_000L
        val entries = apps.map {
            BlockedAppEntry(
                packageName = it.packageName,
                appLabel = it.label,
                blockedUntilEpochMs = untilMs,
                reason = "Block now (${LauncherUtils.formatBlockDurationLabel(durationHours)})",
            )
        }
        viewModelScope.launch {
            preferencesRepository.blockApps(entries)
            _events.tryEmit(
                LauncherEvent.ShowMessage(
                    "Blocked ${apps.size} app(s) for ${LauncherUtils.formatBlockDurationLabel(durationHours)}",
                ),
            )
        }
    }

    fun unblockApp(packageName: String) = viewModelScope.launch {
        preferencesRepository.unblockApp(packageName)
    }

    fun upsertSchedule(schedule: BlockingSchedule) = viewModelScope.launch {
        preferencesRepository.upsertSchedule(schedule)
    }

    fun toggleScheduleEnabled(scheduleId: String) = viewModelScope.launch {
        preferencesRepository.toggleScheduleEnabled(scheduleId)
    }

    fun deleteSchedule(scheduleId: String) = viewModelScope.launch {
        preferencesRepository.deleteSchedule(scheduleId)
    }

    // Short Videos / Reels Blocker
    fun setShortVideosMasterEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setShortVideosMasterEnabled(enabled) }
    fun setBlockInstagramReels(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setBlockInstagramReels(enabled) }
    fun setBlockYoutubeShorts(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setBlockYoutubeShorts(enabled) }
    fun setBlockFacebookReels(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setBlockFacebookReels(enabled) }
    fun setBlockSnapchatSpotlight(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setBlockSnapchatSpotlight(enabled) }

    // Notification Filter
    fun setNotificationFilterEnabled(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setNotificationFilterEnabled(enabled) }
    fun setNotificationOngoingSummary(enabled: Boolean) = viewModelScope.launch { preferencesRepository.setNotificationOngoingSummary(enabled) }
    fun toggleFilteredNotificationApp(packageName: String) = viewModelScope.launch {
        preferencesRepository.toggleFilteredNotificationApp(packageName)
    }

    fun clearFilteredNotifications() {
        onClearNotificationsCallback()
        _events.tryEmit(LauncherEvent.ShowMessage("Cleared filtered notifications"))
    }

    fun openFilteredNotificationApp(packageName: String) {
        appsRepository.launchPackage(packageName)
    }

    // Habit / Goal Tracker
    fun upsertHabit(habit: HabitEntry) = viewModelScope.launch { preferencesRepository.upsertHabit(habit) }
    fun toggleHabitDate(habitId: String, isoDate: String) = viewModelScope.launch { preferencesRepository.toggleHabitDate(habitId, isoDate) }
    fun setPrimaryHabit(habitId: String) = viewModelScope.launch { preferencesRepository.setPrimaryHabit(habitId) }
    fun deleteHabit(habitId: String) = viewModelScope.launch { preferencesRepository.deleteHabit(habitId) }

    // Home Widgets (including free custom width & height resize)
    fun setShowHomeWidgets(show: Boolean) = viewModelScope.launch { preferencesRepository.setShowHomeWidgets(show) }
    fun toggleBuiltInWidget(type: BuiltInWidgetType) = viewModelScope.launch { preferencesRepository.toggleBuiltInWidget(type) }
    fun setBuiltInWidgetSize(type: BuiltInWidgetType, size: WidgetSize) = viewModelScope.launch {
        preferencesRepository.setBuiltInWidgetSize(type, size)
    }
    fun setBuiltInWidgetDimensions(type: BuiltInWidgetType, widthPercent: Float, heightDp: Int) = viewModelScope.launch {
        preferencesRepository.setBuiltInWidgetDimensions(type, widthPercent, heightDp)
    }
    fun addHostedWidget(widget: HostedWidgetRecord) = viewModelScope.launch { preferencesRepository.addHostedWidget(widget) }
    fun setHostedWidgetSize(appWidgetId: Int, size: WidgetSize) = viewModelScope.launch {
        preferencesRepository.setHostedWidgetSize(appWidgetId, size)
    }
    fun setHostedWidgetDimensions(appWidgetId: Int, widthPercent: Float, heightDp: Int) = viewModelScope.launch {
        preferencesRepository.setHostedWidgetDimensions(appWidgetId, widthPercent, heightDp)
    }
    fun removeHostedWidget(appWidgetId: Int) = viewModelScope.launch { preferencesRepository.removeHostedWidget(appWidgetId) }

    fun showMessage(message: String) {
        _events.tryEmit(LauncherEvent.ShowMessage(message))
    }

    // System & Permission Intents
    fun openHomeSettings() {
        if (!appsRepository.openHomeSettings()) {
            _events.tryEmit(LauncherEvent.ShowMessage("Open system Settings → Apps → Default apps"))
        }
    }

    fun openDeviceSettings() {
        appsRepository.openDeviceSettings()
    }

    fun openWallpaperPicker() {
        if (!appsRepository.openWallpaperPicker()) {
            _events.tryEmit(LauncherEvent.ShowMessage("No wallpaper picker found"))
        }
    }

    fun openUsageAccessSettings() { appsRepository.openUsageAccessSettings() }
    fun openOverlayPermissionSettings() { appsRepository.openOverlayPermissionSettings() }
    fun openAccessibilitySettings() { appsRepository.openAccessibilitySettings() }
    fun openNotificationListenerSettings() { appsRepository.openNotificationListenerSettings() }
    fun openBatteryOptimizationSettings() { appsRepository.openBatteryOptimizationSettings() }

    fun resetPreferences() {
        viewModelScope.launch {
            preferencesRepository.resetPreferences()
            _events.tryEmit(LauncherEvent.ShowMessage("Preferences reset to defaults"))
        }
    }

    sealed interface LauncherEvent {
        data class ShowMessage(val message: String) : LauncherEvent
    }

    class Factory(
        private val appsRepository: AppsRepository,
        private val preferencesRepository: PreferencesRepository,
        private val usageStatsRepository: UsageStatsRepository? = null,
        private val filteredNotificationsFlow: Flow<List<FilteredNotificationItem>> = flowOf(emptyList()),
        private val onClearNotificationsCallback: () -> Unit = {},
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LauncherViewModel(
                appsRepository = appsRepository,
                preferencesRepository = preferencesRepository,
                usageStatsRepository = usageStatsRepository,
                filteredNotificationsFlow = filteredNotificationsFlow,
                onClearNotificationsCallback = onClearNotificationsCallback,
            ) as T
        }
    }
}
