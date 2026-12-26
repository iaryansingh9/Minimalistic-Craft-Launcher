package com.minimalistic.craftlauncher.ui.blocking

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.MinimalTopBar
import com.minimalistic.craftlauncher.ui.components.OutlinedPillButton
import com.minimalistic.craftlauncher.util.LauncherUtils
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlockNowScreen(
    installedApps: List<AppInfo>,
    activeBlockedApps: List<BlockedAppEntry>,
    usageSummary: UsageAnalyticsSummary,
    initialSelectedPackage: String? = null,
    onBack: () -> Unit,
    onGrantUsageAccess: () -> Unit,
    onBlockApps: (List<AppInfo>, Int) -> Unit,
    onUnblockApp: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val usageByPkg = remember(usageSummary.sevenDayApps) {
        usageSummary.sevenDayApps.associateBy { it.packageName }
    }

    val suggestedApps = remember(installedApps, usageSummary.sevenDayApps) {
        val topUsagePkgs = usageSummary.sevenDayApps.map { it.packageName }
        val byPkg = installedApps.associateBy { it.packageName }
        val prioritized = topUsagePkgs.mapNotNull { byPkg[it] }
        val remaining = installedApps.filterNot { it.packageName in topUsagePkgs.toSet() }
        (prioritized + remaining).filterNot { it.isSystemApp }.ifEmpty { installedApps }
    }

    var selectedPackages by remember(initialSelectedPackage) {
        mutableStateOf(
            if (initialSelectedPackage != null) {
                setOf(initialSelectedPackage)
            } else {
                suggestedApps.take(2).map { it.packageName }.toSet()
            },
        )
    }

    var sliderStep by remember { mutableFloatStateOf(2f) } // Default 4h (index 2)
    val selectedHours = LauncherUtils.formatBlockStepIndexToHours(sliderStep)
    val selectedDurationLabel = LauncherUtils.formatBlockDurationLabel(selectedHours)

    val selectedApps = remember(installedApps, selectedPackages) {
        installedApps.filter { it.packageName in selectedPackages }
    }
    val unselectedApps = remember(suggestedApps, selectedPackages) {
        suggestedApps.filterNot { it.packageName in selectedPackages }
    }

    val totalSevenDayMs = remember(selectedPackages, usageByPkg) {
        selectedPackages.sumOf { usageByPkg[it]?.totalTimeMs ?: 0L }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor(forOverlayDrawerOrScreen = true))
            .navigationBarsPadding(),
    ) {
        MinimalTopBar(
            title = "Block now",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                MinimalSectionCard {
                    Text(
                        text = "LAST 7 DAYS ON SELECTED APPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (usageSummary.hasPermission) {
                            LauncherUtils.formatDurationShort(totalSevenDayMs)
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (!usageSummary.hasPermission) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedPillButton(
                            text = "GRANT USAGE ACCESS FOR STATS",
                            onClick = onGrantUsageAccess,
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Block duration",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = selectedDurationLabel,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }

                    Slider(
                        value = sliderStep,
                        onValueChange = { sliderStep = it },
                        valueRange = 0f..LauncherUtils.BLOCK_DURATION_STEPS_HOURS.lastIndex.toFloat(),
                        steps = LauncherUtils.BLOCK_DURATION_STEPS_HOURS.size - 2,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.onBackground,
                            activeTrackColor = MaterialTheme.colorScheme.onBackground,
                            inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                            activeTickColor = Color.Transparent,
                            inactiveTickColor = Color.Transparent,
                        ),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        listOf("1h", "4h", "12h", "24h", "7d", "10d", "30d").forEach { marker ->
                            Text(
                                text = marker,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "SELECTED APPS (${selectedApps.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    if (selectedApps.isEmpty()) {
                        Text(
                            text = "Tap any app below to add it to your block list.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            selectedApps.forEach { app ->
                                val timeStr = usageByPkg[app.packageName]?.let {
                                    " · ${LauncherUtils.formatDurationShort(it.totalTimeMs)}"
                                }.orEmpty()
                                AppPillChip(
                                    label = "${app.label}$timeStr",
                                    selected = true,
                                    removable = true,
                                    onClick = { selectedPackages = selectedPackages - app.packageName },
                                )
                            }
                        }
                    }
                }
            }

            item {
                SlideToBlockControl(
                    enabled = selectedApps.isNotEmpty(),
                    durationLabel = selectedDurationLabel,
                    onTriggered = {
                        onBlockApps(selectedApps, selectedHours)
                        selectedPackages = emptySet()
                    },
                )
            }

            if (activeBlockedApps.isNotEmpty()) {
                item {
                    MinimalSectionCard {
                        Text(
                            text = "CURRENTLY BLOCKED (${activeBlockedApps.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        activeBlockedApps.forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.appLabel,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = "Until ${LauncherUtils.formatEpochToBlockedUntil(entry.blockedUntilEpochMs)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "UNBLOCK",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onUnblockApp(entry.packageName) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "OTHER APPS YOU MAY WANT TO BLOCK",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        unselectedApps.take(28).forEach { app ->
                            val timeStr = usageByPkg[app.packageName]?.let {
                                " · ${LauncherUtils.formatDurationShort(it.totalTimeMs)}"
                            }.orEmpty()
                            AppPillChip(
                                label = "${app.label}$timeStr",
                                selected = false,
                                removable = false,
                                onClick = { selectedPackages = selectedPackages + app.packageName },
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun AppPillChip(
    label: String,
    selected: Boolean,
    removable: Boolean,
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
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground,
            )
            if (removable) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = "Remove",
                    tint = MaterialTheme.colorScheme.background,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun SlideToBlockControl(
    enabled: Boolean,
    durationLabel: String,
    onTriggered: () -> Unit,
) {
    val thumbSizeDp = 50.dp
    val density = LocalDensity.current
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }

    val maxDragPx = (trackWidthPx - thumbSizePx - with(density) { 8.dp.toPx() }).coerceAtLeast(1f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(58.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat() },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.background,
        border = BorderStroke(
            1.dp,
            if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = if (enabled) "SLIDE TO BLOCK ($durationLabel)" else "SELECT APPS TO BLOCK",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (enabled) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.align(Alignment.Center),
            )

            Surface(
                shape = CircleShape,
                color = if (enabled) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier
                    .offset { IntOffset(dragOffsetPx.roundToInt(), 0) }
                    .size(thumbSizeDp)
                    .pointerInput(enabled, maxDragPx) {
                        if (!enabled) return@pointerInput
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { _, dragAmount ->
                                dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(0f, maxDragPx)
                            },
                            onDragEnd = {
                                if (dragOffsetPx >= maxDragPx * 0.78f) {
                                    dragOffsetPx = 0f
                                    onTriggered()
                                } else {
                                    dragOffsetPx = 0f
                                }
                            },
                            onDragCancel = { dragOffsetPx = 0f },
                        )
                    },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_chevron_right),
                        contentDescription = "Slide to block",
                        tint = if (enabled) {
                            MaterialTheme.colorScheme.background
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
