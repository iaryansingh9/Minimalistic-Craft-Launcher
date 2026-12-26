package com.minimalistic.craftlauncher.ui

import android.app.role.RoleManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minimalistic.craftlauncher.ui.blocking.BlockNowScreen
import com.minimalistic.craftlauncher.ui.blocking.BlockedInterceptScreen
import com.minimalistic.craftlauncher.ui.blocking.BlockingSchedulesScreen
import com.minimalistic.craftlauncher.ui.components.AppOptionsBottomSheet
import com.minimalistic.craftlauncher.ui.drawer.AppDrawerSheet
import com.minimalistic.craftlauncher.ui.home.HomeScreen
import com.minimalistic.craftlauncher.ui.launcher.LauncherSubScreen
import com.minimalistic.craftlauncher.ui.launcher.LauncherViewModel
import com.minimalistic.craftlauncher.ui.mindful.MindfulDelayScreen
import com.minimalistic.craftlauncher.ui.mindful.MindfulLaunchDelayOverlay
import com.minimalistic.craftlauncher.ui.notifications.NotificationFilterScreen
import com.minimalistic.craftlauncher.ui.onboarding.OnboardingScreen
import com.minimalistic.craftlauncher.ui.reels.ShortVideosBlockerScreen
import com.minimalistic.craftlauncher.ui.screentime.ScreenTimeScreen
import com.minimalistic.craftlauncher.ui.settings.SettingsScreen
import com.minimalistic.craftlauncher.ui.theme.MinimalisticCraftLauncherTheme

@Composable
fun LauncherApp(
    viewModel: LauncherViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var blockNowInitialPackage by remember { mutableStateOf<String?>(null) }

    val roleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshDefaultLauncherStatus()
    }

    val requestDefaultLauncher: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null &&
                roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            ) {
                roleLauncher.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
            } else {
                viewModel.openHomeSettings()
            }
        } else {
            viewModel.openHomeSettings()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDefaultLauncherStatus()
                viewModel.refreshInstalledApps()
                viewModel.refreshPermissionsAndUsage()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                is LauncherViewModel.LauncherEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    BackHandler(enabled = true) {
        when {
            uiState.blockedIntercept != null -> viewModel.dismissBlockedIntercept()
            uiState.mindfulPromptApp != null -> viewModel.cancelMindfulDelay()
            uiState.selectedAppForMenu != null -> viewModel.dismissAppOptions()
            uiState.activeSubScreen != null -> {
                if (uiState.activeSubScreen == LauncherSubScreen.ONBOARDING) {
                    viewModel.completeOnboarding()
                } else {
                    viewModel.navigateBackFromSubScreen()
                }
            }
            uiState.isDrawerOpen -> viewModel.closeDrawer()
        }
    }

    val monochromeModifier = if (uiState.preferences.monochromeMode) {
        Modifier.drawWithContent {
            val matrix = ColorMatrix().apply { setToSaturation(0f) }
            val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(matrix) }
            drawIntoCanvas { canvas ->
                canvas.saveLayer(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height), paint)
                drawContent()
                canvas.restore()
            }
        }
    } else {
        Modifier
    }

    MinimalisticCraftLauncherTheme(
        themeMode = uiState.preferences.themeMode,
        fontSizeScale = uiState.preferences.fontSizeScale,
        fontFamily = uiState.preferences.fontFamily,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(monochromeModifier),
        ) {
            HomeScreen(
                pinnedApps = uiState.pinnedApps,
                clockFormat = uiState.preferences.clockFormat,
                dateFormat = uiState.preferences.dateFormat,
                showChargingAnimation = uiState.preferences.showChargingAnimation,
                phoneShortcutPackage = uiState.preferences.phoneShortcutPackage,
                cameraShortcutPackage = uiState.preferences.cameraShortcutPackage,
                isDefaultLauncher = uiState.isDefaultLauncher,
                onOpenDrawer = { viewModel.openDrawer() },
                onSwipeUpGesture = { viewModel.onSwipeUpGesture() },
                onSwipeDownGesture = { viewModel.onSwipeDownGesture() },
                onDoubleTapHome = { viewModel.onDoubleTapHome() },
                onOpenSettings = { viewModel.openSettings() },
                onSetDefaultLauncher = requestDefaultLauncher,
                onAppClick = { viewModel.launchApp(it) },
                onAppLongPress = { viewModel.openAppOptions(it) },
                onClockClick = { viewModel.onClockShortcutClick() },
                onCalendarClick = { viewModel.openCalendarApp() },
                onDialerClick = { viewModel.onDialerShortcutClick() },
                onCameraClick = { viewModel.onCameraShortcutClick() },
            )

            AnimatedVisibility(
                visible = uiState.isDrawerOpen,
                enter = slideInHorizontally { it } + fadeIn(),
                exit = slideOutHorizontally { it } + fadeOut(),
            ) {
                AppDrawerSheet(
                    apps = uiState.filteredApps,
                    recentlyInstalledApps = uiState.recentlyInstalledApps,
                    pinnedPackageSet = uiState.pinnedPackageSet,
                    preferences = uiState.preferences,
                    searchQuery = uiState.searchQuery,
                    openWithKeyboard = uiState.openDrawerWithKeyboard,
                    isDrawerFullyOpen = uiState.isDrawerOpen,
                    isLoading = uiState.isLoading,
                    onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
                    onClearSearch = { viewModel.clearSearch() },
                    onAppClick = { viewModel.launchApp(it) },
                    onAppLongPress = { viewModel.openAppOptions(it) },
                    onLaunchTopMatch = { viewModel.launchTopSearchMatch() },
                    onOpenSettings = { viewModel.openSettings() },
                    onCloseDrawer = { viewModel.closeDrawer() },
                )
            }

            AnimatedVisibility(
                visible = uiState.activeSubScreen != null,
                enter = slideInHorizontally { it } + fadeIn(),
                exit = slideOutHorizontally { it } + fadeOut(),
            ) {
                when (uiState.activeSubScreen) {
                    LauncherSubScreen.SETTINGS -> SettingsScreen(
                        preferences = uiState.preferences,
                        installedApps = uiState.installedApps,
                        permissionStatus = uiState.permissionStatus,
                        isDefaultLauncher = uiState.isDefaultLauncher,
                        onBack = { viewModel.closeSettings() },
                        onNavigateSubScreen = { screen ->
                            if (screen == LauncherSubScreen.BLOCK_NOW) {
                                blockNowInitialPackage = null
                            }
                            viewModel.openSubScreen(screen)
                        },
                        onMonochromeChange = { viewModel.setMonochromeMode(it) },
                        onThemeModeChange = { viewModel.setThemeMode(it) },
                        onFontSizeChange = { viewModel.setFontSizeScale(it) },
                        onFontFamilyChange = { viewModel.setFontFamily(it) },
                        onClockFormatChange = { viewModel.setClockFormat(it) },
                        onDateFormatChange = { viewModel.setDateFormat(it) },
                        onChargingAnimationChange = { viewModel.setShowChargingAnimation(it) },
                        onAutoKeyboardChange = { viewModel.setAutoFocusSearch(it) },
                        onMatchingLockScreenChange = { viewModel.setMatchingLockScreenBackground(it) },
                        onToggleHiddenApp = { viewModel.toggleHiddenApp(it) },
                        onPhoneShortcutChange = { viewModel.setPhoneShortcutPackage(it) },
                        onCameraShortcutChange = { viewModel.setCameraShortcutPackage(it) },
                        onAlarmShortcutChange = { viewModel.setAlarmShortcutPackage(it) },
                        onSwipeUpActionChange = { viewModel.setSwipeUpActionPackage(it) },
                        onSwipeDownNotificationsChange = { viewModel.setSwipeDownNotifications(it) },
                        onDoubleTapLockChange = { viewModel.setDoubleTapToLock(it) },
                        onExitLauncher = { viewModel.openHomeSettings() },
                        onOpenDeviceSettings = { viewModel.openDeviceSettings() },
                        onOpenWallpaperPicker = { viewModel.openWallpaperPicker() },
                        onResetPreferences = { viewModel.resetPreferences() },
                    )

                    LauncherSubScreen.ONBOARDING -> OnboardingScreen(
                        permissionStatus = uiState.permissionStatus,
                        onRequestUsageAccess = { viewModel.openUsageAccessSettings() },
                        onRequestOverlay = { viewModel.openOverlayPermissionSettings() },
                        onRequestAccessibility = { viewModel.openAccessibilitySettings() },
                        onRequestNotificationListener = { viewModel.openNotificationListenerSettings() },
                        onRequestBatteryOptimization = { viewModel.openBatteryOptimizationSettings() },
                        onFinishSetup = { viewModel.completeOnboarding() },
                    )

                    LauncherSubScreen.MINDFUL_DELAY -> MindfulDelayScreen(
                        preferences = uiState.preferences,
                        installedApps = uiState.installedApps,
                        isPrecisionModeActive = uiState.permissionStatus.accessibilityPrecision,
                        onBack = { viewModel.navigateBackFromSubScreen() },
                        onOpenPrecisionSettings = { viewModel.openAccessibilitySettings() },
                        onInAppReminderChange = { viewModel.setInAppReminderActive(it) },
                        onFloatingProgressBarChange = { viewModel.setFloatingProgressBar(it) },
                        onMindfulDelayEnabledChange = { viewModel.setMindfulLaunchDelayEnabled(it) },
                        onMindfulDelaySecondsChange = { viewModel.setMindfulDelaySeconds(it) },
                        onReminderIntervalChange = { viewModel.setReminderIntervalMinutes(it) },
                        onTimeOverActionChange = { viewModel.setTimeOverAction(it) },
                        onExitAndBlockMinutesChange = { viewModel.setExitAndBlockMinutes(it) },
                        onToggleAppMonitored = { viewModel.toggleMindfulMonitoredApp(it) },
                    )

                    LauncherSubScreen.BLOCK_NOW -> BlockNowScreen(
                        installedApps = uiState.installedApps,
                        activeBlockedApps = uiState.preferences.blockedApps,
                        usageSummary = uiState.usageSummary,
                        initialSelectedPackage = blockNowInitialPackage,
                        onBack = { viewModel.navigateBackFromSubScreen() },
                        onGrantUsageAccess = { viewModel.openUsageAccessSettings() },
                        onBlockApps = { apps, hours -> viewModel.blockAppsForDuration(apps, hours) },
                        onUnblockApp = { viewModel.unblockApp(it) },
                    )

                    LauncherSubScreen.BLOCKING_SCHEDULES -> BlockingSchedulesScreen(
                        schedules = uiState.preferences.blockingSchedules,
                        installedApps = uiState.installedApps,
                        onBack = { viewModel.navigateBackFromSubScreen() },
                        onToggleSchedule = { viewModel.toggleScheduleEnabled(it) },
                        onSaveSchedule = { viewModel.upsertSchedule(it) },
                        onDeleteSchedule = { viewModel.deleteSchedule(it) },
                    )

                    LauncherSubScreen.SHORT_VIDEOS -> ShortVideosBlockerScreen(
                        preferences = uiState.preferences,
                        isPrecisionModeActive = uiState.permissionStatus.accessibilityPrecision,
                        onBack = { viewModel.navigateBackFromSubScreen() },
                        onOpenPrecisionSettings = { viewModel.openAccessibilitySettings() },
                        onMasterEnabledChange = { viewModel.setShortVideosMasterEnabled(it) },
                        onInstagramReelsChange = { viewModel.setBlockInstagramReels(it) },
                        onYoutubeShortsChange = { viewModel.setBlockYoutubeShorts(it) },
                        onFacebookReelsChange = { viewModel.setBlockFacebookReels(it) },
                        onSnapchatSpotlightChange = { viewModel.setBlockSnapchatSpotlight(it) },
                    )

                    LauncherSubScreen.SCREEN_TIME -> ScreenTimeScreen(
                        usageSummary = uiState.usageSummary,
                        onBack = { viewModel.navigateBackFromSubScreen() },
                        onGrantUsageAccess = { viewModel.openUsageAccessSettings() },
                        onOpenSchedules = { viewModel.openSubScreen(LauncherSubScreen.BLOCKING_SCHEDULES) },
                        onOpenNotificationFilter = { viewModel.openSubScreen(LauncherSubScreen.NOTIFICATION_FILTER) },
                    )

                    LauncherSubScreen.NOTIFICATION_FILTER -> NotificationFilterScreen(
                        preferences = uiState.preferences,
                        installedApps = uiState.installedApps,
                        filteredNotifications = uiState.filteredNotifications,
                        hasListenerPermission = uiState.permissionStatus.notificationListener,
                        onBack = { viewModel.navigateBackFromSubScreen() },
                        onGrantListenerAccess = { viewModel.openNotificationListenerSettings() },
                        onFilterEnabledChange = { viewModel.setNotificationFilterEnabled(it) },
                        onOngoingSummaryChange = { viewModel.setNotificationOngoingSummary(it) },
                        onToggleAppFiltered = { viewModel.toggleFilteredNotificationApp(it) },
                        onClearNotifications = { viewModel.clearFilteredNotifications() },
                        onOpenNotificationApp = { viewModel.openFilteredNotificationApp(it) },
                    )

                    null -> Unit
                }
            }

            uiState.selectedAppForMenu?.let { selectedApp ->
                AppOptionsBottomSheet(
                    app = selectedApp,
                    isPinned = selectedApp.packageName in uiState.pinnedPackageSet,
                    isHidden = selectedApp.packageName in uiState.preferences.hiddenPackages,
                    isMindfulMonitored = selectedApp.packageName in uiState.preferences.mindfulMonitoredPackages,
                    onDismiss = { viewModel.dismissAppOptions() },
                    onTogglePin = { viewModel.togglePinApp(selectedApp) },
                    onToggleHide = {
                        viewModel.toggleHiddenApp(selectedApp.packageName)
                        viewModel.dismissAppOptions()
                    },
                    onToggleMindful = {
                        viewModel.toggleMindfulMonitoredApp(selectedApp.packageName)
                        viewModel.dismissAppOptions()
                    },
                    onBlockNow = {
                        blockNowInitialPackage = selectedApp.packageName
                        viewModel.dismissAppOptions()
                        viewModel.openSubScreen(LauncherSubScreen.BLOCK_NOW)
                    },
                    onAppInfo = { viewModel.openAppInfo(selectedApp) },
                    onUninstall = { viewModel.requestUninstall(selectedApp) },
                )
            }

            uiState.mindfulPromptApp?.let { mindfulApp ->
                MindfulLaunchDelayOverlay(
                    app = mindfulApp,
                    delaySeconds = uiState.preferences.mindfulDelaySeconds,
                    onComplete = { viewModel.proceedAfterMindfulDelay(mindfulApp) },
                    onClose = { viewModel.cancelMindfulDelay() },
                )
            }

            uiState.blockedIntercept?.let { blockInfo ->
                BlockedInterceptScreen(
                    blockInfo = blockInfo,
                    onClose = { viewModel.dismissBlockedIntercept() },
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
            ) { data ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Text(
                        text = data.visuals.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    )
                }
            }
        }
    }
}
