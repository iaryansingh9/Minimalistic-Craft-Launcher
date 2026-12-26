package com.minimalistic.craftlauncher.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.ui.theme.LocalLauncherGlass

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppOptionsBottomSheet(
    app: AppInfo,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit,
    onTogglePin: () -> Unit,
    onBlockNow: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
) {
    val glass = LocalLauncherGlass.current
    val sheetColor = if (glass.isFrostedGlass) {
        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.86f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetColor,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Text(
            text = app.label,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp),
        )
        Text(
            text = app.packageName,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Spacer(modifier = Modifier.size(10.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        SheetOptionRow(
            iconRes = R.drawable.ic_apps,
            label = "Open app",
            onClick = onOpenApp,
        )
        SheetOptionRow(
            iconRes = if (isPinned) R.drawable.ic_pin_off else R.drawable.ic_pin,
            label = if (isPinned) "Unpin from Home" else "Pin to Home",
            onClick = onTogglePin,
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
            .padding(horizontal = 24.dp, vertical = 14.dp),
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
        )
    }
}
