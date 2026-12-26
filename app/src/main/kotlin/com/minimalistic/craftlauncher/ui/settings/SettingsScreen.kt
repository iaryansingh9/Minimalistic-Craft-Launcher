package com.minimalistic.craftlauncher.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.ClockStyle
import com.minimalistic.craftlauncher.data.model.DateFormatStyle
import com.minimalistic.craftlauncher.data.model.FontFamilyOption
import com.minimalistic.craftlauncher.data.model.FontSizeScale
import com.minimalistic.craftlauncher.data.model.GestureAction
import com.minimalistic.craftlauncher.data.model.GestureActionType
import com.minimalistic.craftlauncher.data.model.HomeRingMode
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.PermissionStatus
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.MinimalSwitchRow
import com.minimalistic.craftlauncher.ui.components.MinimalTopBar
import com.minimalistic.craftlauncher.ui.launcher.LauncherSubScreen

private enum class SettingsDialogType {
    PHONE_SHORTCUT,
    CAMERA_SHORTCUT,
    ALARM_SHORTCUT,
    CLOCK_STYLE,
    HOME_RING_MODE,
    TIME_FORMAT,
    DATE_FORMAT,
    HIDDEN_APPS,
    COLOR_THEME,
    FONT_SIZE,
    FONT_FAMILY,
    SWIPE_UP_GESTURE,
    SWIPE_DOWN_GESTURE,
    SWIPE_LEFT_GESTURE,
    SWIPE_RIGHT_GESTURE,
    ABOUT,
    RESET,
}

@Composable
fun SettingsScreen(
    preferences: LauncherPreferences,
    installedApps: List<AppInfo>,
    permissionStatus: PermissionStatus,
    isDefaultLauncher: Boolean,
    onBack: () -> Unit,
    onNavigateSubScreen: (LauncherSubScreen) -> Unit,
    onMonochromeChange: (Boolean) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onFontSizeChange: (FontSizeScale) -> Unit,
    onFontFamilyChange: (FontFamilyOption) -> Unit,
    onClockStyleChange: (ClockStyle) -> Unit,
    onHomeRingModeChange: (HomeRingMode) -> Unit,
    onClockFormatChange: (ClockFormat) -> Unit,
    onDateFormatChange: (DateFormatStyle) -> Unit,
    onChargingAnimationChange: (Boolean) -> Unit,
    onAutoKeyboardChange: (Boolean) -> Unit,
    onMatchingLockScreenChange: (Boolean) -> Unit,
    onToggleHiddenApp: (String) -> Unit,
    onPhoneShortcutChange: (String) -> Unit,
    onCameraShortcutChange: (String) -> Unit,
    onAlarmShortcutChange: (String) -> Unit,
    onSwipeUpGestureChange: (GestureAction) -> Unit,
    onSwipeDownGestureChange: (GestureAction) -> Unit,
    onSwipeLeftGestureChange: (GestureAction) -> Unit,
    onSwipeRightGestureChange: (GestureAction) -> Unit,
    onDoubleTapLockChange: (Boolean) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onExitLauncher: () -> Unit,
    onOpenDeviceSettings: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onResetPreferences: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var homeExpanded by remember { mutableStateOf(false) }
    var displayExpanded by remember { mutableStateOf(false) }
    var gesturesExpanded by remember { mutableStateOf(false) }
    var moreExpanded by remember { mutableStateOf(false) }
    var activeDialog by remember { mutableStateOf<SettingsDialogType?>(null) }

    val appNameLookup = remember(installedApps) {
        installedApps.associate { it.packageName to it.label }
    }

    fun resolveShortcutLabel(pkg: String, defaultLabel: String = "System Default"): String {
        return when (pkg) {
            LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT -> defaultLabel
            LauncherPreferences.SHORTCUT_DISABLED -> "Disabled"
            LauncherPreferences.SWIPE_UP_SEARCH -> "App Search"
            else -> appNameLookup[pkg] ?: defaultLabel
        }
    }

    fun resolveGestureLabel(action: GestureAction): String {
        return when (action.type) {
            GestureActionType.LAUNCH_APP -> appNameLookup[action.packageName] ?: "App"
            else -> action.type.label
        }
    }

    val primaryHabit = remember(preferences.habits) {
        preferences.habits.firstOrNull { it.isPrimary } ?: preferences.habits.firstOrNull()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding(),
    ) {
        MinimalTopBar(
            title = stringResource(R.string.settings_title),
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Core Digital Wellbeing & Minimalist Features
            item {
                MinimalSectionCard {
                    SettingsNavRow(
                        iconRes = R.drawable.ic_timer,
                        title = "In-app time reminder",
                        subtitle = if (preferences.inAppReminderActive) {
                            "Active · ${preferences.monitoredCountText()}"
                        } else {
                            "Paused"
                        },
                        onClick = { onNavigateSubScreen(LauncherSubScreen.MINDFUL_DELAY) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_block,
                        title = "Block now",
                        subtitle = if (preferences.blockedApps.isEmpty()) {
                            "Lock distracting apps for 1h to 30d"
                        } else {
                            "${preferences.blockedApps.size} app(s) blocked"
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
                        iconRes = R.drawable.ic_habit,
                        title = "Habit tracker & countdown ring",
                        subtitle = if (primaryHabit != null) {
                            "${primaryHabit.title} · ${primaryHabit.remainingDays()}d remaining"
                        } else {
                            "Track daily goals with countdown ring"
                        },
                        onClick = { onNavigateSubScreen(LauncherSubScreen.HABIT_TRACKER) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_widgets,
                        title = "Home widgets & live cards",
                        subtitle = "${preferences.enabledBuiltInWidgets.size} Craft · ${preferences.hostedWidgets.size} Android widget(s)",
                        onClick = { onNavigateSubScreen(LauncherSubScreen.WIDGETS_MANAGER) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_notifications,
                        title = "Notification filter",
                        subtitle = if (preferences.notificationFilterEnabled) {
                            "Filtering ${preferences.filteredNotificationPackages.size} app(s)"
                        } else {
                            "Off"
                        },
                        onClick = { onNavigateSubScreen(LauncherSubScreen.NOTIFICATION_FILTER) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Monochrome mode",
                        subtitle = if (preferences.monochromeMode) {
                            "Grayscale active across launcher UI, charts & widgets"
                        } else {
                            "Render launcher UI, charts & widgets in grayscale"
                        },
                        checked = preferences.monochromeMode,
                        onCheckedChange = onMonochromeChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_shorts,
                        title = "Block opening short videos",
                        subtitle = if (preferences.shortVideosMasterEnabled) {
                            "YouTube Shorts, Instagram Reels & more"
                        } else {
                            "Off"
                        },
                        onClick = { onNavigateSubScreen(LauncherSubScreen.SHORT_VIDEOS) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_chart,
                        title = "Screen time & usage trends",
                        subtitle = if (permissionStatus.usageAccess) {
                            "View daily trends & productivity split"
                        } else {
                            "Grant Usage Access for analytics"
                        },
                        onClick = { onNavigateSubScreen(LauncherSubScreen.SCREEN_TIME) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_shield,
                        title = "Setup & permissions",
                        subtitle = "${permissionStatus.grantedCount} of 5 local permissions granted",
                        onClick = { onNavigateSubScreen(LauncherSubScreen.ONBOARDING) },
                    )
                }
            }

            // Expandable "Home screen"
            item {
                ExpandableSettingsSection(
                    title = "Home screen",
                    expanded = homeExpanded,
                    onToggle = { homeExpanded = !homeExpanded },
                ) {
                    SettingsValueRow(
                        title = "Clock style",
                        value = preferences.clockStyle.label,
                        onClick = { activeDialog = SettingsDialogType.CLOCK_STYLE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Clock ring indicator",
                        value = preferences.homeRingMode.label,
                        onClick = { activeDialog = SettingsDialogType.HOME_RING_MODE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Time format",
                        value = when (preferences.clockFormat) {
                            ClockFormat.SYSTEM -> "System Default"
                            ClockFormat.H12 -> "12-Hour"
                            ClockFormat.H24 -> "24-Hour"
                        },
                        onClick = { activeDialog = SettingsDialogType.TIME_FORMAT },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Date format",
                        value = when (preferences.dateFormat) {
                            DateFormatStyle.FULL_ORDINAL -> "Saturday, 26th December"
                            DateFormatStyle.SHORT -> "Sat, Dec 26"
                            DateFormatStyle.DMY_SLASH -> "26/12/2026"
                            DateFormatStyle.MDY_SLASH -> "12/26/2026"
                            DateFormatStyle.NONE -> "Hidden"
                        },
                        onClick = { activeDialog = SettingsDialogType.DATE_FORMAT },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Charging animation",
                        subtitle = "Show live charging orbit on clock ring while plugged in",
                        checked = preferences.showChargingAnimation,
                        onCheckedChange = onChargingAnimationChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Home widgets",
                        value = "${preferences.enabledBuiltInWidgets.size + preferences.hostedWidgets.size} active",
                        onClick = { onNavigateSubScreen(LauncherSubScreen.WIDGETS_MANAGER) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Phone dialer shortcut",
                        value = resolveShortcutLabel(preferences.phoneShortcutPackage),
                        onClick = { activeDialog = SettingsDialogType.PHONE_SHORTCUT },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Camera shortcut",
                        value = resolveShortcutLabel(preferences.cameraShortcutPackage),
                        onClick = { activeDialog = SettingsDialogType.CAMERA_SHORTCUT },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Alarm clock shortcut",
                        value = resolveShortcutLabel(preferences.alarmShortcutPackage),
                        onClick = { activeDialog = SettingsDialogType.ALARM_SHORTCUT },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Hidden apps",
                        value = "${preferences.hiddenPackages.size} hidden",
                        onClick = { activeDialog = SettingsDialogType.HIDDEN_APPS },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Automatically open keyboard",
                        subtitle = "Focus search bar immediately in App Drawer",
                        checked = preferences.autoFocusSearch,
                        onCheckedChange = onAutoKeyboardChange,
                    )
                }
            }

            // Expandable "Display"
            item {
                ExpandableSettingsSection(
                    title = "Display",
                    expanded = displayExpanded,
                    onToggle = { displayExpanded = !displayExpanded },
                ) {
                    SettingsValueRow(
                        title = "Color theme",
                        value = when (preferences.themeMode) {
                            ThemeMode.OLED_BLACK -> "Pure OLED Black"
                            ThemeMode.DARK -> "Dark Slate"
                            ThemeMode.LIGHT -> "Warm Paper"
                            ThemeMode.SYSTEM -> "System Default"
                        },
                        onClick = { activeDialog = SettingsDialogType.COLOR_THEME },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Font size",
                        value = preferences.fontSizeScale.label,
                        onClick = { activeDialog = SettingsDialogType.FONT_SIZE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Font",
                        value = preferences.fontFamily.label,
                        onClick = { activeDialog = SettingsDialogType.FONT_FAMILY },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Matching lock screen background",
                        subtitle = "Sync solid pitch-black wallpaper option",
                        checked = preferences.matchingLockScreenBackground,
                        onCheckedChange = { enabled ->
                            onMatchingLockScreenChange(enabled)
                            if (enabled) onOpenWallpaperPicker()
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Phone-wide grayscale (System)",
                        value = "Color correction settings",
                        onClick = onOpenAccessibilitySettings,
                    )
                }
            }

            // Expandable "Gestures" (4-way independent customization + Double-tap lock)
            item {
                ExpandableSettingsSection(
                    title = "Gestures",
                    expanded = gesturesExpanded,
                    onToggle = { gesturesExpanded = !gesturesExpanded },
                ) {
                    SettingsValueRow(
                        title = "Swipe up",
                        value = resolveGestureLabel(preferences.swipeUpGesture),
                        onClick = { activeDialog = SettingsDialogType.SWIPE_UP_GESTURE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Swipe down",
                        value = resolveGestureLabel(preferences.swipeDownGesture),
                        onClick = { activeDialog = SettingsDialogType.SWIPE_DOWN_GESTURE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Swipe left",
                        value = resolveGestureLabel(preferences.swipeLeftGesture),
                        onClick = { activeDialog = SettingsDialogType.SWIPE_LEFT_GESTURE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Swipe right",
                        value = resolveGestureLabel(preferences.swipeRightGesture),
                        onClick = { activeDialog = SettingsDialogType.SWIPE_RIGHT_GESTURE },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Double-tap to lock",
                        subtitle = if (permissionStatus.accessibilityPrecision) {
                            "Double-tap empty Home Screen to lock phone"
                        } else {
                            "Requires Precision Mode Accessibility Service"
                        },
                        checked = preferences.doubleTapToLock,
                        onCheckedChange = onDoubleTapLockChange,
                    )
                }
            }

            // Expandable "More"
            item {
                ExpandableSettingsSection(
                    title = "More",
                    expanded = moreExpanded,
                    onToggle = { moreExpanded = !moreExpanded },
                ) {
                    SettingsValueRow(
                        title = "About",
                        value = "v${stringResource(R.string.app_version)} · 100% Offline",
                        onClick = { activeDialog = SettingsDialogType.ABOUT },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Exit launcher",
                        value = if (isDefaultLauncher) "Default active" else "Switch home app",
                        onClick = onExitLauncher,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Device settings",
                        value = "Open Android Settings",
                        onClick = onOpenDeviceSettings,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SettingsValueRow(
                        title = "Reset all preferences",
                        value = "Restore defaults",
                        onClick = { activeDialog = SettingsDialogType.RESET },
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    SettingsDialogs(
        dialogType = activeDialog,
        preferences = preferences,
        installedApps = installedApps,
        onDismiss = { activeDialog = null },
        onPhoneShortcutChange = onPhoneShortcutChange,
        onCameraShortcutChange = onCameraShortcutChange,
        onAlarmShortcutChange = onAlarmShortcutChange,
        onClockStyleChange = onClockStyleChange,
        onHomeRingModeChange = onHomeRingModeChange,
        onClockFormatChange = onClockFormatChange,
        onDateFormatChange = onDateFormatChange,
        onToggleHiddenApp = onToggleHiddenApp,
        onThemeModeChange = onThemeModeChange,
        onFontSizeChange = onFontSizeChange,
        onFontFamilyChange = onFontFamilyChange,
        onSwipeUpGestureChange = onSwipeUpGestureChange,
        onSwipeDownGestureChange = onSwipeDownGestureChange,
        onSwipeLeftGestureChange = onSwipeLeftGestureChange,
        onSwipeRightGestureChange = onSwipeRightGestureChange,
        onResetPreferences = onResetPreferences,
    )
}

private fun LauncherPreferences.monitoredCountText(): String =
    if (floatingProgressBar && floatingProgressBarAllApps) {
        "${mindfulMonitoredPackages.size} delay · All apps bar"
    } else {
        "${mindfulMonitoredPackages.size} apps"
    }

@Composable
private fun ExpandableSettingsSection(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    MinimalSectionCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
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
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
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
        Spacer(modifier = Modifier.width(14.dp))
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
            modifier = Modifier.size(18.dp),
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
            .clip(RoundedCornerShape(10.dp))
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
private fun SettingsDialogs(
    dialogType: SettingsDialogType?,
    preferences: LauncherPreferences,
    installedApps: List<AppInfo>,
    onDismiss: () -> Unit,
    onPhoneShortcutChange: (String) -> Unit,
    onCameraShortcutChange: (String) -> Unit,
    onAlarmShortcutChange: (String) -> Unit,
    onClockStyleChange: (ClockStyle) -> Unit,
    onHomeRingModeChange: (HomeRingMode) -> Unit,
    onClockFormatChange: (ClockFormat) -> Unit,
    onDateFormatChange: (DateFormatStyle) -> Unit,
    onToggleHiddenApp: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onFontSizeChange: (FontSizeScale) -> Unit,
    onFontFamilyChange: (FontFamilyOption) -> Unit,
    onSwipeUpGestureChange: (GestureAction) -> Unit,
    onSwipeDownGestureChange: (GestureAction) -> Unit,
    onSwipeLeftGestureChange: (GestureAction) -> Unit,
    onSwipeRightGestureChange: (GestureAction) -> Unit,
    onResetPreferences: () -> Unit,
) {
    when (dialogType) {
        SettingsDialogType.CLOCK_STYLE -> SingleChoiceDialog(
            title = "Home clock style",
            options = ClockStyle.entries.map { it to it.label },
            selected = preferences.clockStyle,
            onSelect = {
                onClockStyleChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.HOME_RING_MODE -> SingleChoiceDialog(
            title = "Clock ring indicator",
            options = HomeRingMode.entries.map { it to "${it.label} — ${it.subtitle}" },
            selected = preferences.homeRingMode,
            onSelect = {
                onHomeRingModeChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.TIME_FORMAT -> SingleChoiceDialog(
            title = "Time format",
            options = listOf(
                ClockFormat.SYSTEM to "System Default",
                ClockFormat.H12 to "12-Hour",
                ClockFormat.H24 to "24-Hour",
            ),
            selected = preferences.clockFormat,
            onSelect = {
                onClockFormatChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.DATE_FORMAT -> SingleChoiceDialog(
            title = "Date format",
            options = listOf(
                DateFormatStyle.FULL_ORDINAL to "Saturday, 26th December",
                DateFormatStyle.SHORT to "Sat, Dec 26",
                DateFormatStyle.DMY_SLASH to "26/12/2026",
                DateFormatStyle.MDY_SLASH to "12/26/2026",
                DateFormatStyle.NONE to "Hidden",
            ),
            selected = preferences.dateFormat,
            onSelect = {
                onDateFormatChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.COLOR_THEME -> SingleChoiceDialog(
            title = "Color theme",
            options = listOf(
                ThemeMode.OLED_BLACK to "Pure OLED Black (#000000)",
                ThemeMode.DARK to "Obsidian Slate (Dark)",
                ThemeMode.LIGHT to "Warm Paper (Light)",
                ThemeMode.SYSTEM to "System Default",
            ),
            selected = preferences.themeMode,
            onSelect = {
                onThemeModeChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.FONT_SIZE -> SingleChoiceDialog(
            title = "Font size",
            options = FontSizeScale.entries.map { it to it.label },
            selected = preferences.fontSizeScale,
            onSelect = {
                onFontSizeChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.FONT_FAMILY -> SingleChoiceDialog(
            title = "Font",
            options = FontFamilyOption.entries.map { it to it.label },
            selected = preferences.fontFamily,
            onSelect = {
                onFontFamilyChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.PHONE_SHORTCUT -> AppShortcutChooserDialog(
            title = "Phone dialer shortcut",
            specialOptions = listOf(
                LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT to "System Default Dialer",
                LauncherPreferences.SHORTCUT_DISABLED to "Disabled (Hidden)",
            ),
            installedApps = installedApps,
            selected = preferences.phoneShortcutPackage,
            onSelect = {
                onPhoneShortcutChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.CAMERA_SHORTCUT -> AppShortcutChooserDialog(
            title = "Camera shortcut",
            specialOptions = listOf(
                LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT to "System Default Camera",
                LauncherPreferences.SHORTCUT_DISABLED to "Disabled (Hidden)",
            ),
            installedApps = installedApps,
            selected = preferences.cameraShortcutPackage,
            onSelect = {
                onCameraShortcutChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.ALARM_SHORTCUT -> AppShortcutChooserDialog(
            title = "Alarm clock shortcut",
            specialOptions = listOf(
                LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT to "System Default Clock",
                LauncherPreferences.SHORTCUT_DISABLED to "Disabled",
            ),
            installedApps = installedApps,
            selected = preferences.alarmShortcutPackage,
            onSelect = {
                onAlarmShortcutChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.SWIPE_UP_GESTURE -> GestureActionChooserDialog(
            title = "Swipe up action",
            selected = preferences.swipeUpGesture,
            installedApps = installedApps,
            onSelect = {
                onSwipeUpGestureChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.SWIPE_DOWN_GESTURE -> GestureActionChooserDialog(
            title = "Swipe down action",
            selected = preferences.swipeDownGesture,
            installedApps = installedApps,
            onSelect = {
                onSwipeDownGestureChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.SWIPE_LEFT_GESTURE -> GestureActionChooserDialog(
            title = "Swipe left action",
            selected = preferences.swipeLeftGesture,
            installedApps = installedApps,
            onSelect = {
                onSwipeLeftGestureChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.SWIPE_RIGHT_GESTURE -> GestureActionChooserDialog(
            title = "Swipe right action",
            selected = preferences.swipeRightGesture,
            installedApps = installedApps,
            onSelect = {
                onSwipeRightGestureChange(it)
                onDismiss()
            },
            onDismiss = onDismiss,
        )

        SettingsDialogType.HIDDEN_APPS -> AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("Hidden apps", color = MaterialTheme.colorScheme.onBackground) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    installedApps.forEach { app ->
                        val hidden = app.packageName in preferences.hiddenPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleHiddenApp(app.packageName) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = hidden,
                                onCheckedChange = { onToggleHiddenApp(app.packageName) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = MaterialTheme.colorScheme.onBackground,
                                    checkmarkColor = MaterialTheme.colorScheme.background,
                                ),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground,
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

        SettingsDialogType.ABOUT -> AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("Minimalistic Craft Launcher", color = MaterialTheme.colorScheme.onBackground) },
            text = {
                Text(
                    text = "Version ${stringResource(R.string.app_version)}\n\n100% offline, distraction-free Minimalist Phone-style OLED launcher & digital wellbeing suite.\n\n• Zero internet permissions\n• Local Jetpack DataStore & SQLite storage\n• Strict on-device Precision Mode",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(onClick = onDismiss) {
                    Text("CLOSE", color = MaterialTheme.colorScheme.onBackground)
                }
            },
        )

        SettingsDialogType.RESET -> AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = { Text("Reset Preferences?", color = MaterialTheme.colorScheme.onBackground) },
            text = {
                Text(
                    text = "This restores all launcher settings, pins, schedules, habits, widgets, and filters stored locally on this device.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetPreferences()
                        onDismiss()
                    },
                ) {
                    Text("RESET", color = MaterialTheme.colorScheme.onBackground)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) {
                    Text("CANCEL", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
        )

        null -> Unit
    }
}

@Composable
private fun GestureActionChooserDialog(
    title: String,
    selected: GestureAction,
    installedApps: List<AppInfo>,
    onSelect: (GestureAction) -> Unit,
    onDismiss: () -> Unit,
) {
    val presetTypes = listOf(
        GestureActionType.OPEN_DRAWER,
        GestureActionType.OPEN_SEARCH,
        GestureActionType.OPEN_WIDGETS,
        GestureActionType.EXPAND_NOTIFICATIONS,
        GestureActionType.OPEN_AI_ASSISTANT,
        GestureActionType.COMPLETE_HABIT,
        GestureActionType.NONE,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(title, color = MaterialTheme.colorScheme.onBackground) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                presetTypes.forEach { actionType ->
                    val isSelected = selected.type == actionType
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(GestureAction(type = actionType)) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelect(GestureAction(type = actionType)) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.onBackground,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = actionType.label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Text(
                    text = "OR OPEN ANY APP",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
                )
                installedApps.forEach { app ->
                    val isSelected = selected.type == GestureActionType.LAUNCH_APP &&
                        selected.packageName == app.packageName
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(GestureAction.launchApp(app.packageName)) }
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { onSelect(GestureAction.launchApp(app.packageName)) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.onBackground,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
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

@Composable
private fun <T> SingleChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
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
            ) {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected == value,
                            onClick = { onSelect(value) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.onBackground,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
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

@Composable
private fun AppShortcutChooserDialog(
    title: String,
    specialOptions: List<Pair<String, String>>,
    installedApps: List<AppInfo>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = { Text(title, color = MaterialTheme.colorScheme.onBackground) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                specialOptions.forEach { (key, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(key) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected == key,
                            onClick = { onSelect(key) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.onBackground,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                installedApps.forEach { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(app.packageName) }
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected == app.packageName,
                            onClick = { onSelect(app.packageName) },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = MaterialTheme.colorScheme.onBackground,
                                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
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
