package com.minimalistic.craftlauncher.ui.blocking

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.BlockingSchedule
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.MinimalTopBar
import com.minimalistic.craftlauncher.util.LauncherUtils
import java.util.UUID

private val DAY_LABELS = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
fun BlockingSchedulesScreen(
    schedules: List<BlockingSchedule>,
    installedApps: List<AppInfo>,
    onBack: () -> Unit,
    onToggleSchedule: (String) -> Unit,
    onSaveSchedule: (BlockingSchedule) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingSchedule by remember { mutableStateOf<BlockingSchedule?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor(forOverlayDrawerOrScreen = true))
            .navigationBarsPadding(),
    ) {
        MinimalTopBar(
            title = "Blocking schedules",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = {
                        isCreatingNew = true
                        editingSchedule = BlockingSchedule(
                            id = UUID.randomUUID().toString(),
                            name = "Focus block",
                            startMinutesOfDay = 9 * 60,
                            endMinutesOfDay = 12 * 60,
                            daysOfWeek = setOf(1, 2, 3, 4, 5),
                            packageNames = emptySet(),
                            enabled = true,
                        )
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus),
                        contentDescription = "Add schedule",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            },
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(
                items = schedules,
                key = { it.id },
            ) { schedule ->
                ScheduleCard(
                    schedule = schedule,
                    onClick = {
                        isCreatingNew = false
                        editingSchedule = schedule
                    },
                    onToggle = { onToggleSchedule(schedule.id) },
                )
            }
            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    editingSchedule?.let { current ->
        ScheduleEditorDialog(
            schedule = current,
            isNew = isCreatingNew,
            installedApps = installedApps,
            onDismiss = { editingSchedule = null },
            onSave = { updated ->
                onSaveSchedule(updated)
                editingSchedule = null
            },
            onDelete = {
                onDeleteSchedule(current.id)
                editingSchedule = null
            },
        )
    }
}

@Composable
private fun ScheduleCard(
    schedule: BlockingSchedule,
    onClick: () -> Unit,
    onToggle: () -> Unit,
) {
    MinimalSectionCard(
        borderColor = if (schedule.enabled) {
            MaterialTheme.colorScheme.outline
        } else {
            MaterialTheme.colorScheme.outlineVariant
        },
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = schedule.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${LauncherUtils.formatMinutesOfDay(schedule.startMinutesOfDay)} – ${LauncherUtils.formatMinutesOfDay(schedule.endMinutesOfDay)}  ·  ${schedule.packageNames.size} apps",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = schedule.enabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.background,
                    checkedTrackColor = MaterialTheme.colorScheme.onBackground,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            DAY_LABELS.forEachIndexed { index, letter ->
                val dayNum = index + 1
                val active = dayNum in schedule.daysOfWeek
                Surface(
                    shape = CircleShape,
                    color = if (active) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (active) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = letter,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) {
                                MaterialTheme.colorScheme.background
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleEditorDialog(
    schedule: BlockingSchedule,
    isNew: Boolean,
    installedApps: List<AppInfo>,
    onDismiss: () -> Unit,
    onSave: (BlockingSchedule) -> Unit,
    onDelete: () -> Unit,
) {
    var name by remember { mutableStateOf(schedule.name) }
    var startMin by remember { mutableIntStateOf(schedule.startMinutesOfDay) }
    var endMin by remember { mutableIntStateOf(schedule.endMinutesOfDay) }
    var days by remember { mutableStateOf(schedule.daysOfWeek) }
    var selectedPackages by remember { mutableStateOf(schedule.packageNames) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        title = {
            Text(
                text = if (isNew) "New Schedule" else "Edit Schedule",
                color = MaterialTheme.colorScheme.onBackground,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Schedule name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.onBackground,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedTextColor = MaterialTheme.colorScheme.onBackground,
                        unfocusedTextColor = MaterialTheme.colorScheme.onBackground,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                TimeStepperRow(
                    label = "Start",
                    minutesOfDay = startMin,
                    onAdjust = { delta -> startMin = ((startMin + delta) + 1440) % 1440 },
                )

                TimeStepperRow(
                    label = "End",
                    minutesOfDay = endMin,
                    onAdjust = { delta -> endMin = ((endMin + delta) + 1440) % 1440 },
                )

                Text(
                    text = "Days",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    DAY_LABELS.forEachIndexed { index, letter ->
                        val dayNum = index + 1
                        val active = dayNum in days
                        Surface(
                            onClick = {
                                days = if (active) days - dayNum else days + dayNum
                            },
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.size(32.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) {
                                        MaterialTheme.colorScheme.background
                                    } else {
                                        MaterialTheme.colorScheme.onBackground
                                    },
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Apps (${selectedPackages.size} selected)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                installedApps.take(25).forEach { app ->
                    val checked = app.packageName in selectedPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                selectedPackages = if (checked) {
                                    selectedPackages - app.packageName
                                } else {
                                    selectedPackages + app.packageName
                                }
                            }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = {
                                selectedPackages = if (checked) {
                                    selectedPackages - app.packageName
                                } else {
                                    selectedPackages + app.packageName
                                }
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.onBackground,
                                checkmarkColor = MaterialTheme.colorScheme.background,
                            ),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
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
            TextButton(
                onClick = {
                    onSave(
                        schedule.copy(
                            name = name.trim().ifEmpty { "Focus schedule" },
                            startMinutesOfDay = startMin,
                            endMinutesOfDay = endMin,
                            daysOfWeek = days.ifEmpty { setOf(1, 2, 3, 4, 5) },
                            packageNames = selectedPackages,
                        ),
                    )
                },
            ) {
                Text("SAVE", color = MaterialTheme.colorScheme.onBackground)
            }
        },
        dismissButton = {
            Row {
                if (!isNew) {
                    TextButton(onClick = onDelete) {
                        Text("DELETE", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("CANCEL", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
    )
}

@Composable
private fun TimeStepperRow(
    label: String,
    minutesOfDay: Int,
    onAdjust: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$label: ${LauncherUtils.formatMinutesOfDay(minutesOfDay)}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = { onAdjust(-30) },
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Text(
                    text = "-30m",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Surface(
                onClick = { onAdjust(30) },
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Text(
                    text = "+30m",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}
