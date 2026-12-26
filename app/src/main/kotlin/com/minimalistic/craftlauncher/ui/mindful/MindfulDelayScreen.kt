package com.minimalistic.craftlauncher.ui.mindful

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.CameraRingVisibility
import com.minimalistic.craftlauncher.data.model.FloatingBarStyle
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.TimeOverAction
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.MinimalSwitchRow
import com.minimalistic.craftlauncher.ui.components.MinimalTopBar
import com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor
import com.minimalistic.craftlauncher.util.LauncherUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MindfulDelayScreen(
    preferences: LauncherPreferences,
    installedApps: List<AppInfo>,
    isPrecisionModeActive: Boolean,
    hasOverlayPermission: Boolean,
    onBack: () -> Unit,
    onOpenPrecisionSettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onInAppReminderChange: (Boolean) -> Unit,
    onFloatingProgressBarChange: (Boolean) -> Unit,
    onFloatingBarStyleChange: (FloatingBarStyle) -> Unit = {},
    onFloatingProgressBarAllAppsChange: (Boolean) -> Unit,
    onCameraRingVisibilityChange: (CameraRingVisibility) -> Unit = {},
    onMindfulDelayEnabledChange: (Boolean) -> Unit,
    onMindfulDelaySecondsChange: (Int) -> Unit,
    onReminderIntervalChange: (Int) -> Unit,
    onTimeOverActionChange: (TimeOverAction) -> Unit,
    onExitAndBlockMinutesChange: (Int) -> Unit,
    onDailyHeavyUseWarningChange: (Int) -> Unit,
    onToggleAppMonitored: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredApps = remember(installedApps, searchQuery) {
        LauncherUtils.filterApps(installedApps, searchQuery)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(launcherBackdropColor(forOverlayDrawerOrScreen = true))
            .navigationBarsPadding(),
    ) {
        MinimalTopBar(
            title = "In-app time reminder",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!hasOverlayPermission) {
                item {
                    MinimalSectionCard(
                        borderColor = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenOverlaySettings),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Overlay permission required",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Enable Display Over Other Apps so the floating progress bar and delay dialog can appear inside apps.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.onBackground,
                            ) {
                                Text(
                                    text = "ALLOW",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.background,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            item {
                MinimalSectionCard {
                    MinimalSwitchRow(
                        title = "In-app time reminder active",
                        subtitle = "Track session length inside apps",
                        checked = preferences.inAppReminderActive,
                        onCheckedChange = onInAppReminderChange,
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenPrecisionSettings)
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Precision mode",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = if (isPrecisionModeActive) {
                                    "Active • Local Accessibility Service connected"
                                } else {
                                    "Inactive • Tap to enable local detection"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (isPrecisionModeActive) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                Color.Transparent
                            },
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Text(
                                text = if (isPrecisionModeActive) "ACTIVE" else "ENABLE",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrentDarkInvert(isPrecisionModeActive)) {
                                    MaterialTheme.colorScheme.background
                                } else {
                                    MaterialTheme.colorScheme.onBackground
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    MinimalSwitchRow(
                        title = "Floating progress bar",
                        subtitle = "Live top timer line shown ONLY in monitored apps (adaptive Aurora / B&W)",
                        checked = preferences.floatingProgressBar,
                        onCheckedChange = onFloatingProgressBarChange,
                    )

                    if (preferences.floatingProgressBar) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Floating bar variant",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FloatingBarStyle.entries.forEach { barStyle ->
                                SelectableChip(
                                    label = barStyle.label,
                                    selected = preferences.floatingBarStyle == barStyle,
                                    onClick = { onFloatingBarStyleChange(barStyle) },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        MinimalSwitchRow(
                            title = "Show floating bar in all apps",
                            subtitle = "Off (recommended): bar appears only inside apps toggled on below",
                            checked = preferences.floatingProgressBarAllApps,
                            onCheckedChange = onFloatingProgressBarAllAppsChange,
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Punch-hole camera ring visibility",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CameraRingVisibility.entries.forEach { mode ->
                            SelectableChip(
                                label = mode.label,
                                selected = preferences.cameraRingVisibility == mode,
                                onClick = { onCameraRingVisibilityChange(mode) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    MinimalSwitchRow(
                        title = "Mindful launch delay",
                        subtitle = "Pause briefly before opening distracting apps",
                        checked = preferences.mindfulLaunchDelayEnabled,
                        onCheckedChange = onMindfulDelayEnabledChange,
                    )

                    if (preferences.mindfulLaunchDelayEnabled) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Delay duration",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(5, 7, 10, 15, 20).forEach { sec ->
                                SelectableChip(
                                    label = "${sec}s",
                                    selected = preferences.mindfulDelaySeconds == sec,
                                    onClick = { onMindfulDelaySecondsChange(sec) },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Session limit (persists across Recents until limit finishes)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(1, 2, 5, 10, 15, 30, 60).forEach { min ->
                            SelectableChip(
                                label = "${min}m",
                                selected = preferences.reminderIntervalMinutes == min,
                                onClick = { onReminderIntervalChange(min) },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Daily heavy-use warning",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(0 to "Off", 45 to "45m", 60 to "60m", 90 to "90m", 120 to "120m").forEach { (mins, lbl) ->
                            SelectableChip(
                                label = lbl,
                                selected = preferences.dailyHeavyUseWarningMinutes == mins,
                                onClick = { onDailyHeavyUseWarningChange(mins) },
                            )
                        }
                    }
                }
            }

            item {
                MinimalSectionCard {
                    Text(
                        text = "WHEN TIME IS OVER",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    TimeOverRadioRow(
                        title = "Mindful extension delay",
                        subtitle = "Show a brief breathing pause before extending",
                        selected = preferences.timeOverAction == TimeOverAction.MINDFUL_EXTENSION_DELAY,
                        onClick = { onTimeOverActionChange(TimeOverAction.MINDFUL_EXTENSION_DELAY) },
                    )

                    TimeOverRadioRow(
                        title = "Exit and block for ${preferences.exitAndBlockMinutes} min",
                        subtitle = "Return home and lock app cleanly when session limit finishes",
                        selected = preferences.timeOverAction == TimeOverAction.EXIT_AND_BLOCK,
                        onClick = { onTimeOverActionChange(TimeOverAction.EXIT_AND_BLOCK) },
                    )

                    if (preferences.timeOverAction == TimeOverAction.EXIT_AND_BLOCK) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(start = 40.dp, bottom = 8.dp),
                        ) {
                            listOf(5, 10, 15, 20, 30, 60).forEach { mins ->
                                SelectableChip(
                                    label = "${mins}m",
                                    selected = preferences.exitAndBlockMinutes == mins,
                                    onClick = { onExitAndBlockMinutesChange(mins) },
                                )
                            }
                        }
                    }

                    TimeOverRadioRow(
                        title = "Only remind",
                        subtitle = "Show a gentle mindful reminder dialog",
                        selected = preferences.timeOverAction == TimeOverAction.ONLY_REMIND,
                        onClick = { onTimeOverActionChange(TimeOverAction.ONLY_REMIND) },
                    )
                }
            }

            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "MONITORED APPS (${preferences.mindfulMonitoredPackages.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search apps...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onBackground,
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                painter = painterResource(
                                    if (searchQuery.isEmpty()) R.drawable.ic_search else R.drawable.ic_close,
                                ),
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable(enabled = searchQuery.isNotEmpty()) { searchQuery = "" },
                            )
                        }
                    }
                }
            }

            items(
                items = filteredApps,
                key = { it.packageName },
            ) { app ->
                val checked = app.packageName in preferences.mindfulMonitoredPackages
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleAppMonitored(app.packageName) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = app.packageName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Switch(
                        checked = checked,
                        onCheckedChange = { onToggleAppMonitored(app.packageName) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.background,
                            checkedTrackColor = MaterialTheme.colorScheme.onBackground,
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

private fun isCurrentDarkInvert(active: Boolean): Boolean = active

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun TimeOverRadioRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = MaterialTheme.colorScheme.onBackground,
                unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
