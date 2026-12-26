package com.minimalistic.craftlauncher.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.CameraRingVisibility
import com.minimalistic.craftlauncher.data.model.ChargingAnimationStyle
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.ClockRingShape
import com.minimalistic.craftlauncher.data.model.ClockStyle
import com.minimalistic.craftlauncher.data.model.DateFormatStyle
import com.minimalistic.craftlauncher.data.model.DrawerLayoutMode
import com.minimalistic.craftlauncher.data.model.FontFamilyOption
import com.minimalistic.craftlauncher.data.model.FontSizeScale
import com.minimalistic.craftlauncher.data.model.GestureAction
import com.minimalistic.craftlauncher.data.model.GestureActionType
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.PermissionStatus
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.model.WallpaperPreset
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.MinimalSwitchRow
import com.minimalistic.craftlauncher.ui.components.MinimalTopBar
import com.minimalistic.craftlauncher.ui.launcher.LauncherSubScreen
import com.minimalistic.craftlauncher.ui.theme.LocalLauncherGlass
import com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor
import kotlin.math.roundToInt

private enum class SettingsDialogState {
    PHONE_SHORTCUT,
    CAMERA_SHORTCUT,
    ALARM_SHORTCUT,
    TIME_FORMAT,
    CLOCK_STYLE,
    CLOCK_RING_SHAPE,
    CAMERA_RING_VISIBILITY,
    DRAWER_LAYOUT_MODE,
    DATE_FORMAT,
    CHARGING_STYLE,
    HIDDEN_APPS,
    WALLPAPER_PRESET,
    THEME_MODE,
    CUSTOM_THEME_COLORS,
    FONT_SIZE,
    FONT_FAMILY,
    SWIPE_UP_GESTURE,
    SWIPE_DOWN_GESTURE,
    SWIPE_LEFT_GESTURE,
    SWIPE_RIGHT_GESTURE,
    ABOUT,
    CONFIRM_RESET,
}

@Composable
fun SettingsScreen(
    preferences: LauncherPreferences,
    installedApps: List<AppInfo>,
    permissionStatus: PermissionStatus,
    isDefaultLauncher: Boolean,
    onBack: () -> Unit,
    onNavigateSubScreen: (LauncherSubScreen) -> Unit,
    onShowDrawerAppIconsChange: (Boolean) -> Unit,
    onDrawerLayoutModeChange: (DrawerLayoutMode) -> Unit = {},
    onGridColumnsChange: (Int) -> Unit = {},
    onDrawerIconSizeDpChange: (Int) -> Unit = {},
    onShowDrawerRecentAppsChange: (Boolean) -> Unit = {},
    onShowDrawerFavoriteAppsChange: (Boolean) -> Unit = {},
    onMonochromeModeChange: (Boolean) -> Unit,
    onOpenColorCorrectionSettings: () -> Unit = {},
    onPhoneShortcutChange: (String) -> Unit,
    onCameraShortcutChange: (String) -> Unit,
    onAlarmShortcutChange: (String) -> Unit,
    onClockFormatChange: (ClockFormat) -> Unit,
    onClockStyleChange: (ClockStyle) -> Unit,
    onClockRingShapeChange: (ClockRingShape) -> Unit = {},
    onCameraRingVisibilityChange: (CameraRingVisibility) -> Unit = {},
    onDateFormatChange: (DateFormatStyle) -> Unit,
    onChargingAnimationChange: (Boolean) -> Unit,
    onChargingAnimationStyleChange: (ChargingAnimationStyle) -> Unit,
    onToggleHiddenApp: (String) -> Unit,
    onAutoFocusSearchChange: (Boolean) -> Unit,
    onWallpaperPresetChange: (WallpaperPreset) -> Unit = {},
    onLiveWallpaperChange: (Boolean) -> Unit = {},
    onGlassBlurIntensityChange: (Float) -> Unit = {},
    onThemeModeChange: (ThemeMode) -> Unit,
    onCustomThemeColorsChange: (Long, Long) -> Unit,
    onPickCustomWallpaper: () -> Unit,
    onClearCustomWallpaper: () -> Unit,
    onGlassEffectChange: (Boolean) -> Unit,
    onFontSizeScaleChange: (FontSizeScale) -> Unit,
    onFontFamilyChange: (FontFamilyOption) -> Unit,
    onMatchingLockScreenChange: (Boolean) -> Unit,
    onApplyMatchingLockScreenNow: () -> Unit = {},
    onSwipeUpGestureChange: (GestureAction) -> Unit,
    onSwipeDownGestureChange: (GestureAction) -> Unit,
    onSwipeLeftGestureChange: (GestureAction) -> Unit,
    onSwipeRightGestureChange: (GestureAction) -> Unit,
    onDoubleTapLockChange: (Boolean) -> Unit,
    onOpenHomeSettings: () -> Unit,
    onOpenDeviceSettings: () -> Unit,
    onResetPreferences: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var homeExpanded by remember { mutableStateOf(true) }
    var displayExpanded by remember { mutableStateOf(true) }
    var gesturesExpanded by remember { mutableStateOf(false) }
    var moreExpanded by remember { mutableStateOf(false) }
    var activeDialog by remember { mutableStateOf<SettingsDialogState?>(null) }

    val activeBlocksCount = remember(preferences.blockedApps) {
        val now = System.currentTimeMillis()
        preferences.blockedApps.count { it.isActiveAt(now) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(launcherBackdropColor(forOverlayDrawerOrScreen = true))
            .navigationBarsPadding(),
    ) {
        MinimalTopBar(
            title = "Settings",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Core Digital Wellbeing Controls (single clean placement; drawer toggles inside Home Settings)
            item {
                MinimalSectionCard {
                    SettingsNavRow(
                        iconRes = R.drawable.ic_timer,
                        title = "In-app time reminder",
                        subtitle = if (preferences.inAppReminderActive) {
                            "${preferences.floatingBarStyle.label} · limit ${preferences.reminderIntervalMinutes}m"
                        } else {
                            "Paused"
                        },
                        onClick = { onNavigateSubScreen(LauncherSubScreen.MINDFUL_DELAY) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_block,
                        title = "Block now",
                        subtitle = if (activeBlocksCount > 0) {
                            "$activeBlocksCount app(s) locked right now"
                        } else {
                            "Instant 1h to 30d detox focus lock"
                        },
                        onClick = { onNavigateSubScreen(LauncherSubScreen.BLOCK_NOW) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_schedule,
                        title = "Blocking schedules",
                        subtitle = "${preferences.blockingSchedules.count { it.enabled }} active schedule(s)",
                        onClick = { onNavigateSubScreen(LauncherSubScreen.BLOCKING_SCHEDULES) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_notifications,
                        title = "Notification filter",
                        subtitle = if (preferences.notificationFilterEnabled) "Filtering active" else "Off",
                        onClick = { onNavigateSubScreen(LauncherSubScreen.NOTIFICATION_FILTER) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Monochrome mode",
                        subtitle = "Pure B&W launcher & tries system grayscale across apps",
                        checked = preferences.monochromeMode,
                        onCheckedChange = onMonochromeModeChange,
                    )
                    if (preferences.monochromeMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Force grayscale in other apps:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                onClick = onOpenColorCorrectionSettings,
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Text(
                                    text = "SYSTEM GRAYSCALE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_shorts,
                        title = "Block opening short videos",
                        subtitle = if (preferences.shortVideosMasterEnabled) {
                            "Blocking Shorts / Reels (long videos allowed)"
                        } else {
                            "Disabled"
                        },
                        onClick = { onNavigateSubScreen(LauncherSubScreen.SHORT_VIDEOS) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_chart,
                        title = "Screen time & usage trends",
                        subtitle = "Daily trends, productivity ratio & top apps",
                        onClick = { onNavigateSubScreen(LauncherSubScreen.SCREEN_TIME) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_habit,
                        title = "Goal tracker & dot matrix",
                        subtitle = "1–3650d goals, 365d year/24h dots & clean single clock ring",
                        onClick = { onNavigateSubScreen(LauncherSubScreen.HABIT_TRACKER) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_widgets,
                        title = "Widgets & free resizing",
                        subtitle = "Drag-resizable Craft OLED cards & Android widgets",
                        onClick = { onNavigateSubScreen(LauncherSubScreen.WIDGETS_MANAGER) },
                    )
                }
            }

            // Expandable Home Screen & Drawer Architecture section
            item {
                ExpandableSettingsSection(
                    title = "Home screen & drawer",
                    expanded = homeExpanded,
                    onToggle = { homeExpanded = !homeExpanded },
                ) {
                    SettingsValueRow(
                        title = "Drawer layout style",
                        value = preferences.drawerLayoutMode.label,
                        onClick = { activeDialog = SettingsDialogState.DRAWER_LAYOUT_MODE },
                    )
                    if (preferences.drawerLayoutMode == DrawerLayoutMode.GRID_COLUMNS) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Columns:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            listOf(3, 4, 5).forEach { cols ->
                                val selected = preferences.gridColumns == cols
                                Surface(
                                    onClick = { onGridColumnsChange(cols) },
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Text(
                                        text = "${cols}×",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Show app icons in classic drawer",
                        subtitle = "Inline app icons in text list (off = pure minimalist text)",
                        checked = preferences.showDrawerAppIcons,
                        onCheckedChange = onShowDrawerAppIconsChange,
                    )
                    if (preferences.showDrawerAppIcons || preferences.drawerLayoutMode != DrawerLayoutMode.CLASSIC_TEXT_LIST) {
                        Text(
                            text = "Drawer icon size: ${preferences.drawerIconSizeDp}dp",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Slider(
                            value = preferences.drawerIconSizeDp.toFloat(),
                            onValueChange = { onDrawerIconSizeDpChange(it.roundToInt()) },
                            valueRange = 22f..52f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.onBackground,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Show Favorites section in drawer",
                        subtitle = "Pin quick favorite apps card above A–Z list",
                        checked = preferences.showDrawerFavoriteApps,
                        onCheckedChange = onShowDrawerFavoriteAppsChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Show Recently installed in drawer",
                        subtitle = "Turn off to keep A–Z list extra minimal",
                        checked = preferences.showDrawerRecentApps,
                        onCheckedChange = onShowDrawerRecentAppsChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Phone dialer shortcut",
                        value = resolveShortcutLabel(preferences.phoneShortcutPackage, installedApps),
                        onClick = { activeDialog = SettingsDialogState.PHONE_SHORTCUT },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Camera shortcut",
                        value = resolveShortcutLabel(preferences.cameraShortcutPackage, installedApps),
                        onClick = { activeDialog = SettingsDialogState.CAMERA_SHORTCUT },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Alarm clock shortcut",
                        value = resolveShortcutLabel(preferences.alarmShortcutPackage, installedApps),
                        onClick = { activeDialog = SettingsDialogState.ALARM_SHORTCUT },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Clock style",
                        value = preferences.clockStyle.label,
                        onClick = { activeDialog = SettingsDialogState.CLOCK_STYLE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Clock ring shape",
                        value = preferences.clockRingShape.label,
                        onClick = { activeDialog = SettingsDialogState.CLOCK_RING_SHAPE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Clock ring metric & goal dots",
                        value = preferences.homeRingMode.label,
                        onClick = { onNavigateSubScreen(LauncherSubScreen.HABIT_TRACKER) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Punch-hole camera ring",
                        value = preferences.cameraRingVisibility.label,
                        onClick = { activeDialog = SettingsDialogState.CAMERA_RING_VISIBILITY },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Time format",
                        value = when (preferences.clockFormat) {
                            ClockFormat.SYSTEM -> "System default"
                            ClockFormat.H12 -> "12-hour"
                            ClockFormat.H24 -> "24-hour"
                        },
                        onClick = { activeDialog = SettingsDialogState.TIME_FORMAT },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Date format",
                        value = dateFormatLabel(preferences.dateFormat),
                        onClick = { activeDialog = SettingsDialogState.DATE_FORMAT },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Charging animation",
                        subtitle = "Clean glow or orbit along active clock shape",
                        checked = preferences.showChargingAnimation,
                        onCheckedChange = onChargingAnimationChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Charging animation style",
                        value = preferences.chargingAnimationStyle.label,
                        onClick = { activeDialog = SettingsDialogState.CHARGING_STYLE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Hidden apps",
                        value = if (preferences.hiddenPackages.isEmpty()) "None" else "${preferences.hiddenPackages.size} hidden",
                        onClick = { activeDialog = SettingsDialogState.HIDDEN_APPS },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Automatically open keyboard",
                        subtitle = "Focus app search bar whenever App Drawer opens",
                        checked = preferences.autoFocusSearch,
                        onCheckedChange = onAutoFocusSearchChange,
                    )
                }
            }

            // Expandable Display, Wallpaper & Liquid Glass section
            item {
                ExpandableSettingsSection(
                    title = "Display, wallpaper & glass",
                    expanded = displayExpanded,
                    onToggle = { displayExpanded = !displayExpanded },
                ) {
                    SettingsValueRow(
                        title = "Built-in wallpaper look",
                        value = preferences.wallpaperPreset.label,
                        onClick = { activeDialog = SettingsDialogState.WALLPAPER_PRESET },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    if (preferences.wallpaperPreset == WallpaperPreset.AURORA_DARK ||
                        preferences.wallpaperPreset == WallpaperPreset.AURORA_LIGHT
                    ) {
                        MinimalSwitchRow(
                            title = "Live animated Aurora motion",
                            subtitle = "Gently flowing color folds (turn off for crisp static Aurora)",
                            checked = preferences.liveWallpaperEnabled,
                            onCheckedChange = onLiveWallpaperChange,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                    SettingsValueRow(
                        title = "Color theme",
                        value = preferences.themeMode.label,
                        onClick = { activeDialog = SettingsDialogState.THEME_MODE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Custom color palette (BG & Accent)",
                        value = "#%06X / #%06X".format(
                            (preferences.customBgColorArgb and 0xFFFFFFL),
                            (preferences.customAccentColorArgb and 0xFFFFFFL),
                        ),
                        onClick = { activeDialog = SettingsDialogState.CUSTOM_THEME_COLORS },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Custom wallpaper (4K photo)",
                        value = if (preferences.customWallpaperPath != null) "Active · Tap to change" else "Pick image from device",
                        onClick = onPickCustomWallpaper,
                    )
                    if (preferences.customWallpaperPath != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            Surface(
                                onClick = onClearCustomWallpaper,
                                shape = CircleShape,
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Text(
                                    text = "REMOVE CUSTOM PHOTO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Liquid glass blur over wallpaper",
                        subtitle = "Blurs Aurora / wallpaper in Drawer & Settings (zero Home bleed)",
                        checked = preferences.glassEffectEnabled,
                        onCheckedChange = onGlassEffectChange,
                    )
                    if (preferences.glassEffectEnabled) {
                        Text(
                            text = "Glass blur intensity: ${(preferences.glassBlurIntensity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Slider(
                            value = preferences.glassBlurIntensity,
                            onValueChange = onGlassBlurIntensityChange,
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.onBackground,
                                activeTrackColor = MaterialTheme.colorScheme.primary,
                                inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Font size",
                        value = preferences.fontSizeScale.label,
                        onClick = { activeDialog = SettingsDialogState.FONT_SIZE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Font family",
                        value = preferences.fontFamily.label,
                        onClick = { activeDialog = SettingsDialogState.FONT_FAMILY },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Matching lock screen background",
                        subtitle = "Sync lock screen wallpaper automatically with current theme",
                        checked = preferences.matchingLockScreenBackground,
                        onCheckedChange = onMatchingLockScreenChange,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Surface(
                            onClick = onApplyMatchingLockScreenNow,
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = "SYNC LOCK SCREEN NOW",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            // Expandable Gestures section (Cleanly customizable for all 4 directions, AI-free)
            item {
                ExpandableSettingsSection(
                    title = "Gestures",
                    expanded = gesturesExpanded,
                    onToggle = { gesturesExpanded = !gesturesExpanded },
                ) {
                    SettingsValueRow(
                        title = "Swipe up",
                        value = formatGestureActionLabel(preferences.swipeUpGesture, installedApps),
                        onClick = { activeDialog = SettingsDialogState.SWIPE_UP_GESTURE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Swipe down",
                        value = formatGestureActionLabel(preferences.swipeDownGesture, installedApps),
                        onClick = { activeDialog = SettingsDialogState.SWIPE_DOWN_GESTURE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Swipe left",
                        value = formatGestureActionLabel(preferences.swipeLeftGesture, installedApps),
                        onClick = { activeDialog = SettingsDialogState.SWIPE_LEFT_GESTURE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Swipe right",
                        value = formatGestureActionLabel(preferences.swipeRightGesture, installedApps),
                        onClick = { activeDialog = SettingsDialogState.SWIPE_RIGHT_GESTURE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Double-tap to lock",
                        subtitle = "Requires Precision Mode accessibility enabled",
                        checked = preferences.doubleTapToLock,
                        onCheckedChange = onDoubleTapLockChange,
                    )
                }
            }

            // Expandable More section
            item {
                ExpandableSettingsSection(
                    title = "More & permissions",
                    expanded = moreExpanded,
                    onToggle = { moreExpanded = !moreExpanded },
                ) {
                    SettingsNavRow(
                        iconRes = R.drawable.ic_shield,
                        title = "Permissions & Precision Mode",
                        subtitle = "${permissionStatus.grantedCount}/5 permissions granted",
                        onClick = { onNavigateSubScreen(LauncherSubScreen.ONBOARDING) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_home,
                        title = if (isDefaultLauncher) "Default launcher (Active)" else "Set as default launcher",
                        subtitle = "Choose default Home app in Android settings",
                        onClick = onOpenHomeSettings,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_settings,
                        title = "Device settings",
                        subtitle = "Open Android system settings",
                        onClick = onOpenDeviceSettings,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_info,
                        title = "About ${stringResource(R.string.app_name)}",
                        subtitle = "v${stringResource(R.string.app_version)} · Developed by Aryan Singh (@iaryansingh9)",
                        onClick = { activeDialog = SettingsDialogState.ABOUT },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeDialog = SettingsDialogState.CONFIRM_RESET }
                            .padding(vertical = 12.dp),
                    ) {
                        Text(
                            text = "Reset preferences to defaults",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    when (activeDialog) {
        SettingsDialogState.PHONE_SHORTCUT -> ShortcutAppChooserDialog(
            title = "Phone dialer shortcut",
            selectedPackage = preferences.phoneShortcutPackage,
            apps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onPhoneShortcutChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.CAMERA_SHORTCUT -> ShortcutAppChooserDialog(
            title = "Camera shortcut",
            selectedPackage = preferences.cameraShortcutPackage,
            apps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onCameraShortcutChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.ALARM_SHORTCUT -> ShortcutAppChooserDialog(
            title = "Alarm clock shortcut",
            selectedPackage = preferences.alarmShortcutPackage,
            apps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onAlarmShortcutChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.CLOCK_STYLE -> RadioChooserDialog(
            title = "Clock style",
            options = ClockStyle.entries.map { it to it.label },
            selected = preferences.clockStyle,
            onDismiss = { activeDialog = null },
            onSelect = {
                onClockStyleChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.CLOCK_RING_SHAPE -> RadioChooserDialog(
            title = "Clock ring shape",
            options = ClockRingShape.entries.map { it to it.label },
            selected = preferences.clockRingShape,
            onDismiss = { activeDialog = null },
            onSelect = {
                onClockRingShapeChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.CAMERA_RING_VISIBILITY -> RadioChooserDialog(
            title = "Punch-hole camera ring",
            options = CameraRingVisibility.entries.map { it to it.label },
            selected = preferences.cameraRingVisibility,
            onDismiss = { activeDialog = null },
            onSelect = {
                onCameraRingVisibilityChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.DRAWER_LAYOUT_MODE -> RadioChooserDialog(
            title = "Drawer layout style",
            options = DrawerLayoutMode.entries.map { it to it.label },
            selected = preferences.drawerLayoutMode,
            onDismiss = { activeDialog = null },
            onSelect = {
                onDrawerLayoutModeChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.TIME_FORMAT -> RadioChooserDialog(
            title = "Time format",
            options = listOf(
                ClockFormat.SYSTEM to "System default",
                ClockFormat.H12 to "12-hour",
                ClockFormat.H24 to "24-hour",
            ),
            selected = preferences.clockFormat,
            onDismiss = { activeDialog = null },
            onSelect = {
                onClockFormatChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.DATE_FORMAT -> RadioChooserDialog(
            title = "Date format",
            options = DateFormatStyle.entries.map { it to dateFormatLabel(it) },
            selected = preferences.dateFormat,
            onDismiss = { activeDialog = null },
            onSelect = {
                onDateFormatChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.CHARGING_STYLE -> RadioChooserDialog(
            title = "Charging animation style",
            options = ChargingAnimationStyle.entries.map { it to "${it.label} — ${it.description}" },
            selected = preferences.chargingAnimationStyle,
            onDismiss = { activeDialog = null },
            onSelect = {
                onChargingAnimationStyleChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.HIDDEN_APPS -> HiddenAppsChooserDialog(
            apps = installedApps,
            hiddenPackages = preferences.hiddenPackages,
            onToggleHidden = onToggleHiddenApp,
            onDismiss = { activeDialog = null },
        )

        SettingsDialogState.WALLPAPER_PRESET -> RadioChooserDialog(
            title = "Built-in wallpaper look",
            options = WallpaperPreset.entries.map { it to "${it.label} — ${it.subtitle}" },
            selected = preferences.wallpaperPreset,
            onDismiss = { activeDialog = null },
            onSelect = { preset ->
                onWallpaperPresetChange(preset)
                when (preset) {
                    WallpaperPreset.AURORA_DARK -> onThemeModeChange(ThemeMode.AURORA_DARK)
                    WallpaperPreset.AURORA_LIGHT -> onThemeModeChange(ThemeMode.AURORA_LIGHT)
                    WallpaperPreset.PURE_BLACK -> onThemeModeChange(ThemeMode.OLED_BLACK)
                    WallpaperPreset.CUSTOM_IMAGE -> {
                        if (preferences.customWallpaperPath == null) {
                            onPickCustomWallpaper()
                        }
                    }
                }
                activeDialog = null
            },
        )

        SettingsDialogState.THEME_MODE -> RadioChooserDialog(
            title = "Color theme",
            options = ThemeMode.entries.map { it to it.label },
            selected = preferences.themeMode,
            onDismiss = { activeDialog = null },
            onSelect = { mode ->
                onThemeModeChange(mode)
                when (mode) {
                    ThemeMode.AURORA_DARK -> onWallpaperPresetChange(WallpaperPreset.AURORA_DARK)
                    ThemeMode.AURORA_LIGHT -> onWallpaperPresetChange(WallpaperPreset.AURORA_LIGHT)
                    ThemeMode.OLED_BLACK -> onWallpaperPresetChange(WallpaperPreset.PURE_BLACK)
                    else -> Unit
                }
                activeDialog = null
            },
        )

        SettingsDialogState.CUSTOM_THEME_COLORS -> CustomColorPaletteDialog(
            initialBgArgb = preferences.customBgColorArgb,
            initialAccentArgb = preferences.customAccentColorArgb,
            onDismiss = { activeDialog = null },
            onSave = { bgArgb, accentArgb ->
                onCustomThemeColorsChange(bgArgb, accentArgb)
                activeDialog = null
            },
        )

        SettingsDialogState.FONT_SIZE -> RadioChooserDialog(
            title = "Font size",
            options = FontSizeScale.entries.map { it to it.label },
            selected = preferences.fontSizeScale,
            onDismiss = { activeDialog = null },
            onSelect = {
                onFontSizeScaleChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.FONT_FAMILY -> RadioChooserDialog(
            title = "Font family",
            options = FontFamilyOption.entries.map { it to it.label },
            selected = preferences.fontFamily,
            onDismiss = { activeDialog = null },
            onSelect = {
                onFontFamilyChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.SWIPE_UP_GESTURE -> GestureActionChooserDialog(
            title = "Swipe up action",
            currentAction = preferences.swipeUpGesture,
            installedApps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onSwipeUpGestureChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.SWIPE_DOWN_GESTURE -> GestureActionChooserDialog(
            title = "Swipe down action",
            currentAction = preferences.swipeDownGesture,
            installedApps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onSwipeDownGestureChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.SWIPE_LEFT_GESTURE -> GestureActionChooserDialog(
            title = "Swipe left action",
            currentAction = preferences.swipeLeftGesture,
            installedApps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onSwipeLeftGestureChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.SWIPE_RIGHT_GESTURE -> GestureActionChooserDialog(
            title = "Swipe right action",
            currentAction = preferences.swipeRightGesture,
            installedApps = installedApps,
            onDismiss = { activeDialog = null },
            onSelect = {
                onSwipeRightGestureChange(it)
                activeDialog = null
            },
        )

        SettingsDialogState.ABOUT -> AlertDialog(
            onDismissRequest = { activeDialog = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = {
                Text(stringResource(R.string.app_name), color = MaterialTheme.colorScheme.onBackground)
            },
            text = {
                Text(
                    text = "Version ${stringResource(R.string.app_version)}\nDeveloped by Aryan Singh (@iaryansingh9)\n\nBuilt with Kotlin, Jetpack Compose, DataStore, and zero internet permissions. All Screen Time trends, Goal trackers, Mindful delays, Short video blockers, and Notification filters operate 100% locally on your device.",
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

        SettingsDialogState.CONFIRM_RESET -> AlertDialog(
            onDismissRequest = { activeDialog = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("Reset preferences?", color = MaterialTheme.colorScheme.onBackground) },
            text = {
                Text(
                    "All launcher settings, theme colors, gestures, and schedules will return to defaults.",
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
                        activeDialog = null
                        onResetPreferences()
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
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    MinimalSectionCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggle)
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Icon(
                painter = painterResource(
                    if (expanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down,
                ),
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        AnimatedVisibility(visible = expanded) {
            Column(modifier = Modifier.padding(top = 8.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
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
        Spacer(modifier = Modifier.width(8.dp))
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
                    val isSelected = item == selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelect(item) }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        if (isSelected) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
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
        title = {
            Text("Custom theme colors", color = MaterialTheme.colorScheme.onBackground)
        },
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

                Text("Background presets", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    bgPresets.forEach { (name, argb) ->
                        val c = Color(argb.toInt())
                        Surface(
                            onClick = {
                                bgRed = c.red
                                bgGreen = c.green
                                bgBlue = c.blue
                            },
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

                Text("Accent / text presets", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    accentPresets.forEach { (name, argb) ->
                        val c = Color(argb.toInt())
                        Surface(
                            onClick = {
                                accRed = c.red
                                accGreen = c.green
                                accBlue = c.blue
                            },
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
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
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
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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
            TextButton(onClick = onDismiss) {
                Text("CLOSE", color = MaterialTheme.colorScheme.onBackground)
            }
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
                Column(modifier = Modifier.fillMaxWidth()) {
                    val builtinActions = listOf(
                        GestureAction.openDrawer() to "App drawer",
                        GestureAction.openSearch() to "App search (open keyboard)",
                        GestureAction.openWidgets() to "Widgets & goals panel",
                        GestureAction.expandNotifications() to "Expand notifications",
                        GestureAction.completeGoal() to "Complete today's goal",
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
            TextButton(onClick = onDismiss) {
                Text("CLOSE", color = MaterialTheme.colorScheme.onBackground)
            }
        },
    )
}

@Composable
private fun HiddenAppsChooserDialog(
    apps: List<AppInfo>,
    hiddenPackages: Set<String>,
    onToggleHidden: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text("Hidden apps", color = MaterialTheme.colorScheme.onBackground) },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp),
            ) {
                items(apps, key = { it.packageName }) { app ->
                    val isHidden = app.packageName in hiddenPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { onToggleHidden(app.packageName) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = isHidden,
                            onCheckedChange = { onToggleHidden(app.packageName) },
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
            TextButton(onClick = onDismiss) {
                Text("DONE", color = MaterialTheme.colorScheme.onBackground)
            }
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
