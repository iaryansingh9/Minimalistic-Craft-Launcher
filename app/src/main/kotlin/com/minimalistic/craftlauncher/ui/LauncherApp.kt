package com.minimalistic.craftlauncher.ui

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.graphics.BitmapFactory
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

@Composable
fun LauncherApp(viewModel: LauncherViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs = uiState.preferences

    val snackbarHostState = remember { SnackbarHostState() }
    val widgetHostManager = remember(context) { AppWidgetHostManager(context) }

    var batteryPercent by remember { mutableIntStateOf(100) }
    var blockNowPreselectedPackage by remember { mutableStateOf<String?>(null) }
    var drawerSearchTrigger by remember { mutableIntStateOf(0) }

    // Pending Android widget state during bind/configure activity flow
    var pendingWidgetProvider by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }
    var pendingWidgetId by remember { mutableIntStateOf(AppWidgetManager.INVALID_APPWIDGET_ID) }

    val finalizeHostedWidget: (AppWidgetProviderInfo, Int) -> Unit = { info, widgetId ->
        val label = widgetHostManager.loadProviderLabel(info)
        viewModel.addHostedWidget(
            HostedWidgetRecord(
                appWidgetId = widgetId,
                providerPackage = info.provider.packageName,
                providerClass = info.provider.className,
                label = label,
            ),
        )
        viewModel.showMessage("Added $label widget")
        pendingWidgetProvider = null
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    val configureWidgetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val info = pendingWidgetProvider
        val id = pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && info != null && id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            finalizeHostedWidget(info, id)
        } else {
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                widgetHostManager.deleteAppWidgetId(id)
            }
            pendingWidgetProvider = null
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
    }

    val bindWidgetLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val info = pendingWidgetProvider
        val id = pendingWidgetId
        if (result.resultCode == Activity.RESULT_OK && info != null && id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val configureIntent = widgetHostManager.createConfigureIntent(info, id)
            if (configureIntent != null) {
                runCatching { configureWidgetLauncher.launch(configureIntent) }.onFailure {
                    finalizeHostedWidget(info, id)
                }
            } else {
                finalizeHostedWidget(info, id)
            }
        } else {
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
                widgetHostManager.deleteAppWidgetId(id)
            }
            pendingWidgetProvider = null
            pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
    }

    val startAddWidgetFlow: (AppWidgetProviderInfo) -> Unit = { info ->
        val newId = widgetHostManager.allocateAppWidgetId()
        pendingWidgetProvider = info
        pendingWidgetId = newId
        if (widgetHostManager.bindAppWidgetIfAllowed(newId, info.provider)) {
            val configureIntent = widgetHostManager.createConfigureIntent(info, newId)
            if (configureIntent != null) {
                runCatching { configureWidgetLauncher.launch(configureIntent) }.onFailure {
                    finalizeHostedWidget(info, newId)
                }
            } else {
                finalizeHostedWidget(info, newId)
            }
        } else {
            val bindIntent = widgetHostManager.createBindIntent(newId, info.provider)
            runCatching { bindWidgetLauncher.launch(bindIntent) }.onFailure {
                widgetHostManager.deleteAppWidgetId(newId)
                pendingWidgetProvider = null
                pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                viewModel.showMessage("Unable to bind ${widgetHostManager.loadProviderLabel(info)}")
            }
        }
    }

    // Local offline 4K wallpaper image picker (copies chosen image privately into filesDir)
    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    copyWallpaperToInternalStorage(context.filesDir, context.contentResolver.openInputStream(uri))
                }
                if (savedPath != null) {
                    viewModel.setCustomWallpaperPath(savedPath)
                    viewModel.showMessage("Wallpaper updated")
                } else {
                    viewModel.showMessage("Could not read selected image")
                }
            }
        }
    }

    val wallpaperBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = prefs.customWallpaperPath,
    ) {
        val path = prefs.customWallpaperPath
        value = if (path.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                decodeScaledWallpaperBitmap(path)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    widgetHostManager.startListening()
                    viewModel.refreshPermissionsAndUsage()
                    viewModel.refreshDefaultLauncherStatus()
                }
                Lifecycle.Event.ON_RESUME -> {
                    viewModel.refreshPermissionsAndUsage()
                    viewModel.refreshDefaultLauncherStatus()
                }
                Lifecycle.Event.ON_STOP -> {
                    widgetHostManager.stopListening()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(uiState.isDrawerOpen, uiState.openDrawerWithKeyboard) {
        if (uiState.isDrawerOpen && uiState.openDrawerWithKeyboard) {
            drawerSearchTrigger += 1
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is LauncherViewModel.LauncherEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
            }
        }
    }

    val showOnboardingOnFirstLaunch = uiState.isPreferencesLoaded &&
        !prefs.onboardingCompleted &&
        uiState.activeSubScreen == null
    val effectiveSubScreen = when {
        uiState.activeSubScreen != null -> uiState.activeSubScreen
        showOnboardingOnFirstLaunch -> LauncherSubScreen.ONBOARDING
        else -> null
    }

    BackHandler(
        enabled = uiState.blockedIntercept != null ||
            uiState.mindfulPromptApp != null ||
            uiState.selectedAppForMenu != null ||
            effectiveSubScreen != null ||
            uiState.isDrawerOpen,
    ) {
        when {
            uiState.blockedIntercept != null -> viewModel.dismissBlockedIntercept()
            uiState.mindfulPromptApp != null -> viewModel.cancelMindfulDelay()
            uiState.selectedAppForMenu != null -> viewModel.dismissAppOptions()
            uiState.activeSubScreen != null -> viewModel.navigateBackFromSubScreen()
            showOnboardingOnFirstLaunch -> viewModel.completeOnboarding()
            uiState.isDrawerOpen -> viewModel.closeDrawer()
        }
    }

    MinimalisticCraftLauncherTheme(
        themeMode = prefs.themeMode,
        customBgColorArgb = prefs.customBgColorArgb,
        customAccentColorArgb = prefs.customAccentColorArgb,
        hasWallpaper = wallpaperBitmap != null,
        glassEffectEnabled = prefs.glassEffectEnabled,
        monochromeMode = prefs.monochromeMode,
        fontSizeScale = prefs.fontSizeScale,
        fontFamily = prefs.fontFamily,
    ) {
        val shouldBlurWallpaper = wallpaperBitmap != null &&
            prefs.glassEffectEnabled &&
            (uiState.isDrawerOpen || effectiveSubScreen != null)
        val animatedWallpaperBlur by animateDpAsState(
            targetValue = if (shouldBlurWallpaper) 26.dp else 0.dp,
            animationSpec = tween(durationMillis = 220),
            label = "wallpaper_glass_blur",
        )
        val homeParallaxScale by animateFloatAsState(
            targetValue = if (uiState.isDrawerOpen || effectiveSubScreen != null) 0.96f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
            label = "home_parallax_scale",
        )
        val monoWallpaperFilter = remember(prefs.monochromeMode) {
            if (prefs.monochromeMode) {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            } else {
                null
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            // Optional local 4K wallpaper with adaptive iOS frosted blur when Drawer or Settings open
            wallpaperBitmap?.let { bmp ->
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    colorFilter = monoWallpaperFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && animatedWallpaperBlur > 0.dp) {
                                Modifier.blur(animatedWallpaperBlur)
                            } else {
                                Modifier
                            },
                        ),
                )
            }

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.navigationBarsPadding(),
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                            contentColor = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 0.dp),
                ) {
                    val unusedTopZero = innerPadding.calculateTopPadding()

                    // Base layer: Minimalist Craft Home Screen (smooth subtle scale when overlay sheets appear)
                    HomeScreen(
                        pinnedApps = uiState.pinnedApps,
                        preferences = prefs,
                        usageSummary = uiState.usageSummary,
                        widgetHostManager = widgetHostManager,
                        onAppClick = viewModel::launchApp,
                        onAppLongPress = viewModel::openAppOptions,
                        onOpenDrawer = { viewModel.openDrawer(focusSearch = false) },
                        onOpenSettings = viewModel::openSettings,
                        onSwipeUpGesture = viewModel::onSwipeUpGesture,
                        onSwipeDownGesture = viewModel::onSwipeDownGesture,
                        onSwipeLeftGesture = viewModel::onSwipeLeftGesture,
                        onSwipeRightGesture = viewModel::onSwipeRightGesture,
                        onDoubleTapLock = viewModel::onDoubleTapHome,
                        onOpenDialer = viewModel::onDialerShortcutClick,
                        onOpenCamera = viewModel::onCameraShortcutClick,
                        onOpenAlarm = viewModel::onClockShortcutClick,
                        onTogglePrimaryHabitToday = viewModel::completePrimaryHabitToday,
                        onOpenHabits = { viewModel.openSubScreen(LauncherSubScreen.HABIT_TRACKER) },
                        onOpenBlockNow = { viewModel.openSubScreen(LauncherSubScreen.BLOCK_NOW) },
                        onBuiltInWidgetSizeChange = viewModel::setBuiltInWidgetSize,
                        onHostedWidgetSizeChange = viewModel::setHostedWidgetSize,
                        onRemoveHostedWidget = { widgetId ->
                            widgetHostManager.deleteAppWidgetId(widgetId)
                            viewModel.removeHostedWidget(widgetId)
                        },
                        onToggleBuiltInWidget = viewModel::toggleBuiltInWidget,
                        onBatteryPercentChange = { batteryPercent = it },
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                val _ignore = unusedTopZero
                                scaleX = homeParallaxScale
                                scaleY = homeParallaxScale
                            },
                    )

                    // Vertical App Drawer rising smoothly from bottom edge
                    AnimatedVisibility(
                        visible = uiState.isDrawerOpen && effectiveSubScreen == null,
                        enter = slideInVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow,
                            ),
                            initialOffsetY = { it },
                        ) + fadeIn(tween(180)),
                        exit = slideOutVertically(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            targetOffsetY = { it },
                        ) + fadeOut(tween(160)),
                    ) {
                        AppDrawerSheet(
                            apps = uiState.visibleDrawerApps,
                            pinnedPackages = uiState.pinnedPackageSet.toList(),
                            searchQuery = uiState.searchQuery,
                            onSearchQueryChange = viewModel::onSearchQueryChange,
                            preferences = prefs,
                            onAppClick = viewModel::launchApp,
                            onAppLongPress = viewModel::openAppOptions,
                            onOpenSettings = {
                                viewModel.closeDrawer()
                                viewModel.openSettings()
                            },
                            onDismiss = viewModel::closeDrawer,
                            focusSearchTrigger = drawerSearchTrigger,
                            isLoading = uiState.isLoading,
                        )
                    }

                    // Full-screen Sub-Screens with crisp fluid horizontal transitions
                    AnimatedContent(
                        targetState = effectiveSubScreen,
                        transitionSpec = {
                            if (targetState != null && initialState == null) {
                                (slideInHorizontally(
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    initialOffsetX = { it / 5 },
                                ) + fadeIn(tween(200))) togetherWith (fadeOut(tween(150)))
                            } else if (targetState == null && initialState != null) {
                                (fadeIn(tween(160))) togetherWith (slideOutHorizontally(
                                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                    targetOffsetX = { it / 4 },
                                ) + fadeOut(tween(160)))
                            } else {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                            }
                        },
                        label = "launcher_subscreen_transition",
                    ) { screen ->
                        when (screen) {
                            LauncherSubScreen.ONBOARDING -> OnboardingScreen(
                                permissionStatus = uiState.permissionStatus,
                                onRequestUsageAccess = viewModel::openUsageAccessSettings,
                                onRequestOverlay = viewModel::openOverlayPermissionSettings,
                                onRequestAccessibility = viewModel::openAccessibilitySettings,
                                onRequestNotificationListener = viewModel::openNotificationListenerSettings,
                                onRequestBatteryOptimization = viewModel::openBatteryOptimizationSettings,
                                onFinishSetup = {
                                    if (!prefs.onboardingCompleted) {
                                        viewModel.completeOnboarding()
                                    } else {
                                        viewModel.navigateBackFromSubScreen()
                                    }
                                },
                            )

                            LauncherSubScreen.SETTINGS -> SettingsScreen(
                                preferences = prefs,
                                installedApps = uiState.installedApps,
                                permissionStatus = uiState.permissionStatus,
                                isDefaultLauncher = uiState.isDefaultLauncher,
                                onBack = viewModel::navigateBackFromSubScreen,
                                onNavigateSubScreen = viewModel::openSubScreen,
                                onShowDrawerAppIconsChange = viewModel::setShowDrawerAppIcons,
                                onMonochromeModeChange = viewModel::setMonochromeMode,
                                onPhoneShortcutChange = viewModel::setPhoneShortcutPackage,
                                onCameraShortcutChange = viewModel::setCameraShortcutPackage,
                                onAlarmShortcutChange = viewModel::setAlarmShortcutPackage,
                                onClockFormatChange = viewModel::setClockFormat,
                                onClockStyleChange = viewModel::setClockStyle,
                                onDateFormatChange = viewModel::setDateFormat,
                                onChargingAnimationChange = viewModel::setShowChargingAnimation,
                                onChargingAnimationStyleChange = viewModel::setChargingAnimationStyle,
                                onToggleHiddenApp = viewModel::toggleHiddenApp,
                                onAutoFocusSearchChange = viewModel::setAutoFocusSearch,
                                onThemeModeChange = viewModel::setThemeMode,
                                onCustomThemeColorsChange = { bg, accent ->
                                    viewModel.setCustomThemeColors(bg, accent)
                                },
                                onPickCustomWallpaper = {
                                    wallpaperPickerLauncher.launch(arrayOf("image/*"))
                                },
                                onClearCustomWallpaper = {
                                    coroutineScope.launch(Dispatchers.IO) {
                                        clearSavedWallpapers(context.filesDir)
                                    }
                                    viewModel.setCustomWallpaperPath(null)
                                    viewModel.showMessage("Wallpaper removed")
                                },
                                onGlassEffectChange = viewModel::setGlassEffectEnabled,
                                onFontSizeScaleChange = viewModel::setFontSizeScale,
                                onFontFamilyChange = viewModel::setFontFamily,
                                onMatchingLockScreenChange = viewModel::setMatchingLockScreenBackground,
                                onSwipeUpGestureChange = viewModel::setSwipeUpGesture,
                                onSwipeDownGestureChange = viewModel::setSwipeDownGesture,
                                onSwipeLeftGestureChange = viewModel::setSwipeLeftGesture,
                                onSwipeRightGestureChange = viewModel::setSwipeRightGesture,
                                onDoubleTapLockChange = viewModel::setDoubleTapToLock,
                                onOpenHomeSettings = viewModel::openHomeSettings,
                                onOpenDeviceSettings = viewModel::openDeviceSettings,
                                onResetPreferences = viewModel::resetPreferences,
                            )

                            LauncherSubScreen.MINDFUL_DELAY -> MindfulDelayScreen(
                                preferences = prefs,
                                installedApps = uiState.installedApps,
                                isPrecisionModeActive = uiState.permissionStatus.accessibilityPrecision,
                                hasOverlayPermission = uiState.permissionStatus.overlayPermission,
                                onBack = viewModel::navigateBackFromSubScreen,
                                onOpenPrecisionSettings = viewModel::openAccessibilitySettings,
                                onOpenOverlaySettings = viewModel::openOverlayPermissionSettings,
                                onInAppReminderChange = viewModel::setInAppReminderActive,
                                onFloatingProgressBarChange = viewModel::setFloatingProgressBar,
                                onFloatingProgressBarAllAppsChange = viewModel::setFloatingProgressBarAllApps,
                                onMindfulDelayEnabledChange = viewModel::setMindfulLaunchDelayEnabled,
                                onMindfulDelaySecondsChange = viewModel::setMindfulDelaySeconds,
                                onReminderIntervalChange = viewModel::setReminderIntervalMinutes,
                                onDailyHeavyUseWarningChange = viewModel::setDailyHeavyUseWarningMinutes,
                                onTimeOverActionChange = viewModel::setTimeOverAction,
                                onExitAndBlockMinutesChange = viewModel::setExitAndBlockMinutes,
                                onToggleAppMonitored = viewModel::toggleMindfulMonitoredApp,
                            )

                            LauncherSubScreen.BLOCK_NOW -> BlockNowScreen(
                                installedApps = uiState.installedApps,
                                activeBlockedApps = prefs.blockedApps,
                                usageSummary = uiState.usageSummary,
                                initialSelectedPackage = blockNowPreselectedPackage,
                                onBack = {
                                    blockNowPreselectedPackage = null
                                    viewModel.navigateBackFromSubScreen()
                                },
                                onGrantUsageAccess = viewModel::openUsageAccessSettings,
                                onBlockApps = viewModel::blockAppsForDuration,
                                onUnblockApp = viewModel::unblockApp,
                            )

                            LauncherSubScreen.BLOCKING_SCHEDULES -> BlockingSchedulesScreen(
                                schedules = prefs.blockingSchedules,
                                installedApps = uiState.installedApps,
                                onBack = viewModel::navigateBackFromSubScreen,
                                onToggleSchedule = viewModel::toggleScheduleEnabled,
                                onSaveSchedule = viewModel::upsertSchedule,
                                onDeleteSchedule = viewModel::deleteSchedule,
                            )

                            LauncherSubScreen.SHORT_VIDEOS -> ShortVideosBlockerScreen(
                                preferences = prefs,
                                isPrecisionModeActive = uiState.permissionStatus.accessibilityPrecision,
                                onBack = viewModel::navigateBackFromSubScreen,
                                onOpenPrecisionSettings = viewModel::openAccessibilitySettings,
                                onMasterEnabledChange = viewModel::setShortVideosMasterEnabled,
                                onInstagramReelsChange = viewModel::setBlockInstagramReels,
                                onYoutubeShortsChange = viewModel::setBlockYoutubeShorts,
                                onFacebookReelsChange = viewModel::setBlockFacebookReels,
                                onSnapchatSpotlightChange = viewModel::setBlockSnapchatSpotlight,
                            )

                            LauncherSubScreen.SCREEN_TIME -> ScreenTimeScreen(
                                usageSummary = uiState.usageSummary,
                                onBack = viewModel::navigateBackFromSubScreen,
                                onGrantUsageAccess = viewModel::openUsageAccessSettings,
                                onOpenSchedules = { viewModel.openSubScreen(LauncherSubScreen.BLOCKING_SCHEDULES) },
                                onOpenNotificationFilter = { viewModel.openSubScreen(LauncherSubScreen.NOTIFICATION_FILTER) },
                            )

                            LauncherSubScreen.NOTIFICATION_FILTER -> NotificationFilterScreen(
                                preferences = prefs,
                                installedApps = uiState.installedApps,
                                filteredNotifications = uiState.filteredNotifications,
                                hasListenerPermission = uiState.permissionStatus.notificationListener,
                                onBack = viewModel::navigateBackFromSubScreen,
                                onGrantListenerAccess = viewModel::openNotificationListenerSettings,
                                onFilterEnabledChange = viewModel::setNotificationFilterEnabled,
                                onOngoingSummaryChange = viewModel::setNotificationOngoingSummary,
                                onToggleAppFiltered = viewModel::toggleFilteredNotificationApp,
                                onClearNotifications = viewModel::clearFilteredNotifications,
                                onOpenNotificationApp = viewModel::openFilteredNotificationApp,
                            )

                            LauncherSubScreen.HABIT_TRACKER -> HabitTrackerScreen(
                                preferences = prefs,
                                onBack = viewModel::navigateBackFromSubScreen,
                                onBatteryRingChange = viewModel::setShowBatteryRing,
                                onDayRemainingRingChange = viewModel::setShowDayRemainingRing,
                                onGoalRingChange = viewModel::setShowGoalRing,
                                onShowHomeDotsChange = viewModel::setShowHomeGoalDots,
                                onToggleHabitToday = viewModel::toggleHabitDate,
                                onSetPrimaryHabit = viewModel::setPrimaryHabit,
                                onSaveHabit = viewModel::upsertHabit,
                                onDeleteHabit = viewModel::deleteHabit,
                            )

                            LauncherSubScreen.WIDGETS_MANAGER -> HomeWidgetsScreen(
                                preferences = prefs,
                                usageSummary = uiState.usageSummary,
                                widgetHostManager = widgetHostManager,
                                batteryPercent = batteryPercent,
                                onBack = viewModel::navigateBackFromSubScreen,
                                onShowHomeWidgetsChange = viewModel::setShowHomeWidgets,
                                onToggleBuiltInWidget = viewModel::toggleBuiltInWidget,
                                onBuiltInWidgetSizeChange = viewModel::setBuiltInWidgetSize,
                                onRequestAddAndroidWidget = startAddWidgetFlow,
                                onRemoveHostedWidget = { widgetId ->
                                    widgetHostManager.deleteAppWidgetId(widgetId)
                                    viewModel.removeHostedWidget(widgetId)
                                },
                                onHostedWidgetSizeChange = viewModel::setHostedWidgetSize,
                                onTogglePrimaryHabitToday = viewModel::completePrimaryHabitToday,
                                onOpenHabits = { viewModel.openSubScreen(LauncherSubScreen.HABIT_TRACKER) },
                                onOpenBlockNow = { viewModel.openSubScreen(LauncherSubScreen.BLOCK_NOW) },
                            )

                            null -> Unit
                        }
                    }

                    // Active Mindful Launch Delay Overlay
                    uiState.mindfulPromptApp?.let { targetApp ->
                        MindfulLaunchDelayOverlay(
                            app = targetApp,
                            delaySeconds = prefs.mindfulDelaySeconds,
                            onComplete = { viewModel.proceedAfterMindfulDelay(targetApp) },
                            onClose = viewModel::cancelMindfulDelay,
                        )
                    }

                    // Blocked App Full-Screen Intercept
                    uiState.blockedIntercept?.let { blockResult ->
                        BlockedInterceptScreen(
                            blockInfo = blockResult,
                            onClose = viewModel::dismissBlockedIntercept,
                        )
                    }

                    // App Options Long-Press Sheet
                    uiState.selectedAppForMenu?.let { app ->
                        AppOptionsBottomSheet(
                            app = app,
                            isPinned = app.packageName in uiState.pinnedPackageSet,
                            onDismiss = viewModel::dismissAppOptions,
                            onOpenApp = {
                                viewModel.dismissAppOptions()
                                viewModel.launchApp(app)
                            },
                            onTogglePin = { viewModel.togglePinApp(app) },
                            onBlockNow = {
                                viewModel.dismissAppOptions()
                                blockNowPreselectedPackage = app.packageName
                                viewModel.openSubScreen(LauncherSubScreen.BLOCK_NOW)
                            },
                            onAppInfo = { viewModel.openAppInfo(app) },
                            onUninstall = { viewModel.requestUninstall(app) },
                        )
                    }
                }
            }
        }
    }
}

private fun copyWallpaperToInternalStorage(
    filesDir: File,
    inputStream: java.io.InputStream?,
): String? {
    if (inputStream == null) return null
    return runCatching {
        clearSavedWallpapers(filesDir)
        val destFile = File(filesDir, "wallpaper_${System.currentTimeMillis()}.jpg")
        inputStream.use { input ->
            FileOutputStream(destFile).use { output ->
                input.copyTo(output, bufferSize = 16 * 1024)
            }
        }
        destFile.absolutePath
    }.getOrNull()
}

private fun clearSavedWallpapers(filesDir: File) {
    runCatching {
        filesDir.listFiles { file -> file.name.startsWith("wallpaper_") }?.forEach { it.delete() }
    }
}

private fun decodeScaledWallpaperBitmap(path: String): ImageBitmap? {
    val file = File(path)
    if (!file.exists()) return null
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        var inSampleSize = 1
        val maxTargetDim = 2560
        while ((bounds.outWidth / inSampleSize) > maxTargetDim || (bounds.outHeight / inSampleSize) > maxTargetDim) {
            inSampleSize *= 2
        }
        val opts = BitmapFactory.Options().apply { this.inSampleSize = inSampleSize }
        BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
    }.getOrNull()
}
