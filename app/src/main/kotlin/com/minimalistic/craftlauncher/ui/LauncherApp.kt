package com.minimalistic.craftlauncher.ui

import android.app.role.RoleManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.minimalistic.craftlauncher.ui.components.AppOptionsBottomSheet
import com.minimalistic.craftlauncher.ui.drawer.AppDrawerSheet
import com.minimalistic.craftlauncher.ui.home.HomeScreen
import com.minimalistic.craftlauncher.ui.launcher.LauncherViewModel
import com.minimalistic.craftlauncher.ui.settings.SettingsScreen
import com.minimalistic.craftlauncher.ui.theme.MinimalisticCraftLauncherTheme
import com.minimalistic.craftlauncher.util.AppIconLoader
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun LauncherApp(
    viewModel: LauncherViewModel,
    iconLoader: AppIconLoader,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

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

    // Track screen height for interactive swipe-up / swipe-down drawer animation
    var containerHeightPx by remember { mutableFloatStateOf(2000f) }
    val drawerOffsetPx = remember { Animatable(2000f) }

    LaunchedEffect(containerHeightPx, uiState.isDrawerOpen) {
        val target = if (uiState.isDrawerOpen) 0f else containerHeightPx
        drawerOffsetPx.animateTo(
            targetValue = target,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }

    val settleDrawer: (Float) -> Unit = { lastDelta ->
        val progressOpen = 1f - (drawerOffsetPx.value / containerHeightPx.coerceAtLeast(1f))
        val shouldOpen = when {
            lastDelta < -6f -> true
            lastDelta > 6f -> false
            else -> progressOpen > 0.35f
        }
        viewModel.setDrawerOpenState(shouldOpen)
        coroutineScope.launch {
            drawerOffsetPx.animateTo(
                targetValue = if (shouldOpen) 0f else containerHeightPx,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
    }

    // Intercept Back so launcher handles Drawer/Settings/Sheet navigation and never exits Home
    BackHandler(enabled = true) {
        when {
            uiState.selectedAppForMenu != null -> viewModel.dismissAppOptions()
            uiState.isSettingsOpen -> viewModel.closeSettings()
            uiState.isDrawerOpen -> viewModel.closeDrawer()
        }
    }

    MinimalisticCraftLauncherTheme(themeMode = uiState.preferences.themeMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { size ->
                    val newHeight = size.height.toFloat().coerceAtLeast(1f)
                    val wasClosed = !uiState.isDrawerOpen && drawerOffsetPx.value >= containerHeightPx * 0.95f
                    containerHeightPx = newHeight
                    if (wasClosed) {
                        coroutineScope.launch {
                            drawerOffsetPx.snapTo(newHeight)
                        }
                    }
                },
        ) {
            val drawerVisibilityFraction =
                (1f - (drawerOffsetPx.value / containerHeightPx.coerceAtLeast(1f)))
                    .coerceIn(0f, 1f)

            HomeScreen(
                pinnedApps = uiState.pinnedApps,
                clockFormat = uiState.preferences.clockFormat,
                showDockLabels = uiState.preferences.showDockLabels,
                isDefaultLauncher = uiState.isDefaultLauncher,
                iconLoader = iconLoader,
                onOpenDrawer = { viewModel.openDrawer() },
                onOpenSettings = { viewModel.openSettings() },
                onSetDefaultLauncher = requestDefaultLauncher,
                onAppClick = { viewModel.launchApp(it) },
                onAppLongPress = { viewModel.openAppOptions(it) },
                onClockClick = { viewModel.openClockApp() },
                onCalendarClick = { viewModel.openCalendarApp() },
                onSwipeUpDelta = { delta ->
                    coroutineScope.launch {
                        val next = (drawerOffsetPx.value + delta).coerceIn(0f, containerHeightPx)
                        drawerOffsetPx.snapTo(next)
                    }
                },
                onSwipeUpRelease = settleDrawer,
                modifier = Modifier.graphicsLayer {
                    alpha = 1f - (drawerVisibilityFraction * 0.35f)
                    scaleX = 1f - (drawerVisibilityFraction * 0.03f)
                    scaleY = 1f - (drawerVisibilityFraction * 0.03f)
                },
            )

            if (drawerVisibilityFraction > 0.01f || uiState.isDrawerOpen) {
                AppDrawerSheet(
                    apps = uiState.filteredApps,
                    pinnedPackageSet = uiState.pinnedPackageSet,
                    sectionIndices = uiState.sectionIndices,
                    searchQuery = uiState.searchQuery,
                    gridColumns = uiState.preferences.gridColumns,
                    autoFocusSearch = uiState.preferences.autoFocusSearch,
                    isDrawerFullyOpen = uiState.isDrawerOpen && drawerVisibilityFraction > 0.96f,
                    isLoading = uiState.isLoading,
                    iconLoader = iconLoader,
                    onSearchQueryChange = { viewModel.onSearchQueryChange(it) },
                    onClearSearch = { viewModel.clearSearch() },
                    onAppClick = { viewModel.launchApp(it) },
                    onAppLongPress = { viewModel.openAppOptions(it) },
                    onLaunchTopMatch = { viewModel.launchTopSearchMatch() },
                    onOpenSettings = { viewModel.openSettings() },
                    onHeaderDragDelta = { delta ->
                        coroutineScope.launch {
                            val next = (drawerOffsetPx.value + delta).coerceIn(0f, containerHeightPx)
                            drawerOffsetPx.snapTo(next)
                        }
                    },
                    onHeaderDragRelease = settleDrawer,
                    modifier = Modifier
                        .offset { IntOffset(0, drawerOffsetPx.value.roundToInt()) }
                        .graphicsLayer {
                            alpha = (drawerVisibilityFraction * 1.4f).coerceIn(0f, 1f)
                        },
                )
            }

            AnimatedVisibility(
                visible = uiState.isSettingsOpen,
                enter = slideInHorizontally { it } + fadeIn(),
                exit = slideOutHorizontally { it } + fadeOut(),
            ) {
                SettingsScreen(
                    preferences = uiState.preferences,
                    isDefaultLauncher = uiState.isDefaultLauncher,
                    onBack = { viewModel.closeSettings() },
                    onThemeModeChange = { viewModel.setThemeMode(it) },
                    onGridColumnsChange = { viewModel.setGridColumns(it) },
                    onClockFormatChange = { viewModel.setClockFormat(it) },
                    onShowDockLabelsChange = { viewModel.setShowDockLabels(it) },
                    onAutoFocusSearchChange = { viewModel.setAutoFocusSearch(it) },
                    onSetDefaultLauncher = requestDefaultLauncher,
                    onOpenWallpaperPicker = { viewModel.openWallpaperPicker() },
                    onResetPreferences = { viewModel.resetPreferences() },
                )
            }

            uiState.selectedAppForMenu?.let { selectedApp ->
                AppOptionsBottomSheet(
                    app = selectedApp,
                    isPinned = selectedApp.packageName in uiState.pinnedPackageSet,
                    iconLoader = iconLoader,
                    onDismiss = { viewModel.dismissAppOptions() },
                    onTogglePin = { viewModel.togglePinApp(selectedApp) },
                    onAppInfo = { viewModel.openAppInfo(selectedApp) },
                    onUninstall = { viewModel.requestUninstall(selectedApp) },
                )
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp),
            )
        }
    }
}
