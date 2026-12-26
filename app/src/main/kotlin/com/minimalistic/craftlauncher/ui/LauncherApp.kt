package com.minimalistic.craftlauncher.ui

import android.app.Activity
import android.app.role.RoleManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minimalistic.craftlauncher.data.model.HomeRingMode
import com.minimalistic.craftlauncher.data.model.HostedWidgetRecord
import com.minimalistic.craftlauncher.ui.blocking.BlockNowScreen
import com.minimalistic.craftlauncher.ui.blocking.BlockedInterceptScreen
import com.minimalistic.craftlauncher.ui.blocking.BlockingSchedulesScreen
import com.minimalistic.craftlauncher.ui.components.AppOptionsBottomSheet
import com.minimalistic.craftlauncher.ui.drawer.AppDrawerSheet
import com.minimalistic.craftlauncher.ui.habits.HabitTrackerScreen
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
import com.minimalistic.craftlauncher.ui.widgets.HomeWidgetsScreen
import com.minimalistic.craftlauncher.util.AppWidgetHostManager

@Composable
fun LauncherApp(
    viewModel: LauncherViewModel,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var blockNowInitialPackage by remember { mutableStateOf<String?>(null) }
    var batteryPercent by remember { mutableIntStateOf(100) }

    val widgetHostManager = remember(context) { AppWidgetHostManager(context) }
    var pendingWidgetProvider by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }
    var pendingWidgetId by remember { mutableIntStateOf(AppWidgetManager.INVALID_APPWIDGET_ID) }

    val widgetConfigureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val provider = pendingWidgetProvider
        val widgetId = pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && provider != null && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            viewModel.addHostedWidget(
                HostedWidgetRecord(
                    appWidgetId = widgetId,
                    providerPackage = provider.provider.packageName,
                    providerClass = provider.provider.className,
                    label = widgetHostManager.loadProviderLabel(provider),
                ),
            )
            viewModel.showMessage("Added widget: ${widgetHostManager.loadProviderLabel(provider)}")
        } else if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            widgetHostManager.deleteAppWidgetId(widgetId)
        }
        pendingWidgetProvider = null
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    val widgetBindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val provider = pendingWidgetProvider
        val widgetId = pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && provider != null && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val configureIntent = widgetHostManager.createConfigureIntent(provider, widgetId)
            if (configureIntent != null) {
                runCatching { widgetConfigureLauncher.launch(configureIntent) }
                    .onFailure { widgetHostManager.deleteAppWidgetId(widgetId) }
            } else {
                viewModel.addHostedWidget(
                    HostedWidgetRecord(
                        appWidgetId = widgetId,
                        providerPackage = provider.provider.packageName,
                        providerClass = provider.provider.className,
                        label = widgetHostManager.loadProviderLabel(provider),
                    ),
                )
                viewModel.showMessage("Added widget: ${widgetHostManager.loadProviderLabel(provider)}")
                pendingWidgetProvider = null
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            }
        } else {
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                widgetHostManager.deleteAppWidgetId(widgetId)
            }
            pendingWidgetProvider = null
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
    }

    val addAndroidWidget: (AppWidgetProviderInfo) -> Unit = { provider ->
        val appWidgetId = widgetHostManager.allocateAppWidgetId()
        val allowed = widgetHostManager.bindAppWidgetIfAllowed(appWidgetId, provider.provider)
        if (allowed) {
            val configureIntent = widgetHostManager.createConfigureIntent(provider, appWidgetId)
            if (configureIntent != null) {
                pendingWidgetProvider = provider
                pendingWidgetId = appWidgetId
                runCatching { widgetConfigureLauncher.launch(configureIntent) }
                    .onFailure { widgetHostManager.deleteAppWidgetId(appWidgetId) }
            } else {
                viewModel.addHostedWidget(
                    HostedWidgetRecord(
                        appWidgetId = appWidgetId,
                        providerPackage = provider.provider.packageName,
                        providerClass = provider.provider.className,
                        label = widgetHostManager.loadProviderLabel(provider),
                    ),
                )
                viewModel.showMessage("Added widget: ${widgetHostManager.loadProviderLabel(provider)}")
            }
        } else {
            pendingWidgetProvider = provider
            pendingWidgetId = appWidgetId
            runCatching { widgetBindLauncher.launch(widgetHostManager.createBindIntent(appWidgetId, provider.provider)) }
                .onFailure { widgetHostManager.deleteAppWidgetId(appWidgetId) }
        }
    }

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

    DisposableEffect(lifecycleOwner, widgetHostManager) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> widgetHostManager.startListening()
                Lifecycle.Event.ON_STOP -> widgetHostManager.stopListening()
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshDefaultLauncherStatus()
                    viewModel.refreshInstalledApps()
                    viewModel.refreshPermissionsAndUsage()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            widgetHostManager.stopListening()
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
        Modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                val matrix = ColorMatrix().apply { setToSaturation(0f) }
                val paint = Paint().apply { colorFilter = ColorFilter.colorMatrix(matrix) }
                drawIntoCanvas { canvas ->
                    canvas.saveLayer(
                        androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height),
                        paint,
                    )
                    drawContent()
                    canvas.restore()
                }
            }
    } else {
        Modifier
    }

    MinimalisticCraftLauncherTheme(
        themeMode = uiState.preferences.themeMode,
        monochromeMode = uiState.preferences.monochromeMode,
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
                preferences = uiState.preferences,
                usageSummary = uiState.usageSummary,
                widgetHostManager = widgetHostManager,
                isDefaultLauncher = uiState.isDefaultLauncher,
                onOpenDrawer = { viewModel.openDrawer() },
                onSwipeUpGesture = { viewModel.onSwipeUpGesture() },
                onSwipeDownGesture = { viewModel.onSwipeDownGesture() },
                onSwipeLeftGesture = { viewModel.onSwipeLeftGesture() },
                onSwipeRightGesture = { viewModel.onSwipeRightGesture() },
                onDoubleTapHome = { viewModel.onDoubleTapHome() },
                onOpenSettings = { viewModel.openSettings() },
                onOpenHabits = { viewModel.openSubScreen(LauncherSubScreen.HABIT_TRACKER) },
                onOpenBlockNow = { viewModel.openSubScreen(LauncherSubScreen.BLOCK_NOW) },
                onCycleRingMode = {
                    val modes = HomeRingMode.entries
                    val next = modes[(modes.indexOf(uiState.preferences.homeRingMode) + 1) % modes.size]
                    viewModel.setHomeRingMode(next)
                    viewModel.showMessage("Ring indicator: ${next.label}")
                },
                onTogglePrimaryHabitToday = { viewModel.completePrimaryHabitToday() },
                onSetDefaultLauncher = requestDefaultLauncher,
                onAppClick = { viewModel.launchApp(it) },
                onAppLongPress = { viewModel.openAppOptions(it) },
                onClockClick = { viewModel.onClockShortcutClick() },
                onCalendarClick = { viewModel.openCalendarApp() },
                onDialerClick = { viewModel.onDialerShortcutClick() },
                onCameraClick = { viewModel.onCameraShortcutClick() },
                onBatteryPercentChanged = { batteryPercent = it },
            )

            // Vertical bottom-to-top App Drawer transition (matches swipe-up gesture)
            AnimatedVisibility(
                visible = uiState.isDrawerOpen,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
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
                        onMonochromeChange = { enabled ->
                            viewModel.setMonochromeMode(enabled)
                            viewModel.showMessage(
                                if (enabled) "Monochrome mode ON (grayscale active)" else "Monochrome mode OFF",
                            )
                        },
                        onThemeModeChange = { viewModel.setThemeMode(it) },
                        onFontSizeChange = { viewModel.setFontSizeScale(it) },
                        onFontFamilyChange = { viewModel.setFontFamily(it) },
                        onClockStyleChange = { viewModel.setClockStyle(it) },
                        onHomeRingModeChange = { viewModel.setHomeRingMode(it) },
                        onClockFormatChange = { viewModel.setClockFormat(it) },
                        onDateFormatChange = { viewModel.setDateFormat(it) },
                        onChargingAnimationChange = { viewModel.setShowChargingAnimation(it) },
                        onAutoKeyboardChange = { viewModel.setAutoFocusSearch(it) },
                        onMatchingLockScreenChange = { viewModel.setMatchingLockScreenBackground(it) },
                        onToggleHiddenApp = { viewModel.toggleHiddenApp(it) },
                        onPhoneShortcutChange = { viewModel.setPhoneShortcutPackage(it) },
                        onCameraShortcutChange = { viewModel.setCameraShortcutPackage(it) },
                        onAlarmShortcutChange = { viewModel.setAlarmShortcutPackage(it) },
                        onSwipeUpGestureChange = { viewModel.setSwipeUpGesture(it) },
                        onSwipeDownGestureChange = { viewModel.setSwipeDownGesture(it) },
                        onSwipeLeftGestureChange = { viewModel.setSwipeLeftGesture(it) },
                        onSwipeRightGestureChange = { viewModel.setSwipeRightGesture(it) },
                        onDoubleTapLockChange = { viewModel.setDoubleTapToLock(it) },
                        onOpenAccessibilitySettings = { viewModel.openAccessibilitySettings() },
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
                        hasOverlayPermission = uiState.permissionStatus.overlayPermission,
                        onBack = { viewModel.navigateBackFromSubScreen() },
                        onOpenPrecisionSettings = { viewModel.openAccessibilitySettings() },
                        onOpenOverlaySettings = { viewModel.openOverlayPermissionSettings() },
                        onInAppReminderChange = { viewModel.setInAppReminderActive(it) },
                        onFloatingProgressBarChange = { viewModel.setFloatingProgressBar(it) },
                        onFloatingProgressBarAllAppsChange = { viewModel.setFloatingProgressBarAllApps(it) },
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

                    LauncherSubScreen.HABIT_TRACKER -> HabitTrackerScreen(
                        habits = uiState.preferences.habits,
                        homeRingMode = uiState.preferences.homeRingMode,
                        onBack = { viewModel.navigateBackFromSubScreen() },
                        onSelectRingMode = { viewModel.setHomeRingMode(it) },
                        onToggleHabitToday = { id, iso -> viewModel.toggleHabitDate(id, iso) },
                        onSetPrimaryHabit = { viewModel.setPrimaryHabit(it) },
                        onSaveHabit = { viewModel.upsertHabit(it) },
                        onDeleteHabit = { viewModel.deleteHabit(it) },
                    )

                    LauncherSubScreen.WIDGETS_MANAGER -> HomeWidgetsScreen(
                        preferences = uiState.preferences,
                        usageSummary = uiState.usageSummary,
                        widgetHostManager = widgetHostManager,
                        batteryPercent = batteryPercent,
                        onBack = { viewModel.navigateBackFromSubScreen() },
                        onShowHomeWidgetsChange = { viewModel.setShowHomeWidgets(it) },
                        onToggleBuiltInWidget = { viewModel.toggleBuiltInWidget(it) },
                        onRequestAddAndroidWidget = addAndroidWidget,
                        onRemoveHostedWidget = { widgetId ->
                            widgetHostManager.deleteAppWidgetId(widgetId)
                            viewModel.removeHostedWidget(widgetId)
                        },
                        onTogglePrimaryHabitToday = { viewModel.completePrimaryHabitToday() },
                        onOpenHabits = { viewModel.openSubScreen(LauncherSubScreen.HABIT_TRACKER) },
                        onOpenBlockNow = { viewModel.openSubScreen(LauncherSubScreen.BLOCK_NOW) },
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
