package com.minimalistic.craftlauncher.ui.habits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.HabitEntry
import com.minimalistic.craftlauncher.data.model.HomeRingMode
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.MinimalSwitchRow
import com.minimalistic.craftlauncher.ui.components.MinimalTopBar
import com.minimalistic.craftlauncher.ui.components.OutlinedPillButton
import com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.ceil

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitTrackerScreen(
    preferences: LauncherPreferences,
    onBack: () -> Unit,
    onHomeRingModeChange: (HomeRingMode) -> Unit = {},
    onBatteryRingChange: (Boolean) -> Unit,
    onDayRemainingRingChange: (Boolean) -> Unit,
    onGoalRingChange: (Boolean) -> Unit,
    onShowHomeDotsChange: (Boolean) -> Unit,
    onToggleHabitToday: (String, String) -> Unit,
    onSetPrimaryHabit: (String) -> Unit,
    onSaveHabit: (HabitEntry) -> Unit,
    onDeleteHabit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }
    val yesterdayIso = remember { today.minusDays(1).toString() }
    var showAddDialog by remember { mutableStateOf(false) }
    var dotPreviewTab by remember { mutableIntStateOf(0) } // 0 = Year 365d, 1 = Day 24h

    val habits = preferences.habits
    val primaryHabit = remember(habits) {
        habits.firstOrNull { it.isPrimary } ?: habits.firstOrNull()
    }
    val showMessedUpWarning = primaryHabit != null && !primaryHabit.isCompletedOn(todayIso)
    val missedYesterday = primaryHabit != null &&
        computeCalendarDaysElapsed(primaryHabit) >= 1 &&
        !primaryHabit.isCompletedOn(yesterdayIso)

    val dayOfYear = today.dayOfYear
    val daysInYear = today.lengthOfYear()
    val yearRemainingDays = (daysInYear - dayOfYear).coerceAtLeast(0)
    val nowTime = remember { LocalTime.now() }
    val elapsedHours = nowTime.hour
    val remainingHours = (23 - nowTime.hour).coerceAtLeast(0)
    val remainingMinutes = (59 - nowTime.minute).coerceAtLeast(0)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(launcherBackdropColor(forOverlayDrawerOrScreen = true))
            .navigationBarsPadding(),
    ) {
        MinimalTopBar(
            title = "Goal tracker",
            onBack = onBack,
            actions = {
                IconButton(onClick = { showAddDialog = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = "Add goal",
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
            if (showMessedUpWarning && primaryHabit != null) {
                item {
                    MinimalSectionCard(
                        borderColor = MaterialTheme.colorScheme.outline,
                    ) {
                        Text(
                            text = "Oh, you messed up!",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (missedYesterday) {
                                "You missed yesterday on \"${primaryHabit.title}\" and today is still open. Don't waste another dot — complete today now!"
                            } else {
                                "Your goal \"${primaryHabit.title}\" is not completed today yet. Finish today's check-in now."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedPillButton(
                            text = "COMPLETE TODAY",
                            filled = true,
                            onClick = { onToggleHabitToday(primaryHabit.id, todayIso) },
                        )
                    }
                }
            }

            item {
                MinimalSectionCard {
                    Text(
                        text = "CLOCK PROGRESS RING (SINGLE CLEAN RING)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Choose one metric for the progressive ring around your clock so it stays clean without overlaps.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    HomeRingMode.entries.forEachIndexed { idx, mode ->
                        val selected = preferences.homeRingMode == mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onHomeRingModeChange(mode)
                                    onBatteryRingChange(mode == HomeRingMode.BATTERY)
                                    onDayRemainingRingChange(mode == HomeRingMode.DAY_REMAINING || mode == HomeRingMode.DAY_NIGHT_CYCLE)
                                    onGoalRingChange(mode == HomeRingMode.HABIT_GOAL)
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = selected,
                                onClick = {
                                    onHomeRingModeChange(mode)
                                    onBatteryRingChange(mode == HomeRingMode.BATTERY)
                                    onDayRemainingRingChange(mode == HomeRingMode.DAY_REMAINING || mode == HomeRingMode.DAY_NIGHT_CYCLE)
                                    onGoalRingChange(mode == HomeRingMode.HABIT_GOAL)
                                },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = MaterialTheme.colorScheme.primary,
                                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        if (idx < HomeRingMode.entries.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Show dot matrix on Home Screen",
                        subtitle = "Display separate spacious dots below your clock/apps",
                        checked = preferences.showHomeGoalDots,
                        onCheckedChange = onShowHomeDotsChange,
                    )
                }
            }

            item {
                MinimalSectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "AUTOMATIC CALENDAR DOTS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0 to "Year ($daysInYear d)", 1 to "Day (24h)").forEach { (tabId, tabTitle) ->
                                val selected = dotPreviewTab == tabId
                                Surface(
                                    onClick = { dotPreviewTab = tabId },
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                ) {
                                    Text(
                                        text = tabTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (dotPreviewTab == 0) {
                        Text(
                            text = "Year ${today.year}: $yearRemainingDays days remaining (Day $dayOfYear of $daysInYear)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SpaciousCountDotMatrix(
                            totalCount = daysInYear,
                            elapsedCount = dayOfYear,
                            columns = 19,
                            rowHeightDp = 12,
                        )
                    } else {
                        Text(
                            text = "Today: ${remainingHours}h ${remainingMinutes}m remaining of 24h",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        SpaciousCountDotMatrix(
                            totalCount = 24,
                            elapsedCount = elapsedHours,
                            columns = 12,
                            rowHeightDp = 18,
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Bright dots = remaining time · Dim rings = passed time (updates automatically)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (habits.isEmpty()) {
                item {
                    MinimalSectionCard {
                        Text(
                            text = "No goals tracked yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Create any fixed countdown goal (e.g. 30 days or 365 days / 1 full year) to watch each elapsed day cross off as dots.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedPillButton(
                            text = "CREATE GOAL",
                            iconRes = R.drawable.ic_plus,
                            onClick = { showAddDialog = true },
                        )
                    }
                }
            } else {
                items(habits, key = { it.id }) { habit ->
                    GoalCard(
                        habit = habit,
                        todayIso = todayIso,
                        onToggleToday = { onToggleHabitToday(habit.id, todayIso) },
                        onSetPrimary = {
                            onSetPrimaryHabit(habit.id)
                            onHomeRingModeChange(HomeRingMode.HABIT_GOAL)
                            onGoalRingChange(true)
                        },
                        onDelete = { onDeleteHabit(habit.id) },
                    )
                }
            }

            item {
                OutlinedPillButton(
                    text = "NEW CUSTOM GOAL (DAYS / FULL YEAR)",
                    iconRes = R.drawable.ic_plus,
                    onClick = { showAddDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showAddDialog) {
        AddGoalDialog(
            onDismiss = { showAddDialog = false },
            onSave = { title, targetDays ->
                val newGoal = HabitEntry(
                    id = UUID.randomUUID().toString().take(8),
                    title = title,
                    targetDays = targetDays,
                    completedDates = emptySet(),
                    isPrimary = true,
                    startDateIso = LocalDate.now().toString(),
                )
                onSaveHabit(newGoal)
                showAddDialog = false
            },
        )
    }
}

fun computeCalendarDaysElapsed(habit: HabitEntry): Int {
    val startStr = habit.startDateIso
    val calendarElapsed = if (startStr.isNotBlank()) {
        runCatching {
            val start = LocalDate.parse(startStr)
            ChronoUnit.DAYS.between(start, LocalDate.now()).toInt().coerceAtLeast(0)
        }.getOrDefault(0)
    } else {
        0
    }
    return maxOf(habit.completedCount, calendarElapsed).coerceIn(0, habit.targetDays)
}

@Composable
fun SpaciousCountDotMatrix(
    totalCount: Int,
    elapsedCount: Int,
    columns: Int,
    rowHeightDp: Int,
    modifier: Modifier = Modifier,
) {
    val safeTotal = totalCount.coerceAtLeast(1)
    val safeElapsed = elapsedCount.coerceIn(0, safeTotal)
    val safeCols = columns.coerceAtLeast(1)
    val rows = ceil(safeTotal.toFloat() / safeCols.toFloat()).toInt().coerceAtLeast(1)
    val dotColorOn = MaterialTheme.colorScheme.primary
    val dotColorOff = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height((rows * rowHeightDp).dp),
    ) {
        val colStep = size.width / safeCols.toFloat()
        val rowStep = size.height / rows.toFloat()
        val maxRadius = (minOf(colStep, rowStep) * 0.28f).coerceIn(2.0.dp.toPx(), 6.5.dp.toPx())

        for (index in 0 until safeTotal) {
            val row = index / safeCols
            val col = index % safeCols
            val cx = colStep * (col + 0.5f)
            val cy = rowStep * (row + 0.5f)
            if (index < safeElapsed) {
                drawCircle(
                    color = dotColorOff.copy(alpha = 0.55f),
                    radius = maxRadius * 0.8f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.1.dp.toPx()),
                )
            } else {
                drawCircle(
                    color = dotColorOn,
                    radius = maxRadius,
                    center = Offset(cx, cy),
                )
            }
        }
    }
}

@Composable
fun GoalDotMatrix(
    habit: HabitEntry,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val totalDays = habit.targetDays.coerceAtLeast(1)
    val displayDots = totalDays.coerceAtMost(366)
    val usedDays = computeCalendarDaysElapsed(habit)
    val dimDotCount = ((usedDays.toFloat() / totalDays.toFloat()) * displayDots.toFloat())
        .toInt()
        .coerceIn(0, displayDots)

    val columns = when {
        displayDots <= 14 -> 7
        displayDots <= 35 -> 9
        displayDots <= 100 -> 14
        else -> 19
    }
    val rowHeight = when {
        displayDots <= 35 -> if (compact) 14 else 17
        displayDots <= 100 -> if (compact) 11 else 13
        else -> if (compact) 8 else 11
    }
    SpaciousCountDotMatrix(
        totalCount = displayDots,
        elapsedCount = dimDotCount,
        columns = columns,
        rowHeightDp = rowHeight,
        modifier = modifier,
    )
}

@Composable
private fun GoalCard(
    habit: HabitEntry,
    todayIso: String,
    onToggleToday: () -> Unit,
    onSetPrimary: () -> Unit,
    onDelete: () -> Unit,
) {
    val doneToday = habit.isCompletedOn(todayIso)
    val elapsedDays = computeCalendarDaysElapsed(habit)
    val remaining = (habit.targetDays - elapsedDays).coerceAtLeast(0)

    MinimalSectionCard(
        borderColor = if (habit.isPrimary) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${habit.targetDays}d goal · ${elapsedDays}d passed/used · ${remaining}d left (${habit.completedCount} checked)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = "Delete goal",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        GoalDotMatrix(habit = habit, compact = false)

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "White dots = ${remaining}d remaining · Dim dots = ${elapsedDays}d elapsed",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Spacer(modifier = Modifier.height(12.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onToggleToday,
                shape = CircleShape,
                color = if (doneToday) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (doneToday) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.background,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(
                        text = if (doneToday) "DONE TODAY" else "MARK TODAY",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (doneToday) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            Surface(
                onClick = onSetPrimary,
                shape = CircleShape,
                color = if (habit.isPrimary) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
                border = BorderStroke(
                    1.dp,
                    if (habit.isPrimary) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Text(
                    text = if (habit.isPrimary) "ACTIVE GOAL" else "SET PRIMARY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddGoalDialog(
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var targetDays by remember { mutableIntStateOf(30) }
    var customDaysText by remember { mutableStateOf("30") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text(
                text = "New goal countdown",
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Goal name") },
                    placeholder = { Text("e.g. 2027 Deep Work or Full-Year Fitness") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onBackground,
                        unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Quick presets (or type any fixed days below)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(7, 21, 30, 90, 180, 365).forEach { days ->
                        val selected = targetDays == days
                        val label = if (days == 365) "365d (1 Yr)" else "${days}d"
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                )
                                .clickable {
                                    targetDays = days
                                    customDaysText = days.toString()
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.background
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = customDaysText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        customDaysText = digits
                        digits.toIntOrNull()?.takeIf { it in 1..3650 }?.let { targetDays = it }
                    },
                    label = { Text("Exact fixed days (1–3650)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onBackground,
                        unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                        focusedBorderColor = MaterialTheme.colorScheme.outline,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val clean = title.trim().ifEmpty { "$targetDays-Day Goal" }
                    onSave(clean, targetDays.coerceIn(1, 3650))
                },
            ) {
                Text("CREATE", color = MaterialTheme.colorScheme.onBackground)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("CANCEL", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    )
}
