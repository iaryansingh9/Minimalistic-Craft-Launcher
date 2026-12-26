package com.minimalistic.craftlauncher.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppOptionsBottomSheet(
    app: AppInfo,
    isPinned: Boolean,
    isHidden: Boolean,
    isMindfulMonitored: Boolean,
    onDismiss: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleHide: () -> Unit,
    onToggleMindful: () -> Unit,
    onBlockNow: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
            ) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(2.dp))

            SheetActionButton(
                iconRes = if (isPinned) R.drawable.ic_pin_off else R.drawable.ic_pin,
                label = if (isPinned) "Unpin from Home Screen" else "Pin to Home Screen",
                highlighted = true,
                onClick = onTogglePin,
            )

            SheetActionButton(
                iconRes = R.drawable.ic_timer,
                label = if (isMindfulMonitored) {
                    "Remove from Mindful Delay"
                } else {
                    "Add Mindful Launch Delay"
                },
                onClick = onToggleMindful,
            )

            SheetActionButton(
                iconRes = R.drawable.ic_block,
                label = "Block Now",
                onClick = onBlockNow,
            )

            SheetActionButton(
                iconRes = R.drawable.ic_close,
                label = if (isHidden) "Show in App Drawer" else "Hide from App Drawer",
                onClick = onToggleHide,
            )

            SheetActionButton(
                iconRes = R.drawable.ic_info,
                label = "App Info",
                onClick = onAppInfo,
            )

            SheetActionButton(
                iconRes = R.drawable.ic_delete,
                label = if (app.canUninstall) "Uninstall" else "Uninstall (System App)",
                subtitle = if (!app.canUninstall) "Pre-installed system apps cannot be removed" else null,
                isDestructive = app.canUninstall,
                enabled = app.canUninstall,
                onClick = onUninstall,
            )
        }
    }
}

@Composable
private fun SheetActionButton(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
    subtitle: String? = null,
    highlighted: Boolean = false,
    isDestructive: Boolean = false,
    enabled: Boolean = true,
) {
    val borderColor = when {
        highlighted -> MaterialTheme.colorScheme.outline
        isDestructive -> MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val contentColor = when {
        isDestructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onBackground
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled, onClick = onClick),
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(50),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = contentColor,
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
