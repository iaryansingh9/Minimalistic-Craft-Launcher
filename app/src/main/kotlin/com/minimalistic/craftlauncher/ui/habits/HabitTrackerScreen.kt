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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.HabitEntry
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.MinimalSwitchRow
import com.minimalistic.craftlauncher.ui.components.MinimalTopBar
import com.minimalistic.craftlauncher.ui.components.OutlinedPillButton
import com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.UUID
import kotlin.math.ceil

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitTrackerScreen(
    preferences: LauncherPreferences,
    onBack: () -> Unit,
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
    val todayIso = remember { LocalDate.now().toString() }
    val yesterdayIso = remember { LocalDate.now().minusDays(1).toString() }
    var showAddDialog by remember { mutableStateOf(false) }

    val habits = preferences.habits
    val primaryHabit = remember(habits) {
        habits.firstOrNull { it.isPrimary } ?: habits.firstOrNull()
    }
    val showMessedUpWarning = primaryHabit != null && !primaryHabit.isCompletedOn(todayIso)
    val missedYesterday = primaryHabit != null &&
        computeCalendarDaysElapsed(primaryHabit) >= 1 &&
        !primaryHabit.isCompletedOn(yesterdayIso)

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
                                "Your goal \"${primaryHabit.title}\" is not completed today yet. Why wait? Finish today's check-in now."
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
                        text = "HOME CLOCK MULTI-RING INDICATORS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Enable one, two, or all three concentric rings around your Home Screen clock simultaneously:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    MinimalSwitchRow(
                        title = "Battery level ring",
                        subtitle = "Full 360° at 100%, drains dynamically with battery",
                        checked = preferences.showBatteryRing,
                        onCheckedChange = onBatteryRingChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Day countdown ring",
                        subtitle = "Visualizes remaining hours & minutes left in today",
                        checked = preferences.showDayRemainingRing,
                        onCheckedChange = onDayRemainingRingChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Goal countdown ring",
                        subtitle = "Tracks remaining days left on your active Goal",
                        checked = preferences.showGoalRing,
                        onCheckedChange = onGoalRingChange,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    MinimalSwitchRow(
                        title = "Show dot matrix on Home Screen",
                        subtitle = "Display live dot-per-day grid directly on your Home Screen",
                        checked = preferences.showHomeGoalDots,
                        onCheckedChange = onShowHomeDotsChange,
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
fun GoalDotMatrix(
    habit: HabitEntry,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val totalDays = habit.targetDays.coerceAtLeast(1)
    // Display exact 1 dot per day up to 366 days (a full leap year); condense smoothly above 366
    val displayDots = totalDays.coerceAtMost(366)
    val usedDays = computeCalendarDaysElapsed(habit)
    val dimDotCount = ((usedDays.toFloat() / totalDays.toFloat()) * displayDots.toFloat())
        .toInt()
        .coerceIn(0, displayDots)

    val columns = when {
        displayDots <= 14 -> 7
        displayDots <= 35 -> 10
        displayDots <= 100 -> 15
        displayDots <= 200 -> 20
        else -> 26
    }
    val rows = ceil(displayDots.toFloat() / columns.toFloat()).toInt().coerceAtLeast(1)
    val rowHeight = when {
        displayDots <= 35 -> if (compact) 11.dp else 14.dp
        displayDots <= 100 -> if (compact) 8.dp else 10.dp
        else -> if (compact) 5.5.dp else 6.8.dp
    }
    val dotColorOn = MaterialTheme.colorScheme.onBackground
    val dotColorOff = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(rowHeight * rows),
    ) {
        val colStep = size.width / columns.toFloat()
        val rowStep = size.height / rows.toFloat()
        val maxRadius = (minOf(colStep, rowStep) * 0.36f).coerceIn(1.8.dp.toPx(), 6.dp.toPx())

        for (index in 0 until displayDots) {
            val row = index / columns
            val col = index % columns
            val cx = colStep * (col + 0.5f)
            val cy = rowStep * (row + 0.5f)
            val isSpentOrDone = index < dimDotCount
            if (isSpentOrDone) {
                // Spent/passed day turns OFF (hollow dim dot showing days consumed)
                drawCircle(
                    color = dotColorOff.copy(alpha = 0.55f),
                    radius = maxRadius * 0.72f,
                    center = Offset(cx, cy),
                )
            } else {
                // Remaining future days stay crisp glowing WHITE ON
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
