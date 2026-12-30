package com.minimalistic.craftlauncher.ui.launcher

import com.minimalistic.craftlauncher.data.model.AppFolderRecord
import com.minimalistic.craftlauncher.data.model.AppIconOverride
import com.minimalistic.craftlauncher.data.model.AppInfo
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
import com.minimalistic.craftlauncher.data.model.DeviceFileMatch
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
import kotlinx.coroutines.test.advanceUntilIdle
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
        viewModel.setClockStyle(ClockStyle.STACKED_BOLD)
        viewModel.setHomeRingMode(HomeRingMode.DAY_REMAINING)
        viewModel.setDateFormat(DateFormatStyle.FULL_ORDINAL)
        viewModel.setClockFormat(ClockFormat.H24)
        viewModel.setFloatingProgressBarAllApps(true)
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
        assertEquals(ClockStyle.STACKED_BOLD, prefs.clockStyle)
        assertEquals(HomeRingMode.DAY_REMAINING, prefs.homeRingMode)
        assertEquals(TimeOverAction.EXIT_AND_BLOCK, prefs.timeOverAction)
        assertEquals(30, prefs.exitAndBlockMinutes)
        assertTrue(prefs.floatingProgressBarAllApps)
        assertTrue(prefs.notificationFilterEnabled)
        assertTrue("com.instagram.android" in prefs.filteredNotificationPackages)
    }

    @Test
    fun gestures_habitCountdown_widgets_andBackStackWorkCleanly() = runTest {
        val notes = app("Notes", "com.notes")
        val appsRepo = FakeAppsRepository(initialApps = listOf(notes))
        val prefsRepo = FakePreferencesRepository(LauncherPreferences(onboardingCompleted = true))
        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        // Default: Swipe Up opens Drawer (not side swipe!) & Side Swipes do nothing
        viewModel.onSwipeLeftGesture()
        assertFalse(viewModel.uiState.value.isDrawerOpen)
        viewModel.onSwipeRightGesture()
        assertFalse(viewModel.uiState.value.isDrawerOpen)

        viewModel.onSwipeUpGesture()
        assertTrue(viewModel.uiState.value.isDrawerOpen)
        viewModel.closeDrawer()
        assertFalse(viewModel.uiState.value.isDrawerOpen)

        // Customizing Swipe Left -> Notifications, Swipe Right -> Launch Notes, and Widgets panel
        viewModel.setSwipeLeftGesture(GestureAction.expandNotifications())
        viewModel.setSwipeRightGesture(GestureAction.launchApp(notes.packageName))
        viewModel.onSwipeLeftGesture()
        assertTrue(appsRepo.notificationsExpanded)
        viewModel.onSwipeRightGesture()
        assertEquals(notes.packageName, appsRepo.lastLaunchedPackage)

        // Subscreen Backstack
        viewModel.openSettings()
        viewModel.openSubScreen(LauncherSubScreen.HABIT_TRACKER)
        assertEquals(LauncherSubScreen.HABIT_TRACKER, viewModel.uiState.value.activeSubScreen)
        viewModel.navigateBackFromSubScreen()
        assertEquals(LauncherSubScreen.SETTINGS, viewModel.uiState.value.activeSubScreen)
        viewModel.closeSettings()

        // Habit Countdown Check-in & Goal Days Remaining
        viewModel.completePrimaryHabitToday()
        val primary = viewModel.uiState.value.preferences.habits.first { it.isPrimary }
        assertEquals(1, primary.completedCount)
        assertEquals(29, primary.remainingDays())

        // Built-in Widgets toggle
        viewModel.toggleBuiltInWidget(BuiltInWidgetType.HABIT_COUNTDOWN)
        assertTrue(BuiltInWidgetType.HABIT_COUNTDOWN in viewModel.uiState.value.preferences.enabledBuiltInWidgets)
    }

    @Test
    fun v22Features_drawerIconsMultiRingsSnakeChargingThemeWallpaperAndWidgetResizeWork() = runTest {
        val appsRepo = FakeAppsRepository(initialApps = listOf(app("Browser", "com.browser")))
        val prefsRepo = FakePreferencesRepository(LauncherPreferences(onboardingCompleted = true))
        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        // Toggle drawer app icons + monochrome
        viewModel.setShowDrawerAppIcons(true)
        assertTrue(viewModel.uiState.value.preferences.showDrawerAppIcons)

        // Enable all 3 concentric rings & Home dot matrix simultaneously + Snake charging animation
        viewModel.setShowBatteryRing(true)
        viewModel.setShowDayRemainingRing(true)
        viewModel.setShowGoalRing(true)
        viewModel.setShowHomeGoalDots(true)
        viewModel.setChargingAnimationStyle(ChargingAnimationStyle.CLEAN_ORBIT)

        // Custom color theme + wallpaper + glass effect + heavy use warning threshold
        viewModel.setCustomThemeColors(0xFF0D1B14L, 0xFFB8E2C8L)
        viewModel.setCustomWallpaperPath("/tmp/custom_4k.jpg")
        viewModel.setGlassEffectEnabled(true)
        viewModel.setDailyHeavyUseWarningMinutes(60)

        // Resizable craft widgets + hosted Android widget resize
        viewModel.setBuiltInWidgetSize(BuiltInWidgetType.SCREEN_TIME_PULSE, WidgetSize.LARGE)
        viewModel.addHostedWidget(
            HostedWidgetRecord(
                appWidgetId = 77,
                providerPackage = "com.notes",
                providerClass = "com.notes.Widget",
                label = "Quick Notes",
                size = WidgetSize.MEDIUM,
            ),
        )
        viewModel.setHostedWidgetSize(77, WidgetSize.COMPACT)

        val prefs = viewModel.uiState.value.preferences
        assertTrue(prefs.showBatteryRing)
        assertTrue(prefs.showDayRemainingRing)
        assertTrue(prefs.showGoalRing)
        assertTrue(prefs.showHomeGoalDots)
        assertEquals(ChargingAnimationStyle.CLEAN_ORBIT, prefs.chargingAnimationStyle)
        assertEquals(ThemeMode.CUSTOM, prefs.themeMode)
        assertEquals(0xFF0D1B14L, prefs.customBgColorArgb)
        assertEquals(0xFFB8E2C8L, prefs.customAccentColorArgb)
        assertEquals("/tmp/custom_4k.jpg", prefs.customWallpaperPath)
        assertTrue(prefs.glassEffectEnabled)
        assertEquals(60, prefs.dailyHeavyUseWarningMinutes)
        assertEquals(WidgetSize.LARGE, prefs.builtInWidgetSizes[BuiltInWidgetType.SCREEN_TIME_PULSE])
        assertEquals(WidgetSize.COMPACT, prefs.hostedWidgets.first { it.appWidgetId == 77 }.size)
    }

    @Test
    fun v23Features_defaultsAndCustomControlsWorkCleanly() = runTest {
        val appsRepo = FakeAppsRepository(initialApps = listOf(app("Instagram", "com.instagram.android")))
        val prefsRepo = FakePreferencesRepository(LauncherPreferences(onboardingCompleted = true))
        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        // Verify v2.5.0 safe & signature defaults
        val defaults = viewModel.uiState.value.preferences
        assertEquals(FontFamilyOption.SANS_SERIF, defaults.fontFamily)
        assertEquals(ThemeMode.AURORA_DARK, defaults.themeMode)
        assertEquals(WallpaperPreset.AURORA_DARK, defaults.wallpaperPreset)
        assertFalse(defaults.floatingProgressBarAllApps)
        assertEquals(CameraRingVisibility.HIDDEN, defaults.cameraRingVisibility)
        assertEquals(ClockRingShape.CIRCLE, defaults.clockRingShape)
        assertEquals(DrawerLayoutMode.CLASSIC_TEXT_LIST, defaults.drawerLayoutMode)
        assertEquals(FloatingBarStyle.SLIM_EDGE_LINE, defaults.floatingBarStyle)

        // Exercise v2.3.0 customizations
        viewModel.setWallpaperPreset(WallpaperPreset.AURORA_LIGHT)
        viewModel.setThemeMode(ThemeMode.AURORA_LIGHT)
        viewModel.setLiveWallpaperEnabled(false)
        viewModel.setGlassBlurIntensity(0.82f)
        viewModel.setClockRingShape(ClockRingShape.HORIZONTAL_CAPSULE)
        viewModel.setHomeRingMode(HomeRingMode.DAY_NIGHT_CYCLE)
        viewModel.setCameraRingVisibility(CameraRingVisibility.ALWAYS)
        viewModel.setFloatingBarStyle(FloatingBarStyle.HORIZON_FADE)
        viewModel.setDrawerLayoutMode(DrawerLayoutMode.GRID_COLUMNS)
        viewModel.setGridColumns(4)
        viewModel.setDrawerIconSizeDp(42)
        viewModel.setShowDrawerRecentApps(false)
        viewModel.setShowDrawerFavoriteApps(true)
        viewModel.setBuiltInWidgetDimensions(BuiltInWidgetType.HABIT_COUNTDOWN, 0.78f, 224)

        val updated = viewModel.uiState.value.preferences
        assertEquals(WallpaperPreset.AURORA_LIGHT, updated.wallpaperPreset)
        assertEquals(ThemeMode.AURORA_LIGHT, updated.themeMode)
        assertFalse(updated.liveWallpaperEnabled)
        assertEquals(0.82f, updated.glassBlurIntensity)
        assertEquals(ClockRingShape.HORIZONTAL_CAPSULE, updated.clockRingShape)
        assertEquals(HomeRingMode.DAY_NIGHT_CYCLE, updated.homeRingMode)
        assertEquals(CameraRingVisibility.ALWAYS, updated.cameraRingVisibility)
        assertEquals(FloatingBarStyle.HORIZON_FADE, updated.floatingBarStyle)
        assertEquals(DrawerLayoutMode.GRID_COLUMNS, updated.drawerLayoutMode)
        assertEquals(4, updated.gridColumns)
        assertEquals(42, updated.drawerIconSizeDp)
        assertFalse(updated.showDrawerRecentApps)
        assertTrue(updated.showDrawerFavoriteApps)
        assertEquals(0.78f, updated.builtInWidgetWidths[BuiltInWidgetType.HABIT_COUNTDOWN])
        assertEquals(224, updated.builtInWidgetHeights[BuiltInWidgetType.HABIT_COUNTDOWN])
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

    @Test
    fun v240Features_renamesFoldersAppLockSearchIconsAndPunchHoleWorkCleanly() = runTest {
        val mail = app("Gmail", "com.mail")
        val cam = app("Camera", "com.cam")
        val appsRepo = FakeAppsRepository(initialApps = listOf(mail, cam))
        val prefsRepo = FakePreferencesRepository(LauncherPreferences(onboardingCompleted = true))
        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        // Rename & revert app
        viewModel.setAppRename("com.mail", "Inbox Zero")
        assertEquals("Inbox Zero", viewModel.uiState.value.visibleDrawerApps.first { it.packageName == "com.mail" }.label)
        viewModel.setAppRename("com.mail", null)
        assertEquals("Gmail", viewModel.uiState.value.visibleDrawerApps.first { it.packageName == "com.mail" }.label)

        // Folders + Folder styles
        viewModel.upsertFolder(AppFolderRecord("f1", "Comm", listOf("com.mail")))
        viewModel.setFolderPlacement(FolderDrawerPlacement.SORTED_WITH_APPS)
        viewModel.setFolderIconStyle(FolderIconStyle.OUTLINE_FOLDER)
        viewModel.setFolderOpenStyle(FolderOpenStyle.EXPANDED_CARD)
        assertEquals(1, viewModel.uiState.value.activeFolders.size)

        // App Lock + PIN verification
        viewModel.setAppLockPin("1234")
        viewModel.toggleLockedApp("com.mail")
        viewModel.launchApp(mail)
        assertEquals("com.mail", viewModel.uiState.value.pendingLockedApp?.packageName)
        assertNull(appsRepo.lastLaunchedPackage)
        assertFalse(viewModel.verifyAppLockPin("9999"))
        assertTrue(viewModel.verifyAppLockPin("1234"))
        assertNull(viewModel.uiState.value.pendingLockedApp)
        assertEquals("com.mail", appsRepo.lastLaunchedPackage)

        viewModel.setHideLockedAppsInDrawer(true)
        assertFalse(viewModel.uiState.value.visibleDrawerApps.any { it.packageName == "com.mail" })

        // Appearance, Clock, Search, Punch-Hole, Alphabet Rail & Badges
        viewModel.setIconPackMode(IconPackMode.FORCE_OUTLINE)
        viewModel.setForceOutlineIcons(true)
        viewModel.setClockStyle(ClockStyle.OUTLINE_BOLD)
        viewModel.setClockWeight(ClockWeightOption.BOLD)
        viewModel.setClockHidden(false)
        viewModel.setClockPosition(0.12f, -0.08f)
        viewModel.setHomeFontSizeMultiplier(1.15f)
        viewModel.setDrawerFontSizeMultiplier(0.95f)
        viewModel.setHideStatusBarOnHome(true)
        viewModel.setHideNavBarOnHome(true)
        viewModel.setSearchBarMode(SearchBarMode.ASK_GEMINI)
        viewModel.setSearchEngine(SearchEngine.BRAVE)
        viewModel.setHomeSearchPlacement(HomeSearchPlacement.BOTTOM_REPLACE_APPS)
        viewModel.setDrawerSearchPlacement(DrawerSearchPlacement.BOTTOM)
        viewModel.setCameraRingAlignment(12, -4, 1.35f)
        viewModel.setUnifyDetailsIntoPunchHoleWhenBarOff(true)
        viewModel.setAlphabetRailBothSides(true)
        viewModel.setShowAlphabetBarOnHome(true)
        viewModel.setAlphabetBarPosition(0.72f)
        viewModel.setQuickButtonAction(QuickButtonAction.WIDGETS_DRAWER)
        viewModel.setDrawerLayoutMode(DrawerLayoutMode.OPEN_AZ_SECTIONS)
        viewModel.openWidgetsDrawer(focusSearch = true)

        val p = viewModel.uiState.value.preferences
        assertEquals(IconPackMode.FORCE_OUTLINE, p.iconPackMode)
        assertTrue(p.forceOutlineIcons)
        assertEquals(ClockStyle.OUTLINE_BOLD, p.clockStyle)
        assertEquals(0.12f, p.clockOffsetXFraction, 0.01f)
        assertEquals(SearchBarMode.ASK_GEMINI, p.searchBarMode)
        assertEquals(SearchEngine.BRAVE, p.searchEngine)
        assertEquals(HomeSearchPlacement.BOTTOM_REPLACE_APPS, p.homeSearchPlacement)
        assertEquals(DrawerSearchPlacement.BOTTOM, p.drawerSearchPlacement)
        assertEquals(12, p.cameraRingOffsetX)
        assertEquals(-4, p.cameraRingOffsetY)
        assertEquals(1.35f, p.cameraRingScale, 0.01f)
        assertTrue(p.alphabetRailBothSides)
        assertTrue(p.showAlphabetBarOnHome)
        assertEquals(0.72f, p.alphabetBarPosition, 0.01f)
        assertTrue(viewModel.uiState.value.isWidgetsDrawerOpen)
    }

    @Test
    fun unifiedSearch_findsFilesAndFoldersOpensFolderBrowserAndLaunchesTopMatch() = runTest {
        val samplePdf = DeviceFileMatch(
            id = "pdf1",
            displayName = "Invoice_2026.pdf",
            relativePath = "Download",
            contentUri = "content://media/external/file/99",
            mimeType = "application/pdf",
            isDirectory = false,
            filePath = "/storage/emulated/0/Download/Invoice_2026.pdf",
            sizeBytes = 2048L,
        )
        val sampleFolder = DeviceFileMatch(
            id = "dir1",
            displayName = "Invoices",
            relativePath = "Download/Invoices",
            contentUri = "file:///storage/emulated/0/Download/Invoices",
            mimeType = "vnd.android.document/directory",
            isDirectory = true,
            filePath = "/storage/emulated/0/Download/Invoices",
        )
        val nestedPhoto = DeviceFileMatch(
            id = "img1",
            displayName = "Receipt_Photo.jpg",
            relativePath = "Download/Invoices",
            contentUri = "file:///storage/emulated/0/Download/Invoices/Receipt_Photo.jpg",
            mimeType = "image/jpeg",
            filePath = "/storage/emulated/0/Download/Invoices/Receipt_Photo.jpg",
        )

        val appsRepo = FakeAppsRepository(
            initialApps = listOf(app("Calculator", "com.calc")),
            localFiles = listOf(samplePdf, sampleFolder),
            folderChildren = listOf(nestedPhoto),
        )
        val prefsRepo = FakePreferencesRepository(LauncherPreferences(onboardingCompleted = true))
        val viewModel = LauncherViewModel(appsRepo, prefsRepo)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onSearchQueryChange("invoice")
        advanceUntilIdle()

        assertEquals(2, viewModel.uiState.value.fileSearchResults.size)
        assertTrue(viewModel.uiState.value.fileSearchResults.any { it.isDirectory && it.displayName == "Invoices" })

        // Launching top search match when no app matches opens the matched PDF directly
        viewModel.launchTopSearchMatch()
        assertEquals("Invoice_2026.pdf", appsRepo.lastOpenedFile?.displayName)

        // Clicking a matched folder opens the in-app FolderBrowser with its nested items
        viewModel.openLocalFile(sampleFolder)
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.folderBrowser)
        assertEquals("Invoices", viewModel.uiState.value.folderBrowser?.folder?.displayName)
        assertEquals("Receipt_Photo.jpg", viewModel.uiState.value.folderBrowser?.children?.firstOrNull()?.displayName)

        viewModel.openFolderInSystemFiles(sampleFolder)
        assertEquals("Invoices", appsRepo.lastOpenedExternalFolder?.displayName)

        viewModel.dismissFolderBrowser()
        assertNull(viewModel.uiState.value.folderBrowser)

        viewModel.openAllFilesAccessSettings()
        assertTrue(appsRepo.allFilesSettingsOpened)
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
    private val localFiles: List<DeviceFileMatch> = emptyList(),
    private val folderChildren: List<DeviceFileMatch> = emptyList(),
) : AppsRepository {
    private var apps = initialApps
    private val packageChanges = MutableSharedFlow<Unit>(extraBufferCapacity = 4)

    var lastLaunchedPackage: String? = null
    var lastUninstalledPackage: String? = null
    var notificationsExpanded: Boolean = false
    var lastOpenedFile: DeviceFileMatch? = null
    var lastOpenedExternalFolder: DeviceFileMatch? = null
    var allFilesSettingsOpened: Boolean = false

    override suspend fun getInstalledApps(): List<AppInfo> = apps
    override fun observePackageChanges(): Flow<Unit> = packageChanges

    override fun hasAllFilesAccess(): Boolean = true
    override fun hasFilesPermission(): Boolean = true
    override fun openAllFilesAccessSettings(): Boolean {
        allFilesSettingsOpened = true
        return true
    }

    override suspend fun searchLocalFiles(query: String, limit: Int): List<DeviceFileMatch> {
        val q = query.trim().lowercase()
        return localFiles.filter { it.displayName.lowercase().contains(q) }.take(limit)
    }

    override suspend fun listLocalFolderChildren(folder: DeviceFileMatch): List<DeviceFileMatch> = folderChildren

    override fun openLocalFile(file: DeviceFileMatch): Boolean {
        lastOpenedFile = file
        return true
    }

    override fun openFolderInSystemFiles(folder: DeviceFileMatch): Boolean {
        lastOpenedExternalFolder = folder
        return true
    }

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
    override fun expandNotificationsPanel(): Boolean {
        notificationsExpanded = true
        return true
    }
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

    override suspend fun setCustomThemeColors(bgColorArgb: Long, accentColorArgb: Long) {
        state.value = state.value.copy(
            themeMode = ThemeMode.CUSTOM,
            customBgColorArgb = bgColorArgb,
            customAccentColorArgb = accentColorArgb,
        )
    }

    override suspend fun setCustomWallpaperPath(path: String?) {
        state.value = state.value.copy(customWallpaperPath = path)
    }

    override suspend fun setGlassEffectEnabled(enabled: Boolean) {
        state.value = state.value.copy(glassEffectEnabled = enabled)
    }

    override suspend fun setMonochromeMode(enabled: Boolean) {
        state.value = state.value.copy(monochromeMode = enabled)
    }

    override suspend fun setShowDrawerAppIcons(show: Boolean) {
        state.value = state.value.copy(showDrawerAppIcons = show)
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

    override suspend fun setClockStyle(clockStyle: ClockStyle) {
        state.value = state.value.copy(clockStyle = clockStyle)
    }

    override suspend fun setHomeRingMode(mode: HomeRingMode) {
        state.value = state.value.copy(homeRingMode = mode)
    }

    override suspend fun setShowBatteryRing(show: Boolean) {
        state.value = state.value.copy(showBatteryRing = show)
    }

    override suspend fun setShowDayRemainingRing(show: Boolean) {
        state.value = state.value.copy(showDayRemainingRing = show)
    }

    override suspend fun setShowGoalRing(show: Boolean) {
        state.value = state.value.copy(showGoalRing = show)
    }

    override suspend fun setShowHomeGoalDots(show: Boolean) {
        state.value = state.value.copy(showHomeGoalDots = show)
    }

    override suspend fun setChargingAnimationStyle(style: ChargingAnimationStyle) {
        state.value = state.value.copy(chargingAnimationStyle = style)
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

    override suspend fun setSwipeUpGesture(action: GestureAction) {
        state.value = state.value.copy(swipeUpGesture = action)
    }

    override suspend fun setSwipeDownGesture(action: GestureAction) {
        state.value = state.value.copy(swipeDownGesture = action)
    }

    override suspend fun setSwipeLeftGesture(action: GestureAction) {
        state.value = state.value.copy(swipeLeftGesture = action)
    }

    override suspend fun setSwipeRightGesture(action: GestureAction) {
        state.value = state.value.copy(swipeRightGesture = action)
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

    override suspend fun setFloatingProgressBarAllApps(allApps: Boolean) {
        state.value = state.value.copy(floatingProgressBarAllApps = allApps)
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

    override suspend fun setDailyHeavyUseWarningMinutes(minutes: Int) {
        state.value = state.value.copy(dailyHeavyUseWarningMinutes = minutes)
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

    override suspend fun upsertHabit(habit: HabitEntry) {
        val updated = state.value.habits.toMutableList()
        val idx = updated.indexOfFirst { it.id == habit.id }
        if (idx >= 0) updated[idx] = habit else updated.add(habit)
        state.value = state.value.copy(habits = updated)
    }

    override suspend fun toggleHabitDate(habitId: String, isoDate: String) {
        state.value = state.value.copy(
            habits = state.value.habits.map { habit ->
                if (habit.id == habitId) {
                    val dates = habit.completedDates.toMutableSet()
                    if (!dates.add(isoDate)) dates.remove(isoDate)
                    habit.copy(completedDates = dates)
                } else {
                    habit
                }
            },
        )
    }

    override suspend fun setPrimaryHabit(habitId: String) {
        state.value = state.value.copy(
            habits = state.value.habits.map { it.copy(isPrimary = it.id == habitId) },
        )
    }

    override suspend fun deleteHabit(habitId: String) {
        state.value = state.value.copy(
            habits = state.value.habits.filterNot { it.id == habitId },
        )
    }

    override suspend fun setShowHomeWidgets(show: Boolean) {
        state.value = state.value.copy(showHomeWidgets = show)
    }

    override suspend fun toggleBuiltInWidget(type: BuiltInWidgetType) {
        val updated = state.value.enabledBuiltInWidgets.toMutableSet()
        if (!updated.add(type)) updated.remove(type)
        state.value = state.value.copy(enabledBuiltInWidgets = updated)
    }

    override suspend fun setBuiltInWidgetSize(type: BuiltInWidgetType, size: WidgetSize) {
        val updated = state.value.builtInWidgetSizes.toMutableMap()
        updated[type] = size
        state.value = state.value.copy(builtInWidgetSizes = updated)
    }

    override suspend fun setBuiltInWidgetDimensions(type: BuiltInWidgetType, widthPercent: Float, heightDp: Int) {
        val updatedW = state.value.builtInWidgetWidths.toMutableMap()
        val updatedH = state.value.builtInWidgetHeights.toMutableMap()
        updatedW[type] = widthPercent
        updatedH[type] = heightDp
        state.value = state.value.copy(builtInWidgetWidths = updatedW, builtInWidgetHeights = updatedH)
    }

    override suspend fun addHostedWidget(widget: HostedWidgetRecord) {
        state.value = state.value.copy(hostedWidgets = state.value.hostedWidgets + widget)
    }

    override suspend fun setHostedWidgetSize(appWidgetId: Int, size: WidgetSize) {
        state.value = state.value.copy(
            hostedWidgets = state.value.hostedWidgets.map {
                if (it.appWidgetId == appWidgetId) it.copy(size = size) else it
            },
        )
    }

    override suspend fun setHostedWidgetDimensions(appWidgetId: Int, widthPercent: Float, heightDp: Int) {
        state.value = state.value.copy(
            hostedWidgets = state.value.hostedWidgets.map {
                if (it.appWidgetId == appWidgetId) it.copy(widthPercent = widthPercent, customHeightDp = heightDp) else it
            },
        )
    }

    override suspend fun removeHostedWidget(appWidgetId: Int) {
        state.value = state.value.copy(
            hostedWidgets = state.value.hostedWidgets.filterNot { it.appWidgetId == appWidgetId },
        )
    }

    override suspend fun setDrawerLayoutMode(mode: DrawerLayoutMode) {
        state.value = state.value.copy(drawerLayoutMode = mode)
    }

    override suspend fun setDrawerIconSizeDp(sizeDp: Int) {
        state.value = state.value.copy(drawerIconSizeDp = sizeDp.coerceIn(20, 56))
    }

    override suspend fun setShowDrawerRecentApps(show: Boolean) {
        state.value = state.value.copy(showDrawerRecentApps = show)
    }

    override suspend fun setShowDrawerFavoriteApps(show: Boolean) {
        state.value = state.value.copy(showDrawerFavoriteApps = show)
    }

    override suspend fun setWallpaperPreset(preset: WallpaperPreset) {
        state.value = state.value.copy(wallpaperPreset = preset)
    }

    override suspend fun setLiveWallpaperEnabled(enabled: Boolean) {
        state.value = state.value.copy(liveWallpaperEnabled = enabled)
    }

    override suspend fun setGlassBlurIntensity(intensity: Float) {
        state.value = state.value.copy(glassBlurIntensity = intensity.coerceIn(0f, 1f))
    }

    override suspend fun setClockRingShape(shape: ClockRingShape) {
        state.value = state.value.copy(clockRingShape = shape)
    }

    override suspend fun setCameraRingVisibility(visibility: CameraRingVisibility) {
        state.value = state.value.copy(cameraRingVisibility = visibility)
    }

    override suspend fun setFloatingBarStyle(style: FloatingBarStyle) {
        state.value = state.value.copy(floatingBarStyle = style)
    }

    override suspend fun setPinnedPackagesOrder(orderedPackages: List<String>) {
        state.value = state.value.copy(pinnedPackages = orderedPackages.distinct())
    }

    override suspend fun setDimWallpaperAmount(dimAmount: Float) {
        state.value = state.value.copy(dimWallpaperAmount = dimAmount.coerceIn(0f, 0.85f))
    }

    override suspend fun setHideStatusBarOnHome(hide: Boolean) {
        state.value = state.value.copy(hideStatusBarOnHome = hide)
    }

    override suspend fun setHideNavBarOnHome(hide: Boolean) {
        state.value = state.value.copy(hideNavBarOnHome = hide)
    }

    override suspend fun setIconPackMode(mode: IconPackMode) {
        state.value = state.value.copy(iconPackMode = mode)
    }

    override suspend fun setForceOutlineIcons(force: Boolean) {
        state.value = state.value.copy(forceOutlineIcons = force)
    }

    override suspend fun setAppRename(packageName: String, customName: String?) {
        val next = state.value.renamedApps.toMutableMap()
        if (customName.isNullOrBlank()) next.remove(packageName) else next[packageName] = customName.trim()
        state.value = state.value.copy(renamedApps = next)
    }

    override suspend fun setAppIconOverride(packageName: String, override: AppIconOverride) {
        val next = state.value.customAppIconOverrides.toMutableMap()
        if (override == AppIconOverride.FOLLOW_PACK) next.remove(packageName) else next[packageName] = override
        state.value = state.value.copy(customAppIconOverrides = next)
    }

    override suspend fun upsertFolder(folder: AppFolderRecord) {
        val next = state.value.appFolders.filterNot { it.id == folder.id } + folder
        state.value = state.value.copy(appFolders = next)
    }

    override suspend fun deleteFolder(folderId: String) {
        state.value = state.value.copy(appFolders = state.value.appFolders.filterNot { it.id == folderId })
    }

    override suspend fun setFolderPlacement(placement: FolderDrawerPlacement) {
        state.value = state.value.copy(folderPlacement = placement)
    }

    override suspend fun setFolderIconStyle(style: FolderIconStyle) {
        state.value = state.value.copy(folderIconStyle = style)
    }

    override suspend fun setFolderOpenStyle(style: FolderOpenStyle) {
        state.value = state.value.copy(folderOpenStyle = style)
    }

    override suspend fun toggleLockedApp(packageName: String) {
        val cur = state.value.lockedPackages
        state.value = state.value.copy(
            lockedPackages = if (packageName in cur) cur - packageName else cur + packageName,
        )
    }

    override suspend fun setAppLockPinHash(pinHash: String) {
        state.value = state.value.copy(appLockPinHash = pinHash)
    }

    override suspend fun setUseBiometricAppLock(enabled: Boolean) {
        state.value = state.value.copy(useBiometricAppLock = enabled)
    }

    override suspend fun setHideLockedAppsInDrawer(hide: Boolean) {
        state.value = state.value.copy(hideLockedAppsInDrawer = hide)
    }

    override suspend fun setHomeFontSizeMultiplier(multiplier: Float) {
        state.value = state.value.copy(homeFontSizeMultiplier = multiplier.coerceIn(0.8f, 1.4f))
    }

    override suspend fun setDrawerFontSizeMultiplier(multiplier: Float) {
        state.value = state.value.copy(drawerFontSizeMultiplier = multiplier.coerceIn(0.8f, 1.4f))
    }

    override suspend fun setClockWeight(weight: ClockWeightOption) {
        state.value = state.value.copy(clockWeight = weight)
    }

    override suspend fun setClockFontFamily(fontFamily: FontFamilyOption?) {
        state.value = state.value.copy(clockFontFamily = fontFamily)
    }

    override suspend fun setClockHidden(hidden: Boolean) {
        state.value = state.value.copy(clockHidden = hidden)
    }

    override suspend fun setClockPosition(offsetXFraction: Float, offsetYFraction: Float) {
        state.value = state.value.copy(
            clockOffsetXFraction = offsetXFraction.coerceIn(-0.26f, 0.26f),
            clockOffsetYFraction = offsetYFraction.coerceIn(-0.18f, 0.22f),
        )
    }

    override suspend fun setSearchBarMode(mode: SearchBarMode) {
        state.value = state.value.copy(searchBarMode = mode)
    }

    override suspend fun setSearchEngine(engine: SearchEngine) {
        state.value = state.value.copy(searchEngine = engine)
    }

    override suspend fun setHomeSearchPlacement(placement: HomeSearchPlacement) {
        state.value = state.value.copy(homeSearchPlacement = placement)
    }

    override suspend fun setDrawerSearchPlacement(placement: DrawerSearchPlacement) {
        state.value = state.value.copy(drawerSearchPlacement = placement)
    }

    override suspend fun setSearchContactsEnabled(enabled: Boolean) {
        state.value = state.value.copy(searchContactsEnabled = enabled)
    }

    override suspend fun setSearchFilesEnabled(enabled: Boolean) {
        state.value = state.value.copy(searchFilesEnabled = enabled)
    }

    override suspend fun setSearchShortcutsEnabled(enabled: Boolean) {
        state.value = state.value.copy(searchShortcutsEnabled = enabled)
    }

    override suspend fun setSearchWebEnabled(enabled: Boolean) {
        state.value = state.value.copy(searchWebEnabled = enabled)
    }

    override suspend fun setShowHomeFavorites(show: Boolean) {
        state.value = state.value.copy(showHomeFavorites = show)
    }

    override suspend fun setFavoritesDisplayMode(mode: FavoritesDisplayMode) {
        state.value = state.value.copy(favoritesDisplayMode = mode)
    }

    override suspend fun setFavoritesPosition(offsetXFraction: Float, offsetYFraction: Float) {
        state.value = state.value.copy(
            favoritesOffsetXFraction = offsetXFraction.coerceIn(-0.15f, 0.65f),
            favoritesOffsetYFraction = offsetYFraction.coerceIn(-0.20f, 0.60f),
        )
    }

    override suspend fun setShowMediaWidgetOnHome(show: Boolean) {
        state.value = state.value.copy(showMediaWidgetOnHome = show)
    }

    override suspend fun setShowHomeNotificationBanner(show: Boolean) {
        state.value = state.value.copy(showHomeNotificationBanner = show)
    }

    override suspend fun setShowQuickChipsOnHome(show: Boolean) {
        state.value = state.value.copy(showQuickChipsOnHome = show)
    }

    override suspend fun setShowWidgetCarouselOnHome(show: Boolean) {
        state.value = state.value.copy(showWidgetCarouselOnHome = show)
    }

    override suspend fun setShowCalendarStripOnHome(show: Boolean) {
        state.value = state.value.copy(showCalendarStripOnHome = show)
    }

    override suspend fun setDisplayedCalendarIds(ids: Set<String>) {
        state.value = state.value.copy(displayedCalendarIds = ids)
    }

    override suspend fun setWidgetsInSwipeUpDrawerOnly(only: Boolean) {
        state.value = state.value.copy(widgetsInSwipeUpDrawerOnly = only)
    }

    override suspend fun setQuickButtonAction(action: QuickButtonAction) {
        state.value = state.value.copy(quickButtonAction = action)
    }

    override suspend fun setAlphabetRailBothSides(bothSides: Boolean) {
        state.value = state.value.copy(alphabetRailBothSides = bothSides)
    }

    override suspend fun setShowAlphabetBarOnHome(show: Boolean) {
        state.value = state.value.copy(showAlphabetBarOnHome = show)
    }

    override suspend fun setAlphabetBarPosition(position: Float) {
        state.value = state.value.copy(alphabetBarPosition = position.coerceIn(0f, 1f))
    }

    override suspend fun setCameraRingAlignment(offsetX: Int, offsetY: Int, scale: Float) {
        state.value = state.value.copy(
            cameraRingOffsetX = offsetX.coerceIn(-90, 90),
            cameraRingOffsetY = offsetY.coerceIn(-24, 80),
            cameraRingScale = scale.coerceIn(0.65f, 1.85f),
        )
    }

    override suspend fun setUnifyDetailsIntoPunchHoleWhenBarOff(unify: Boolean) {
        state.value = state.value.copy(unifyDetailsIntoPunchHoleWhenBarOff = unify)
    }

    override suspend fun setShowNotificationBadges(show: Boolean) {
        state.value = state.value.copy(showNotificationBadges = show)
    }

    override suspend fun setShowBadgesOnFavorites(show: Boolean) {
        state.value = state.value.copy(showBadgesOnFavorites = show)
    }

    override suspend fun setShowBadgesOnFolders(show: Boolean) {
        state.value = state.value.copy(showBadgesOnFolders = show)
    }

    override suspend fun setShowBadgesOnAppList(show: Boolean) {
        state.value = state.value.copy(showBadgesOnAppList = show)
    }

    override suspend fun setAppLanguageTag(languageTag: String) {
        state.value = state.value.copy(appLanguageTag = languageTag.trim())
    }

    override suspend fun resetPreferences() {
        state.value = LauncherPreferences()
    }
}
