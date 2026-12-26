package com.minimalistic.craftlauncher.ui.blocking

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.ui.components.OutlinedPillButton
import com.minimalistic.craftlauncher.util.LauncherUtils

@Composable
fun BlockedInterceptScreen(
    blockInfo: LauncherUtils.ActiveBlockResult,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(interactionSource = null, indication = null, onClick = {})
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Ouch!",
            style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "You have blocked ${blockInfo.appLabel}, remember? It was most likely for a good reason, so hold on. Your digital detox is in progress.",
            style = MaterialTheme.typography.bodyLarge,
            color = Color(0xFFD0D0D0),
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(34.dp))

        OutlinedPillButton(
            text = "CLOSE",
            onClick = onClose,
            modifier = Modifier.fillMaxWidth(0.55f),
        )

        Spacer(modifier = Modifier.height(28.dp))

        Text(
            text = "Blocked until ${blockInfo.blockedUntilText}.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF888888),
            textAlign = TextAlign.Center,
        )
    }
}
