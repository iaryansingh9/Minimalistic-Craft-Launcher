package com.minimalistic.craftlauncher.ui.widgets

import android.appwidget.AppWidgetProviderInfo
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.view.View
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.BuiltInWidgetType
import com.minimalistic.craftlauncher.data.model.HostedWidgetRecord
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.MinimalSwitchRow
import com.minimalistic.craftlauncher.ui.components.MinimalTopBar
import com.minimalistic.craftlauncher.ui.components.OutlinedPillButton
import com.minimalistic.craftlauncher.util.AppWidgetHostManager
import com.minimalistic.craftlauncher.util.LauncherUtils
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
fun HomeWidgetsScreen(
    preferences: LauncherPreferences,
    usageSummary: UsageAnalyticsSummary,
    widgetHostManager: AppWidgetHostManager,
    batteryPercent: Int,
    onBack: () -> Unit,
    onShowHomeWidgetsChange: (Boolean) -> Unit,
    onToggleBuiltInWidget: (BuiltInWidgetType) -> Unit,
    onRequestAddAndroidWidget: (AppWidgetProviderInfo) -> Unit,
    onRemoveHostedWidget: (Int) -> Unit,
    onTogglePrimaryHabitToday: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenBlockNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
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
                    text = "CRAFT OLED WIDGETS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            item {
                MinimalSectionCard {
                    BuiltInWidgetType.entries.forEachIndexed { idx, widgetType ->
                        val enabled = widgetType in preferences.enabledBuiltInWidgets
                        MinimalSwitchRow(
                            title = widgetType.label,
                            subtitle = widgetType.description,
                            checked = enabled,
                            onCheckedChange = { onToggleBuiltInWidget(widgetType) },
                        )
                        if (idx < BuiltInWidgetType.entries.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "LIVE PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            items(BuiltInWidgetType.entries.toList(), key = { it.name }) { type ->
                CraftBuiltInWidgetCard(
                    type = type,
                    preferences = preferences,
                    usageSummary = usageSummary,
                    batteryPercent = batteryPercent,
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
fun CraftBuiltInWidgetCard(
    type: BuiltInWidgetType,
    preferences: LauncherPreferences,
    usageSummary: UsageAnalyticsSummary,
    batteryPercent: Int,
    onTogglePrimaryHabitToday: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenBlockNow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val todayIso = remember { LocalDate.now().toString() }
    val clock = remember(preferences.clockFormat, preferences.dateFormat) {
        LauncherUtils.formatClock(
            now = LocalDateTime.now(),
            clockFormat = preferences.clockFormat,
            systemIs24Hour = true,
            dateFormat = preferences.dateFormat,
        )
    }

    MinimalSectionCard(modifier = modifier) {
        when (type) {
            BuiltInWidgetType.HABIT_COUNTDOWN -> {
                val primary = preferences.habits.firstOrNull { it.isPrimary } ?: preferences.habits.firstOrNull()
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
                            text = primary?.title ?: "Set a Habit Goal",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = if (primary != null) {
                                "${primary.completedCount}/${primary.targetDays} done · ${primary.remainingDays()}d remaining"
                            } else {
                                "Tap to create a 30-day goal"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (primary != null) {
                        val done = primary.isCompletedOn(todayIso)
                        Surface(
                            onClick = onTogglePrimaryHabitToday,
                            shape = CircleShape,
                            color = if (done) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Text(
                                text = if (done) "DONE ✓" else "CHECK IN",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (done) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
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
                    Column {
                        Text(
                            text = "Battery $batteryPercent%",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Today countdown: ${clock.dayRemainingText}",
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
                            text = "Today Screen Time",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = if (usageSummary.hasPermission) {
                                LauncherUtils.formatDurationShort(todayMs)
                            } else {
                                "Grant Usage Access for stats"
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
            }
        }
    }
}

@Composable
fun HostedAndroidWidgetCard(
    record: HostedWidgetRecord,
    widgetHostManager: AppWidgetHostManager,
    monochromeMode: Boolean,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val info = remember(record.appWidgetId) {
        widgetHostManager.getAppWidgetInfo(record.appWidgetId)
            ?: widgetHostManager.findProvider(record.providerPackage, record.providerClass)
    }

    MinimalSectionCard(modifier = modifier) {
        if (onRemove != null) {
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
                        .height(148.dp),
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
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
