package com.minimalistic.craftlauncher.ui.notifications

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.FilteredNotificationItem
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.MinimalSwitchRow
import com.minimalistic.craftlauncher.ui.components.MinimalTopBar
import com.minimalistic.craftlauncher.ui.components.OutlinedPillButton
import com.minimalistic.craftlauncher.util.LauncherUtils
import java.text.DateFormat
import java.util.Date

@Composable
fun NotificationFilterScreen(
    preferences: LauncherPreferences,
    installedApps: List<AppInfo>,
    filteredNotifications: List<FilteredNotificationItem>,
    hasListenerPermission: Boolean,
    onBack: () -> Unit,
    onGrantListenerAccess: () -> Unit,
    onFilterEnabledChange: (Boolean) -> Unit,
    onOngoingSummaryChange: (Boolean) -> Unit,
    onToggleAppFiltered: (String) -> Unit,
    onClearNotifications: () -> Unit,
    onOpenNotificationApp: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0=FILTERED NOTIFICATIONS, 1=SETTINGS
    var searchQuery by remember { mutableStateOf("") }
    val filteredApps = remember(installedApps, searchQuery) {
        LauncherUtils.filterApps(installedApps, searchQuery)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor(forOverlayDrawerOrScreen = true))
            .navigationBarsPadding(),
    ) {
        MinimalTopBar(
            title = "Notification filter",
            onBack = onBack,
            actions = {
                if (selectedTab == 0 && filteredNotifications.isNotEmpty()) {
                    TextButton(onClick = onClearNotifications) {
                        Text(
                            text = "CLEAR",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
        )

        // Ongoing Active Status Indicator Banner
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                1.dp,
                if (preferences.notificationFilterEnabled && hasListenerPermission) {
                    MaterialTheme.colorScheme.outline
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_notifications),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = when {
                            !hasListenerPermission -> "Notification access not granted"
                            preferences.notificationFilterEnabled ->
                                "Ongoing filter active · ${preferences.filteredNotificationPackages.size} apps"
                            else -> "Notification filter paused"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (!hasListenerPermission) {
                    Text(
                        text = "GRANT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onGrantListenerAccess)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // Two-tab Header: FILTERED NOTIFICATIONS | SETTINGS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("FILTERED NOTIFICATIONS", "SETTINGS").forEachIndexed { idx, label ->
                val selected = selectedTab == idx
                Surface(
                    onClick = { selectedTab = idx },
                    shape = CircleShape,
                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) {
                                MaterialTheme.colorScheme.background
                            } else {
                                MaterialTheme.colorScheme.onBackground
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (filteredNotifications.isEmpty()) {
                    item {
                        MinimalSectionCard {
                            Text(
                                text = "Inbox is clear",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (!hasListenerPermission) {
                                    "Grant Notification Listener access and choose apps under SETTINGS to filter distracting notifications here."
                                } else {
                                    "Silenced notifications from your filtered apps will appear here locally without interrupting your focus."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!hasListenerPermission) {
                                Spacer(modifier = Modifier.height(14.dp))
                                OutlinedPillButton(
                                    text = "GRANT NOTIFICATION ACCESS",
                                    onClick = onGrantListenerAccess,
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = filteredNotifications,
                        key = { it.id },
                    ) { item ->
                        MinimalSectionCard(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenNotificationApp(item.packageName) },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = item.appLabel.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = DateFormat.getTimeInstance(DateFormat.SHORT)
                                        .format(Date(item.timestampMs)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            if (item.text.isNotBlank()) {
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = item.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    MinimalSectionCard {
                        MinimalSwitchRow(
                            title = "Notification filter active",
                            subtitle = "Hold selected notifications in local inbox instead of status bar",
                            checked = preferences.notificationFilterEnabled,
                            onCheckedChange = onFilterEnabledChange,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        MinimalSwitchRow(
                            title = "Ongoing active notification",
                            subtitle = "Show silent summary badge when filter is running",
                            checked = preferences.notificationOngoingSummary,
                            onCheckedChange = onOngoingSummaryChange,
                        )
                    }
                }

                item {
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
                                        text = "Search apps to filter...",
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

                items(
                    items = filteredApps,
                    key = { it.packageName },
                ) { app ->
                    val checked = app.packageName in preferences.filteredNotificationPackages
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleAppFiltered(app.packageName) }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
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
                            onCheckedChange = { onToggleAppFiltered(app.packageName) },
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
            }
        }
    }
}
