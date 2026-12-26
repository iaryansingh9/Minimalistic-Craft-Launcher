package com.minimalistic.craftlauncher.ui.reels

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.MinimalSwitchRow
import com.minimalistic.craftlauncher.ui.components.MinimalTopBar

@Composable
fun ShortVideosBlockerScreen(
    preferences: LauncherPreferences,
    isPrecisionModeActive: Boolean,
    onBack: () -> Unit,
    onOpenPrecisionSettings: () -> Unit,
    onMasterEnabledChange: (Boolean) -> Unit,
    onInstagramReelsChange: (Boolean) -> Unit,
    onYoutubeShortsChange: (Boolean) -> Unit,
    onFacebookReelsChange: (Boolean) -> Unit,
    onSnapchatSpotlightChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor(forOverlayDrawerOrScreen = true))
            .navigationBarsPadding(),
    ) {
        MinimalTopBar(
            title = "Short videos blocker",
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (!isPrecisionModeActive) {
                item {
                    MinimalSectionCard(
                        borderColor = MaterialTheme.colorScheme.outline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onOpenPrecisionSettings),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Precision Mode Required",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Enable the local Accessibility Service to detect and back out of Shorts & Reels automatically.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.onBackground,
                            ) {
                                Text(
                                    text = "ENABLE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.background,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            item {
                MinimalSectionCard {
                    MinimalSwitchRow(
                        title = "Enabled",
                        subtitle = "Block short videos on YouTube, Facebook, Instagram and Snapchat",
                        checked = preferences.shortVideosMasterEnabled,
                        onCheckedChange = onMasterEnabledChange,
                    )
                }
            }

            item {
                MinimalSectionCard {
                    Text(
                        text = "PLATFORMS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    MinimalSwitchRow(
                        title = "Instagram",
                        subtitle = "Block Instagram Reels player & tab",
                        checked = preferences.blockInstagramReels,
                        onCheckedChange = onInstagramReelsChange,
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    MinimalSwitchRow(
                        title = "YouTube",
                        subtitle = "Block YouTube Shorts player & tab",
                        checked = preferences.blockYoutubeShorts,
                        onCheckedChange = onYoutubeShortsChange,
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    MinimalSwitchRow(
                        title = "Facebook",
                        subtitle = "Block Facebook Reels feed",
                        checked = preferences.blockFacebookReels,
                        onCheckedChange = onFacebookReelsChange,
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    MinimalSwitchRow(
                        title = "Snapchat",
                        subtitle = "Block Snapchat Spotlight",
                        checked = preferences.blockSnapchatSpotlight,
                        onCheckedChange = onSnapchatSpotlightChange,
                    )
                }
            }

            item {
                MinimalSectionCard {
                    Text(
                        text = "HOW IT WORKS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "When you open a Shorts or Reels view, Minimalistic Craft Launcher immediately triggers a local back action and displays a subtle dark toast so you stay in control of your attention—100% offline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
