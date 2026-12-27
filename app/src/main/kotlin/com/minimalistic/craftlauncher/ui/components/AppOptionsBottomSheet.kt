package com.minimalistic.craftlauncher.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppFolderRecord
import com.minimalistic.craftlauncher.data.model.AppIconOverride
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.AppShortcutInfo
import com.minimalistic.craftlauncher.ui.theme.LocalLauncherGlass

private enum class AppMenuSubDialog {
    RENAME,
    CHANGE_ICON,
    ADD_TO_FOLDER,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppOptionsBottomSheet(
    app: AppInfo,
    isPinned: Boolean,
    isHidden: Boolean,
    isLocked: Boolean,
    currentIconOverride: AppIconOverride,
    shortcuts: List<AppShortcutInfo>,
    folders: List<AppFolderRecord>,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit,
    onLaunchShortcut: (AppShortcutInfo) -> Unit,
    onTogglePin: () -> Unit,
    onAddToFolder: (folderId: String?, newFolderName: String?) -> Unit,
    onRenameApp: (String?) -> Unit,
    onChangeIconOverride: (AppIconOverride) -> Unit,
    onToggleHidden: () -> Unit,
    onToggleLock: () -> Unit,
    onBlockNow: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    val glass = LocalLauncherGlass.current
    val sheetColor = if (glass.isFrostedGlass) {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.90f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    var subDialog by remember { mutableStateOf<AppMenuSubDialog?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetColor,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = if (app.originalLabel != app.label) {
                        "Original: ${app.originalLabel} · ${app.packageName}"
                    } else {
                        app.packageName
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isLocked) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    ) {
                        Text(
                            text = "LOCKED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            if (shortcuts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "APP SHORTCUTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 2.dp),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 24.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    shortcuts.forEach { sc ->
                        Surface(
                            onClick = { onLaunchShortcut(sc) },
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = sc.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            SheetOptionRow(
                iconRes = R.drawable.ic_apps,
                label = "Open app",
                onClick = onOpenApp,
            )
            SheetOptionRow(
                iconRes = if (isPinned) R.drawable.ic_pin_off else R.drawable.ic_pin,
                label = if (isPinned) "Remove from favorites" else "Add to favorites",
                onClick = onTogglePin,
            )
            SheetOptionRow(
                iconRes = R.drawable.ic_plus,
                label = "Add to folder",
                onClick = { subDialog = AppMenuSubDialog.ADD_TO_FOLDER },
            )
            SheetOptionRow(
                iconRes = R.drawable.ic_sparkle,
                label = "Rename",
                onClick = { subDialog = AppMenuSubDialog.RENAME },
            )
            SheetOptionRow(
                iconRes = R.drawable.ic_widgets,
                label = "Change icon (${currentIconOverride.label})",
                onClick = { subDialog = AppMenuSubDialog.CHANGE_ICON },
            )
            SheetOptionRow(
                iconRes = R.drawable.ic_close,
                label = if (isHidden) "Unhide in drawer" else "Hide from drawer",
                onClick = onToggleHidden,
            )
            SheetOptionRow(
                iconRes = R.drawable.ic_lock,
                label = if (isLocked) "Unlock app (Private Space)" else "App Lock / Private Space",
                onClick = onToggleLock,
            )
            SheetOptionRow(
                iconRes = R.drawable.ic_block,
                label = "Block this app (Block now)",
                onClick = onBlockNow,
            )
            SheetOptionRow(
                iconRes = R.drawable.ic_info,
                label = "App info",
                onClick = onAppInfo,
            )
            if (app.canUninstall) {
                SheetOptionRow(
                    iconRes = R.drawable.ic_delete,
                    label = "Uninstall",
                    tintError = true,
                    onClick = onUninstall,
                )
            }
            Spacer(
                modifier = Modifier
                    .navigationBarsPadding()
                    .size(18.dp),
            )
        }
    }

    when (subDialog) {
        AppMenuSubDialog.RENAME -> {
            var draft by remember(app.label) { mutableStateOf(app.label) }
            AlertDialog(
                onDismissRequest = { subDialog = null },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                title = { Text("Rename app", color = MaterialTheme.colorScheme.onBackground) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = draft,
                            onValueChange = { draft = it },
                            singleLine = true,
                            label = { Text("Display name") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (app.label != app.originalLabel) {
                            TextButton(
                                onClick = {
                                    onRenameApp(null)
                                    subDialog = null
                                },
                            ) {
                                Text("RESTORE ORIGINAL (${app.originalLabel})")
                            }
                        }
                    }
                },
                dismissButton = {
                    TextButton(onClick = { subDialog = null }) {
                        Text("CANCEL")
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            onRenameApp(draft.trim().takeIf { it.isNotEmpty() && it != app.originalLabel })
                            subDialog = null
                        },
                    ) {
                        Text("SAVE")
                    }
                },
            )
        }

        AppMenuSubDialog.CHANGE_ICON -> {
            AlertDialog(
                onDismissRequest = { subDialog = null },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                title = { Text("Change icon style", color = MaterialTheme.colorScheme.onBackground) },
                text = {
                    Column {
                        AppIconOverride.entries.forEach { option ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        onChangeIconOverride(option)
                                        subDialog = null
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = currentIconOverride == option,
                                    onClick = {
                                        onChangeIconOverride(option)
                                        subDialog = null
                                    },
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { subDialog = null }) {
                        Text("CLOSE")
                    }
                },
            )
        }

        AppMenuSubDialog.ADD_TO_FOLDER -> {
            var newFolderName by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { subDialog = null },
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                title = { Text("Add to folder", color = MaterialTheme.colorScheme.onBackground) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        folders.forEach { folder ->
                            val contains = app.packageName in folder.packageNames
                            Surface(
                                onClick = {
                                    onAddToFolder(folder.id, null)
                                    subDialog = null
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = Color.Transparent,
                                border = BorderStroke(
                                    1.dp,
                                    if (contains) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${folder.name} (${folder.packageNames.size})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )
                                    Text(
                                        text = if (contains) "REMOVE" else "ADD",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            singleLine = true,
                            label = { Text("Create new folder (optional)") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { subDialog = null }) {
                        Text("CANCEL")
                    }
                },
                confirmButton = {
                    TextButton(
                        enabled = newFolderName.trim().isNotEmpty(),
                        onClick = {
                            onAddToFolder(null, newFolderName.trim())
                            subDialog = null
                        },
                    ) {
                        Text("CREATE & ADD")
                    }
                },
            )
        }

        null -> Unit
    }
}

@Composable
private fun SheetOptionRow(
    @DrawableRes iconRes: Int,
    label: String,
    tintError: Boolean = false,
    onClick: () -> Unit,
) {
    val tint = if (tintError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onBackground
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
