package com.minimalistic.craftlauncher.ui.widgets

import android.appwidget.AppWidgetProviderInfo
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.BuiltInWidgetType
import com.minimalistic.craftlauncher.data.model.HabitEntry
import com.minimalistic.craftlauncher.data.model.HostedWidgetRecord
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary
import com.minimalistic.craftlauncher.data.model.WidgetSize
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.MinimalSwitchRow
import com.minimalistic.craftlauncher.ui.components.MinimalTopBar
import com.minimalistic.craftlauncher.ui.components.OutlinedPillButton
import com.minimalistic.craftlauncher.ui.theme.LocalLauncherGlass
import com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor
import com.minimalistic.craftlauncher.util.AppWidgetHostManager
import com.minimalistic.craftlauncher.util.LauncherUtils
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun HomeWidgetsScreen(
    preferences: LauncherPreferences,
    usageSummary: UsageAnalyticsSummary,
    widgetHostManager: AppWidgetHostManager,
    batteryPercent: Int,
    onBack: () -> Unit,
    onShowHomeWidgetsChange: (Boolean) -> Unit,
    onToggleBuiltInWidget: (BuiltInWidgetType) -> Unit,
    onBuiltInWidgetSizeChange: (BuiltInWidgetType, WidgetSize) -> Unit = { _, _ -> },
    onBuiltInWidgetDimensionsChange: (BuiltInWidgetType, Float, Int) -> Unit = { _, _, _ -> },
    onRequestAddAndroidWidget: (AppWidgetProviderInfo) -> Unit,
    onRemoveHostedWidget: (Int) -> Unit,
    onHostedWidgetSizeChange: (Int, WidgetSize) -> Unit = { _, _ -> },
    onHostedWidgetDimensionsChange: (Int, Float, Int) -> Unit = { _, _, _ -> },
    onTogglePrimaryHabitToday: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenBlockNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(launcherBackdropColor(forOverlayDrawerOrScreen = true))
            .navigationBarsPadding(),
    ) {
        MinimalTopBar(
            title = "Widgets & live cards",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showPicker = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = "Add Android widget",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                MinimalSectionCard {
                    MinimalSwitchRow(
                        title = "Show widgets on Home screen",
                        subtitle = "Embed toggled Craft cards & Android widgets below your favorite apps",
                        checked = preferences.showHomeWidgets,
                        onCheckedChange = onShowHomeWidgetsChange,
                    )
                }
            }

            item {
                Text(
                    text = "CRAFT OLED WIDGETS & FREE RESIZE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
                MinimalSectionCard {
                    BuiltInWidgetType.entries.forEachIndexed { idx, widgetType ->
                        val enabled = widgetType in preferences.enabledBuiltInWidgets
                        val currentSize = preferences.builtInWidgetSizes[widgetType] ?: WidgetSize.MEDIUM
                        val widthPct = preferences.builtInWidgetWidths[widgetType] ?: 1.0f
                        val heightDp = preferences.builtInWidgetHeights[widgetType] ?: currentSize.heightDp
                        Column(modifier = Modifier.fillMaxWidth()) {
                            MinimalSwitchRow(
                                title = widgetType.label,
                                subtitle = widgetType.description,
                                checked = enabled,
                                onCheckedChange = { onToggleBuiltInWidget(widgetType) },
                            )
                            WidgetFreeDimensionControls(
                                widthPercent = widthPct,
                                heightDp = heightDp,
                                onDimensionsChange = { w, h ->
                                    onBuiltInWidgetDimensionsChange(widgetType, w, h)
                                },
                                onPresetSizeSelect = { preset ->
                                    onBuiltInWidgetSizeChange(widgetType, preset)
                                    onBuiltInWidgetDimensionsChange(widgetType, widthPct, preset.heightDp)
                                },
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                        if (idx < BuiltInWidgetType.entries.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "LIVE PREVIEW (DRAG HANDLE TO RESIZE)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            items(BuiltInWidgetType.entries.toList(), key = { it.name }) { type ->
                val defaultHeight = (preferences.builtInWidgetSizes[type] ?: WidgetSize.MEDIUM).heightDp
                CraftBuiltInWidgetCard(
                    type = type,
                    preferences = preferences,
                    usageSummary = usageSummary,
                    batteryPercent = batteryPercent,
                    size = preferences.builtInWidgetSizes[type] ?: WidgetSize.MEDIUM,
                    widthPercent = preferences.builtInWidgetWidths[type] ?: 1.0f,
                    customHeightDp = preferences.builtInWidgetHeights[type] ?: defaultHeight,
                    showDragResizeHandle = true,
                    onDimensionsDragCommit = { w, h -> onBuiltInWidgetDimensionsChange(type, w, h) },
                    onTogglePrimaryHabitToday = onTogglePrimaryHabitToday,
                    onOpenHabits = onOpenHabits,
                    onOpenBlockNow = onOpenBlockNow,
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "ANDROID APP WIDGETS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${preferences.hostedWidgets.size} added",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (preferences.hostedWidgets.isEmpty()) {
                item {
                    MinimalSectionCard {
                        Text(
                            text = "No Android widgets pinned yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add widgets from any installed app (Calendar, Notes, Keep, Music, Weather) completely offline.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedPillButton(
                            text = "ADD ANDROID WIDGET",
                            iconRes = R.drawable.ic_plus,
                            onClick = { showPicker = true },
                        )
                    }
                }
            } else {
                items(preferences.hostedWidgets, key = { it.appWidgetId }) { hosted ->
                    HostedAndroidWidgetCard(
                        record = hosted,
                        widgetHostManager = widgetHostManager,
                        monochromeMode = preferences.monochromeMode,
                        onRemove = { onRemoveHostedWidget(hosted.appWidgetId) },
                        onSizeChange = { newSize -> onHostedWidgetSizeChange(hosted.appWidgetId, newSize) },
                        showDragResizeHandle = true,
                        onDimensionsChange = { w, h ->
                            onHostedWidgetDimensionsChange(hosted.appWidgetId, w, h)
                        },
                    )
                }

                item {
                    OutlinedPillButton(
                        text = "ADD ANOTHER WIDGET",
                        iconRes = R.drawable.ic_plus,
                        onClick = { showPicker = true },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    if (showPicker) {
        AndroidWidgetPickerDialog(
            widgetHostManager = widgetHostManager,
            onDismiss = { showPicker = false },
            onSelectProvider = { info ->
                showPicker = false
                onRequestAddAndroidWidget(info)
            },
        )
    }
}

@Composable
fun WidgetFreeDimensionControls(
    widthPercent: Float,
    heightDp: Int,
    onDimensionsChange: (Float, Int) -> Unit,
    onPresetSizeSelect: ((WidgetSize) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val clampedW = widthPercent.coerceIn(0.55f, 1.0f)
    val clampedH = heightDp.coerceIn(72, 340)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Custom Size: ${(clampedW * 100).roundToInt()}% W × ${clampedH}dp H",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (onPresetSizeSelect != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WidgetSize.entries.forEach { preset ->
                        Surface(
                            onClick = { onPresetSizeSelect(preset) },
                            shape = CircleShape,
                            color = if (kotlin.math.abs(clampedH - preset.heightDp) <= 10) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                Color.Transparent
                            },
                            border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = preset.label.first().toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (kotlin.math.abs(clampedH - preset.heightDp) <= 10) {
                                    MaterialTheme.colorScheme.background
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Width ${(clampedW * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = clampedW,
                    onValueChange = { onDimensionsChange(it.coerceIn(0.55f, 1.0f), clampedH) },
                    valueRange = 0.55f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.onBackground,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Height ${clampedH}dp",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Slider(
                    value = clampedH.toFloat(),
                    onValueChange = { onDimensionsChange(clampedW, it.roundToInt().coerceIn(72, 340)) },
                    valueRange = 72f..340f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.onBackground,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                )
            }
        }
    }
}

@Composable
fun WidgetSizePillRow(
    selected: WidgetSize,
    onSelect: (WidgetSize) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Preset:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        WidgetSize.entries.forEach { sizeOption ->
            val isSelected = sizeOption == selected
            Surface(
                onClick = { onSelect(sizeOption) },
                shape = CircleShape,
                color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Text(
                    text = sizeOption.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (isSelected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CraftBuiltInWidgetCard(
    type: BuiltInWidgetType,
    preferences: LauncherPreferences,
    usageSummary: UsageAnalyticsSummary,
    batteryPercent: Int,
    onTogglePrimaryHabitToday: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenBlockNow: () -> Unit,
    modifier: Modifier = Modifier,
    size: WidgetSize = preferences.builtInWidgetSizes[type] ?: WidgetSize.MEDIUM,
    widthPercent: Float = preferences.builtInWidgetWidths[type] ?: 1.0f,
    customHeightDp: Int = preferences.builtInWidgetHeights[type] ?: size.heightDp,
    showDragResizeHandle: Boolean = false,
    onDimensionsDragCommit: ((Float, Int) -> Unit)? = null,
    onLongPressResize: (() -> Unit)? = null,
) {
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }
    val clock = remember(preferences.clockFormat, preferences.dateFormat) {
        LauncherUtils.formatClock(
            now = LocalDateTime.now(),
            clockFormat = preferences.clockFormat,
            systemIs24Hour = true,
            dateFormat = preferences.dateFormat,
        )
    }

    var liveWidthPct by remember(widthPercent) { mutableFloatStateOf(widthPercent.coerceIn(0.55f, 1.0f)) }
    var liveHeightDp by remember(customHeightDp) { mutableIntStateOf(customHeightDp.coerceIn(72, 340)) }
    var parentWidthPx by remember { mutableIntStateOf(1080) }
    val density = LocalDensity.current
    var dotViewTab by remember { mutableIntStateOf(0) } // 0=Goal, 1=Year 365d, 2=Day 24h

    val sizedModifier = modifier
        .onSizeChanged { if (it.width > 0) parentWidthPx = it.width }
        .fillMaxWidth(liveWidthPct)
        .heightIn(min = liveHeightDp.dp)

    val cardModifier = if (onLongPressResize != null) {
        sizedModifier
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = {
                    when (type) {
                        BuiltInWidgetType.HABIT_COUNTDOWN -> onOpenHabits()
                        BuiltInWidgetType.SCREEN_TIME_PULSE -> onOpenBlockNow()
                        BuiltInWidgetType.BATTERY_AND_DAY -> Unit
                    }
                },
                onLongClick = onLongPressResize,
            )
    } else {
        sizedModifier
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        MinimalSectionCard(
            modifier = cardModifier,
            showBorder = showDragResizeHandle,
            borderColor = if (showDragResizeHandle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ) {
            when (type) {
                BuiltInWidgetType.HABIT_COUNTDOWN -> {
                    val primary = preferences.habits.firstOrNull { it.isPrimary } ?: preferences.habits.firstOrNull()
                    val elapsedDays = remember(primary, todayIso) {
                        computeWidgetGoalElapsedDays(primary, today)
                    }
                    val targetDays = (primary?.targetDays ?: 30).coerceAtLeast(1)
                    val remainingDays = (targetDays - elapsedDays).coerceAtLeast(0)
                    val doneToday = primary?.isCompletedOn(todayIso) == true

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenHabits),
                        ) {
                            Text(
                                text = when (dotViewTab) {
                                    1 -> "Year ${today.year} Dots"
                                    2 -> "Today 24h Dots"
                                    else -> primary?.title ?: "Set a Goal Tracker"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = when (dotViewTab) {
                                    1 -> "Day ${today.dayOfYear}/${today.lengthOfYear()} · ${today.lengthOfYear() - today.dayOfYear}d left"
                                    2 -> clock.dayRemainingText + " left today"
                                    else -> if (primary != null) {
                                        "${elapsedDays}d spent · ${remainingDays}d remaining of ${targetDays}d"
                                    } else {
                                        "Tap to start a 30d or 365d goal"
                                    }
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            listOf(0 to "Goal", 1 to "Yr", 2 to "24h").forEach { (idx, label) ->
                                val selected = dotViewTab == idx
                                Surface(
                                    onClick = { dotViewTab = idx },
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            if (dotViewTab == 0 && primary != null) {
                                Surface(
                                    onClick = onTogglePrimaryHabitToday,
                                    shape = CircleShape,
                                    color = if (doneToday) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    Text(
                                        text = if (doneToday) "✓" else "CHECK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (doneToday) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    val dynamicRows = ((liveHeightDp - 56) / 14).coerceIn(2, 12)
                    when (dotViewTab) {
                        1 -> WidgetGoalDotMatrix(
                            totalDays = today.lengthOfYear(),
                            elapsedDays = today.dayOfYear,
                            maxRows = dynamicRows,
                        )
                        2 -> WidgetGoalDotMatrix(
                            totalDays = 24,
                            elapsedDays = LocalTime.now().hour,
                            maxRows = 3,
                        )
                        else -> if (primary != null) {
                            WidgetGoalDotMatrix(
                                totalDays = targetDays,
                                elapsedDays = elapsedDays,
                                maxRows = dynamicRows,
                            )
                            if (!doneToday && liveHeightDp >= 120) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Surface(
                                    onClick = onTogglePrimaryHabitToday,
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "Oh, you messed up! Complete today's goal to stay on track.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

            BuiltInWidgetType.BATTERY_AND_DAY -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Battery $batteryPercent%",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Day left: ${clock.dayRemainingText}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_battery),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp),
                    )
                }
                if (size != WidgetSize.COMPACT) {
                    Spacer(modifier = Modifier.height(10.dp))
                    val onColor = MaterialTheme.colorScheme.onBackground
                    val trackColor = MaterialTheme.colorScheme.outlineVariant
                    val batteryFraction = (batteryPercent / 100f).coerceIn(0f, 1f)
                    val dayLeftFraction = (1f - clock.dayProgressFraction).coerceIn(0f, 1f)
                    MetricProgressRow(
                        label = "Battery charge",
                        valueText = "$batteryPercent%",
                        fraction = batteryFraction,
                        fillColor = onColor,
                        trackColor = trackColor,
                    )
                    if (size == WidgetSize.LARGE) {
                        Spacer(modifier = Modifier.height(8.dp))
                        MetricProgressRow(
                            label = "Day remaining",
                            valueText = clock.dayRemainingText,
                            fraction = dayLeftFraction,
                            fillColor = onColor.copy(alpha = 0.78f),
                            trackColor = trackColor,
                        )
                    }
                }
            }

            BuiltInWidgetType.SCREEN_TIME_PULSE -> {
                val todayMs = usageSummary.todayApps.sumOf { it.totalTimeMs }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Screen Usage Today",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = if (usageSummary.hasPermission) {
                                "${LauncherUtils.formatDurationShort(todayMs)} total phone screen time"
                            } else {
                                "Grant Usage Access for screen stats"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        onClick = onOpenBlockNow,
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Text(
                            text = "BLOCK NOW",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }

                if (liveHeightDp >= 120 && usageSummary.hasPermission && usageSummary.todayApps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    val limitCount = if (liveHeightDp >= 195) 4 else 2
                    val maxAppMs = max(1L, usageSummary.todayApps.first().totalTimeMs)
                    val fillColor = MaterialTheme.colorScheme.primary
                    val trackColor = MaterialTheme.colorScheme.outlineVariant
                    usageSummary.todayApps.take(limitCount).forEachIndexed { idx, appStat ->
                        MetricProgressRow(
                            label = appStat.label,
                            valueText = LauncherUtils.formatDurationShort(appStat.totalTimeMs),
                            fraction = (appStat.totalTimeMs.toFloat() / maxAppMs.toFloat()).coerceIn(0f, 1f),
                            fillColor = fillColor,
                            trackColor = trackColor,
                        )
                        if (idx < min(limitCount, usageSummary.todayApps.size) - 1) {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }
    }

        if (showDragResizeHandle && onDimensionsDragCommit != null) {
            WidgetDragResizeHandle(
                currentWidthPct = liveWidthPct,
                currentHeightDp = liveHeightDp,
                parentWidthPx = parentWidthPx,
                onDrag = { w, h ->
                    liveWidthPct = w
                    liveHeightDp = h
                },
                onDragCommit = {
                    onDimensionsDragCommit(liveWidthPct, liveHeightDp)
                },
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
fun WidgetDragResizeHandle(
    currentWidthPct: Float,
    currentHeightDp: Int,
    parentWidthPx: Int,
    onDrag: (Float, Int) -> Unit,
    onDragCommit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val currentWState = androidx.compose.runtime.rememberUpdatedState(currentWidthPct)
    val currentHState = androidx.compose.runtime.rememberUpdatedState(currentHeightDp)
    val parentWState = androidx.compose.runtime.rememberUpdatedState(parentWidthPx)

    Surface(
        shape = RoundedCornerShape(topStart = 12.dp, bottomEnd = 18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
        modifier = modifier
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = { onDragCommit() },
                    onDragCancel = { onDragCommit() },
                ) { change, dragAmount ->
                    change.consume()
                    val pw = parentWState.value.coerceAtLeast(360).toFloat()
                    val nextW = (currentWState.value + dragAmount.x / pw).coerceIn(0.55f, 1.0f)
                    val deltaHeightDp = with(density) { dragAmount.y.toDp().value }
                    val nextH = (currentHState.value + deltaHeightDp).roundToInt().coerceIn(72, 340)
                    onDrag(nextW, nextH)
                }
            },
    ) {
        Text(
            text = "⤢ ${currentHState.value}dp",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun MetricProgressRow(
    label: String,
    valueText: String,
    fraction: Float,
    fillColor: Color,
    trackColor: Color,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp),
        ) {
            drawLine(
                color = trackColor,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width, size.height / 2f),
                strokeWidth = size.height,
            )
            drawLine(
                color = fillColor,
                start = Offset(0f, size.height / 2f),
                end = Offset(size.width * fraction.coerceIn(0f, 1f), size.height / 2f),
                strokeWidth = size.height,
            )
        }
    }
}

/**
 * Pure OLED & Aurora dot matrix with spacious separation between dots.
 */
@Composable
fun WidgetGoalDotMatrix(
    totalDays: Int,
    elapsedDays: Int,
    modifier: Modifier = Modifier,
    maxRows: Int = 8,
) {
    val safeTotal = totalDays.coerceAtLeast(1)
    val columns = when {
        safeTotal <= 12 -> safeTotal
        safeTotal <= 36 -> 9
        safeTotal <= 100 -> 14
        else -> 19
    }
    val maxCapacity = columns * maxRows
    val groupSize = if (safeTotal > maxCapacity) ceil(safeTotal.toFloat() / maxCapacity.toFloat()).toInt().coerceAtLeast(1) else 1
    val displayDots = if (groupSize > 1) ceil(safeTotal.toFloat() / groupSize.toFloat()).toInt() else safeTotal
    val elapsedDots = (elapsedDays / groupSize).coerceIn(0, displayDots)
    val rows = ceil(displayDots.toFloat() / columns.toFloat()).toInt().coerceAtLeast(1)

    val activeColor = MaterialTheme.colorScheme.primary
    val offColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        val canvasHeight = (rows * 14).coerceIn(18, 172).dp
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(canvasHeight),
        ) {
            val stepX = size.width / columns.toFloat()
            val stepY = size.height / rows.toFloat()
            val radius = (min(stepX, stepY) * 0.27f).coerceIn(2.6f, 9.0f)

            for (index in 0 until displayDots) {
                val col = index % columns
                val row = index / columns
                val cx = col * stepX + stepX / 2f
                val cy = row * stepY + stepY / 2f
                val isElapsed = index < elapsedDots
                if (isElapsed) {
                    // Spent/missed day dot switches off into faint outline ring
                    drawCircle(
                        color = offColor.copy(alpha = 0.55f),
                        radius = radius,
                        center = Offset(cx, cy),
                        style = Stroke(width = 1.1f),
                    )
                } else {
                    drawCircle(
                        color = activeColor,
                        radius = radius,
                        center = Offset(cx, cy),
                    )
                }
            }
        }
        if (groupSize > 1) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "1 dot = ${groupSize}d · $elapsedDays/$safeTotal days elapsed",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

fun computeWidgetGoalElapsedDays(
    habit: HabitEntry?,
    today: LocalDate = LocalDate.now(),
): Int {
    if (habit == null) return 0
    val calendarElapsed = if (habit.startDateIso.isNotBlank()) {
        runCatching {
            val start = LocalDate.parse(habit.startDateIso)
            ChronoUnit.DAYS.between(start, today).toInt().coerceAtLeast(0)
        }.getOrDefault(0)
    } else {
        0
    }
    return max(habit.completedCount, calendarElapsed).coerceIn(0, habit.targetDays.coerceAtLeast(1))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HostedAndroidWidgetCard(
    record: HostedWidgetRecord,
    widgetHostManager: AppWidgetHostManager,
    monochromeMode: Boolean,
    onRemove: (() -> Unit)? = null,
    onSizeChange: ((WidgetSize) -> Unit)? = null,
    showDragResizeHandle: Boolean = false,
    onDimensionsChange: ((Float, Int) -> Unit)? = null,
    onLongPressResize: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val info = remember(record.appWidgetId) {
        widgetHostManager.getAppWidgetInfo(record.appWidgetId)
            ?: widgetHostManager.findProvider(record.providerPackage, record.providerClass)
    }

    var liveWidthPct by remember(record.widthPercent) { mutableFloatStateOf(record.widthPercent.coerceIn(0.55f, 1.0f)) }
    var liveHeightDp by remember(record.customHeightDp) { mutableIntStateOf(record.customHeightDp.coerceIn(72, 340)) }
    var parentWidthPx by remember { mutableIntStateOf(1080) }

    val sizedModifier = modifier
        .onSizeChanged { if (it.width > 0) parentWidthPx = it.width }
        .fillMaxWidth(liveWidthPct)

    val cardModifier = if (onLongPressResize != null) {
        sizedModifier
            .clip(RoundedCornerShape(20.dp))
            .combinedClickable(
                onClick = {},
                onLongClick = onLongPressResize,
            )
    } else {
        sizedModifier
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        MinimalSectionCard(
            modifier = cardModifier,
            showBorder = showDragResizeHandle,
            borderColor = if (showDragResizeHandle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ) {
            if (onRemove != null || onSizeChange != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = record.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (onSizeChange != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            WidgetSize.entries.forEach { sizeOption ->
                                val isSelected = kotlin.math.abs(liveHeightDp - sizeOption.heightDp) <= 10
                                Surface(
                                    onClick = {
                                        liveHeightDp = sizeOption.heightDp
                                        onSizeChange(sizeOption)
                                        onDimensionsChange?.invoke(liveWidthPct, sizeOption.heightDp)
                                    },
                                    shape = CircleShape,
                                    color = if (isSelected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    border = BorderStroke(
                                        0.8.dp,
                                        if (isSelected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                ) {
                                    Text(
                                        text = sizeOption.label.first().toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    if (onRemove != null) {
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.size(28.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = "Remove widget",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            if (info == null) {
                Text(
                    text = "${record.label} unavailable",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val hostView = remember(record.appWidgetId, info) {
                    widgetHostManager.createHostView(record.appWidgetId, info)
                }
                if (hostView != null) {
                    AndroidView(
                        factory = { hostView },
                        update = { view ->
                            if (monochromeMode) {
                                val paint = Paint().apply {
                                    colorFilter = ColorMatrixColorFilter(
                                        ColorMatrix().apply { setSaturation(0f) },
                                    )
                                }
                                view.setLayerType(View.LAYER_TYPE_HARDWARE, paint)
                            } else {
                                view.setLayerType(View.LAYER_TYPE_NONE, null)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(liveHeightDp.dp),
                    )
                } else {
                    Text(
                        text = "Unable to bind ${record.label} on ${context.packageName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (showDragResizeHandle && onDimensionsChange != null) {
            WidgetDragResizeHandle(
                currentWidthPct = liveWidthPct,
                currentHeightDp = liveHeightDp,
                parentWidthPx = parentWidthPx,
                onDrag = { w, h ->
                    liveWidthPct = w
                    liveHeightDp = h
                },
                onDragCommit = {
                    onDimensionsChange(liveWidthPct, liveHeightDp)
                },
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
private fun AndroidWidgetPickerDialog(
    widgetHostManager: AppWidgetHostManager,
    onDismiss: () -> Unit,
    onSelectProvider: (AppWidgetProviderInfo) -> Unit,
) {
    val providers = remember { widgetHostManager.getInstalledProviders() }
    var search by remember { mutableStateOf("") }
    val filtered = remember(providers, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) {
            providers
        } else {
            providers.filter {
                widgetHostManager.loadProviderLabel(it).lowercase().contains(q) ||
                    it.provider.packageName.lowercase().contains(q)
            }
        }
    }
    val glass = LocalLauncherGlass.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (glass.isFrostedGlass) {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.86f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        title = {
            Text("Choose Android Widget", color = MaterialTheme.colorScheme.onBackground)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        if (search.isEmpty()) {
                            Text(
                                text = "Search installed widgets…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BasicTextField(
                            value = search,
                            onValueChange = { search = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onBackground,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(310.dp),
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Text(
                                text = "No matching Android widgets found on device.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    } else {
                        items(filtered, key = { it.provider.flattenToShortString() }) { info ->
                            val label = widgetHostManager.loadProviderLabel(info)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectProvider(info) }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = info.provider.packageName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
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
