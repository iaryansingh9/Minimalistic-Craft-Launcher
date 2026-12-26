package com.minimalistic.craftlauncher.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.ClockStyle
import com.minimalistic.craftlauncher.data.model.HomeRingMode
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary
import com.minimalistic.craftlauncher.ui.widgets.CraftBuiltInWidgetCard
import com.minimalistic.craftlauncher.ui.widgets.HostedAndroidWidgetCard
import com.minimalistic.craftlauncher.util.AppWidgetHostManager
import com.minimalistic.craftlauncher.util.LauncherUtils
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    pinnedApps: List<AppInfo>,
    preferences: LauncherPreferences,
    usageSummary: UsageAnalyticsSummary,
    widgetHostManager: AppWidgetHostManager,
    isDefaultLauncher: Boolean,
    onOpenDrawer: () -> Unit,
    onSwipeUpGesture: () -> Unit,
    onSwipeDownGesture: () -> Unit,
    onSwipeLeftGesture: () -> Unit,
    onSwipeRightGesture: () -> Unit,
    onDoubleTapHome: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenBlockNow: () -> Unit,
    onCycleRingMode: () -> Unit,
    onTogglePrimaryHabitToday: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    onClockClick: () -> Unit,
    onCalendarClick: () -> Unit,
    onDialerClick: () -> Unit,
    onCameraClick: () -> Unit,
    onBatteryPercentChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var currentDateTime by remember { mutableStateOf(LocalDateTime.now()) }
    var isCharging by remember { mutableStateOf(false) }
    var batteryPercent by remember { mutableIntStateOf(100) }

    val tickSeconds = preferences.clockStyle == ClockStyle.ARC_SECONDS
    LaunchedEffect(tickSeconds) {
        while (true) {
            val now = LocalDateTime.now()
            if (tickSeconds) {
                if (now.second != currentDateTime.second) {
                    currentDateTime = now
                }
                delay(250L)
            } else {
                if (now.minute != currentDateTime.minute ||
                    now.hour != currentDateTime.hour ||
                    now.dayOfYear != currentDateTime.dayOfYear
                ) {
                    currentDateTime = now
                }
                delay(1_000L)
            }
        }
    }

    DisposableEffect(context) {
        fun extractBattery(intent: Intent?) {
            val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            if (level >= 0 && scale > 0) {
                val pct = ((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100)
                batteryPercent = pct
                onBatteryPercentChanged(pct)
            }
        }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                extractBattery(intent)
            }
        }
        val sticky = context.registerReceiver(receiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        extractBattery(sticky)

        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val systemIs24Hour = DateFormat.is24HourFormat(context)
    val clock = remember(currentDateTime, preferences.clockFormat, preferences.dateFormat, systemIs24Hour) {
        LauncherUtils.formatClock(
            now = currentDateTime,
            clockFormat = preferences.clockFormat,
            systemIs24Hour = systemIs24Hour,
            dateFormat = preferences.dateFormat,
        )
    }

    val primaryHabit = remember(preferences.habits) {
        preferences.habits.firstOrNull { it.isPrimary } ?: preferences.habits.firstOrNull()
    }

    val ringFraction: Float
    val ringStatusText: String
    when (preferences.homeRingMode) {
        HomeRingMode.BATTERY -> {
            ringFraction = (batteryPercent / 100f).coerceIn(0.02f, 1f)
            ringStatusText = if (isCharging && preferences.showChargingAnimation) {
                "⚡ $batteryPercent% · CHARGING"
            } else {
                "$batteryPercent% BATTERY"
            }
        }

        HomeRingMode.DAY_REMAINING -> {
            ringFraction = clock.dayRemainingFraction.coerceIn(0.02f, 1f)
            ringStatusText = "${clock.dayRemainingText.uppercase()} IN DAY"
        }

        HomeRingMode.HABIT_GOAL -> {
            if (primaryHabit != null) {
                ringFraction = primaryHabit.remainingFraction().coerceIn(0.03f, 1f)
                ringStatusText = "${primaryHabit.title} · ${primaryHabit.remainingDays()}d LEFT"
            } else {
                ringFraction = 0.05f
                ringStatusText = "SET HABIT GOAL"
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "chargingArc")
    val chargingAngleOffset by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "chargingRotation",
    )

    var totalDx by remember { mutableFloatStateOf(0f) }
    var totalDy by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTapHome() },
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenSettings()
                    },
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        totalDx = 0f
                        totalDy = 0f
                    },
                    onDrag = { _, dragAmount ->
                        totalDx += dragAmount.x
                        totalDy += dragAmount.y
                    },
                    onDragEnd = {
                        val threshold = 70f
                        if (abs(totalDx) > abs(totalDy)) {
                            if (totalDx < -threshold) {
                                onSwipeLeftGesture()
                            } else if (totalDx > threshold) {
                                onSwipeRightGesture()
                            }
                        } else {
                            if (totalDy < -threshold) {
                                onSwipeUpGesture()
                            } else if (totalDy > threshold) {
                                onSwipeDownGesture()
                            }
                        }
                    },
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Bar (Default launcher prompt if inactive + Settings)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isDefaultLauncher) {
                    Surface(
                        onClick = onSetDefaultLauncher,
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = "SET DEFAULT LAUNCHER",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(24.dp))
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(34.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Top Center: Minimalist Clock Styles + Configurable Ring (Battery / Day Remaining / Habit Goal)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                val trackColor = MaterialTheme.colorScheme.outlineVariant
                val arcColor = MaterialTheme.colorScheme.onBackground
                val showChargingOrbit = isCharging && preferences.showChargingAnimation
                val drawOuterRing = preferences.clockStyle != ClockStyle.PURE_TEXT

                Box(
                    modifier = Modifier.size(if (drawOuterRing) 222.dp else 170.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (drawOuterRing) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokePx = 1.6.dp.toPx()
                            val inset = strokePx * 2.5f
                            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                            val topLeft = Offset(inset, inset)

                            drawArc(
                                color = trackColor.copy(alpha = 0.55f),
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx),
                            )

                            drawArc(
                                color = arcColor,
                                startAngle = -90f,
                                sweepAngle = 360f * ringFraction,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx * 1.6f, cap = StrokeCap.Round),
                            )

                            if (showChargingOrbit) {
                                drawArc(
                                    color = arcColor.copy(alpha = 0.6f),
                                    startAngle = -90f + chargingAngleOffset,
                                    sweepAngle = 38f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx * 2.4f, cap = StrokeCap.Round),
                                )
                            }
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    ) {
                        HomeClockDisplay(
                            clock = clock,
                            style = preferences.clockStyle,
                            onClockClick = onClockClick,
                            onOpenSettings = onOpenSettings,
                        )

                        if (clock.dateText.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = clock.dateText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .combinedClickable(
                                        onClick = onCalendarClick,
                                        onLongClick = onOpenSettings,
                                    )
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = ringStatusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .clip(CircleShape)
                                .combinedClickable(
                                    onClick = {
                                        if (preferences.homeRingMode == HomeRingMode.HABIT_GOAL) {
                                            onOpenHabits()
                                        } else {
                                            onCycleRingMode()
                                        }
                                    },
                                    onLongClick = onCycleRingMode,
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            // Middle: Plain White Text-Only Favorites + Optional Home Widgets
            val hasWidgetsToDisplay = preferences.showHomeWidgets &&
                (preferences.enabledBuiltInWidgets.isNotEmpty() || preferences.hostedWidgets.isNotEmpty())

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 18.dp, bottom = 12.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = if (hasWidgetsToDisplay) Arrangement.Top else Arrangement.Center,
                horizontalAlignment = Alignment.Start,
            ) {
                if (pinnedApps.isEmpty()) {
                    Text(
                        text = "Swipe up for all apps",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .combinedClickable(
                                onClick = onOpenDrawer,
                                onLongClick = onOpenSettings,
                            )
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Long-press any app in drawer to pin it here",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                } else {
                    pinnedApps.take(8).forEach { app ->
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .clip(RoundedCornerShape(10.dp))
                                .combinedClickable(
                                    onClick = { onAppClick(app) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAppLongPress(app)
                                    },
                                )
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                        )
                    }
                }

                if (hasWidgetsToDisplay) {
                    Spacer(modifier = Modifier.height(14.dp))
                    preferences.enabledBuiltInWidgets.forEach { builtIn ->
                        CraftBuiltInWidgetCard(
                            type = builtIn,
                            preferences = preferences,
                            usageSummary = usageSummary,
                            batteryPercent = batteryPercent,
                            onTogglePrimaryHabitToday = onTogglePrimaryHabitToday,
                            onOpenHabits = onOpenHabits,
                            onOpenBlockNow = onOpenBlockNow,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }
                    preferences.hostedWidgets.forEach { hosted ->
                        HostedAndroidWidgetCard(
                            record = hosted,
                            widgetHostManager = widgetHostManager,
                            monochromeMode = preferences.monochromeMode,
                            onRemove = null,
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }
                }
            }

            // Bottom Corners: Phone Dialer Shortcut (Left) & Camera Shortcut (Right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (preferences.phoneShortcutPackage != LauncherPreferences.SHORTCUT_DISABLED) {
                    IconButton(
                        onClick = onDialerClick,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_phone),
                            contentDescription = "Phone",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                Text(
                    text = "APPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = onOpenDrawer,
                            onLongClick = onOpenSettings,
                        )
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                )

                if (preferences.cameraShortcutPackage != LauncherPreferences.SHORTCUT_DISABLED) {
                    IconButton(
                        onClick = onCameraClick,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_camera),
                            contentDescription = "Camera",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeClockDisplay(
    clock: LauncherUtils.FormattedClock,
    style: ClockStyle,
    onClockClick: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val clickModifier = Modifier
        .clip(RoundedCornerShape(14.dp))
        .combinedClickable(
            onClick = onClockClick,
            onLongClick = onOpenSettings,
        )
        .padding(horizontal = 8.dp, vertical = 2.dp)

    when (style) {
        ClockStyle.STACKED_BOLD -> {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = clickModifier,
            ) {
                Text(
                    text = clock.hoursText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 44.sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = clock.minutesText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 38.sp,
                            fontWeight = FontWeight.Light,
                            lineHeight = 40.sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (clock.periodText != null) {
                        Text(
                            text = " ${clock.periodText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                }
            }
        }

        ClockStyle.EDITORIAL_SPLIT -> {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = clickModifier,
            ) {
                Text(
                    text = clock.hoursText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = ":",
                    style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Thin),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = clock.minutesText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Light,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (clock.periodText != null) {
                    Text(
                        text = " ${clock.periodText}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
        }

        ClockStyle.PILL_DIGITAL -> {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = clickModifier,
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = clock.timeText,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 34.sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (clock.periodText != null) {
                        Text(
                            text = " ${clock.periodText}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                }
            }
        }

        ClockStyle.ARC_SECONDS -> {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = clickModifier,
            ) {
                Text(
                    text = "${clock.hoursText}:${clock.minutesText}",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = ":${clock.secondsText}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
        }

        ClockStyle.MINIMAL_RING, ClockStyle.PURE_TEXT -> {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = clickModifier,
            ) {
                Text(
                    text = clock.timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (clock.periodText != null) {
                    Text(
                        text = " ${clock.periodText}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
            }
        }
    }
}
