package com.minimalistic.craftlauncher.ui.settings

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppFolderRecord
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.CameraRingVisibility
import com.minimalistic.craftlauncher.data.model.ChargingAnimationStyle
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.ClockRingShape
import com.minimalistic.craftlauncher.data.model.ClockStyle
import com.minimalistic.craftlauncher.data.model.ClockWeightOption
import com.minimalistic.craftlauncher.data.model.DateFormatStyle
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
import com.minimalistic.craftlauncher.data.model.GestureActionType
import com.minimalistic.craftlauncher.data.model.HomeRingMode
import com.minimalistic.craftlauncher.data.model.HomeSearchPlacement
import com.minimalistic.craftlauncher.data.model.IconPackMode
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.PermissionStatus
import com.minimalistic.craftlauncher.data.model.QuickButtonAction
import com.minimalistic.craftlauncher.data.model.SearchBarMode
import com.minimalistic.craftlauncher.data.model.SearchEngine
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.model.WallpaperPreset
import com.minimalistic.craftlauncher.ui.components.AppLockPinSetupDialog
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.MinimalSwitchRow
import com.minimalistic.craftlauncher.ui.components.MinimalTopBar
import com.minimalistic.craftlauncher.ui.launcher.LauncherSubScreen
import com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor
import kotlin.math.roundToInt

private enum class SettingsDialogType {
    THEME_MODE,
    CUSTOM_THEME_COLORS,
    WALLPAPER_PRESET,
    ICON_PACK,
    CLOCK_STYLE,
    CLOCK_RING_SHAPE,
    CLOCK_WEIGHT,
    CLOCK_FONT,
    CLOCK_POSITION,
    HOME_RING_MODE,
    CHARGING_STYLE,
    FLOATING_BAR_STYLE,
    CAMERA_RING_VISIBILITY,
    CAMERA_RING_CALIBRATION,
    DRAWER_LAYOUT,
    GRID_COLUMNS,
    FONT_FAMILY,
    FONT_SIZE,
    TIME_FORMAT,
    DATE_FORMAT,
    FAVORITES_DISPLAY_MODE,
    FAVORITES_POSITION,
    REORDER_FAVORITES,
    FOLDER_MANAGER,
    FOLDER_PLACEMENT,
    FOLDER_ICON_STYLE,
    FOLDER_OPEN_STYLE,
    DISPLAYED_CALENDARS,
    SEARCH_MODE,
    SEARCH_ENGINE,
    HOME_SEARCH_PLACEMENT,
    DRAWER_SEARCH_PLACEMENT,
    QUICK_BUTTON,
    PHONE_SHORTCUT,
    CAMERA_SHORTCUT,
    ALARM_SHORTCUT,
    SWIPE_UP_GESTURE,
    SWIPE_DOWN_GESTURE,
    SWIPE_LEFT_GESTURE,
    SWIPE_RIGHT_GESTURE,
    HIDDEN_APPS,
    LOCKED_APPS,
    APP_LOCK_PIN,
    LANGUAGE,
    ABOUT,
    RESET_CONFIRM,
}

private data class DeviceCalendarOption(
    val id: String,
    val displayName: String,
    val accountName: String,
)

@Composable
fun SettingsScreen(
    preferences: LauncherPreferences,
    installedApps: List<AppInfo>,
    pinnedApps: List<AppInfo>,
    permissionStatus: PermissionStatus,
    isDefaultLauncher: Boolean,
    customWallpaperBitmap: ImageBitmap?,
    batteryPercent: Int,
    systemIs24Hour: Boolean,
    hasWriteSecureSettingsPermission: Boolean,
    onBack: () -> Unit,
    onOpenSubScreen: (LauncherSubScreen) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onWallpaperPresetChange: (WallpaperPreset) -> Unit,
    onLiveWallpaperChange: (Boolean) -> Unit,
    onGlassBlurIntensityChange: (Float) -> Unit,
    onDimWallpaperAmountChange: (Float) -> Unit,
    onHideStatusBarOnHomeChange: (Boolean) -> Unit,
    onHideNavBarOnHomeChange: (Boolean) -> Unit,
    onCustomThemeColorsChange: (Long, Long) -> Unit,
    onPickCustomWallpaper: () -> Unit,
    onClearCustomWallpaper: () -> Unit,
    onGlassEffectChange: (Boolean) -> Unit,
    onMonochromeChange: (Boolean) -> Unit,
    onOpenColorCorrectionSettings: () -> Unit,
    onIconPackModeChange: (IconPackMode) -> Unit,
    onForceOutlineIconsChange: (Boolean) -> Unit,
    onDrawerLayoutModeChange: (DrawerLayoutMode) -> Unit,
    onGridColumnsChange: (Int) -> Unit,
    onDrawerIconSizeDpChange: (Int) -> Unit,
    onShowDrawerAppIconsChange: (Boolean) -> Unit,
    onShowDrawerRecentAppsChange: (Boolean) -> Unit,
    onShowDrawerFavoriteAppsChange: (Boolean) -> Unit,
    onFontFamilyChange: (FontFamilyOption) -> Unit,
    onFontSizeScaleChange: (FontSizeScale) -> Unit,
    onHomeFontSizeMultiplierChange: (Float) -> Unit,
    onDrawerFontSizeMultiplierChange: (Float) -> Unit,
    onClockFormatChange: (ClockFormat) -> Unit,
    onClockStyleChange: (ClockStyle) -> Unit,
    onClockRingShapeChange: (ClockRingShape) -> Unit,
    onClockWeightChange: (ClockWeightOption) -> Unit,
    onClockFontFamilyChange: (FontFamilyOption?) -> Unit,
    onClockHiddenChange: (Boolean) -> Unit,
    onClockPositionChange: (Float, Float) -> Unit,
    onHomeRingModeChange: (HomeRingMode) -> Unit,
    onShowHomeGoalDotsChange: (Boolean) -> Unit,
    onChargingAnimationStyleChange: (ChargingAnimationStyle) -> Unit,
    onFloatingBarStyleChange: (FloatingBarStyle) -> Unit,
    onCameraRingVisibilityChange: (CameraRingVisibility) -> Unit,
    onCameraRingAlignmentChange: (Int, Int, Float) -> Unit,
    onUnifyPunchHoleWhenBarOffChange: (Boolean) -> Unit,
    onDateFormatChange: (DateFormatStyle) -> Unit,
    onShowDockLabelsChange: (Boolean) -> Unit,
    onAutoFocusSearchChange: (Boolean) -> Unit,
    onShowChargingAnimationChange: (Boolean) -> Unit,
    onMatchingLockScreenChange: (Boolean) -> Unit,
    onSyncLockWallpaperNow: () -> Unit,
    onSearchBarModeChange: (SearchBarMode) -> Unit,
    onSearchEngineChange: (SearchEngine) -> Unit,
    onHomeSearchPlacementChange: (HomeSearchPlacement) -> Unit,
    onDrawerSearchPlacementChange: (DrawerSearchPlacement) -> Unit,
    onSearchContactsEnabledChange: (Boolean) -> Unit,
    onSearchFilesEnabledChange: (Boolean) -> Unit,
    onSearchShortcutsEnabledChange: (Boolean) -> Unit,
    onSearchWebEnabledChange: (Boolean) -> Unit,
    onShowHomeFavoritesChange: (Boolean) -> Unit,
    onFavoritesDisplayModeChange: (FavoritesDisplayMode) -> Unit,
    onFavoritesPositionChange: (Float, Float) -> Unit,
    onReorderPinnedPackages: (List<String>) -> Unit,
    onUpsertFolder: (AppFolderRecord) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onFolderPlacementChange: (FolderDrawerPlacement) -> Unit,
    onFolderIconStyleChange: (FolderIconStyle) -> Unit,
    onFolderOpenStyleChange: (FolderOpenStyle) -> Unit,
    onShowMediaWidgetOnHomeChange: (Boolean) -> Unit,
    onShowHomeNotificationBannerChange: (Boolean) -> Unit,
    onApplyCleanEmptyHome: (Boolean) -> Unit,
    onShowQuickChipsOnHomeChange: (Boolean) -> Unit,
    onShowWidgetCarouselOnHomeChange: (Boolean) -> Unit,
    onShowCalendarStripOnHomeChange: (Boolean) -> Unit,
    onDisplayedCalendarIdsChange: (Set<String>) -> Unit,
    onWidgetsInSwipeUpDrawerOnlyChange: (Boolean) -> Unit,
    onQuickButtonActionChange: (QuickButtonAction) -> Unit,
    onAlphabetRailBothSidesChange: (Boolean) -> Unit,
    onShowAlphabetBarOnHomeChange: (Boolean) -> Unit,
    onAlphabetBarPositionChange: (Float) -> Unit,
    onPhoneShortcutChange: (String) -> Unit,
    onCameraShortcutChange: (String) -> Unit,
    onAlarmShortcutChange: (String) -> Unit,
    onSwipeUpGestureChange: (GestureAction) -> Unit,
    onSwipeDownGestureChange: (GestureAction) -> Unit,
    onSwipeLeftGestureChange: (GestureAction) -> Unit,
    onSwipeRightGestureChange: (GestureAction) -> Unit,
    onDoubleTapToLockChange: (Boolean) -> Unit,
    onToggleHiddenApp: (String) -> Unit,
    onToggleLockedApp: (String) -> Unit,
    onSaveAppLockPin: (String) -> Unit,
    onClearAppLockPin: () -> Unit,
    onUseBiometricAppLockChange: (Boolean) -> Unit,
    onHideLockedAppsInDrawerChange: (Boolean) -> Unit,
    onShowNotificationBadgesChange: (Boolean) -> Unit,
    onShowBadgesOnFavoritesChange: (Boolean) -> Unit,
    onShowBadgesOnFoldersChange: (Boolean) -> Unit,
    onShowBadgesOnAppListChange: (Boolean) -> Unit,
    onRefreshApps: () -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenDeviceSettings: () -> Unit,
    onOpenLanguageSettings: () -> Unit,
    onAppLanguageTagChange: (String) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestFilesPermission: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onResetPreferences: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var expandedAppearance by remember { mutableStateOf(true) }
    var expandedHomeNotifications by remember { mutableStateOf(true) }
    var expandedNavigationSearch by remember { mutableStateOf(true) }
    var expandedSystem by remember { mutableStateOf(false) }
    var activeDialog by remember { mutableStateOf<SettingsDialogType?>(null) }

    val primaryHabit = preferences.habits.firstOrNull { it.isPrimary } ?: preferences.habits.firstOrNull()
    val hasCalendarPermission = remember(context) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(launcherBackdropColor())
            .navigationBarsPadding(),
    ) {
        MinimalTopBar(title = "Settings", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Sticky / Top Live A-to-Z Preview Card reflecting every single tweak in real time
            item(key = "live_preview") {
                SettingsLivePreviewCard(
                    preferences = preferences,
                    pinnedApps = pinnedApps,
                    customWallpaperBitmap = customWallpaperBitmap,
                    batteryPercent = batteryPercent,
                    systemIs24Hour = systemIs24Hour,
                )
            }

            // Digital Wellbeing & Focus Suite
            item(key = "wellbeing_suite") {
                MinimalSectionCard {
                    Text(
                        text = "DIGITAL WELLBEING & FOCUS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    SettingsActionRow(
                        iconRes = R.drawable.ic_timer,
                        title = "In-app time reminder",
                        subtitle = if (preferences.inAppReminderActive) {
                            "${preferences.reminderIntervalMinutes}m · Bar style: ${preferences.floatingBarStyle.label}"
                        } else {
                            "Inactive"
                        },
                        onClick = { onOpenSubScreen(LauncherSubScreen.MINDFUL_DELAY) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        iconRes = R.drawable.ic_block,
                        title = "Block now",
                        subtitle = "${preferences.blockedApps.count { it.isActiveAt(System.currentTimeMillis()) }} app(s) blocked",
                        onClick = { onOpenSubScreen(LauncherSubScreen.BLOCK_NOW) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        iconRes = R.drawable.ic_schedule,
                        title = "Blocking schedules",
                        subtitle = "${preferences.blockingSchedules.count { it.enabled }} active schedule(s)",
                        onClick = { onOpenSubScreen(LauncherSubScreen.BLOCKING_SCHEDULES) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        iconRes = R.drawable.ic_chart,
                        title = "Screen time & usage trends",
                        subtitle = if (permissionStatus.usageAccess) "Live usage breakdown" else "Grant Usage Access",
                        onClick = { onOpenSubScreen(LauncherSubScreen.SCREEN_TIME) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        iconRes = R.drawable.ic_notifications,
                        title = "Notification filter",
                        subtitle = if (preferences.notificationFilterEnabled) {
                            "${preferences.filteredNotificationPackages.size} filtered"
                        } else {
                            "Off"
                        },
                        onClick = { onOpenSubScreen(LauncherSubScreen.NOTIFICATION_FILTER) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        iconRes = R.drawable.ic_habit,
                        title = "Goal tracker",
                        subtitle = primaryHabit?.let { "${it.title} · ${it.remainingDays()}d left" } ?: "Set a 30–365d goal",
                        onClick = { onOpenSubScreen(LauncherSubScreen.HABIT_TRACKER) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        iconRes = R.drawable.ic_shorts,
                        title = "Block opening short videos",
                        subtitle = if (preferences.shortVideosMasterEnabled) "Shorts & Reels active" else "Disabled",
                        onClick = { onOpenSubScreen(LauncherSubScreen.SHORT_VIDEOS) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Monochrome mode",
                        subtitle = if (hasWriteSecureSettingsPermission) {
                            "System-wide grayscale active"
                        } else {
                            "Pure B&W launcher; tap below for system grayscale"
                        },
                        checked = preferences.monochromeMode,
                        onCheckedChange = onMonochromeChange,
                    )
                    if (preferences.monochromeMode && !hasWriteSecureSettingsPermission) {
                        SettingsValueRow(
                            title = "Device-wide Color Correction",
                            value = "Open Accessibility →",
                            onClick = onOpenColorCorrectionSettings,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Punch-hole display ring",
                        value = preferences.cameraRingVisibility.label,
                        onClick = { activeDialog = SettingsDialogType.CAMERA_RING_VISIBILITY },
                    )
                    SettingsValueRow(
                        title = "Calibrate punch-hole (X / Y / Size)",
                        value = "X:${preferences.cameraRingOffsetX} Y:${preferences.cameraRingOffsetY} (${(preferences.cameraRingScale * 100).roundToInt()}%)",
                        onClick = { activeDialog = SettingsDialogType.CAMERA_RING_CALIBRATION },
                    )
                    MinimalSwitchRow(
                        title = "Unify bar details into punch-hole when bar off",
                        subtitle = "Routes timers, paused media & alerts strictly into punch-hole",
                        checked = preferences.unifyDetailsIntoPunchHoleWhenBarOff,
                        onCheckedChange = onUnifyPunchHoleWhenBarOffChange,
                    )
                }
            }

            // 1. APPEARANCE
            item(key = "section_appearance") {
                ExpandableSettingsSection(
                    title = "Appearance",
                    subtitle = "${preferences.themeMode.label} · ${preferences.iconPackMode.label} · ${preferences.clockStyle.label}",
                    expanded = expandedAppearance,
                    onToggleExpand = { expandedAppearance = !expandedAppearance },
                ) {
                    SettingsValueRow(
                        title = "Color theme",
                        value = preferences.themeMode.label,
                        onClick = { activeDialog = SettingsDialogType.THEME_MODE },
                    )
                    if (preferences.themeMode == ThemeMode.CUSTOM) {
                        SettingsValueRow(
                            title = "Customize background & accent",
                            value = "Pick colors",
                            onClick = { activeDialog = SettingsDialogType.CUSTOM_THEME_COLORS },
                        )
                    }
                    SettingsValueRow(
                        title = "Wallpaper",
                        value = preferences.wallpaperPreset.label,
                        onClick = { activeDialog = SettingsDialogType.WALLPAPER_PRESET },
                    )
                    if (preferences.wallpaperPreset == WallpaperPreset.AURORA_DARK ||
                        preferences.wallpaperPreset == WallpaperPreset.AURORA_LIGHT
                    ) {
                        MinimalSwitchRow(
                            title = "Live animated wallpaper",
                            subtitle = "Smooth atmospheric Aurora prism drift",
                            checked = preferences.liveWallpaperEnabled,
                            onCheckedChange = onLiveWallpaperChange,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(onClick = onPickCustomWallpaper) {
                            Text("SET CUSTOM 4K IMAGE", color = MaterialTheme.colorScheme.onBackground)
                        }
                        if (preferences.customWallpaperPath != null) {
                            TextButton(onClick = onClearCustomWallpaper) {
                                Text("RESET WALLPAPER", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    SettingsSliderRow(
                        title = "Dim wallpaper (${(preferences.dimWallpaperAmount * 100).roundToInt()}%)",
                        value = preferences.dimWallpaperAmount,
                        range = 0f..0.85f,
                        onValueChange = onDimWallpaperAmountChange,
                    )
                    MinimalSwitchRow(
                        title = "Frosted liquid glass",
                        subtitle = "Blur overlay panels while hiding underlying Home items",
                        checked = preferences.glassEffectEnabled,
                        onCheckedChange = onGlassEffectChange,
                    )
                    if (preferences.glassEffectEnabled) {
                        SettingsSliderRow(
                            title = "Glass blur intensity (${(preferences.glassBlurIntensity * 100).roundToInt()}%)",
                            value = preferences.glassBlurIntensity,
                            range = 0f..1f,
                            onValueChange = onGlassBlurIntensityChange,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Icon pack",
                        value = preferences.iconPackMode.label,
                        onClick = { activeDialog = SettingsDialogType.ICON_PACK },
                    )
                    MinimalSwitchRow(
                        title = "Force Outline on all apps",
                        subtitle = "Converts 1st & 3rd-party app icons into uniform white outline line-art",
                        checked = preferences.forceOutlineIcons,
                        onCheckedChange = onForceOutlineIconsChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Clock design",
                        value = preferences.clockStyle.label,
                        onClick = { activeDialog = SettingsDialogType.CLOCK_STYLE },
                    )
                    MinimalSwitchRow(
                        title = "Hide clock on Home",
                        checked = preferences.clockHidden,
                        onCheckedChange = onClockHiddenChange,
                    )
                    SettingsValueRow(
                        title = "Clock position (X / Y offset)",
                        value = "X:${(preferences.clockOffsetXFraction * 100).roundToInt()}% Y:${(preferences.clockOffsetYFraction * 100).roundToInt()}%",
                        onClick = { activeDialog = SettingsDialogType.CLOCK_POSITION },
                    )
                    SettingsValueRow(
                        title = "Clock weight",
                        value = preferences.clockWeight.label,
                        onClick = { activeDialog = SettingsDialogType.CLOCK_WEIGHT },
                    )
                    SettingsValueRow(
                        title = "Clock font",
                        value = preferences.clockFontFamily?.label ?: "Follow launcher font",
                        onClick = { activeDialog = SettingsDialogType.CLOCK_FONT },
                    )
                    SettingsValueRow(
                        title = "Ring shape & track mode",
                        value = "${preferences.clockRingShape.label} · ${preferences.homeRingMode.label}",
                        onClick = { activeDialog = SettingsDialogType.HOME_RING_MODE },
                    )
                    SettingsValueRow(
                        title = "Change ring geometry",
                        value = preferences.clockRingShape.label,
                        onClick = { activeDialog = SettingsDialogType.CLOCK_RING_SHAPE },
                    )
                    SettingsValueRow(
                        title = "Time & Date format",
                        value = "${preferences.clockFormat.name} · ${dateFormatLabel(preferences.dateFormat)}",
                        onClick = { activeDialog = SettingsDialogType.TIME_FORMAT },
                    )
                    SettingsValueRow(
                        title = "Date display style",
                        value = dateFormatLabel(preferences.dateFormat),
                        onClick = { activeDialog = SettingsDialogType.DATE_FORMAT },
                    )
                    SettingsValueRow(
                        title = "Universal charging animation",
                        value = preferences.chargingAnimationStyle.label,
                        onClick = { activeDialog = SettingsDialogType.CHARGING_STYLE },
                    )
                    MinimalSwitchRow(
                        title = "Show charging animation (all clocks)",
                        checked = preferences.showChargingAnimation,
                        onCheckedChange = onShowChargingAnimationChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Text font family",
                        value = preferences.fontFamily.label,
                        onClick = { activeDialog = SettingsDialogType.FONT_FAMILY },
                    )
                    SettingsValueRow(
                        title = "Base text size preset",
                        value = preferences.fontSizeScale.label,
                        onClick = { activeDialog = SettingsDialogType.FONT_SIZE },
                    )
                    SettingsSliderRow(
                        title = "Home text size (${(preferences.homeFontSizeMultiplier * 100).roundToInt()}%)",
                        value = preferences.homeFontSizeMultiplier,
                        range = 0.8f..1.4f,
                        onValueChange = onHomeFontSizeMultiplierChange,
                    )
                    SettingsSliderRow(
                        title = "Drawer text size (${(preferences.drawerFontSizeMultiplier * 100).roundToInt()}%)",
                        value = preferences.drawerFontSizeMultiplier,
                        range = 0.8f..1.4f,
                        onValueChange = onDrawerFontSizeMultiplierChange,
                    )
                    MinimalSwitchRow(
                        title = "Hide status bar on Home",
                        checked = preferences.hideStatusBarOnHome,
                        onCheckedChange = onHideStatusBarOnHomeChange,
                    )
                    MinimalSwitchRow(
                        title = "Hide navigation bar on Home",
                        checked = preferences.hideNavBarOnHome,
                        onCheckedChange = onHideNavBarOnHomeChange,
                    )
                    MinimalSwitchRow(
                        title = "Match lock screen wallpaper",
                        checked = preferences.matchingLockScreenBackground,
                        onCheckedChange = onMatchingLockScreenChange,
                    )
                    TextButton(onClick = onSyncLockWallpaperNow) {
                        Text("SYNC LOCK SCREEN WALLPAPER NOW", color = MaterialTheme.colorScheme.onBackground)
                    }
                }
            }

            // 2. HOME & NOTIFICATIONS
            item(key = "section_home_notifications") {
                ExpandableSettingsSection(
                    title = "Home & Notifications",
                    subtitle = "${preferences.drawerLayoutMode.label} · ${preferences.appFolders.size} folder(s)",
                    expanded = expandedHomeNotifications,
                    onToggleExpand = { expandedHomeNotifications = !expandedHomeNotifications },
                ) {
                    val isBlankHomeCanvas = preferences.clockHidden &&
                        preferences.searchBarMode == SearchBarMode.OFF &&
                        !preferences.showHomeFavorites &&
                        !preferences.showMediaWidgetOnHome &&
                        !preferences.showQuickChipsOnHome &&
                        !preferences.showHomeNotificationBanner
                    MinimalSwitchRow(
                        title = "Clean Empty Home Canvas",
                        subtitle = "Blank Home without Search/Music card (Punch-hole popup stays ready)",
                        checked = isBlankHomeCanvas,
                        onCheckedChange = onApplyCleanEmptyHome,
                    )
                    MinimalSwitchRow(
                        title = "Show Favorites on Home",
                        checked = preferences.showHomeFavorites,
                        onCheckedChange = onShowHomeFavoritesChange,
                    )
                    if (preferences.showHomeFavorites) {
                        SettingsValueRow(
                            title = "Favorites position",
                            value = "X ${(preferences.favoritesOffsetXFraction * 100).roundToInt()}% · Y ${(preferences.favoritesOffsetYFraction * 100).roundToInt()}%",
                            onClick = { activeDialog = SettingsDialogType.FAVORITES_POSITION },
                        )
                    }
                    SettingsValueRow(
                        title = "Favorites display style",
                        value = preferences.favoritesDisplayMode.label,
                        onClick = { activeDialog = SettingsDialogType.FAVORITES_DISPLAY_MODE },
                    )
                    SettingsValueRow(
                        title = "Reorder pinned Favorites",
                        value = "${pinnedApps.size} pinned",
                        onClick = { activeDialog = SettingsDialogType.REORDER_FAVORITES },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "App Drawer style",
                        value = preferences.drawerLayoutMode.label,
                        onClick = { activeDialog = SettingsDialogType.DRAWER_LAYOUT },
                    )
                    if (preferences.drawerLayoutMode == DrawerLayoutMode.GRID_COLUMNS) {
                        SettingsValueRow(
                            title = "Grid columns",
                            value = "${preferences.gridColumns} columns",
                            onClick = { activeDialog = SettingsDialogType.GRID_COLUMNS },
                        )
                    }
                    SettingsSliderRow(
                        title = "Drawer icon size (${preferences.drawerIconSizeDp}dp)",
                        value = preferences.drawerIconSizeDp.toFloat(),
                        range = 24f..52f,
                        onValueChange = { onDrawerIconSizeDpChange(it.roundToInt()) },
                    )
                    MinimalSwitchRow(
                        title = "Show app icons in classic drawer",
                        checked = preferences.showDrawerAppIcons,
                        onCheckedChange = onShowDrawerAppIconsChange,
                    )
                    MinimalSwitchRow(
                        title = "Show Recently Installed",
                        checked = preferences.showDrawerRecentApps,
                        onCheckedChange = onShowDrawerRecentAppsChange,
                    )
                    MinimalSwitchRow(
                        title = "Show Favorites in Drawer",
                        checked = preferences.showDrawerFavoriteApps,
                        onCheckedChange = onShowDrawerFavoriteAppsChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Manage App Folders",
                        value = "${preferences.appFolders.size} folder(s)",
                        onClick = { activeDialog = SettingsDialogType.FOLDER_MANAGER },
                    )
                    SettingsValueRow(
                        title = "Folders in Drawer",
                        value = preferences.folderPlacement.label,
                        onClick = { activeDialog = SettingsDialogType.FOLDER_PLACEMENT },
                    )
                    SettingsValueRow(
                        title = "Folder icon style",
                        value = preferences.folderIconStyle.label,
                        onClick = { activeDialog = SettingsDialogType.FOLDER_ICON_STYLE },
                    )
                    SettingsValueRow(
                        title = "Folder open style",
                        value = preferences.folderOpenStyle.label,
                        onClick = { activeDialog = SettingsDialogType.FOLDER_OPEN_STYLE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "NOW Calendar agenda strip",
                        subtitle = if (hasCalendarPermission) "Shows next calendar event on Home" else "Tap below to choose calendars",
                        checked = preferences.showCalendarStripOnHome,
                        onCheckedChange = { want ->
                            if (want && !hasCalendarPermission) onRequestCalendarPermission()
                            onShowCalendarStripOnHomeChange(want)
                        },
                    )
                    SettingsValueRow(
                        title = "Displayed calendars",
                        value = if (preferences.displayedCalendarIds.isEmpty()) "All local calendars" else "${preferences.displayedCalendarIds.size} selected",
                        onClick = {
                            if (!hasCalendarPermission) {
                                onRequestCalendarPermission()
                            } else {
                                activeDialog = SettingsDialogType.DISPLAYED_CALENDARS
                            }
                        },
                    )
                    MinimalSwitchRow(
                        title = "Quick chips on Home",
                        checked = preferences.showQuickChipsOnHome,
                        onCheckedChange = onShowQuickChipsOnHomeChange,
                    )
                    MinimalSwitchRow(
                        title = "Media widget on Home",
                        subtitle = "Turn off so Music stays cleanly inside the Punch-Hole popup",
                        checked = preferences.showMediaWidgetOnHome,
                        onCheckedChange = onShowMediaWidgetOnHomeChange,
                    )
                    MinimalSwitchRow(
                        title = "Notification banner on Home",
                        subtitle = "Disable to keep Home empty or show in Punch-Hole only",
                        checked = preferences.showHomeNotificationBanner,
                        onCheckedChange = onShowHomeNotificationBannerChange,
                    )
                    MinimalSwitchRow(
                        title = "Horizontal Widget Carousel on Home",
                        checked = preferences.showWidgetCarouselOnHome,
                        onCheckedChange = onShowWidgetCarouselOnHomeChange,
                    )
                    MinimalSwitchRow(
                        title = "Keep Widgets inside Swipe-Up Drawer only",
                        subtitle = "Keeps Home minimal; swipe up to view Search & Widgets",
                        checked = preferences.widgetsInSwipeUpDrawerOnly,
                        onCheckedChange = onWidgetsInSwipeUpDrawerOnlyChange,
                    )
                    SettingsActionRow(
                        iconRes = R.drawable.ic_widgets,
                        title = "NOW & Home Widgets Manager",
                        subtitle = "Add To-Do/Goal dots, Battery, Screen Usage & Android widgets",
                        onClick = { onOpenSubScreen(LauncherSubScreen.WIDGETS_MANAGER) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsActionRow(
                        iconRes = R.drawable.ic_notifications,
                        title = "Notification access & Filter",
                        subtitle = if (permissionStatus.notificationListener) "Connected" else "Permission needed",
                        onClick = { onOpenSubScreen(LauncherSubScreen.NOTIFICATION_FILTER) },
                    )
                    MinimalSwitchRow(
                        title = "Notification badges",
                        checked = preferences.showNotificationBadges,
                        onCheckedChange = onShowNotificationBadgesChange,
                    )
                    if (preferences.showNotificationBadges) {
                        MinimalSwitchRow(
                            title = "Show badges on Favorites",
                            checked = preferences.showBadgesOnFavorites,
                            onCheckedChange = onShowBadgesOnFavoritesChange,
                        )
                        MinimalSwitchRow(
                            title = "Show badges on Folders",
                            checked = preferences.showBadgesOnFolders,
                            onCheckedChange = onShowBadgesOnFoldersChange,
                        )
                        MinimalSwitchRow(
                            title = "Show badges in App List",
                            checked = preferences.showBadgesOnAppList,
                            onCheckedChange = onShowBadgesOnAppListChange,
                        )
                    }
                }
            }

            // 3. NAVIGATION & SEARCH (Strictly NO Left-hand mode!)
            item(key = "section_navigation_search") {
                ExpandableSettingsSection(
                    title = "Navigation & Search",
                    subtitle = "${preferences.searchBarMode.label} (${preferences.searchEngine.label}) · Gestures",
                    expanded = expandedNavigationSearch,
                    onToggleExpand = { expandedNavigationSearch = !expandedNavigationSearch },
                ) {
                    SettingsValueRow(
                        title = "Search bar mode",
                        value = preferences.searchBarMode.label,
                        onClick = { activeDialog = SettingsDialogType.SEARCH_MODE },
                    )
                    SettingsValueRow(
                        title = "Search engine",
                        value = preferences.searchEngine.label,
                        onClick = { activeDialog = SettingsDialogType.SEARCH_ENGINE },
                    )
                    SettingsValueRow(
                        title = "Home search placement",
                        value = preferences.homeSearchPlacement.label,
                        onClick = { activeDialog = SettingsDialogType.HOME_SEARCH_PLACEMENT },
                    )
                    SettingsValueRow(
                        title = "Drawer search placement",
                        value = preferences.drawerSearchPlacement.label,
                        onClick = { activeDialog = SettingsDialogType.DRAWER_SEARCH_PLACEMENT },
                    )
                    MinimalSwitchRow(
                        title = "Search Contacts",
                        subtitle = if (permissionStatus.contactsAccess) "Contacts searchable offline" else "Tap to allow Contacts permission",
                        checked = preferences.searchContactsEnabled,
                        onCheckedChange = { want ->
                            if (want && !permissionStatus.contactsAccess) onRequestContactsPermission()
                            onSearchContactsEnabledChange(want)
                        },
                    )
                    MinimalSwitchRow(
                        title = "Search Device Files",
                        subtitle = if (permissionStatus.filesAccess) "Documents & media searchable offline" else "Tap to allow Files access",
                        checked = preferences.searchFilesEnabled,
                        onCheckedChange = { want ->
                            if (want && !permissionStatus.filesAccess) onRequestFilesPermission()
                            onSearchFilesEnabledChange(want)
                        },
                    )
                    MinimalSwitchRow(
                        title = "Search App Shortcuts",
                        checked = preferences.searchShortcutsEnabled,
                        onCheckedChange = onSearchShortcutsEnabledChange,
                    )
                    MinimalSwitchRow(
                        title = "Online Web Search fallback",
                        checked = preferences.searchWebEnabled,
                        onCheckedChange = onSearchWebEnabledChange,
                    )
                    MinimalSwitchRow(
                        title = "Auto-focus search keyboard",
                        checked = preferences.autoFocusSearch,
                        onCheckedChange = onAutoFocusSearchChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Swipe up gesture",
                        value = formatGestureActionLabel(preferences.swipeUpGesture, installedApps),
                        onClick = { activeDialog = SettingsDialogType.SWIPE_UP_GESTURE },
                    )
                    SettingsValueRow(
                        title = "Swipe down gesture",
                        value = formatGestureActionLabel(preferences.swipeDownGesture, installedApps),
                        onClick = { activeDialog = SettingsDialogType.SWIPE_DOWN_GESTURE },
                    )
                    SettingsValueRow(
                        title = "Swipe left gesture",
                        value = formatGestureActionLabel(preferences.swipeLeftGesture, installedApps),
                        onClick = { activeDialog = SettingsDialogType.SWIPE_LEFT_GESTURE },
                    )
                    SettingsValueRow(
                        title = "Swipe right gesture",
                        value = formatGestureActionLabel(preferences.swipeRightGesture, installedApps),
                        onClick = { activeDialog = SettingsDialogType.SWIPE_RIGHT_GESTURE },
                    )
                    SettingsValueRow(
                        title = "Bottom Quick button",
                        value = preferences.quickButtonAction.label,
                        onClick = { activeDialog = SettingsDialogType.QUICK_BUTTON },
                    )
                    MinimalSwitchRow(
                        title = "Double-tap to lock screen",
                        subtitle = if (permissionStatus.accessibilityPrecision) "Precision Mode active" else "Requires Precision Mode",
                        checked = preferences.doubleTapToLock,
                        onCheckedChange = onDoubleTapToLockChange,
                    )
                    SettingsValueRow(
                        title = "Phone corner trigger",
                        value = resolveShortcutLabel(preferences.phoneShortcutPackage, installedApps),
                        onClick = { activeDialog = SettingsDialogType.PHONE_SHORTCUT },
                    )
                    SettingsValueRow(
                        title = "Camera corner trigger",
                        value = resolveShortcutLabel(preferences.cameraShortcutPackage, installedApps),
                        onClick = { activeDialog = SettingsDialogType.CAMERA_SHORTCUT },
                    )
                    SettingsValueRow(
                        title = "Alarm clock shortcut",
                        value = resolveShortcutLabel(preferences.alarmShortcutPackage, installedApps),
                        onClick = { activeDialog = SettingsDialogType.ALARM_SHORTCUT },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Hidden apps",
                        value = "${preferences.hiddenPackages.size} hidden",
                        onClick = { activeDialog = SettingsDialogType.HIDDEN_APPS },
                    )
                    SettingsValueRow(
                        title = "App Lock · Configure PIN",
                        value = if (preferences.appLockPinHash.isBlank()) "Not set" else "PIN active",
                        onClick = { activeDialog = SettingsDialogType.APP_LOCK_PIN },
                    )
                    SettingsValueRow(
                        title = "App Lock / Private Space apps",
                        value = "${preferences.lockedPackages.size} protected",
                        onClick = { activeDialog = SettingsDialogType.LOCKED_APPS },
                    )
                    MinimalSwitchRow(
                        title = "Biometric unlock for App Lock",
                        checked = preferences.useBiometricAppLock,
                        onCheckedChange = onUseBiometricAppLockChange,
                    )
                    MinimalSwitchRow(
                        title = "Hide locked apps from drawer",
                        checked = preferences.hideLockedAppsInDrawer,
                        onCheckedChange = onHideLockedAppsInDrawerChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Alphabet scroll on both sides",
                        subtitle = "Places A–Z index rail on left & right edges",
                        checked = preferences.alphabetRailBothSides,
                        onCheckedChange = onAlphabetRailBothSidesChange,
                    )
                    MinimalSwitchRow(
                        title = "Show Alphabet bar on Home",
                        subtitle = "Jump directly to any letter from Home screen",
                        checked = preferences.showAlphabetBarOnHome,
                        onCheckedChange = onShowAlphabetBarOnHomeChange,
                    )
                    SettingsSliderRow(
                        title = "Alphabet bar vertical position (${(preferences.alphabetBarPosition * 100).roundToInt()}%)",
                        value = preferences.alphabetBarPosition,
                        range = 0f..1f,
                        onValueChange = onAlphabetBarPositionChange,
                    )
                }
            }

            // 4. SYSTEM (CLEAN - Strictly NO Backup, Export, or Import!)
            item(key = "section_system") {
                ExpandableSettingsSection(
                    title = "System",
                    subtitle = "Default home, permissions & language",
                    expanded = expandedSystem,
                    onToggleExpand = { expandedSystem = !expandedSystem },
                ) {
                    SettingsValueRow(
                        title = "Permission setup & Precision Mode",
                        value = "${permissionStatus.grantedCount}/5 granted",
                        onClick = { onOpenSubScreen(LauncherSubScreen.ONBOARDING) },
                    )
                    SettingsValueRow(
                        title = "Refresh app list",
                        value = "${installedApps.size} apps",
                        onClick = onRefreshApps,
                    )
                    SettingsValueRow(
                        title = "Set as default launcher",
                        value = if (isDefaultLauncher) "Active" else "Not set",
                        onClick = onOpenHomeSettings,
                    )
                    SettingsValueRow(
                        title = "Language",
                        value = if (preferences.appLanguageTag.isBlank()) "System Default" else preferences.appLanguageTag.uppercase(),
                        onClick = { activeDialog = SettingsDialogType.LANGUAGE },
                    )
                    SettingsValueRow(
                        title = "Device settings",
                        value = "Open",
                        onClick = onOpenDeviceSettings,
                    )
                    SettingsValueRow(
                        title = "Reset preferences to defaults",
                        value = "Restore",
                        onClick = { activeDialog = SettingsDialogType.RESET_CONFIRM },
                    )
                    SettingsValueRow(
                        title = "About Minimalistic Craft",
                        value = "v${stringResource(R.string.app_version)}",
                        onClick = { activeDialog = SettingsDialogType.ABOUT },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    // Settings Dialogs
    when (activeDialog) {
        SettingsDialogType.THEME_MODE -> RadioChooserDialog(
            title = "Color theme",
            options = ThemeMode.entries.map { it to it.label },
            selected = preferences.themeMode,
            onDismiss = { activeDialog = null },
            onSelect = {
                onThemeModeChange(it)
                activeDialog = if (it == ThemeMode.CUSTOM) SettingsDialogType.CUSTOM_THEME_COLORS else null
            },
        )
        SettingsDialogType.CUSTOM_THEME_COLORS -> CustomColorPaletteDialog(
            initialBgArgb = preferences.customBgColorArgb,
            initialAccentArgb = preferences.customAccentColorArgb,
            onDismiss = { activeDialog = null },
            onSave = { bg, acc ->
                onCustomThemeColorsChange(bg, acc)
                activeDialog = null
            },
        )
        SettingsDialogType.WALLPAPER_PRESET -> RadioChooserDialog(
            title = "Wallpaper theme",
            options = WallpaperPreset.entries.map { it to "${it.label} — ${it.subtitle}" },
            selected = preferences.wallpaperPreset,
            onDismiss = { activeDialog = null },
            onSelect = {
                onWallpaperPresetChange(it)
                if (it == WallpaperPreset.CUSTOM_IMAGE && preferences.customWallpaperPath == null) {
                    activeDialog = null
                    onPickCustomWallpaper()
                } else {
                    activeDialog = null
                }
            },
        )
        SettingsDialogType.ICON_PACK -> RadioChooserDialog(
            title = "Icon pack",
            options = IconPackMode.entries.map { it to "${it.label} — ${it.subtitle}" },
            selected = preferences.iconPackMode,
            onDismiss = { activeDialog = null },
            onSelect = {
                onIconPackModeChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.CLOCK_STYLE -> RadioChooserDialog(
            title = "Clock design",
            options = ClockStyle.entries.map { it to it.label },
            selected = preferences.clockStyle,
            onDismiss = { activeDialog = null },
            onSelect = {
                onClockStyleChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.CLOCK_RING_SHAPE -> RadioChooserDialog(
            title = "Clock perimeter shape",
            options = ClockRingShape.entries.map { it to it.label },
            selected = preferences.clockRingShape,
            onDismiss = { activeDialog = null },
            onSelect = {
                onClockRingShapeChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.CLOCK_WEIGHT -> RadioChooserDialog(
            title = "Clock font weight",
            options = ClockWeightOption.entries.map { it to it.label },
            selected = preferences.clockWeight,
            onDismiss = { activeDialog = null },
            onSelect = {
                onClockWeightChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.CLOCK_FONT -> {
            val opts = listOf<Pair<FontFamilyOption?, String>>(null to "Follow launcher font") +
                FontFamilyOption.entries.map { it to it.label }
            RadioChooserDialog(
                title = "Clock typography",
                options = opts,
                selected = preferences.clockFontFamily,
                onDismiss = { activeDialog = null },
                onSelect = {
                    onClockFontFamilyChange(it)
                    activeDialog = null
                },
            )
        }
        SettingsDialogType.CLOCK_POSITION -> ClockPositionDialog(
            offsetX = preferences.clockOffsetXFraction,
            offsetY = preferences.clockOffsetYFraction,
            onChange = onClockPositionChange,
            onDismiss = { activeDialog = null },
        )
        SettingsDialogType.FAVORITES_POSITION -> FavoritesPositionDialog(
            offsetX = preferences.favoritesOffsetXFraction,
            offsetY = preferences.favoritesOffsetYFraction,
            onChange = onFavoritesPositionChange,
            onDismiss = { activeDialog = null },
        )
        SettingsDialogType.HOME_RING_MODE -> RadioChooserDialog(
            title = "Home ring progress track",
            options = HomeRingMode.entries.map { it to "${it.label} — ${it.subtitle}" },
            selected = preferences.homeRingMode,
            onDismiss = { activeDialog = null },
            onSelect = {
                onHomeRingModeChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.CHARGING_STYLE -> RadioChooserDialog(
            title = "Universal charging animation",
            options = ChargingAnimationStyle.entries.map { it to "${it.label} — ${it.description}" },
            selected = preferences.chargingAnimationStyle,
            onDismiss = { activeDialog = null },
            onSelect = {
                onChargingAnimationStyleChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.FLOATING_BAR_STYLE -> RadioChooserDialog(
            title = "Floating progress bar style",
            options = FloatingBarStyle.entries.map { it to "${it.label} — ${it.description}" },
            selected = preferences.floatingBarStyle,
            onDismiss = { activeDialog = null },
            onSelect = {
                onFloatingBarStyleChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.CAMERA_RING_VISIBILITY -> RadioChooserDialog(
            title = "Punch-hole display ring",
            options = CameraRingVisibility.entries.map { it to it.label },
            selected = preferences.cameraRingVisibility,
            onDismiss = { activeDialog = null },
            onSelect = {
                onCameraRingVisibilityChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.CAMERA_RING_CALIBRATION -> PunchHoleCalibrationDialog(
            offsetX = preferences.cameraRingOffsetX,
            offsetY = preferences.cameraRingOffsetY,
            scale = preferences.cameraRingScale,
            onChange = onCameraRingAlignmentChange,
            onDismiss = { activeDialog = null },
        )
        SettingsDialogType.DRAWER_LAYOUT -> RadioChooserDialog(
            title = "App Drawer style",
            options = DrawerLayoutMode.entries.map { it to it.label },
            selected = preferences.drawerLayoutMode,
            onDismiss = { activeDialog = null },
            onSelect = {
                onDrawerLayoutModeChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.GRID_COLUMNS -> RadioChooserDialog(
            title = "Grid columns",
            options = listOf(3 to "3 columns", 4 to "4 columns", 5 to "5 columns"),
            selected = preferences.gridColumns,
            onDismiss = { activeDialog = null },
            onSelect = {
                onGridColumnsChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.FONT_FAMILY -> RadioChooserDialog(
            title = "Launcher font",
            options = FontFamilyOption.entries.map { it to it.label },
            selected = preferences.fontFamily,
            onDismiss = { activeDialog = null },
            onSelect = {
                onFontFamilyChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.FONT_SIZE -> RadioChooserDialog(
            title = "Base text size preset",
            options = FontSizeScale.entries.map { it to it.label },
            selected = preferences.fontSizeScale,
            onDismiss = { activeDialog = null },
            onSelect = {
                onFontSizeScaleChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.TIME_FORMAT -> RadioChooserDialog(
            title = "Time format",
            options = listOf(
                ClockFormat.SYSTEM to "Follow system setting",
                ClockFormat.H24 to "24-hour clock",
                ClockFormat.H12 to "12-hour clock",
            ),
            selected = preferences.clockFormat,
            onDismiss = { activeDialog = null },
            onSelect = {
                onClockFormatChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.DATE_FORMAT -> RadioChooserDialog(
            title = "Date format",
            options = DateFormatStyle.entries.map { it to dateFormatLabel(it) },
            selected = preferences.dateFormat,
            onDismiss = { activeDialog = null },
            onSelect = {
                onDateFormatChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.FAVORITES_DISPLAY_MODE -> RadioChooserDialog(
            title = "Favorites display style",
            options = FavoritesDisplayMode.entries.map { it to it.label },
            selected = preferences.favoritesDisplayMode,
            onDismiss = { activeDialog = null },
            onSelect = {
                onFavoritesDisplayModeChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.REORDER_FAVORITES -> FavoritesReorderDialog(
            pinnedApps = pinnedApps,
            onReorder = onReorderPinnedPackages,
            onDismiss = { activeDialog = null },
        )
        SettingsDialogType.FOLDER_MANAGER -> FolderManagerDialog(
            folders = preferences.appFolders,
            installedApps = installedApps,
            onUpsertFolder = onUpsertFolder,
            onDeleteFolder = onDeleteFolder,
            onDismiss = { activeDialog = null },
        )
        SettingsDialogType.FOLDER_PLACEMENT -> RadioChooserDialog(
            title = "Folders placement in Drawer",
            options = FolderDrawerPlacement.entries.map { it to it.label },
            selected = preferences.folderPlacement,
            onDismiss = { activeDialog = null },
            onSelect = {
                onFolderPlacementChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.FOLDER_ICON_STYLE -> RadioChooserDialog(
            title = "Folder icon style",
            options = FolderIconStyle.entries.map { it to it.label },
            selected = preferences.folderIconStyle,
            onDismiss = { activeDialog = null },
            onSelect = {
                onFolderIconStyleChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.FOLDER_OPEN_STYLE -> RadioChooserDialog(
            title = "Folder open style",
            options = FolderOpenStyle.entries.map { it to it.label },
            selected = preferences.folderOpenStyle,
            onDismiss = { activeDialog = null },
            onSelect = {
                onFolderOpenStyleChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.DISPLAYED_CALENDARS -> CalendarPickerDialog(
            selectedIds = preferences.displayedCalendarIds,
            onUpdateIds = onDisplayedCalendarIdsChange,
            onDismiss = { activeDialog = null },
        )
        SettingsDialogType.SEARCH_MODE -> RadioChooserDialog(
            title = "Search bar mode",
            options = SearchBarMode.entries.map { it to "${it.label} — ${it.subtitle}" },
            selected = preferences.searchBarMode,
            onDismiss = { activeDialog = null },
            onSelect = {
                onSearchBarModeChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.SEARCH_ENGINE -> RadioChooserDialog(
            title = "Web search engine",
            options = SearchEngine.entries.map { it to it.label },
            selected = preferences.searchEngine,
            onDismiss = { activeDialog = null },
            onSelect = {
                onSearchEngineChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.HOME_SEARCH_PLACEMENT -> RadioChooserDialog(
            title = "Home search bar position",
            options = HomeSearchPlacement.entries.map { it to it.label },
            selected = preferences.homeSearchPlacement,
            onDismiss = { activeDialog = null },
            onSelect = {
                onHomeSearchPlacementChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.DRAWER_SEARCH_PLACEMENT -> RadioChooserDialog(
            title = "Drawer search bar position",
            options = DrawerSearchPlacement.entries.map { it to it.label },
            selected = preferences.drawerSearchPlacement,
            onDismiss = { activeDialog = null },
            onSelect = {
                onDrawerSearchPlacementChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.QUICK_BUTTON -> RadioChooserDialog(
            title = "Bottom Quick button",
            options = QuickButtonAction.entries.map { it to it.label },
            selected = preferences.quickButtonAction,
            onDismiss = { activeDialog = null },
            onSelect = {
                onQuickButtonActionChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.PHONE_SHORTCUT -> ShortcutAppChooserDialog(
            title = "Phone corner trigger",
            selectedPackage = preferences.phoneShortcutPackage,
            apps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onPhoneShortcutChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.CAMERA_SHORTCUT -> ShortcutAppChooserDialog(
            title = "Camera corner trigger",
            selectedPackage = preferences.cameraShortcutPackage,
            apps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onCameraShortcutChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.ALARM_SHORTCUT -> ShortcutAppChooserDialog(
            title = "Alarm clock shortcut",
            selectedPackage = preferences.alarmShortcutPackage,
            apps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onAlarmShortcutChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.SWIPE_UP_GESTURE -> GestureActionChooserDialog(
            title = "Swipe up gesture",
            currentAction = preferences.swipeUpGesture,
            installedApps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onSwipeUpGestureChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.SWIPE_DOWN_GESTURE -> GestureActionChooserDialog(
            title = "Swipe down gesture",
            currentAction = preferences.swipeDownGesture,
            installedApps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onSwipeDownGestureChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.SWIPE_LEFT_GESTURE -> GestureActionChooserDialog(
            title = "Swipe left gesture",
            currentAction = preferences.swipeLeftGesture,
            installedApps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onSwipeLeftGestureChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.SWIPE_RIGHT_GESTURE -> GestureActionChooserDialog(
            title = "Swipe right gesture",
            currentAction = preferences.swipeRightGesture,
            installedApps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onSwipeRightGestureChange(it)
                activeDialog = null
            },
        )
        SettingsDialogType.HIDDEN_APPS -> MultiAppCheckboxDialog(
            title = "Hidden apps",
            apps = installedApps,
            selectedPackages = preferences.hiddenPackages,
            onToggleApp = onToggleHiddenApp,
            onDismiss = { activeDialog = null },
        )
        SettingsDialogType.LOCKED_APPS -> MultiAppCheckboxDialog(
            title = "App Lock / Private Space",
            apps = installedApps,
            selectedPackages = preferences.lockedPackages,
            onToggleApp = onToggleLockedApp,
            onDismiss = { activeDialog = null },
        )
        SettingsDialogType.APP_LOCK_PIN -> AppLockPinSetupDialog(
            hasExistingPin = preferences.appLockPinHash.isNotBlank(),
            onSavePin = onSaveAppLockPin,
            onClearPin = onClearAppLockPin,
            onDismiss = { activeDialog = null },
        )
        SettingsDialogType.LANGUAGE -> LanguagePickerDialog(
            currentTag = preferences.appLanguageTag,
            onSelectTag = {
                onAppLanguageTagChange(it)
                activeDialog = null
            },
            onOpenSystemLanguageSettings = {
                activeDialog = null
                onOpenLanguageSettings()
            },
            onDismiss = { activeDialog = null },
        )
        SettingsDialogType.ABOUT -> AlertDialog(
            onDismissRequest = { activeDialog = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("Minimalistic Craft Launcher", color = MaterialTheme.colorScheme.onBackground) },
            text = {
                Text(
                    "Version ${stringResource(R.string.app_version)}\n\n100% offline, distraction-free launcher with Unified Search, Forced Outline icons, App Lock, App Folders, Punch-Hole Unified Hub, Goal Tracker, Digital Detox & Precision Accessibility Mode.\n\nNo internet permissions. No analytics. Zero cloud sync.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = { activeDialog = null }) {
                    Text("CLOSE", color = MaterialTheme.colorScheme.onBackground)
                }
            },
        )
        SettingsDialogType.RESET_CONFIRM -> AlertDialog(
            onDismissRequest = { activeDialog = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("Reset launcher preferences?", color = MaterialTheme.colorScheme.onBackground) },
            text = {
                Text(
                    "Restores default appearance, clock, search, gestures, and focus settings on this device.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            dismissButton = {
                TextButton(onClick = { activeDialog = null }) {
                    Text("CANCEL", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetPreferences()
                        activeDialog = null
                    },
                ) {
                    Text("RESET", color = MaterialTheme.colorScheme.error)
                }
            },
        )
        null -> Unit
    }
}

@Composable
private fun ExpandableSettingsSection(
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    MinimalSectionCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggleExpand)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                painter = painterResource(
                    if (expanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down,
                ),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun SettingsActionRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_chevron_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun SettingsValueRow(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SettingsSliderRow(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.onBackground,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
    }
}

@Composable
private fun ClockPositionDialog(
    offsetX: Float,
    offsetY: Float,
    onChange: (Float, Float) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Clock position", color = MaterialTheme.colorScheme.onBackground) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Move clock away from your wallpaper subject.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SettingsSliderRow(
                    title = "Horizontal (${(offsetX * 100).roundToInt()}%)",
                    value = offsetX,
                    range = -0.26f..0.26f,
                    onValueChange = { onChange(it, offsetY) },
                )
                SettingsSliderRow(
                    title = "Vertical (${(offsetY * 100).roundToInt()}%)",
                    value = offsetY,
                    range = -0.18f..0.22f,
                    onValueChange = { onChange(offsetX, it) },
                )
                TextButton(onClick = { onChange(0f, 0f) }) {
                    Text("CENTER CLOCK", color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

@Composable
private fun FavoritesPositionDialog(
    offsetX: Float,
    offsetY: Float,
    onChange: (Float, Float) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Favorites position", color = MaterialTheme.colorScheme.onBackground) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Move Favorites anywhere on your Home screen.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SettingsSliderRow(
                    title = "Horizontal (${(offsetX * 100).roundToInt()}%)",
                    value = offsetX,
                    range = -0.15f..0.65f,
                    onValueChange = { onChange(it, offsetY) },
                )
                SettingsSliderRow(
                    title = "Vertical (${(offsetY * 100).roundToInt()}%)",
                    value = offsetY,
                    range = -0.20f..0.60f,
                    onValueChange = { onChange(offsetX, it) },
                )
                TextButton(onClick = { onChange(0f, 0f) }) {
                    Text("RESET DEFAULT POSITION", color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

@Composable
private fun PunchHoleCalibrationDialog(
    offsetX: Int,
    offsetY: Int,
    scale: Float,
    onChange: (Int, Int, Float) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Punch-Hole X / Y / Size", color = MaterialTheme.colorScheme.onBackground) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Fine-tune overlay alignment around your front camera cutout.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SettingsSliderRow(
                    title = "X Offset: ${offsetX}dp (Left / Right)",
                    value = offsetX.toFloat(),
                    range = -90f..90f,
                    onValueChange = { onChange(it.roundToInt(), offsetY, scale) },
                )
                SettingsSliderRow(
                    title = "Y Offset: ${offsetY}dp (Up / Down)",
                    value = offsetY.toFloat(),
                    range = -24f..80f,
                    onValueChange = { onChange(offsetX, it.roundToInt(), scale) },
                )
                SettingsSliderRow(
                    title = "Size Scale: ${(scale * 100).roundToInt()}%",
                    value = scale,
                    range = 0.65f..1.85f,
                    onValueChange = { onChange(offsetX, offsetY, it) },
                )
                // Fine 1dp navigation buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    TextButton(onClick = { onChange((offsetX - 2).coerceAtLeast(-90), offsetY, scale) }) {
                        Text("◀ X", color = MaterialTheme.colorScheme.onBackground)
                    }
                    TextButton(onClick = { onChange(offsetX, (offsetY - 2).coerceAtLeast(-24), scale) }) {
                        Text("▲ Y", color = MaterialTheme.colorScheme.onBackground)
                    }
                    TextButton(onClick = { onChange(offsetX, (offsetY + 2).coerceAtMost(80), scale) }) {
                        Text("▼ Y", color = MaterialTheme.colorScheme.onBackground)
                    }
                    TextButton(onClick = { onChange((offsetX + 2).coerceAtMost(90), offsetY, scale) }) {
                        Text("X ▶", color = MaterialTheme.colorScheme.onBackground)
                    }
                }
                TextButton(onClick = { onChange(0, 0, 1.0f) }) {
                    Text("RESET ALIGNMENT", color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

@Composable
private fun FavoritesReorderDialog(
    pinnedApps: List<AppInfo>,
    onReorder: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Reorder Favorites", color = MaterialTheme.colorScheme.onBackground) },
        text = {
            if (pinnedApps.isEmpty()) {
                Text(
                    text = "Long-press apps in Drawer to pin them to Home Favorites first.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                ) {
                    items(pinnedApps.size, key = { pinnedApps[it].packageName }) { idx ->
                        val app = pinnedApps[idx]
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${idx + 1}. ${app.label}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                enabled = idx > 0,
                                onClick = {
                                    val list = pinnedApps.map { it.packageName }.toMutableList()
                                    val tmp = list[idx - 1]
                                    list[idx - 1] = list[idx]
                                    list[idx] = tmp
                                    onReorder(list)
                                },
                            ) {
                                Text("↑")
                            }
                            TextButton(
                                enabled = idx < pinnedApps.lastIndex,
                                onClick = {
                                    val list = pinnedApps.map { it.packageName }.toMutableList()
                                    val tmp = list[idx + 1]
                                    list[idx + 1] = list[idx]
                                    list[idx] = tmp
                                    onReorder(list)
                                },
                            ) {
                                Text("↓")
                            }
                            TextButton(
                                onClick = {
                                    val list = pinnedApps.map { it.packageName }.filterNot { it == app.packageName }
                                    onReorder(list)
                                },
                            ) {
                                Text("×", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

@Composable
private fun FolderManagerDialog(
    folders: List<AppFolderRecord>,
    installedApps: List<AppInfo>,
    onUpsertFolder: (AppFolderRecord) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by remember { mutableStateOf("") }
    var editingFolderId by remember { mutableStateOf<String?>(null) }
    val editingFolder = folders.firstOrNull { it.id == editingFolderId }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text(
                text = if (editingFolder != null) "Apps in ${editingFolder.name}" else "App Folders",
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        text = {
            if (editingFolder == null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            singleLine = true,
                            label = { Text("New folder name") },
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            enabled = newName.trim().isNotEmpty(),
                            onClick = {
                                onUpsertFolder(
                                    AppFolderRecord(
                                        id = "folder_${System.currentTimeMillis()}",
                                        name = newName.trim(),
                                        packageNames = emptyList(),
                                    ),
                                )
                                newName = ""
                            },
                        ) {
                            Text("ADD", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (folders.isEmpty()) {
                        Text(
                            text = "Create folders to organize Drawer apps cleanly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
                        ) {
                            items(folders, key = { it.id }) { folder ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { editingFolderId = folder.id }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = folder.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                        Text(
                                            text = "${folder.packageNames.size} app(s) — tap to edit",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TextButton(onClick = { onDeleteFolder(folder.id) }) {
                                        Text("DELETE", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                ) {
                    items(installedApps, key = { it.packageName }) { app ->
                        val checked = app.packageName in editingFolder.packageNames
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val nextPkgs = if (checked) {
                                        editingFolder.packageNames.filterNot { it == app.packageName }
                                    } else {
                                        editingFolder.packageNames + app.packageName
                                    }
                                    onUpsertFolder(editingFolder.copy(packageNames = nextPkgs))
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    val nextPkgs = if (checked) {
                                        editingFolder.packageNames.filterNot { it == app.packageName }
                                    } else {
                                        editingFolder.packageNames + app.packageName
                                    }
                                    onUpsertFolder(editingFolder.copy(packageNames = nextPkgs))
                                },
                            )
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            if (editingFolder != null) {
                TextButton(onClick = { editingFolderId = null }) {
                    Text("BACK", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

@Composable
private fun CalendarPickerDialog(
    selectedIds: Set<String>,
    onUpdateIds: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val calendars = remember { queryDeviceCalendars(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Displayed calendars", color = MaterialTheme.colorScheme.onBackground) },
        text = {
            if (calendars.isEmpty()) {
                Text(
                    text = "No device calendars discovered.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                ) {
                    items(calendars, key = { it.id }) { cal ->
                        val isChecked = selectedIds.isEmpty() || cal.id in selectedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val base = if (selectedIds.isEmpty()) {
                                        calendars.map { it.id }.toSet()
                                    } else {
                                        selectedIds
                                    }
                                    val next = if (cal.id in base) base - cal.id else base + cal.id
                                    onUpdateIds(next)
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = isChecked,
                                onCheckedChange = {
                                    val base = if (selectedIds.isEmpty()) {
                                        calendars.map { it.id }.toSet()
                                    } else {
                                        selectedIds
                                    }
                                    val next = if (cal.id in base) base - cal.id else base + cal.id
                                    onUpdateIds(next)
                                },
                            )
                            Column {
                                Text(cal.displayName, color = MaterialTheme.colorScheme.onBackground)
                                if (cal.accountName.isNotBlank()) {
                                    Text(
                                        cal.accountName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("DONE", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

@Composable
private fun LanguagePickerDialog(
    currentTag: String,
    onSelectTag: (String) -> Unit,
    onOpenSystemLanguageSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val langs = listOf(
        "" to "System Default",
        "en" to "English",
        "hi" to "हिन्दी (Hindi)",
        "es" to "Español",
        "de" to "Deutsch",
        "fr" to "Français",
        "ja" to "日本語",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Language", color = MaterialTheme.colorScheme.onBackground) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                langs.forEach { (tag, label) ->
                    ShortcutOptionRow(
                        label = label,
                        selected = currentTag == tag,
                        onClick = { onSelectTag(tag) },
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, modifier = Modifier.padding(vertical = 6.dp))
                TextButton(onClick = onOpenSystemLanguageSettings) {
                    Text("ANDROID SYSTEM APP LANGUAGE →", color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("CLOSE", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

@Composable
private fun <T> RadioChooserDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(title, color = MaterialTheme.colorScheme.onBackground) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                options.forEach { (item, label) ->
                    ShortcutOptionRow(
                        label = label,
                        selected = item == selected,
                        onClick = { onSelect(item) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("CLOSE", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomColorPaletteDialog(
    initialBgArgb: Long,
    initialAccentArgb: Long,
    onDismiss: () -> Unit,
    onSave: (Long, Long) -> Unit,
) {
    val bgInitColor = Color(initialBgArgb.toInt())
    val accentInitColor = Color(initialAccentArgb.toInt())

    var bgRed by remember { mutableFloatStateOf(bgInitColor.red) }
    var bgGreen by remember { mutableFloatStateOf(bgInitColor.green) }
    var bgBlue by remember { mutableFloatStateOf(bgInitColor.blue) }

    var accRed by remember { mutableFloatStateOf(accentInitColor.red) }
    var accGreen by remember { mutableFloatStateOf(accentInitColor.green) }
    var accBlue by remember { mutableFloatStateOf(accentInitColor.blue) }

    val previewBg = Color(bgRed, bgGreen, bgBlue, 1f)
    val previewAccent = Color(accRed, accGreen, accBlue, 1f)

    val bgPresets = listOf(
        "OLED" to 0xFF000000L,
        "Slate" to 0xFF14181FL,
        "Forest" to 0xFF0D1B14L,
        "Charcoal" to 0xFF1E1E1EL,
        "Indigo" to 0xFF0E1324L,
        "Warm Paper" to 0xFFF4F1EAL,
    )
    val accentPresets = listOf(
        "White" to 0xFFFFFFFFL,
        "Mint" to 0xFFB8E2C8L,
        "Amber" to 0xFFFFD57EL,
        "Ice" to 0xFFAAD8FFL,
        "Silver" to 0xFFD4D7DDL,
        "Ink" to 0xFF141414L,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Custom theme colors", color = MaterialTheme.colorScheme.onBackground) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = previewBg,
                    border = BorderStroke(1.2.dp, previewAccent),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "11:47 · Minimalist Craft",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = previewAccent,
                        )
                        Text(
                            text = "Live theme preview",
                            style = MaterialTheme.typography.bodySmall,
                            color = previewAccent.copy(alpha = 0.72f),
                        )
                    }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    bgPresets.forEach { (name, argb) ->
                        val c = Color(argb.toInt())
                        Surface(
                            onClick = { bgRed = c.red; bgGreen = c.green; bgBlue = c.blue },
                            shape = CircleShape,
                            color = c,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (argb == 0xFFF4F1EAL) Color.Black else Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                ColorChannelSlider("BG Red", bgRed) { bgRed = it }
                ColorChannelSlider("BG Green", bgGreen) { bgGreen = it }
                ColorChannelSlider("BG Blue", bgBlue) { bgBlue = it }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    accentPresets.forEach { (name, argb) ->
                        val c = Color(argb.toInt())
                        Surface(
                            onClick = { accRed = c.red; accGreen = c.green; accBlue = c.blue },
                            shape = CircleShape,
                            color = c,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (argb == 0xFF141414L) Color.White else Color.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }

                ColorChannelSlider("Accent Red", accRed) { accRed = it }
                ColorChannelSlider("Accent Green", accGreen) { accGreen = it }
                ColorChannelSlider("Accent Blue", accBlue) { accBlue = it }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("CANCEL", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val bgLong = previewBg.toArgb().toLong() and 0xFFFFFFFFL
                    val accLong = previewAccent.toArgb().toLong() and 0xFFFFFFFFL
                    onSave(bgLong, accLong)
                },
            ) {
                Text("APPLY", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

@Composable
private fun ColorChannelSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(86.dp),
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.onBackground,
                activeTrackColor = MaterialTheme.colorScheme.onBackground,
                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
                .weight(1f)
                .height(26.dp),
        )
    }
}

@Composable
private fun ShortcutAppChooserDialog(
    title: String,
    selectedPackage: String,
    apps: List<AppInfo>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(title, color = MaterialTheme.colorScheme.onBackground) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
            ) {
                item {
                    ShortcutOptionRow(
                        label = "System default",
                        selected = selectedPackage == LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT,
                        onClick = { onSelect(LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                item {
                    ShortcutOptionRow(
                        label = "Hide shortcut",
                        selected = selectedPackage == LauncherPreferences.SHORTCUT_DISABLED,
                        onClick = { onSelect(LauncherPreferences.SHORTCUT_DISABLED) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                items(apps, key = { it.packageName }) { app ->
                    ShortcutOptionRow(
                        label = app.label,
                        selected = selectedPackage == app.packageName,
                        onClick = { onSelect(app.packageName) },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("CLOSE", color = MaterialTheme.colorScheme.onBackground) }
        },
    )
}

@Composable
private fun GestureActionChooserDialog(
    title: String,
    currentAction: GestureAction,
    installedApps: List<AppInfo>,
    onDismiss: () -> Unit,
    onSelect: (GestureAction) -> Unit,
) {
    var pickAppMode by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text(
                text = if (pickAppMode) "Choose app for gesture" else title,
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        text = {
            if (!pickAppMode) {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    val builtinActions = listOf(
                        GestureAction.openDrawer() to "App drawer",
                        GestureAction.openWidgetsDrawer() to "Widgets & Search drawer",
                        GestureAction.openSearch() to "App search (open keyboard)",
                        GestureAction.openWidgets() to "Widgets & goals manager",
                        GestureAction.expandNotifications() to "Expand notifications",
                        GestureAction.completeGoal() to "Complete today's goal",
                        GestureAction.voiceSearch() to "Voice search",
                        GestureAction.openGemini() to "Ask Gemini",
                        GestureAction.none() to "Disabled",
                    )
                    builtinActions.forEach { (action, label) ->
                        ShortcutOptionRow(
                            label = label,
                            selected = currentAction.type == action.type,
                            onClick = { onSelect(action) },
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                    ShortcutOptionRow(
                        label = "Launch specific app…",
                        selected = currentAction.type == GestureActionType.LAUNCH_APP,
                        onClick = { pickAppMode = true },
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                ) {
                    items(installedApps, key = { it.packageName }) { app ->
                        ShortcutOptionRow(
                            label = app.label,
                            selected = currentAction.type == GestureActionType.LAUNCH_APP &&
                                currentAction.packageName == app.packageName,
                            onClick = { onSelect(GestureAction.launchApp(app.packageName)) },
                        )
                    }
                }
            }
        },
        dismissButton = {
            if (pickAppMode) {
                TextButton(onClick = { pickAppMode = false }) {
                    Text("BACK", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("CLOSE", color = MaterialTheme.colorScheme.onBackground) }
        },
    )
}

@Composable
private fun MultiAppCheckboxDialog(
    title: String,
    apps: List<AppInfo>,
    selectedPackages: Set<String>,
    onToggleApp: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(title, color = MaterialTheme.colorScheme.onBackground) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
            ) {
                items(apps, key = { it.packageName }) { app ->
                    val checked = app.packageName in selectedPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleApp(app.packageName) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleApp(app.packageName) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.onBackground,
                                checkmarkColor = MaterialTheme.colorScheme.background,
                            ),
                        )
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("DONE", color = MaterialTheme.colorScheme.onBackground) }
        },
    )
}

@Composable
private fun ShortcutOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

private fun resolveShortcutLabel(pkg: String, apps: List<AppInfo>): String = when (pkg) {
    LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT -> "System default"
    LauncherPreferences.SHORTCUT_DISABLED -> "Hidden"
    else -> apps.firstOrNull { it.packageName == pkg }?.label ?: pkg
}

private fun formatGestureActionLabel(action: GestureAction, apps: List<AppInfo>): String = when (action.type) {
    GestureActionType.LAUNCH_APP -> apps.firstOrNull { it.packageName == action.packageName }?.label ?: "Launch app"
    else -> action.type.label
}

private fun dateFormatLabel(style: DateFormatStyle): String = when (style) {
    DateFormatStyle.FULL_ORDINAL -> "Saturday, 26th December"
    DateFormatStyle.SHORT -> "Sat, 26 Dec"
    DateFormatStyle.DMY_SLASH -> "26/12/2026"
    DateFormatStyle.MDY_SLASH -> "12/26/2026"
    DateFormatStyle.NONE -> "Hidden"
}

@SuppressLint("Range")
private fun queryDeviceCalendars(context: Context): List<DeviceCalendarOption> {
    return runCatching {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.CALENDAR_DISPLAY_NAME,
            CalendarContract.Calendars.ACCOUNT_NAME,
        )
        val out = mutableListOf<DeviceCalendarOption>()
        context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            projection,
            null,
            null,
            CalendarContract.Calendars._ID + " ASC",
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(CalendarContract.Calendars._ID)
            val nameIdx = cursor.getColumnIndex(CalendarContract.Calendars.CALENDAR_DISPLAY_NAME)
            val accIdx = cursor.getColumnIndex(CalendarContract.Calendars.ACCOUNT_NAME)
            while (cursor.moveToNext()) {
                val id = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else continue
                val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else "Calendar $id"
                val acc = if (accIdx >= 0) cursor.getString(accIdx).orEmpty() else ""
                out.add(DeviceCalendarOption(id = id, displayName = name, accountName = acc))
            }
        }
        out
    }.getOrDefault(emptyList())
}
