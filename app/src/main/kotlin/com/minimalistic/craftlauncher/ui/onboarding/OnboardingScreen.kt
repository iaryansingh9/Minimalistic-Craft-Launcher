package com.minimalistic.craftlauncher.ui.onboarding

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.PermissionStatus
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.OutlinedPillButton

private data class OnboardingStepInfo(
    val title: String,
    val subtitle: String,
    val privacyNote: String,
    val buttonText: String,
)

@Composable
fun OnboardingScreen(
    permissionStatus: PermissionStatus,
    onRequestUsageAccess: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestAccessibility: () -> Unit,
    onRequestNotificationListener: () -> Unit,
    onRequestBatteryOptimization: () -> Unit,
    onFinishSetup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var currentStep by remember { mutableIntStateOf(0) }

    val steps = listOf(
        OnboardingStepInfo(
            title = "Usage Access",
            subtitle = "Track daily, 7-day, and 30-day Screen Time and most-used app breakdowns offline on your phone.",
            privacyNote = "Reads local PACKAGE_USAGE_STATS only. Nothing leaves your device.",
            buttonText = "GRANT USAGE ACCESS",
        ),
        OnboardingStepInfo(
            title = "Display Over Other Apps",
            subtitle = "Show the Mindful Launch Delay pause ring, Floating Progress Bar, and Blocked App intercept screens.",
            privacyNote = "Required only for local SYSTEM_ALERT_WINDOW focus overlays.",
            buttonText = "ALLOW OVERLAYS",
        ),
        OnboardingStepInfo(
            title = "Precision Mode (Accessibility)",
            subtitle = "Detect opened distracting apps, block YouTube Shorts & Instagram Reels tabs, and enable Double-Tap to Lock.",
            privacyNote = "Runs 100% locally on-device with zero internet permissions or cloud sync.",
            buttonText = "ENABLE PRECISION MODE",
        ),
        OnboardingStepInfo(
            title = "Notification Filter",
            subtitle = "Quietly intercept distracting notifications into a calm local inbox you check only when ready.",
            privacyNote = "Filtered notifications are stored locally in on-device SQLite.",
            buttonText = "ALLOW NOTIFICATION ACCESS",
        ),
        OnboardingStepInfo(
            title = "Unrestricted Battery",
            subtitle = "Keep blocking schedules, in-app timers, and mindful overlays reliable without Android killing them.",
            privacyNote = "Minimalistic Craft Launcher uses zero background network radio.",
            buttonText = "IGNORE BATTERY OPTIMIZATION",
        ),
    )

    val grantedList = listOf(
        permissionStatus.usageAccess,
        permissionStatus.overlayPermission,
        permissionStatus.accessibilityPrecision,
        permissionStatus.notificationListener,
        permissionStatus.batteryOptimizationIgnored,
    )

    val stepInfo = steps[currentStep]
    val isCurrentGranted = grantedList[currentStep]

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor(forOverlayDrawerOrScreen = true))
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Top bar with Skip option
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SETUP · ${currentStep + 1} / ${steps.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onFinishSetup) {
                    Text(
                        text = "SKIP FOR NOW",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Step indicator bar with connected circles and checkmarks
            StepIndicatorBar(
                totalSteps = steps.size,
                currentStep = currentStep,
                completedSteps = grantedList,
                onSelectStep = { currentStep = it },
            )
        }

        // Main Step Card
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MinimalSectionCard(
                borderColor = if (isCurrentGranted) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "STEP ${currentStep + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isCurrentGranted) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            Color.Transparent
                        },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (isCurrentGranted) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_check),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.background,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            Text(
                                text = if (isCurrentGranted) "GRANTED" else "REQUIRED",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrentGranted) {
                                    MaterialTheme.colorScheme.background
                                } else {
                                    MaterialTheme.colorScheme.onBackground
                                },
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stepInfo.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = stepInfo.subtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_shield),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stepInfo.privacyNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                OutlinedPillButton(
                    text = if (isCurrentGranted) "OPEN SETTINGS AGAIN" else stepInfo.buttonText,
                    filled = !isCurrentGranted,
                    onClick = {
                        when (currentStep) {
                            0 -> onRequestUsageAccess()
                            1 -> onRequestOverlay()
                            2 -> onRequestAccessibility()
                            3 -> onRequestNotificationListener()
                            4 -> onRequestBatteryOptimization()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "${permissionStatus.grantedCount} of ${steps.size} permissions active",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }

        // Bottom Navigation
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (currentStep > 0) {
                OutlinedPillButton(
                    text = "BACK",
                    onClick = { currentStep -= 1 },
                )
            } else {
                Spacer(modifier = Modifier.width(88.dp))
            }

            if (currentStep < steps.lastIndex) {
                OutlinedPillButton(
                    text = "NEXT",
                    filled = isCurrentGranted,
                    onClick = { currentStep += 1 },
                )
            } else {
                OutlinedPillButton(
                    text = "FINISH SETUP",
                    filled = true,
                    onClick = onFinishSetup,
                )
            }
        }
    }
}

@Composable
private fun StepIndicatorBar(
    totalSteps: Int,
    currentStep: Int,
    completedSteps: List<Boolean>,
    onSelectStep: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (index in 0 until totalSteps) {
            val isCompleted = completedSteps.getOrElse(index) { false }
            val isCurrent = index == currentStep

            Surface(
                shape = CircleShape,
                color = when {
                    isCompleted -> MaterialTheme.colorScheme.onBackground
                    isCurrent -> MaterialTheme.colorScheme.surfaceContainerHigh
                    else -> Color.Transparent
                },
                border = BorderStroke(
                    width = if (isCurrent) 2.dp else 1.dp,
                    color = if (isCompleted || isCurrent) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable { onSelectStep(index) },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isCompleted) {
                        Icon(
                            painter = painterResource(R.drawable.ic_check),
                            contentDescription = "Completed",
                            tint = MaterialTheme.colorScheme.background,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Text(
                            text = "${index + 1}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.onBackground
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }

            if (index < totalSteps - 1) {
                HorizontalDivider(
                    thickness = 1.5.dp,
                    color = if (isCompleted) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
