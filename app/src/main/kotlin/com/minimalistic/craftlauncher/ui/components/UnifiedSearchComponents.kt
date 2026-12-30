package com.minimalistic.craftlauncher.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.AppShortcutInfo
import com.minimalistic.craftlauncher.data.model.DeviceContactMatch
import com.minimalistic.craftlauncher.data.model.DeviceFileMatch
import com.minimalistic.craftlauncher.data.model.SearchBarMode
import com.minimalistic.craftlauncher.data.model.SearchEngine
import com.minimalistic.craftlauncher.ui.theme.LocalLauncherGlass
import com.minimalistic.craftlauncher.util.LocalFileSearchEngine

/**
 * Reusable Minimalist Craft Search / Gemini Pill with Voice Search Mic button
 * and optional inline Settings gear button dynamically placed beside the search bar.
 */
@Composable
fun LauncherSearchBarRow(
    query: String,
    mode: SearchBarMode,
    searchEngine: SearchEngine,
    placeholderText: String,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onGeminiClick: () -> Unit,
    onOpenSettings: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier,
) {
    if (mode == SearchBarMode.OFF) return

    val glass = LocalLauncherGlass.current
    val searchContainer = when {
        glass.isFrostedGlass -> MaterialTheme.colorScheme.surfaceContainerLow.copy(
            alpha = (0.44f + glass.glassBlurIntensity * 0.24f).coerceIn(0.42f, 0.72f),
        )
        glass.hasWallpaper -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.86f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val glassBorderColor = if (glass.isFrostedGlass) {
        MaterialTheme.colorScheme.onBackground.copy(alpha = 0.24f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (mode == SearchBarMode.ASK_GEMINI) {
            Surface(
                onClick = onGeminiClick,
                shape = CircleShape,
                color = searchContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sparkle),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Ask Gemini · Text, Voice & Live",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        painter = painterResource(R.drawable.ic_mic),
                        contentDescription = "Voice Gemini",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(onClick = onGeminiClick),
                    )
                }
            }
        } else {
            Surface(
                shape = CircleShape,
                color = searchContainer,
                border = BorderStroke(1.dp, glassBorderColor),
                modifier = Modifier.weight(1f),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 15.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_search),
                        contentDescription = searchEngine.label,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholderText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = MaterialTheme.colorScheme.onBackground,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
                            modifier = if (focusRequester != null) {
                                Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                            } else {
                                Modifier.fillMaxWidth()
                            },
                        )
                    }
                    if (query.isNotEmpty()) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = "Clear search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(19.dp)
                                .clickable { onQueryChange("") },
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_mic),
                        contentDescription = "Voice search",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable(onClick = onVoiceSearchClick),
                    )
                }
            }
        }

        if (onOpenSettings != null) {
            Surface(
                shape = CircleShape,
                color = searchContainer,
                border = BorderStroke(1.dp, glassBorderColor),
                modifier = Modifier.size(44.dp),
            ) {
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = "Launcher settings",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * Compact categorized unified results showing matching Shortcuts, Contacts, Files,
 * Web Search on the chosen Search Engine, and Ask Gemini fallback.
 */
@Composable
fun UnifiedSearchExtrasSection(
    query: String,
    searchEngine: SearchEngine,
    shortcuts: List<AppShortcutInfo>,
    contacts: List<DeviceContactMatch>,
    files: List<DeviceFileMatch>,
    webSearchEnabled: Boolean,
    contactsSearchEnabled: Boolean,
    filesSearchEnabled: Boolean,
    hasContactsPermission: Boolean,
    hasFilesPermission: Boolean,
    onLaunchShortcut: (AppShortcutInfo) -> Unit,
    onOpenContact: (DeviceContactMatch) -> Unit,
    onOpenFile: (DeviceFileMatch) -> Unit,
    onWebSearch: (String) -> Unit,
    onAskGemini: (String) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestFilesPermission: () -> Unit,
    hasAllFilesAccess: Boolean = hasFilesPermission,
    modifier: Modifier = Modifier,
) {
    if (query.isBlank()) return
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (shortcuts.isNotEmpty()) {
            Text(
                text = "APP SHORTCUTS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            shortcuts.forEach { sc ->
                SearchActionRow(
                    title = sc.label,
                    subtitle = sc.packageName,
                    iconRes = R.drawable.ic_apps,
                    onClick = { onLaunchShortcut(sc) },
                )
            }
        }

        if (contactsSearchEnabled) {
            if (!hasContactsPermission && query.length >= 2) {
                PermissionHintChip(
                    label = "Grant Contacts permission to search contacts",
                    onClick = onRequestContactsPermission,
                )
            } else if (contacts.isNotEmpty()) {
                Text(
                    text = "CONTACTS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                contacts.forEach { c ->
                    SearchActionRow(
                        title = c.displayName,
                        subtitle = c.phoneNumber ?: "Open contact",
                        iconRes = R.drawable.ic_phone,
                        onClick = { onOpenContact(c) },
                    )
                }
            }
        }

        if (filesSearchEnabled) {
            if (!hasAllFilesAccess && query.length >= 2) {
                PermissionHintChip(
                    label = if (!hasFilesPermission) {
                        "Allow All Files Access to search PDFs, Docs, Folders, Photos & Videos"
                    } else {
                        "Allow All Files Access to include PDFs, Documents & Folders"
                    },
                    onClick = onRequestFilesPermission,
                )
            }
            if (files.isNotEmpty()) {
                Text(
                    text = "FILES, FOLDERS & MEDIA (${files.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                files.forEach { f ->
                    val fileIconRes = when {
                        f.isDirectory -> R.drawable.ic_folder
                        f.mimeType.startsWith("image/", ignoreCase = true) -> R.drawable.ic_camera
                        f.mimeType.startsWith("video/", ignoreCase = true) -> R.drawable.ic_shorts
                        else -> R.drawable.ic_info
                    }
                    SearchActionRow(
                        title = f.displayName,
                        subtitle = LocalFileSearchEngine.formatFileMetadataLine(f),
                        iconRes = fileIconRes,
                        onClick = { onOpenFile(f) },
                    )
                }
            }
        }

        if (webSearchEnabled) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = { onWebSearch(query) },
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${searchEngine.label}: $query",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    onClick = { onAskGemini(query) },
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sparkle),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Gemini",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchActionRow(
    title: String,
    subtitle: String,
    iconRes: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 7.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PermissionHintChip(
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
