package com.minimalistic.craftlauncher.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.speech.RecognizerIntent
import android.text.format.DateFormat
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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.minimalistic.craftlauncher.data.model.HostedWidgetRecord
import com.minimalistic.craftlauncher.data.model.WallpaperPreset
import com.minimalistic.craftlauncher.data.model.WidgetSize
import com.minimalistic.craftlauncher.ui.blocking.BlockNowScreen
import com.minimalistic.craftlauncher.ui.blocking.BlockedInterceptScreen
import com.minimalistic.craftlauncher.ui.blocking.BlockingSchedulesScreen
import com.minimalistic.craftlauncher.ui.components.AppLockVerifyDialog
import com.minimalistic.craftlauncher.ui.components.AppOptionsBottomSheet
import com.minimalistic.craftlauncher.ui.components.FolderBrowserDialog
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
import com.minimalistic.craftlauncher.ui.theme.LauncherWallpaperLayer
import com.minimalistic.craftlauncher.ui.theme.MinimalisticCraftLauncherTheme
import com.minimalistic.craftlauncher.ui.theme.resolveEffectiveWallpaperPreset
import com.minimalistic.craftlauncher.ui.widgets.HomeWidgetsScreen
import com.minimalistic.craftlauncher.ui.widgets.WidgetsBottomDrawerSheet
import com.minimalistic.craftlauncher.util.AppWidgetHostManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

internal const val DIR_BOTTOM_TO_TOP = 0
internal const val DIR_FROM_LEFT = -1
internal const val DIR_FROM_RIGHT = 1
internal const val DIR_TOP_TO_BOTTOM = -2
internal const val DIR_NONE = 99

internal fun originForSwipeCallback(
    isSwipeUp: Boolean = false,
    isSwipeDown: Boolean = false,
    isSwipeLeft: Boolean = false,
    isSwipeRight: Boolean = false,
): Int = when {
    isSwipeUp -> DIR_BOTTOM_TO_TOP
    isSwipeDown -> DIR_TOP_TO_BOTTOM
    // Swiping leftward (Right -> Left) enters strictly from RIGHT (+width)
    isSwipeLeft -> DIR_FROM_RIGHT
    // Swiping rightward (Left -> Right) enters strictly from LEFT (-width)
    isSwipeRight -> DIR_FROM_LEFT
    else -> DIR_NONE
}

internal fun initialOffsetSignForOrigin(origin: Int): Pair<Int, Int> = when (origin) {
    DIR_FROM_LEFT -> -1 to 0
    DIR_FROM_RIGHT -> 1 to 0
    DIR_TOP_TO_BOTTOM -> 0 to -1
    DIR_BOTTOM_TO_TOP -> 0 to 1
    else -> 0 to 0
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun LauncherApp(
    viewModel: LauncherViewModel,
    widgetHostManager: AppWidgetHostManager,
) {
    val state by viewModel.uiState.collectAsState()
    val prefs = state.preferences
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    var drawerOrigin by remember { mutableIntStateOf(DIR_BOTTOM_TO_TOP) }
    var widgetsOrigin by remember { mutableIntStateOf(DIR_BOTTOM_TO_TOP) }
    var subScreenOrigin by remember { mutableIntStateOf(DIR_NONE) }
    var initialDrawerLetter by remember { mutableStateOf<String?>(null) }
    var blockInitialPackage by remember { mutableStateOf<String?>(null) }
    var pendingBindProvider by remember { mutableStateOf<AppWidgetProviderInfo?>(null) }
    var pendingBindWidgetId by remember { mutableIntStateOf(AppWidgetManager.INVALID_APPWIDGET_ID) }

    val batteryState = rememberBatteryStatusState(context)
    val systemIs24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    // Apply offline locale override if chosen in Settings
    LaunchedEffect(prefs.appLanguageTag) {
        if (prefs.appLanguageTag.isNotBlank()) {
            Locale.setDefault(Locale.forLanguageTag(prefs.appLanguageTag))
        }
    }

    // Refresh permissions & installed apps when activity resumes
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDefaultLauncherStatus()
                viewModel.refreshPermissionsAndUsage()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Custom 4K Wallpaper Bitmap Loader
    val customWallpaperBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        prefs.customWallpaperPath,
    ) {
        val path = prefs.customWallpaperPath
        value = if (!path.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                runCatching {
                    BitmapFactory.decodeFile(path)?.asImageBitmap()
                }.getOrNull()
            }
        } else {
            null
        }
    }

    // Activity Result Launchers (100% local Android OS intents)
    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = copyWallpaperToLocalStorage(context, uri)
            if (savedPath != null) {
                viewModel.setCustomWallpaperPath(savedPath)
                viewModel.setWallpaperPreset(WallpaperPreset.CUSTOM_IMAGE)
                viewModel.showMessage("Custom 4K wallpaper applied offline")
            } else {
                viewModel.showMessage("Unable to load selected wallpaper image")
            }
        }
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val matches = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val text = matches?.firstOrNull().orEmpty()
            if (text.isNotBlank()) {
                viewModel.onVoiceSearchRecognized(text)
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissionsAndUsage()
        if (granted) {
            launchVoiceSpeechIntent(voiceSearchLauncher, context)
        } else {
            viewModel.showMessage("Microphone permission needed for voice search")
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.refreshPermissionsAndUsage()
        if (!granted) {
            viewModel.showMessage("Grant Contacts access to search contacts offline")
        }
    }

    val filesPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.refreshPermissionsAndUsage()
    }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.showMessage("Calendar access enabled for NOW agenda")
        } else {
            viewModel.showMessage("Grant Calendar permission to show agenda events")
        }
    }

    val widgetConfigureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { res ->
        val provider = pendingBindProvider
        val widgetId = pendingBindWidgetId
        if (provider != null && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            if (res.resultCode == Activity.RESULT_OK || res.resultCode == Activity.RESULT_CANCELED) {
                viewModel.addHostedWidget(
                    HostedWidgetRecord(
                        appWidgetId = widgetId,
                        providerPackage = provider.provider.packageName,
                        providerClass = provider.provider.className,
                        label = widgetHostManager.loadProviderLabel(provider),
                        size = WidgetSize.MEDIUM,
                    ),
                )
            }
        }
        pendingBindProvider = null
        pendingBindWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    }

    val widgetBindLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { res ->
        val provider = pendingBindProvider
        val widgetId = pendingBindWidgetId
        if (res.resultCode == Activity.RESULT_OK && provider != null && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val cfgIntent = widgetHostManager.createConfigureIntent(provider, widgetId)
            if (cfgIntent != null) {
                runCatching { widgetConfigureLauncher.launch(cfgIntent) }.onFailure {
                    viewModel.addHostedWidget(
                        HostedWidgetRecord(
                            appWidgetId = widgetId,
                            providerPackage = provider.provider.packageName,
                            providerClass = provider.provider.className,
                            label = widgetHostManager.loadProviderLabel(provider),
                            size = WidgetSize.MEDIUM,
                        ),
                    )
                    pendingBindProvider = null
                    pendingBindWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                }
            } else {
                viewModel.addHostedWidget(
                    HostedWidgetRecord(
                        appWidgetId = widgetId,
                        providerPackage = provider.provider.packageName,
                        providerClass = provider.provider.className,
                        label = widgetHostManager.loadProviderLabel(provider),
                        size = WidgetSize.MEDIUM,
                    ),
                )
                pendingBindProvider = null
                pendingBindWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
            }
        } else {
            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                widgetHostManager.deleteAppWidgetId(widgetId)
            }
            pendingBindProvider = null
            pendingBindWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        }
    }

    // ViewModel Event collector (Toast/Snackbar messages & Voice Search requests)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is LauncherViewModel.LauncherEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(event.message)
                }
                LauncherViewModel.LauncherEvent.LaunchVoiceSearch -> {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        launchVoiceSpeechIntent(voiceSearchLauncher, context)
                    } else {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            }
        }
    }

    val triggerFilesPermission = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !state.permissionStatus.allFilesAccess) {
            viewModel.openAllFilesAccessSettings()
        } else {
            val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                arrayOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_AUDIO,
                )
            } else {
                arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            filesPermissionLauncher.launch(perms)
        }
    }

    val hasAnyOverlayOpen = state.isDrawerOpen ||
        state.isWidgetsDrawerOpen ||
        state.activeSubScreen != null ||
        state.blockedIntercept != null ||
        state.mindfulPromptApp != null ||
        state.folderBrowser != null
    val effectivePreset = resolveEffectiveWallpaperPreset(prefs)
    val hasCustomImage = effectivePreset == WallpaperPreset.CUSTOM_IMAGE && customWallpaperBitmap != null

    // Hardware Back press navigation
    BackHandler(enabled = hasAnyOverlayOpen || state.selectedAppForMenu != null || state.pendingLockedApp != null) {
        when {
            state.folderBrowser != null -> viewModel.dismissFolderBrowser()
            state.selectedAppForMenu != null -> viewModel.dismissAppOptions()
            state.pendingLockedApp != null -> viewModel.dismissAppLockPrompt()
            state.blockedIntercept != null -> viewModel.dismissBlockedIntercept()
            state.mindfulPromptApp != null -> viewModel.cancelMindfulDelay()
            state.activeSubScreen != null -> {
                blockInitialPackage = null
                viewModel.navigateBackFromSubScreen()
            }
            state.isWidgetsDrawerOpen -> viewModel.closeWidgetsDrawer()
            state.isDrawerOpen -> viewModel.closeDrawer()
        }
    }

    MinimalisticCraftLauncherTheme(
        themeMode = prefs.themeMode,
        customBgColorArgb = prefs.customBgColorArgb,
        customAccentColorArgb = prefs.customAccentColorArgb,
        hasWallpaper = effectivePreset != WallpaperPreset.PURE_BLACK,
        hasCustomImage = hasCustomImage,
        glassEffectEnabled = prefs.glassEffectEnabled,
        glassBlurIntensity = prefs.glassBlurIntensity,
        monochromeMode = prefs.monochromeMode,
        fontSizeScale = prefs.fontSizeScale,
        fontFamily = prefs.fontFamily,
        hideStatusBar = !hasAnyOverlayOpen && prefs.hideStatusBarOnHome,
        hideNavBar = !hasAnyOverlayOpen && prefs.hideNavBarOnHome,
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        ) { _ ->
            Box(
                modifier = Modifier.fillMaxSize(),
            ) {
                // 1. Wallpaper layer (automatically applies blur on drawers/subscreens without Home bleed)
                LauncherWallpaperLayer(
                    preferences = prefs,
                    customWallpaperBitmap = customWallpaperBitmap,
                    applyOverlayBlur = hasAnyOverlayOpen,
                    modifier = Modifier.fillMaxSize(),
                )

                // 2. Home Screen (hidden cleanly beneath fullscreen subscreens/drawers when frosted overlay blurred!)
                val showHomeContent = !hasAnyOverlayOpen || (prefs.glassEffectEnabled && prefs.glassBlurIntensity < 0.99f && !state.isDrawerOpen && !state.isWidgetsDrawerOpen && state.activeSubScreen == null)
                if (showHomeContent) {
                    HomeScreen(
                        pinnedApps = state.pinnedApps,
                        installedApps = state.installedApps,
                        filteredApps = state.filteredApps,
                        preferences = prefs,
                        systemIs24Hour = systemIs24Hour,
                        batteryPercent = batteryState.percent,
                        isCharging = batteryState.isCharging,
                        filteredNotificationsCount = state.filteredNotifications.size,
                        packageNotificationCounts = state.packageNotificationCounts,
                        activeMedia = state.activeMedia,
                        usageSummary = state.usageSummary,
                        widgetHostManager = widgetHostManager,
                        searchQuery = state.searchQuery,
                        contactSearchResults = state.contactSearchResults,
                        fileSearchResults = state.fileSearchResults,
                        shortcutSearchResults = state.shortcutSearchResults,
                        hasContactsPermission = state.permissionStatus.contactsAccess,
                        hasFilesPermission = state.permissionStatus.filesAccess,
                        hasAllFilesAccess = state.permissionStatus.allFilesAccess,
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        onSubmitSearch = viewModel::launchTopSearchMatch,
                        onVoiceSearchClick = viewModel::requestVoiceSearch,
                        onAskGeminiClick = viewModel::openGeminiAssistant,
                        onLaunchShortcut = viewModel::launchShortcut,
                        onOpenContact = viewModel::openContact,
                        onOpenFile = viewModel::openLocalFile,
                        onWebSearch = viewModel::launchWebSearch,
                        onRequestContactsPermission = {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        },
                        onRequestFilesPermission = triggerFilesPermission,
                        onRequestCalendarPermission = {
                            calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                        },
                        onAppClick = viewModel::launchApp,
                        onAppLongPress = viewModel::openAppOptions,
                        onClockClick = viewModel::onClockShortcutClick,
                        onDateClick = viewModel::openCalendarApp,
                        onDialerClick = viewModel::onDialerShortcutClick,
                        onCameraClick = viewModel::onCameraShortcutClick,
                        onQuickButtonClick = {
                            drawerOrigin = DIR_BOTTOM_TO_TOP
                            widgetsOrigin = DIR_BOTTOM_TO_TOP
                            subScreenOrigin = DIR_NONE
                            viewModel.onQuickButtonClick()
                        },
                        onOpenDrawerAtLetter = { letter ->
                            drawerOrigin = DIR_FROM_RIGHT
                            initialDrawerLetter = letter.ifBlank { null }
                            viewModel.openDrawer(focusSearch = false)
                        },
                        onOpenSettings = {
                            subScreenOrigin = DIR_NONE
                            viewModel.openSettings()
                        },
                        onTogglePrimaryHabitToday = viewModel::completePrimaryHabitToday,
                        onOpenHabits = {
                            subScreenOrigin = DIR_NONE
                            viewModel.openSubScreen(LauncherSubScreen.HABIT_TRACKER)
                        },
                        onOpenBlockNow = {
                            subScreenOrigin = DIR_NONE
                            viewModel.openSubScreen(LauncherSubScreen.BLOCK_NOW)
                        },
                        onOpenNotificationFilter = {
                            subScreenOrigin = DIR_NONE
                            viewModel.openSubScreen(LauncherSubScreen.NOTIFICATION_FILTER)
                        },
                        onBuiltInWidgetDimensionsChange = viewModel::setBuiltInWidgetDimensions,
                        onHostedWidgetDimensionsChange = viewModel::setHostedWidgetDimensions,
                        onMediaPlayPause = viewModel::toggleMediaPlayPause,
                        onMediaNext = viewModel::skipMediaNext,
                        onMediaPrevious = viewModel::skipMediaPrevious,
                        onSwipeUp = {
                            val origin = originForSwipeCallback(isSwipeUp = true)
                            drawerOrigin = origin
                            widgetsOrigin = origin
                            subScreenOrigin = origin
                            viewModel.onSwipeUpGesture()
                        },
                        onSwipeDown = {
                            val origin = originForSwipeCallback(isSwipeDown = true)
                            drawerOrigin = origin
                            widgetsOrigin = origin
                            subScreenOrigin = origin
                            viewModel.onSwipeDownGesture()
                        },
                        onSwipeLeft = {
                            val origin = originForSwipeCallback(isSwipeLeft = true)
                            drawerOrigin = origin
                            widgetsOrigin = origin
                            subScreenOrigin = origin
                            viewModel.onSwipeLeftGesture()
                        },
                        onSwipeRight = {
                            val origin = originForSwipeCallback(isSwipeRight = true)
                            drawerOrigin = origin
                            widgetsOrigin = origin
                            subScreenOrigin = origin
                            viewModel.onSwipeRightGesture()
                        },
                        onDoubleTap = viewModel::onDoubleTapHome,
                    )
                }

                // 3. Swipe-Up Widgets & Search Drawer (Direction-matched slide animation)
                AnimatedVisibility(
                    visible = state.isWidgetsDrawerOpen && state.activeSubScreen == null,
                    enter = directionalEnterTransition(widgetsOrigin),
                    exit = directionalExitTransition(widgetsOrigin),
                ) {
                    WidgetsBottomDrawerSheet(
                        preferences = prefs,
                        searchQuery = state.searchQuery,
                        filteredApps = state.filteredApps,
                        contactResults = state.contactSearchResults,
                        fileResults = state.fileSearchResults,
                        shortcutResults = state.shortcutSearchResults,
                        hasContactsPermission = state.permissionStatus.contactsAccess,
                        hasFilesPermission = state.permissionStatus.filesAccess,
                        hasAllFilesAccess = state.permissionStatus.allFilesAccess,
                        usageSummary = state.usageSummary,
                        widgetHostManager = widgetHostManager,
                        batteryPercent = batteryState.percent,
                        autoFocusSearch = state.openDrawerWithKeyboard,
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        onSubmitSearch = viewModel::launchTopSearchMatch,
                        onVoiceSearchClick = viewModel::requestVoiceSearch,
                        onAskGeminiClick = viewModel::openGeminiAssistant,
                        onLaunchApp = viewModel::launchApp,
                        onLaunchShortcut = viewModel::launchShortcut,
                        onOpenContact = viewModel::openContact,
                        onOpenFile = viewModel::openLocalFile,
                        onWebSearch = viewModel::launchWebSearch,
                        onRequestContactsPermission = {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        },
                        onRequestFilesPermission = triggerFilesPermission,
                        onOpenSettings = {
                            subScreenOrigin = DIR_NONE
                            viewModel.openSettings()
                        },
                        onOpenAllApps = {
                            drawerOrigin = widgetsOrigin
                            viewModel.openDrawer(focusSearch = false)
                        },
                        onOpenWidgetsManager = {
                            subScreenOrigin = DIR_NONE
                            viewModel.openSubScreen(LauncherSubScreen.WIDGETS_MANAGER)
                        },
                        onOpenHabits = {
                            subScreenOrigin = DIR_NONE
                            viewModel.openSubScreen(LauncherSubScreen.HABIT_TRACKER)
                        },
                        onOpenBlockNow = {
                            subScreenOrigin = DIR_NONE
                            viewModel.openSubScreen(LauncherSubScreen.BLOCK_NOW)
                        },
                        onTogglePrimaryHabitToday = viewModel::completePrimaryHabitToday,
                        onBuiltInWidgetDimensionsChange = viewModel::setBuiltInWidgetDimensions,
                        onHostedWidgetDimensionsChange = viewModel::setHostedWidgetDimensions,
                        onClose = viewModel::closeWidgetsDrawer,
                        openOrigin = widgetsOrigin,
                    )
                }

                // 4. Full App Drawer (Direction-matched slide animation from Bottom / Left / Right / Top)
                AnimatedVisibility(
                    visible = state.isDrawerOpen && state.activeSubScreen == null,
                    enter = directionalEnterTransition(drawerOrigin),
                    exit = directionalExitTransition(drawerOrigin),
                ) {
                    AppDrawerSheet(
                        recentlyInstalledApps = state.recentlyInstalledApps,
                        pinnedApps = state.pinnedApps,
                        allVisibleApps = state.visibleDrawerApps,
                        filteredApps = state.filteredApps,
                        sectionIndices = state.sectionIndices,
                        folders = state.activeFolders,
                        preferences = prefs,
                        packageNotificationCounts = state.packageNotificationCounts,
                        searchQuery = state.searchQuery,
                        contactSearchResults = state.contactSearchResults,
                        fileSearchResults = state.fileSearchResults,
                        shortcutSearchResults = state.shortcutSearchResults,
                        hasContactsPermission = state.permissionStatus.contactsAccess,
                        hasFilesPermission = state.permissionStatus.filesAccess,
                        hasAllFilesAccess = state.permissionStatus.allFilesAccess,
                        autoFocusSearch = state.openDrawerWithKeyboard,
                        initialLetterToScroll = initialDrawerLetter,
                        onInitialLetterConsumed = { initialDrawerLetter = null },
                        onSearchQueryChange = viewModel::onSearchQueryChange,
                        onSubmitSearch = viewModel::launchTopSearchMatch,
                        onVoiceSearchClick = viewModel::requestVoiceSearch,
                        onAskGeminiClick = viewModel::openGeminiAssistant,
                        onAppClick = viewModel::launchApp,
                        onAppLongPress = viewModel::openAppOptions,
                        onLaunchShortcut = viewModel::launchShortcut,
                        onOpenContact = viewModel::openContact,
                        onOpenFile = viewModel::openLocalFile,
                        onWebSearch = viewModel::launchWebSearch,
                        onRequestContactsPermission = {
                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                        },
                        onRequestFilesPermission = triggerFilesPermission,
                        onRemoveAppFromFolder = { pkg, folderId ->
                            viewModel.addOrToggleAppInFolder(pkg, folderId, null)
                        },
                        onOpenWidgetsDrawer = {
                            widgetsOrigin = drawerOrigin
                            viewModel.openWidgetsDrawer(focusSearch = false)
                        },
                        onOpenSettings = {
                            subScreenOrigin = DIR_NONE
                            viewModel.openSettings()
                        },
                        onClose = viewModel::closeDrawer,
                        openOrigin = drawerOrigin,
                    )
                }

                // 5. Sub-screens (Settings + Digital Wellbeing + Widgets Manager)
                AnimatedVisibility(
                    visible = state.activeSubScreen != null,
                    enter = directionalEnterTransition(subScreenOrigin),
                    exit = directionalExitTransition(subScreenOrigin),
                ) {
                    when (state.activeSubScreen) {
                        LauncherSubScreen.SETTINGS -> SettingsScreen(
                            preferences = prefs,
                            installedApps = state.installedApps,
                            pinnedApps = state.pinnedApps,
                            permissionStatus = state.permissionStatus,
                            isDefaultLauncher = state.isDefaultLauncher,
                            customWallpaperBitmap = customWallpaperBitmap,
                            batteryPercent = batteryState.percent,
                            systemIs24Hour = systemIs24Hour,
                            hasWriteSecureSettingsPermission = viewModel.hasWriteSecureSettingsPermission(),
                            onBack = viewModel::closeSettings,
                            onOpenSubScreen = viewModel::openSubScreen,
                            onThemeModeChange = viewModel::setThemeMode,
                            onWallpaperPresetChange = viewModel::setWallpaperPreset,
                            onLiveWallpaperChange = viewModel::setLiveWallpaperEnabled,
                            onGlassBlurIntensityChange = viewModel::setGlassBlurIntensity,
                            onDimWallpaperAmountChange = viewModel::setDimWallpaperAmount,
                            onHideStatusBarOnHomeChange = viewModel::setHideStatusBarOnHome,
                            onHideNavBarOnHomeChange = viewModel::setHideNavBarOnHome,
                            onCustomThemeColorsChange = viewModel::setCustomThemeColors,
                            onPickCustomWallpaper = { wallpaperPickerLauncher.launch("image/*") },
                            onClearCustomWallpaper = {
                                viewModel.setCustomWallpaperPath(null)
                                viewModel.setWallpaperPreset(WallpaperPreset.AURORA_DARK)
                            },
                            onGlassEffectChange = viewModel::setGlassEffectEnabled,
                            onMonochromeChange = viewModel::setMonochromeMode,
                            onOpenColorCorrectionSettings = viewModel::openColorCorrectionSettings,
                            onIconPackModeChange = viewModel::setIconPackMode,
                            onForceOutlineIconsChange = viewModel::setForceOutlineIcons,
                            onDrawerLayoutModeChange = viewModel::setDrawerLayoutMode,
                            onGridColumnsChange = viewModel::setGridColumns,
                            onDrawerIconSizeDpChange = viewModel::setDrawerIconSizeDp,
                            onShowDrawerAppIconsChange = viewModel::setShowDrawerAppIcons,
                            onShowDrawerRecentAppsChange = viewModel::setShowDrawerRecentApps,
                            onShowDrawerFavoriteAppsChange = viewModel::setShowDrawerFavoriteApps,
                            onFontFamilyChange = viewModel::setFontFamily,
                            onFontSizeScaleChange = viewModel::setFontSizeScale,
                            onHomeFontSizeMultiplierChange = viewModel::setHomeFontSizeMultiplier,
                            onDrawerFontSizeMultiplierChange = viewModel::setDrawerFontSizeMultiplier,
                            onClockFormatChange = viewModel::setClockFormat,
                            onClockStyleChange = viewModel::setClockStyle,
                            onClockRingShapeChange = viewModel::setClockRingShape,
                            onClockWeightChange = viewModel::setClockWeight,
                            onClockFontFamilyChange = viewModel::setClockFontFamily,
                            onClockHiddenChange = viewModel::setClockHidden,
                            onClockPositionChange = viewModel::setClockPosition,
                            onHomeRingModeChange = viewModel::setHomeRingMode,
                            onShowHomeGoalDotsChange = viewModel::setShowHomeGoalDots,
                            onChargingAnimationStyleChange = viewModel::setChargingAnimationStyle,
                            onFloatingBarStyleChange = viewModel::setFloatingBarStyle,
                            onCameraRingVisibilityChange = viewModel::setCameraRingVisibility,
                            onCameraRingAlignmentChange = viewModel::setCameraRingAlignment,
                            onUnifyPunchHoleWhenBarOffChange = viewModel::setUnifyDetailsIntoPunchHoleWhenBarOff,
                            onDateFormatChange = viewModel::setDateFormat,
                            onShowDockLabelsChange = viewModel::setShowDockLabels,
                            onAutoFocusSearchChange = viewModel::setAutoFocusSearch,
                            onShowChargingAnimationChange = viewModel::setShowChargingAnimation,
                            onMatchingLockScreenChange = viewModel::setMatchingLockScreenBackground,
                            onSyncLockWallpaperNow = viewModel::applyMatchingLockScreenWallpaperNow,
                            onSearchBarModeChange = viewModel::setSearchBarMode,
                            onSearchEngineChange = viewModel::setSearchEngine,
                            onHomeSearchPlacementChange = viewModel::setHomeSearchPlacement,
                            onDrawerSearchPlacementChange = viewModel::setDrawerSearchPlacement,
                            onSearchContactsEnabledChange = viewModel::setSearchContactsEnabled,
                            onSearchFilesEnabledChange = viewModel::setSearchFilesEnabled,
                            onSearchShortcutsEnabledChange = viewModel::setSearchShortcutsEnabled,
                            onSearchWebEnabledChange = viewModel::setSearchWebEnabled,
                            onShowHomeFavoritesChange = viewModel::setShowHomeFavorites,
                            onFavoritesDisplayModeChange = viewModel::setFavoritesDisplayMode,
                            onFavoritesPositionChange = viewModel::setFavoritesPosition,
                            onReorderPinnedPackages = viewModel::reorderPinnedPackages,
                            onUpsertFolder = viewModel::upsertFolder,
                            onDeleteFolder = viewModel::deleteFolder,
                            onFolderPlacementChange = viewModel::setFolderPlacement,
                            onFolderIconStyleChange = viewModel::setFolderIconStyle,
                            onFolderOpenStyleChange = viewModel::setFolderOpenStyle,
                            onShowMediaWidgetOnHomeChange = viewModel::setShowMediaWidgetOnHome,
                            onShowHomeNotificationBannerChange = viewModel::setShowHomeNotificationBanner,
                            onApplyCleanEmptyHome = viewModel::applyCleanEmptyHomePreset,
                            onShowQuickChipsOnHomeChange = viewModel::setShowQuickChipsOnHome,
                            onShowWidgetCarouselOnHomeChange = viewModel::setShowWidgetCarouselOnHome,
                            onShowCalendarStripOnHomeChange = viewModel::setShowCalendarStripOnHome,
                            onDisplayedCalendarIdsChange = viewModel::setDisplayedCalendarIds,
                            onWidgetsInSwipeUpDrawerOnlyChange = viewModel::setWidgetsInSwipeUpDrawerOnly,
                            onQuickButtonActionChange = viewModel::setQuickButtonAction,
                            onAlphabetRailBothSidesChange = viewModel::setAlphabetRailBothSides,
                            onShowAlphabetBarOnHomeChange = viewModel::setShowAlphabetBarOnHome,
                            onAlphabetBarPositionChange = viewModel::setAlphabetBarPosition,
                            onPhoneShortcutChange = viewModel::setPhoneShortcutPackage,
                            onCameraShortcutChange = viewModel::setCameraShortcutPackage,
                            onAlarmShortcutChange = viewModel::setAlarmShortcutPackage,
                            onSwipeUpGestureChange = viewModel::setSwipeUpGesture,
                            onSwipeDownGestureChange = viewModel::setSwipeDownGesture,
                            onSwipeLeftGestureChange = viewModel::setSwipeLeftGesture,
                            onSwipeRightGestureChange = viewModel::setSwipeRightGesture,
                            onDoubleTapToLockChange = viewModel::setDoubleTapToLock,
                            onToggleHiddenApp = viewModel::toggleHiddenApp,
                            onToggleLockedApp = viewModel::toggleLockedApp,
                            onSaveAppLockPin = viewModel::setAppLockPin,
                            onClearAppLockPin = viewModel::clearAppLockPin,
                            onUseBiometricAppLockChange = viewModel::setUseBiometricAppLock,
                            onHideLockedAppsInDrawerChange = viewModel::setHideLockedAppsInDrawer,
                            onShowNotificationBadgesChange = viewModel::setShowNotificationBadges,
                            onShowBadgesOnFavoritesChange = viewModel::setShowBadgesOnFavorites,
                            onShowBadgesOnFoldersChange = viewModel::setShowBadgesOnFolders,
                            onShowBadgesOnAppListChange = viewModel::setShowBadgesOnAppList,
                            onRefreshApps = viewModel::refreshInstalledApps,
                            onOpenHomeSettings = viewModel::openHomeSettings,
                            onOpenDeviceSettings = viewModel::openDeviceSettings,
                            onOpenLanguageSettings = viewModel::openLanguageSettings,
                            onAppLanguageTagChange = viewModel::setAppLanguageTag,
                            onRequestContactsPermission = {
                                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                            },
                            onRequestFilesPermission = triggerFilesPermission,
                            onRequestCalendarPermission = {
                                calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                            },
                            onResetPreferences = viewModel::resetPreferences,
                            onOpenAppInfo = viewModel::openOwnAppInfo,
                            onOpenUsageAccess = viewModel::openUsageAccessSettings,
                            onOpenAccessibility = viewModel::openAccessibilitySettings,
                        )

                        LauncherSubScreen.ONBOARDING -> OnboardingScreen(
                            permissionStatus = state.permissionStatus,
                            onRequestUsageAccess = viewModel::openUsageAccessSettings,
                            onRequestOverlay = viewModel::openOverlayPermissionSettings,
                            onRequestAccessibility = viewModel::openAccessibilitySettings,
                            onRequestNotificationListener = viewModel::openNotificationListenerSettings,
                            onRequestBatteryOptimization = viewModel::openBatteryOptimizationSettings,
                            onFinishSetup = viewModel::completeOnboarding,
                            onOpenAppInfo = viewModel::openOwnAppInfo,
                        )

                        LauncherSubScreen.MINDFUL_DELAY -> MindfulDelayScreen(
                            preferences = prefs,
                            installedApps = state.installedApps,
                            isPrecisionModeActive = state.permissionStatus.accessibilityPrecision,
                            hasOverlayPermission = state.permissionStatus.overlayPermission,
                            onBack = viewModel::navigateBackFromSubScreen,
                            onOpenPrecisionSettings = viewModel::openAccessibilitySettings,
                            onOpenOverlaySettings = viewModel::openOverlayPermissionSettings,
                            onInAppReminderChange = viewModel::setInAppReminderActive,
                            onFloatingProgressBarChange = viewModel::setFloatingProgressBar,
                            onFloatingBarStyleChange = viewModel::setFloatingBarStyle,
                            onFloatingProgressBarAllAppsChange = viewModel::setFloatingProgressBarAllApps,
                            onCameraRingVisibilityChange = viewModel::setCameraRingVisibility,
                            onMindfulDelayEnabledChange = viewModel::setMindfulLaunchDelayEnabled,
                            onMindfulDelaySecondsChange = viewModel::setMindfulDelaySeconds,
                            onReminderIntervalChange = viewModel::setReminderIntervalMinutes,
                            onTimeOverActionChange = viewModel::setTimeOverAction,
                            onExitAndBlockMinutesChange = viewModel::setExitAndBlockMinutes,
                            onDailyHeavyUseWarningChange = viewModel::setDailyHeavyUseWarningMinutes,
                            onToggleAppMonitored = viewModel::toggleMindfulMonitoredApp,
                        )

                        LauncherSubScreen.BLOCK_NOW -> BlockNowScreen(
                            installedApps = state.installedApps,
                            activeBlockedApps = prefs.blockedApps,
                            usageSummary = state.usageSummary,
                            initialSelectedPackage = blockInitialPackage,
                            onBack = {
                                blockInitialPackage = null
                                viewModel.navigateBackFromSubScreen()
                            },
                            onGrantUsageAccess = viewModel::openUsageAccessSettings,
                            onBlockApps = viewModel::blockAppsForDuration,
                            onUnblockApp = viewModel::unblockApp,
                        )

                        LauncherSubScreen.BLOCKING_SCHEDULES -> BlockingSchedulesScreen(
                            schedules = prefs.blockingSchedules,
                            installedApps = state.installedApps,
                            onBack = viewModel::navigateBackFromSubScreen,
                            onToggleSchedule = viewModel::toggleScheduleEnabled,
                            onSaveSchedule = viewModel::upsertSchedule,
                            onDeleteSchedule = viewModel::deleteSchedule,
                        )

                        LauncherSubScreen.SHORT_VIDEOS -> ShortVideosBlockerScreen(
                            preferences = prefs,
                            isPrecisionModeActive = state.permissionStatus.accessibilityPrecision,
                            onBack = viewModel::navigateBackFromSubScreen,
                            onOpenPrecisionSettings = viewModel::openAccessibilitySettings,
                            onMasterEnabledChange = viewModel::setShortVideosMasterEnabled,
                            onInstagramReelsChange = viewModel::setBlockInstagramReels,
                            onYoutubeShortsChange = viewModel::setBlockYoutubeShorts,
                            onFacebookReelsChange = viewModel::setBlockFacebookReels,
                            onSnapchatSpotlightChange = viewModel::setBlockSnapchatSpotlight,
                        )

                        LauncherSubScreen.SCREEN_TIME -> ScreenTimeScreen(
                            usageSummary = state.usageSummary,
                            onBack = viewModel::navigateBackFromSubScreen,
                            onGrantUsageAccess = viewModel::openUsageAccessSettings,
                            onOpenSchedules = { viewModel.openSubScreen(LauncherSubScreen.BLOCKING_SCHEDULES) },
                            onOpenNotificationFilter = { viewModel.openSubScreen(LauncherSubScreen.NOTIFICATION_FILTER) },
                        )

                        LauncherSubScreen.NOTIFICATION_FILTER -> NotificationFilterScreen(
                            preferences = prefs,
                            installedApps = state.installedApps,
                            filteredNotifications = state.filteredNotifications,
                            hasListenerPermission = state.permissionStatus.notificationListener,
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
                            onHomeRingModeChange = viewModel::setHomeRingMode,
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
                            usageSummary = state.usageSummary,
                            widgetHostManager = widgetHostManager,
                            batteryPercent = batteryState.percent,
                            onBack = viewModel::navigateBackFromSubScreen,
                            onShowHomeWidgetsChange = viewModel::setShowHomeWidgets,
                            onToggleBuiltInWidget = viewModel::toggleBuiltInWidget,
                            onBuiltInWidgetSizeChange = viewModel::setBuiltInWidgetSize,
                            onBuiltInWidgetDimensionsChange = viewModel::setBuiltInWidgetDimensions,
                            onRequestAddAndroidWidget = { provider ->
                                val widgetId = widgetHostManager.allocateAppWidgetId()
                                val bound = widgetHostManager.bindAppWidgetIfAllowed(widgetId, provider.provider)
                                if (bound) {
                                    val cfgIntent = widgetHostManager.createConfigureIntent(provider, widgetId)
                                    if (cfgIntent != null) {
                                        pendingBindProvider = provider
                                        pendingBindWidgetId = widgetId
                                        runCatching { widgetConfigureLauncher.launch(cfgIntent) }.onFailure {
                                            viewModel.addHostedWidget(
                                                HostedWidgetRecord(
                                                    appWidgetId = widgetId,
                                                    providerPackage = provider.provider.packageName,
                                                    providerClass = provider.provider.className,
                                                    label = widgetHostManager.loadProviderLabel(provider),
                                                    size = WidgetSize.MEDIUM,
                                                ),
                                            )
                                            pendingBindProvider = null
                                            pendingBindWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                                        }
                                    } else {
                                        viewModel.addHostedWidget(
                                            HostedWidgetRecord(
                                                appWidgetId = widgetId,
                                                providerPackage = provider.provider.packageName,
                                                providerClass = provider.provider.className,
                                                label = widgetHostManager.loadProviderLabel(provider),
                                                size = WidgetSize.MEDIUM,
                                            ),
                                        )
                                    }
                                } else {
                                    pendingBindProvider = provider
                                    pendingBindWidgetId = widgetId
                                    runCatching {
                                        widgetBindLauncher.launch(widgetHostManager.createBindIntent(widgetId, provider.provider))
                                    }.onFailure {
                                        widgetHostManager.deleteAppWidgetId(widgetId)
                                        pendingBindProvider = null
                                        pendingBindWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
                                        viewModel.showMessage("Widget binding requires launcher host permission")
                                    }
                                }
                            },
                            onRemoveHostedWidget = { id ->
                                viewModel.removeHostedWidget(id)
                                widgetHostManager.deleteAppWidgetId(id)
                            },
                            onHostedWidgetSizeChange = viewModel::setHostedWidgetSize,
                            onHostedWidgetDimensionsChange = viewModel::setHostedWidgetDimensions,
                            onTogglePrimaryHabitToday = viewModel::completePrimaryHabitToday,
                            onOpenHabits = { viewModel.openSubScreen(LauncherSubScreen.HABIT_TRACKER) },
                            onOpenBlockNow = { viewModel.openSubScreen(LauncherSubScreen.BLOCK_NOW) },
                        )

                        null -> Unit
                    }
                }

                // 6. Fullscreen Mindful Launch Delay Overlay
                val mindfulApp = state.mindfulPromptApp
                if (mindfulApp != null) {
                    MindfulLaunchDelayOverlay(
                        app = mindfulApp,
                        delaySeconds = prefs.mindfulDelaySeconds,
                        onComplete = { viewModel.proceedAfterMindfulDelay(mindfulApp) },
                        onClose = viewModel::cancelMindfulDelay,
                    )
                }

                // 7. Fullscreen Blocked Intercept Screen ("Ouch!")
                val blockedInfo = state.blockedIntercept
                if (blockedInfo != null) {
                    BlockedInterceptScreen(
                        blockInfo = blockedInfo,
                        onClose = viewModel::dismissBlockedIntercept,
                    )
                }

                // 8. App Lock / Private Space PIN & Biometric Verification Dialog
                val lockedApp = state.pendingLockedApp
                if (lockedApp != null) {
                    AppLockVerifyDialog(
                        appLabel = lockedApp.label,
                        hasPinConfigured = prefs.appLockPinHash.isNotBlank(),
                        useBiometric = prefs.useBiometricAppLock,
                        onVerifyPin = viewModel::verifyAppLockPin,
                        onBiometricSuccess = viewModel::onAppLockBiometricSuccess,
                        onDismiss = viewModel::dismissAppLockPrompt,
                    )
                }

                // 9. App Long-Press / Swipe Actions Bottom Sheet
                val selectedMenuApp = state.selectedAppForMenu
                if (selectedMenuApp != null) {
                    val isPinned = selectedMenuApp.packageName in state.pinnedPackageSet
                    val isHidden = selectedMenuApp.packageName in prefs.hiddenPackages
                    val isLocked = selectedMenuApp.packageName in prefs.lockedPackages
                    val iconOverride = prefs.customAppIconOverrides[selectedMenuApp.packageName]
                        ?: com.minimalistic.craftlauncher.data.model.AppIconOverride.FOLLOW_PACK

                    AppOptionsBottomSheet(
                        app = selectedMenuApp,
                        isPinned = isPinned,
                        isHidden = isHidden,
                        isLocked = isLocked,
                        currentIconOverride = iconOverride,
                        shortcuts = state.selectedAppShortcuts,
                        folders = state.activeFolders,
                        onDismiss = viewModel::dismissAppOptions,
                        onOpenApp = {
                            viewModel.dismissAppOptions()
                            viewModel.launchApp(selectedMenuApp)
                        },
                        onLaunchShortcut = viewModel::launchShortcut,
                        onTogglePin = { viewModel.togglePinApp(selectedMenuApp) },
                        onAddToFolder = { folderId, newFolderName ->
                            viewModel.addOrToggleAppInFolder(
                                packageName = selectedMenuApp.packageName,
                                folderId = folderId,
                                newFolderName = newFolderName,
                            )
                        },
                        onRenameApp = { newName ->
                            viewModel.setAppRename(selectedMenuApp.packageName, newName)
                        },
                        onChangeIconOverride = { override ->
                            viewModel.setAppIconOverride(selectedMenuApp.packageName, override)
                        },
                        onToggleHidden = {
                            viewModel.toggleHiddenApp(selectedMenuApp.packageName)
                            viewModel.dismissAppOptions()
                        },
                        onToggleLock = {
                            viewModel.toggleLockedApp(selectedMenuApp.packageName)
                        },
                        onBlockNow = {
                            blockInitialPackage = selectedMenuApp.packageName
                            viewModel.dismissAppOptions()
                            viewModel.openSubScreen(LauncherSubScreen.BLOCK_NOW)
                        },
                        onAppInfo = { viewModel.openAppInfo(selectedMenuApp) },
                        onUninstall = { viewModel.requestUninstall(selectedMenuApp) },
                    )
                }

                // 10. In-App Folder Browser Dialog (opens matched File Manager folders directly)
                val folderState = state.folderBrowser
                if (folderState != null) {
                    FolderBrowserDialog(
                        state = folderState,
                        onOpenChild = viewModel::openLocalFile,
                        onOpenInFilesApp = viewModel::openFolderInSystemFiles,
                        onDismiss = viewModel::dismissFolderBrowser,
                    )
                }
            }
        }
    }
}

private fun directionalEnterTransition(origin: Int) = when (origin) {
    DIR_NONE -> fadeIn(tween(200))
    DIR_FROM_LEFT, DIR_FROM_RIGHT -> {
        val (signX, _) = initialOffsetSignForOrigin(origin)
        slideInHorizontally(
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            initialOffsetX = { it * signX },
        ) + fadeIn(tween(120), initialAlpha = 0.88f)
    }
    DIR_TOP_TO_BOTTOM, DIR_BOTTOM_TO_TOP -> {
        val (_, signY) = initialOffsetSignForOrigin(origin)
        slideInVertically(
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
            initialOffsetY = { it * signY },
        ) + fadeIn(tween(120), initialAlpha = 0.88f)
    }
    else -> fadeIn(tween(200))
}

private fun directionalExitTransition(origin: Int) = when (origin) {
    DIR_NONE -> fadeOut(tween(180))
    DIR_FROM_LEFT, DIR_FROM_RIGHT -> {
        val (signX, _) = initialOffsetSignForOrigin(origin)
        slideOutHorizontally(
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            targetOffsetX = { it * signX },
        ) + fadeOut(tween(220), targetAlpha = 0.85f)
    }
    DIR_TOP_TO_BOTTOM, DIR_BOTTOM_TO_TOP -> {
        val (_, signY) = initialOffsetSignForOrigin(origin)
        slideOutVertically(
            animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
            targetOffsetY = { it * signY },
        ) + fadeOut(tween(220), targetAlpha = 0.85f)
    }
    else -> fadeOut(tween(180))
}

private fun launchVoiceSpeechIntent(
    launcher: androidx.activity.result.ActivityResultLauncher<Intent>,
    context: Context,
) {
    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to search Minimalistic Craft")
    }
    runCatching { launcher.launch(intent) }.onFailure {
        // Silent safe fallback if Speech engine unavailable on device
    }
}

private fun copyWallpaperToLocalStorage(context: Context, uri: Uri): String? {
    return runCatching {
        val destFile = File(context.filesDir, "custom_wallpaper_${System.currentTimeMillis()}.jpg")
        // Remove previous wallpaper files to conserve local app storage
        context.filesDir.listFiles { _, name -> name.startsWith("custom_wallpaper_") }
            ?.forEach { it.delete() }
        context.contentResolver.openInputStream(uri)?.use { input ->
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
        }
        destFile.absolutePath
    }.getOrNull()
}

private data class BatterySnapshot(
    val percent: Int = 85,
    val isCharging: Boolean = false,
)

@Composable
private fun rememberBatteryStatusState(context: Context): BatterySnapshot {
    var snapshot by remember { mutableStateOf(readBatterySnapshot(context)) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                snapshot = readBatteryFromIntent(intent) ?: readBatterySnapshot(context)
            }
        }
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val initial = ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        readBatteryFromIntent(initial)?.let { snapshot = it }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
    return snapshot
}

private fun readBatterySnapshot(context: Context): BatterySnapshot {
    val intent = runCatching {
        ContextCompat.registerReceiver(
            context,
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }.getOrNull()
    return readBatteryFromIntent(intent) ?: BatterySnapshot()
}

private fun readBatteryFromIntent(intent: Intent?): BatterySnapshot? {
    if (intent == null) return null
    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 85
    return BatterySnapshot(percent = pct, isCharging = charging)
}
