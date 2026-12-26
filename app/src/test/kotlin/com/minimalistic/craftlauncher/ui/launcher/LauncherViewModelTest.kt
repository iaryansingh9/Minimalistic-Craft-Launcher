package com.minimalistic.craftlauncher.ui.launcher

import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.BlockingSchedule
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.DateFormatStyle
import com.minimalistic.craftlauncher.data.model.FontFamilyOption
import com.minimalistic.craftlauncher.data.model.FontSizeScale
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.model.TimeOverAction
import com.minimalistic.craftlauncher.data.repository.AppsRepository
import com.minimalistic.craftlauncher.data.repository.PreferencesRepository
import com.minimalistic.craftlauncher.service.WellbeingRuntimeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class LauncherViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun init_firstLaunchOpensOnboardingAndCompletesCleanly() = runTest {
        val appsRepo = FakeAppsRepository(
            initialApps = listOf(app("Browser", "com.browser"), app("Camera", "com.camera")),
        )
        val prefsRepo = FakePreferencesRepository(
            LauncherPreferences(
                onboardingCompleted = false,
                pinnedPackages = listOf("com.camera", "com.removed"),
            ),
        )

        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        assertEquals(LauncherSubScreen.ONBOARDING, viewModel.uiState.value.activeSubScreen)
        assertEquals(listOf("com.camera"), viewModel.uiState.value.pinnedApps.map { it.packageName })

        viewModel.completeOnboarding()
        assertNull(viewModel.uiState.value.activeSubScreen)
        assertTrue(viewModel.uiState.value.preferences.onboardingCompleted)
    }

    @Test
    fun mindfulDelayAndBlockNow_interceptAppLaunches() = runTest {
        val instagram = app("Instagram", "com.instagram.android")
        val notes = app("Notes", "com.notes")
        WellbeingRuntimeState.clearApproval(instagram.packageName)

        val appsRepo = FakeAppsRepository(initialApps = listOf(instagram, notes))
        val prefsRepo = FakePreferencesRepository(LauncherPreferences(onboardingCompleted = true))
        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        // Monitored app triggers Mindful Launch Delay modal instead of launching immediately
        viewModel.launchApp(instagram)
        assertEquals(instagram, viewModel.uiState.value.mindfulPromptApp)
        assertNull(appsRepo.lastLaunchedPackage)

        // Proceeding launches app cleanly
        viewModel.proceedAfterMindfulDelay(instagram)
        assertNull(viewModel.uiState.value.mindfulPromptApp)
        assertEquals(instagram.packageName, appsRepo.lastLaunchedPackage)

        // Blocking app triggers "Ouch!" intercept instead of launching
        viewModel.blockAppsForDuration(listOf(notes), durationHours = 24)
        appsRepo.lastLaunchedPackage = null
        viewModel.launchApp(notes)
        assertNotNull(viewModel.uiState.value.blockedIntercept)
        assertNull(appsRepo.lastLaunchedPackage)

        viewModel.dismissBlockedIntercept()
        assertNull(viewModel.uiState.value.blockedIntercept)

        viewModel.unblockApp(notes.packageName)
        viewModel.launchApp(notes)
        assertEquals(notes.packageName, appsRepo.lastLaunchedPackage)
    }

    @Test
    fun hiddenApps_excludedFromDrawer_andDisplayPreferencesPersist() = runTest {
        val appsRepo = FakeAppsRepository(
            initialApps = listOf(
                app("Browser", "com.browser"),
                app("Camera", "com.camera"),
                app("Notes", "com.notes"),
            ),
        )
        val prefsRepo = FakePreferencesRepository(LauncherPreferences(onboardingCompleted = true))
        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.toggleHiddenApp("com.browser")
        assertEquals(
            listOf("Camera", "Notes"),
            viewModel.uiState.value.visibleDrawerApps.map { it.label },
        )

        viewModel.onSearchQueryChange("cam")
        assertEquals(listOf("Camera"), viewModel.uiState.value.filteredApps.map { it.label })
        viewModel.clearSearch()

        viewModel.setMonochromeMode(true)
        viewModel.setThemeMode(ThemeMode.OLED_BLACK)
        viewModel.setFontSizeScale(FontSizeScale.LARGE)
        viewModel.setFontFamily(FontFamilyOption.MONOSPACE)
        viewModel.setDateFormat(DateFormatStyle.FULL_ORDINAL)
        viewModel.setClockFormat(ClockFormat.H24)
        viewModel.setTimeOverAction(TimeOverAction.EXIT_AND_BLOCK)
        viewModel.setExitAndBlockMinutes(30)
        viewModel.setShortVideosMasterEnabled(true)
        viewModel.setBlockYoutubeShorts(true)
        viewModel.setBlockInstagramReels(true)
        viewModel.setNotificationFilterEnabled(true)
        viewModel.toggleFilteredNotificationApp("com.instagram.android")

        val prefs = viewModel.uiState.value.preferences
        assertTrue(prefs.monochromeMode)
        assertEquals(ThemeMode.OLED_BLACK, prefs.themeMode)
        assertEquals(FontSizeScale.LARGE, prefs.fontSizeScale)
        assertEquals(FontFamilyOption.MONOSPACE, prefs.fontFamily)
        assertEquals(TimeOverAction.EXIT_AND_BLOCK, prefs.timeOverAction)
        assertEquals(30, prefs.exitAndBlockMinutes)
        assertTrue(prefs.notificationFilterEnabled)
        assertTrue("com.instagram.android" in prefs.filteredNotificationPackages)
    }

    @Test
    fun schedulesAndSystemAppUninstallRules_workAsExpected() = runTest {
        val userApp = app("Notes", "com.notes", canUninstall = true)
        val systemApp = app("Settings", "com.android.settings", isSystem = true, canUninstall = false)
        val appsRepo = FakeAppsRepository(initialApps = listOf(userApp, systemApp))
        val prefsRepo = FakePreferencesRepository(LauncherPreferences(onboardingCompleted = true))
        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val customSchedule = BlockingSchedule(
            id = "deep_work",
            name = "Deep work",
            startMinutesOfDay = 9 * 60,
            endMinutesOfDay = 12 * 60,
            daysOfWeek = setOf(1, 2, 3, 4, 5),
            packageNames = setOf("com.notes"),
            enabled = true,
        )
        viewModel.upsertSchedule(customSchedule)
        assertTrue(viewModel.uiState.value.preferences.blockingSchedules.any { it.id == "deep_work" })

        viewModel.toggleScheduleEnabled("deep_work")
        assertFalse(
            viewModel.uiState.value.preferences.blockingSchedules
                .first { it.id == "deep_work" }
                .enabled,
        )

        viewModel.deleteSchedule("deep_work")
        assertFalse(viewModel.uiState.value.preferences.blockingSchedules.any { it.id == "deep_work" })

        viewModel.requestUninstall(systemApp)
        assertNull(appsRepo.lastUninstalledPackage)

        viewModel.requestUninstall(userApp)
        assertEquals("com.notes", appsRepo.lastUninstalledPackage)
    }

    private fun app(
        label: String,
        packageName: String,
        isSystem: Boolean = false,
        canUninstall: Boolean = true,
    ) = AppInfo(
        label = label,
        packageName = packageName,
        activityName = "$packageName.MainActivity",
        isSystemApp = isSystem,
        canUninstall = canUninstall,
    )
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakeAppsRepository(
    initialApps: List<AppInfo>,
) : AppsRepository {
    private var apps = initialApps
    private val packageChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 4)

    var lastLaunchedPackage: String? = null
    var lastUninstalledPackage: String? = null

    override suspend fun getInstalledApps(): List<AppInfo> = apps
    override fun observePackageChanges(): Flow<Unit> = packageChanges

    override fun launchApp(app: AppInfo): Boolean {
        lastLaunchedPackage = app.packageName
        return true
    }

    override fun launchPackage(packageName: String): Boolean {
        lastLaunchedPackage = packageName
        return true
    }

    override fun openAppInfo(packageName: String): Boolean = true
    override fun requestUninstall(packageName: String): Boolean {
        lastUninstalledPackage = packageName
        return true
    }

    override fun isDefaultLauncher(): Boolean = false
    override fun openHomeSettings(): Boolean = true
    override fun openWallpaperPicker(): Boolean = true
    override fun openClockApp(customPackage: String?): Boolean = true
    override fun openCalendarApp(): Boolean = true
    override fun openDialerApp(customPackage: String?): Boolean = true
    override fun openCameraApp(customPackage: String?): Boolean = true
    override fun expandNotificationsPanel(): Boolean = true
    override fun openDeviceSettings(): Boolean = true
    override fun openUsageAccessSettings(): Boolean = true
    override fun openOverlayPermissionSettings(): Boolean = true
    override fun openAccessibilitySettings(): Boolean = true
    override fun openNotificationListenerSettings(): Boolean = true
    override fun openBatteryOptimizationSettings(): Boolean = true
}

private class FakePreferencesRepository(
    initial: LauncherPreferences = LauncherPreferences(),
) : PreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<LauncherPreferences> = state

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        state.value = state.value.copy(onboardingCompleted = completed)
    }

    override suspend fun togglePinApp(packageName: String) {
        val current = state.value.pinnedPackages.toMutableList()
        if (current.contains(packageName)) current.remove(packageName) else current.add(packageName)
        state.value = state.value.copy(pinnedPackages = current)
    }

    override suspend fun removePinnedApp(packageName: String) {
        state.value = state.value.copy(
            pinnedPackages = state.value.pinnedPackages.filterNot { it == packageName },
        )
    }

    override suspend fun pruneMissingPackages(installedPackageNames: Set<String>) {
        state.value = state.value.copy(
            pinnedPackages = state.value.pinnedPackages.filter { it in installedPackageNames },
        )
    }

    override suspend fun toggleHiddenApp(packageName: String) {
        val updated = state.value.hiddenPackages.toMutableSet()
        if (!updated.add(packageName)) updated.remove(packageName)
        state.value = state.value.copy(hiddenPackages = updated)
    }

    override suspend fun setGridColumns(columns: Int) {
        state.value = state.value.copy(gridColumns = columns.coerceIn(3, 5))
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        state.value = state.value.copy(themeMode = themeMode)
    }

    override suspend fun setMonochromeMode(enabled: Boolean) {
        state.value = state.value.copy(monochromeMode = enabled)
    }

    override suspend fun setFontSizeScale(scale: FontSizeScale) {
        state.value = state.value.copy(fontSizeScale = scale)
    }

    override suspend fun setFontFamily(fontFamily: FontFamilyOption) {
        state.value = state.value.copy(fontFamily = fontFamily)
    }

    override suspend fun setClockFormat(clockFormat: ClockFormat) {
        state.value = state.value.copy(clockFormat = clockFormat)
    }

    override suspend fun setDateFormat(dateFormat: DateFormatStyle) {
        state.value = state.value.copy(dateFormat = dateFormat)
    }

    override suspend fun setShowDockLabels(show: Boolean) {
        state.value = state.value.copy(showDockLabels = show)
    }

    override suspend fun setAutoFocusSearch(autoFocus: Boolean) {
        state.value = state.value.copy(autoFocusSearch = autoFocus)
    }

    override suspend fun setShowChargingAnimation(show: Boolean) {
        state.value = state.value.copy(showChargingAnimation = show)
    }

    override suspend fun setMatchingLockScreenBackground(enabled: Boolean) {
        state.value = state.value.copy(matchingLockScreenBackground = enabled)
    }

    override suspend fun setPhoneShortcutPackage(packageName: String) {
        state.value = state.value.copy(phoneShortcutPackage = packageName)
    }

    override suspend fun setCameraShortcutPackage(packageName: String) {
        state.value = state.value.copy(cameraShortcutPackage = packageName)
    }

    override suspend fun setAlarmShortcutPackage(packageName: String) {
        state.value = state.value.copy(alarmShortcutPackage = packageName)
    }

    override suspend fun setSwipeUpActionPackage(packageName: String) {
        state.value = state.value.copy(swipeUpActionPackage = packageName)
    }

    override suspend fun setSwipeDownNotifications(enabled: Boolean) {
        state.value = state.value.copy(swipeDownNotifications = enabled)
    }

    override suspend fun setDoubleTapToLock(enabled: Boolean) {
        state.value = state.value.copy(doubleTapToLock = enabled)
    }

    override suspend fun setInAppReminderActive(active: Boolean) {
        state.value = state.value.copy(inAppReminderActive = active)
    }

    override suspend fun setFloatingProgressBar(enabled: Boolean) {
        state.value = state.value.copy(floatingProgressBar = enabled)
    }

    override suspend fun setMindfulLaunchDelayEnabled(enabled: Boolean) {
        state.value = state.value.copy(mindfulLaunchDelayEnabled = enabled)
    }

    override suspend fun setMindfulDelaySeconds(seconds: Int) {
        state.value = state.value.copy(mindfulDelaySeconds = seconds)
    }

    override suspend fun setReminderIntervalMinutes(minutes: Int) {
        state.value = state.value.copy(reminderIntervalMinutes = minutes)
    }

    override suspend fun setTimeOverAction(action: TimeOverAction) {
        state.value = state.value.copy(timeOverAction = action)
    }

    override suspend fun setExitAndBlockMinutes(minutes: Int) {
        state.value = state.value.copy(exitAndBlockMinutes = minutes)
    }

    override suspend fun toggleMindfulMonitoredApp(packageName: String) {
        val updated = state.value.mindfulMonitoredPackages.toMutableSet()
        if (!updated.add(packageName)) updated.remove(packageName)
        state.value = state.value.copy(mindfulMonitoredPackages = updated)
    }

    override suspend fun blockApps(entries: List<BlockedAppEntry>) {
        val map = state.value.blockedApps.associateBy { it.packageName }.toMutableMap()
        entries.forEach { map[it.packageName] = it }
        state.value = state.value.copy(blockedApps = map.values.toList())
    }

    override suspend fun unblockApp(packageName: String) {
        state.value = state.value.copy(
            blockedApps = state.value.blockedApps.filterNot { it.packageName == packageName },
        )
    }

    override suspend fun pruneExpiredBlocks(nowEpochMs: Long) {
        state.value = state.value.copy(
            blockedApps = state.value.blockedApps.filter { it.isActiveAt(nowEpochMs) },
        )
    }

    override suspend fun upsertSchedule(schedule: BlockingSchedule) {
        val list = state.value.blockingSchedules.toMutableList()
        val idx = list.indexOfFirst { it.id == schedule.id }
        if (idx >= 0) list[idx] = schedule else list.add(schedule)
        state.value = state.value.copy(blockingSchedules = list)
    }

    override suspend fun toggleScheduleEnabled(scheduleId: String) {
        state.value = state.value.copy(
            blockingSchedules = state.value.blockingSchedules.map {
                if (it.id == scheduleId) it.copy(enabled = !it.enabled) else it
            },
        )
    }

    override suspend fun deleteSchedule(scheduleId: String) {
        state.value = state.value.copy(
            blockingSchedules = state.value.blockingSchedules.filterNot { it.id == scheduleId },
        )
    }

    override suspend fun setShortVideosMasterEnabled(enabled: Boolean) {
        state.value = state.value.copy(shortVideosMasterEnabled = enabled)
    }

    override suspend fun setBlockInstagramReels(enabled: Boolean) {
        state.value = state.value.copy(blockInstagramReels = enabled)
    }

    override suspend fun setBlockYoutubeShorts(enabled: Boolean) {
        state.value = state.value.copy(blockYoutubeShorts = enabled)
    }

    override suspend fun setBlockFacebookReels(enabled: Boolean) {
        state.value = state.value.copy(blockFacebookReels = enabled)
    }

    override suspend fun setBlockSnapchatSpotlight(enabled: Boolean) {
        state.value = state.value.copy(blockSnapchatSpotlight = enabled)
    }

    override suspend fun setNotificationFilterEnabled(enabled: Boolean) {
        state.value = state.value.copy(notificationFilterEnabled = enabled)
    }

    override suspend fun setNotificationOngoingSummary(enabled: Boolean) {
        state.value = state.value.copy(notificationOngoingSummary = enabled)
    }

    override suspend fun toggleFilteredNotificationApp(packageName: String) {
        val updated = state.value.filteredNotificationPackages.toMutableSet()
        if (!updated.add(packageName)) updated.remove(packageName)
        state.value = state.value.copy(filteredNotificationPackages = updated)
    }

    override suspend fun resetPreferences() {
        state.value = LauncherPreferences()
    }
}
