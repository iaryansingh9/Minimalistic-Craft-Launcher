package com.minimalistic.craftlauncher.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.BuiltInWidgetType
import com.minimalistic.craftlauncher.data.model.ChargingAnimationStyle
import com.minimalistic.craftlauncher.data.model.ClockStyle
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary
import com.minimalistic.craftlauncher.data.model.WidgetSize
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.theme.LocalLauncherGlass
import com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor
import com.minimalistic.craftlauncher.ui.widgets.CraftBuiltInWidgetCard
import com.minimalistic.craftlauncher.ui.widgets.HostedAndroidWidgetCard
import com.minimalistic.craftlauncher.ui.widgets.WidgetGoalDotMatrix
import com.minimalistic.craftlauncher.ui.widgets.WidgetSizePillRow
import com.minimalistic.craftlauncher.ui.widgets.computeWidgetGoalElapsedDays
import com.minimalistic.craftlauncher.util.AppWidgetHostManager
import com.minimalistic.craftlauncher.util.LauncherUtils
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private sealed interface HomeResizeTarget {
    data class BuiltIn(val type: BuiltInWidgetType) : HomeResizeTarget
    data class Hosted(val appWidgetId: Int, val label: String, val size: WidgetSize) : HomeResizeTarget
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    pinnedApps: List<AppInfo>,
    preferences: LauncherPreferences,
    usageSummary: UsageAnalyticsSummary,
    widgetHostManager: AppWidgetHostManager,
    onAppClick: (AppInfo) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwipeUpGesture: () -> Unit,
    onSwipeDownGesture: () -> Unit,
    onSwipeLeftGesture: () -> Unit,
    onSwipeRightGesture: () -> Unit,
    onDoubleTapLock: () -> Unit,
    onOpenDialer: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenAlarm: () -> Unit,
    onTogglePrimaryHabitToday: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenBlockNow: () -> Unit,
    onBuiltInWidgetSizeChange: (BuiltInWidgetType, WidgetSize) -> Unit = { _, _ -> },
    onHostedWidgetSizeChange: (Int, WidgetSize) -> Unit = { _, _ -> },
    onRemoveHostedWidget: (Int) -> Unit = {},
    onToggleBuiltInWidget: (BuiltInWidgetType) -> Unit = {},
    onBatteryPercentChange: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val systemIs24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var batteryPercent by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }
    var resizeTarget by remember { mutableStateOf<HomeResizeTarget?>(null) }

    LaunchedEffect(preferences.clockStyle) {
        val tickInterval = if (preferences.clockStyle == ClockStyle.ARC_SECONDS) 1_000L else 10_000L
        while (true) {
            now = LocalDateTime.now()
            delay(tickInterval)
        }
    }

    DisposableEffect(context) {
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        val applyBatteryIntent: (Intent?) -> Unit = { intent ->
            if (intent != null) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                if (level >= 0) {
                    val computed = ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
                    batteryPercent = computed
                    onBatteryPercentChange(computed)
                }
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                applyBatteryIntent(intent)
            }
        }
        val sticky = context.registerReceiver(receiver, filter)
        applyBatteryIntent(sticky)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    val clockDisplay = remember(now, preferences.clockFormat, preferences.dateFormat, systemIs24Hour) {
        LauncherUtils.formatClock(
            now = now,
            clockFormat = preferences.clockFormat,
            systemIs24Hour = systemIs24Hour,
            dateFormat = preferences.dateFormat,
        )
    }

    val primaryHabit = remember(preferences.habits) {
        preferences.habits.firstOrNull { it.isPrimary } ?: preferences.habits.firstOrNull()
    }
    val today = remember(now.toLocalDate()) { now.toLocalDate() }
    val todayIso = remember(today) { today.toString() }
    val habitTarget = (primaryHabit?.targetDays ?: 30).coerceAtLeast(1)
    val habitElapsed = remember(primaryHabit, todayIso) {
        computeWidgetGoalElapsedDays(primaryHabit, today)
    }
    val habitRemainingDays = (habitTarget - habitElapsed).coerceAtLeast(0)
    val habitRemainingFraction = (habitRemainingDays.toFloat() / habitTarget.toFloat()).coerceIn(0f, 1f)
    val habitDoneToday = primaryHabit?.isCompletedOn(todayIso) == true

    // Simultaneous ring metrics (supports 0, 1, 2, or all 3 concentric rings)
    val batteryFraction = (batteryPercent / 100f).coerceIn(0f, 1f)
    val dayRemainingFraction = clockDisplay.dayRemainingFraction.coerceIn(0f, 1f)
    val activeRings = remember(
        preferences.showBatteryRing,
        preferences.showDayRemainingRing,
        preferences.showGoalRing,
        batteryFraction,
        dayRemainingFraction,
        habitRemainingFraction,
        primaryHabit,
    ) {
        buildList {
            if (preferences.showBatteryRing) add(batteryFraction)
            if (preferences.showDayRemainingRing) add(dayRemainingFraction)
            if (preferences.showGoalRing && primaryHabit != null) add(habitRemainingFraction)
        }
    }

    // Gesture & smooth parallax state
    val swipeThresholdPx = remember(density) { with(density) { 46.dp.toPx() } }
    val overscrollThresholdPx = remember(density) { with(density) { 54.dp.toPx() } }
    var activeDragY by remember { mutableFloatStateOf(0f) }
    var overscrollAccumulatorY by remember { mutableFloatStateOf(0f) }
    val smoothDragY by animateFloatAsState(
        targetValue = activeDragY.coerceIn(-160f, 160f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "home_gesture_parallax",
    )

    val middleScrollState = rememberScrollState()

    val rootNestedScrollConnection = remember(
        middleScrollState,
        overscrollThresholdPx,
        onSwipeUpGesture,
        onSwipeDownGesture,
    ) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput && abs(available.y) > 0.5f) {
                    val atTopPullingDown = !middleScrollState.canScrollBackward && available.y > 0f
                    val atBottomPushingUp = !middleScrollState.canScrollForward && available.y < 0f
                    if (atTopPullingDown || atBottomPushingUp) {
                        overscrollAccumulatorY += available.y
                        activeDragY = overscrollAccumulatorY * 0.45f
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val triggeredY = overscrollAccumulatorY
                overscrollAccumulatorY = 0f
                activeDragY = 0f
                when {
                    triggeredY <= -overscrollThresholdPx || available.y < -1200f -> {
                        if (!middleScrollState.canScrollForward) onSwipeUpGesture()
                    }
                    triggeredY >= overscrollThresholdPx || available.y > 1200f -> {
                        if (!middleScrollState.canScrollBackward) onSwipeDownGesture()
                    }
                }
                return Velocity.Zero
            }
        }
    }

    val enabledBuiltInWidgets = remember(preferences.showHomeWidgets, preferences.enabledBuiltInWidgets) {
        if (!preferences.showHomeWidgets) emptyList()
        else BuiltInWidgetType.entries.filter { it in preferences.enabledBuiltInWidgets }
    }
    val hostedWidgets = remember(preferences.showHomeWidgets, preferences.hostedWidgets) {
        if (!preferences.showHomeWidgets) emptyList() else preferences.hostedWidgets
    }
    val hasWidgetsToDisplay = enabledBuiltInWidgets.isNotEmpty() || hostedWidgets.isNotEmpty()

    val glass = LocalLauncherGlass.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(launcherBackdropColor(forOverlayDrawerOrScreen = false))
            .nestedScroll(rootNestedScrollConnection)
            // Double-tap anywhere to lock (independent pointerInput key so drags remain crisp)
            .pointerInput(preferences.doubleTapToLock) {
                detectTapGestures(
                    onDoubleTap = {
                        if (preferences.doubleTapToLock) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDoubleTapLock()
                        }
                    },
                )
            }
            // Root swipe detector works across the ENTIRE screen including exact center!
            .pointerInput(
                preferences.swipeUpGesture,
                preferences.swipeDownGesture,
                preferences.swipeLeftGesture,
                preferences.swipeRightGesture,
            ) {
                var totalDx = 0f
                var totalDy = 0f
                detectDragGestures(
                    onDragStart = {
                        totalDx = 0f
                        totalDy = 0f
                    },
                    onDrag = { change, dragAmount ->
                        totalDx += dragAmount.x
                        totalDy += dragAmount.y
                        // Provide smooth visual feedback on vertical drags
                        if (abs(totalDy) >= abs(totalDx)) {
                            activeDragY = (totalDy * 0.35f).coerceIn(-140f, 140f)
                        }
                        change.consume()
                    },
                    onDragEnd = {
                        activeDragY = 0f
                        val absDx = abs(totalDx)
                        val absDy = abs(totalDy)
                        when {
                            absDy >= swipeThresholdPx && absDy >= absDx -> {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (totalDy < 0f) onSwipeUpGesture() else onSwipeDownGesture()
                            }
                            absDx >= swipeThresholdPx && absDx > absDy -> {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (totalDx < 0f) onSwipeLeftGesture() else onSwipeRightGesture()
                            }
                        }
                    },
                    onDragCancel = {
                        activeDragY = 0f
                        totalDx = 0f
                        totalDy = 0f
                    },
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = smoothDragY * 0.45f
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Clock + Multi-Ring HUD + Optional Charging Animation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (preferences.alarmShortcutPackage != LauncherPreferences.SHORTCUT_DISABLED) {
                            onOpenAlarm()
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                HomeClockSection(
                    clockStyle = preferences.clockStyle,
                    clockDisplay = clockDisplay,
                    fontScale = preferences.fontSizeScale.multiplier,
                    activeRings = activeRings,
                    isCharging = isCharging && preferences.showChargingAnimation,
                    chargingStyle = preferences.chargingAnimationStyle,
                    showAnyRing = activeRings.isNotEmpty() || (isCharging && preferences.showChargingAnimation),
                )
            }

            // Concise stacked active status readouts
            val statusChips = buildList {
                if (preferences.showBatteryRing || (isCharging && preferences.showChargingAnimation)) {
                    add(if (isCharging) "⚡ $batteryPercent% Charging" else "$batteryPercent% Battery")
                }
                if (preferences.showDayRemainingRing) {
                    add("${clockDisplay.dayRemainingText} left today")
                }
                if (preferences.showGoalRing && primaryHabit != null) {
                    add("${primaryHabit.title}: ${habitRemainingDays}d left")
                }
            }

            if (statusChips.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    statusChips.forEach { label ->
                        Surface(
                            shape = CircleShape,
                            color = if (glass.isFrostedGlass) {
                                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.42f)
                            } else {
                                Color.Transparent
                            },
                            border = BorderStroke(
                                0.8.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                            ),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            // Optional Home Goal Dot Matrix
            if (preferences.showHomeGoalDots && primaryHabit != null) {
                Spacer(modifier = Modifier.height(10.dp))
                MinimalSectionCard(
                    modifier = Modifier.clickable(onClick = onOpenHabits),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${primaryHabit.title} · ${habitRemainingDays}d/${habitTarget}d left",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            onClick = onTogglePrimaryHabitToday,
                            shape = CircleShape,
                            color = if (habitDoneToday) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Text(
                                text = if (habitDoneToday) "DONE ✓" else "MARK TODAY",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (habitDoneToday) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    WidgetGoalDotMatrix(
                        totalDays = habitTarget,
                        elapsedDays = habitElapsed,
                        maxRows = 3,
                    )
                    if (!habitDoneToday) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Oh, you messed up! Complete today's goal.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Middle Pinned Favorites + Resizable Widgets (scrollable ONLY when overflowing so center swipes always work!)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(
                        state = middleScrollState,
                        enabled = middleScrollState.maxValue > 0,
                    ),
                verticalArrangement = if (hasWidgetsToDisplay) Arrangement.Top else Arrangement.Center,
                horizontalAlignment = Alignment.Start,
            ) {
                if (pinnedApps.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.Start,
                    ) {
                        Text(
                            text = "Swipe up for your apps",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Long-press any app in the drawer to pin favorite text shortcuts here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                        )
                    }
                } else {
                    pinnedApps.forEach { app ->
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = (22f * preferences.fontSizeScale.multiplier).sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .combinedClickable(
                                    onClick = { onAppClick(app) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAppLongPress(app)
                                    },
                                )
                                .padding(vertical = 9.dp, horizontal = 4.dp),
                        )
                    }
                }

                if (hasWidgetsToDisplay) {
                    Spacer(modifier = Modifier.height(14.dp))
                    enabledBuiltInWidgets.forEach { type ->
                        CraftBuiltInWidgetCard(
                            type = type,
                            preferences = preferences,
                            usageSummary = usageSummary,
                            batteryPercent = batteryPercent,
                            size = preferences.builtInWidgetSizes[type] ?: WidgetSize.MEDIUM,
                            onTogglePrimaryHabitToday = onTogglePrimaryHabitToday,
                            onOpenHabits = onOpenHabits,
                            onOpenBlockNow = onOpenBlockNow,
                            onLongPressResize = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                resizeTarget = HomeResizeTarget.BuiltIn(type)
                            },
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }
                    hostedWidgets.forEach { record ->
                        HostedAndroidWidgetCard(
                            record = record,
                            widgetHostManager = widgetHostManager,
                            monochromeMode = preferences.monochromeMode,
                            onLongPressResize = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                resizeTarget = HomeResizeTarget.Hosted(
                                    appWidgetId = record.appWidgetId,
                                    label = record.label,
                                    size = record.size,
                                )
                            },
                            modifier = Modifier.padding(bottom = 10.dp),
                        )
                    }
                }
            }

            // Bottom Minimal Shortcut Row (Dialer left, Drawer trigger center, Camera right)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (preferences.phoneShortcutPackage != LauncherPreferences.SHORTCUT_DISABLED) {
                    IconButton(onClick = onOpenDialer) {
                        Icon(
                            painter = painterResource(R.drawable.ic_phone),
                            contentDescription = "Phone dialer",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                // Subtle bottom-up drawer pill cue + quick settings long press
                Surface(
                    shape = CircleShape,
                    color = if (glass.isFrostedGlass) {
                        MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.45f)
                    } else {
                        Color.Transparent
                    },
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .combinedClickable(
                            onClick = onOpenDrawer,
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenSettings()
                            },
                        ),
                ) {
                    Text(
                        text = "▲ APPS",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }

                if (preferences.cameraShortcutPackage != LauncherPreferences.SHORTCUT_DISABLED) {
                    IconButton(onClick = onOpenCamera) {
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

    resizeTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { resizeTarget = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            title = {
                val label = when (target) {
                    is HomeResizeTarget.BuiltIn -> target.type.label
                    is HomeResizeTarget.Hosted -> target.label
                }
                Text(label, color = MaterialTheme.colorScheme.onBackground)
            },
            text = {
                val currentSize = when (target) {
                    is HomeResizeTarget.BuiltIn -> preferences.builtInWidgetSizes[target.type] ?: WidgetSize.MEDIUM
                    is HomeResizeTarget.Hosted -> target.size
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Choose widget height on Home screen:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    WidgetSizePillRow(
                        selected = currentSize,
                        onSelect = { chosen ->
                            when (target) {
                                is HomeResizeTarget.BuiltIn -> onBuiltInWidgetSizeChange(target.type, chosen)
                                is HomeResizeTarget.Hosted -> onHostedWidgetSizeChange(target.appWidgetId, chosen)
                            }
                            resizeTarget = null
                        },
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        when (target) {
                            is HomeResizeTarget.BuiltIn -> onToggleBuiltInWidget(target.type)
                            is HomeResizeTarget.Hosted -> onRemoveHostedWidget(target.appWidgetId)
                        }
                        resizeTarget = null
                    },
                ) {
                    Text("HIDE / REMOVE", color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                TextButton(onClick = { resizeTarget = null }) {
                    Text("DONE", color = MaterialTheme.colorScheme.onBackground)
                }
            },
        )
    }
}

@Composable
private fun HomeClockSection(
    clockStyle: ClockStyle,
    clockDisplay: LauncherUtils.FormattedClock,
    fontScale: Float,
    activeRings: List<Float>,
    isCharging: Boolean,
    chargingStyle: ChargingAnimationStyle,
    showAnyRing: Boolean,
) {
    val ringColor = MaterialTheme.colorScheme.onBackground
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    val infiniteTransition = rememberInfiniteTransition(label = "charging_ring_anim")
    val animPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "charging_phase_deg",
    )
    val pulseProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "charging_pulse",
    )

    val useCircleFrame = clockStyle == ClockStyle.MINIMAL_RING ||
        clockStyle == ClockStyle.ARC_SECONDS ||
        activeRings.size >= 2 ||
        (isCharging && chargingStyle != ChargingAnimationStyle.NONE)

    if (useCircleFrame) {
        val diameter = if (activeRings.size >= 3) 202.dp else 188.dp
        Box(
            modifier = Modifier.size(diameter),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseRadius = (size.minDimension / 2f) - 10.dp.toPx()

                if (showAnyRing) {
                    val fractions = if (activeRings.isNotEmpty()) activeRings else listOf(1f)
                    fractions.forEachIndexed { idx, fraction ->
                        val stepDp = when (fractions.size) {
                            1 -> 0f
                            else -> idx * 7.dp.toPx()
                        }
                        val ringRadius = (baseRadius - stepDp).coerceAtLeast(36.dp.toPx())
                        val strokePx = when (idx) {
                            0 -> 2.8.dp.toPx()
                            1 -> 2.2.dp.toPx()
                            else -> 1.8.dp.toPx()
                        }
                        val alpha = when (idx) {
                            0 -> 1f
                            1 -> 0.78f
                            else -> 0.60f
                        }
                        val arcTopLeft = Offset(center.x - ringRadius, center.y - ringRadius)
                        val arcSize = Size(ringRadius * 2f, ringRadius * 2f)

                        drawCircle(
                            color = trackColor.copy(alpha = 0.28f),
                            radius = ringRadius,
                            center = center,
                            style = Stroke(width = strokePx),
                        )
                        drawArc(
                            color = ringColor.copy(alpha = alpha),
                            startAngle = -90f,
                            sweepAngle = (360f * fraction.coerceIn(0f, 1f)).coerceAtLeast(2f),
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round),
                        )
                    }
                } else {
                    drawCircle(
                        color = trackColor.copy(alpha = 0.45f),
                        radius = baseRadius,
                        center = center,
                        style = Stroke(width = 1.6.dp.toPx()),
                    )
                }

                // Live charging overlay animation on outer ring
                if (isCharging && chargingStyle != ChargingAnimationStyle.NONE) {
                    drawChargingOverlay(
                        style = chargingStyle,
                        outerRadius = baseRadius,
                        phaseDeg = animPhase,
                        pulse = pulseProgress,
                        color = ringColor,
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val timeLabel = if (clockStyle == ClockStyle.ARC_SECONDS) {
                    "${clockDisplay.timeText}:${clockDisplay.secondsText}"
                } else {
                    clockDisplay.timeText
                }
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = ((if (clockStyle == ClockStyle.ARC_SECONDS) 34f else 42f) * fontScale).sp,
                        fontWeight = FontWeight.Light,
                    ),
                    color = ringColor,
                )
                if (clockDisplay.periodText != null) {
                    Text(
                        text = clockDisplay.periodText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (clockDisplay.dateText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = clockDisplay.dateText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                }
            }
        }
    } else {
        // Alternative minimalist typography / framed clock styles when single/no ring requested
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (clockStyle) {
                ClockStyle.STACKED_BOLD -> {
                    Text(
                        text = clockDisplay.hoursText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = (54f * fontScale).sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = (54f * fontScale).sp,
                        ),
                        color = ringColor,
                    )
                    Text(
                        text = clockDisplay.minutesText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = (54f * fontScale).sp,
                            fontWeight = FontWeight.ExtraLight,
                            lineHeight = (54f * fontScale).sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                ClockStyle.EDITORIAL_SPLIT -> {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = clockDisplay.timeText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = (48f * fontScale).sp,
                                fontFamily = FontFamily.Serif,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = ringColor,
                        )
                        if (clockDisplay.periodText != null) {
                            Text(
                                text = clockDisplay.periodText,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                    }
                }

                ClockStyle.PILL_DIGITAL -> {
                    Surface(
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.2.dp, ringColor.copy(alpha = 0.85f)),
                    ) {
                        Text(
                            text = if (clockDisplay.periodText != null) {
                                "${clockDisplay.timeText} ${clockDisplay.periodText}"
                            } else {
                                clockDisplay.timeText
                            },
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = (34f * fontScale).sp,
                                fontWeight = FontWeight.Normal,
                            ),
                            color = ringColor,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                        )
                    }
                }

                else -> {
                    Text(
                        text = clockDisplay.timeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = (50f * fontScale).sp,
                            fontWeight = FontWeight.Thin,
                        ),
                        color = ringColor,
                    )
                }
            }

            if (clockDisplay.dateText.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = clockDisplay.dateText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            // Thin horizontal bar indicator if a single ring is active in non-ring clock mode
            if (activeRings.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Canvas(
                    modifier = Modifier
                        .width(120.dp)
                        .height(3.dp),
                ) {
                    drawLine(
                        color = trackColor.copy(alpha = 0.35f),
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = size.height,
                    )
                    drawLine(
                        color = ringColor,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width * activeRings.first().coerceIn(0f, 1f), size.height / 2f),
                        strokeWidth = size.height,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawChargingOverlay(
    style: ChargingAnimationStyle,
    outerRadius: Float,
    phaseDeg: Float,
    pulse: Float,
    color: Color,
) {
    when (style) {
        ChargingAnimationStyle.SNAKE_EATER -> {
            // Target food pellets distributed around the ring every 30 degrees
            val pelletCount = 12
            val stepDeg = 360f / pelletCount
            val headAngleDeg = -90f + phaseDeg
            val snakeBodyLenDeg = 58f

            for (i in 0 until pelletCount) {
                val dotAngleDeg = -90f + i * stepDeg
                // Shortest signed distance ahead of the snake head along clockwise travel [0..360)
                val aheadDist = ((dotAngleDeg - headAngleDeg) % 360f + 360f) % 360f
                // Only draw food dots ahead of head and outside tail shadow (so eaten dots vanish right into mouth!)
                if (aheadDist in 6f..(360f - snakeBodyLenDeg - 14f)) {
                    val rad = (dotAngleDeg * PI / 180.0)
                    val dotPos = Offset(
                        x = center.x + (outerRadius * cos(rad)).toFloat(),
                        y = center.y + (outerRadius * sin(rad)).toFloat(),
                    )
                    // Subtle shrink pulse right before being eaten
                    val nearMouthScale = if (aheadDist < 24f) 1.25f else 0.9f
                    drawCircle(
                        color = color.copy(alpha = 0.85f),
                        radius = 2.4.dp.toPx() * nearMouthScale,
                        center = dotPos,
                    )
                }
            }

            // Draw segmented slithering snake body gliding smoothly along the ring
            val segmentCount = 8
            val snakeWavePhase = (phaseDeg / 360f) * (PI * 8.0)
            for (seg in segmentCount - 1 downTo 0) {
                val frac = seg.toFloat() / (segmentCount - 1).toFloat() // 0 = head, 1 = tail
                val segAngleDeg = headAngleDeg - frac * snakeBodyLenDeg
                val wiggleOffset = (sin(snakeWavePhase - frac * 4.5) * 2.4.dp.toPx() * frac).toFloat()
                val segRadius = outerRadius + wiggleOffset
                val rad = segAngleDeg * PI / 180.0
                val segCenter = Offset(
                    x = center.x + (segRadius * cos(rad)).toFloat(),
                    y = center.y + (segRadius * sin(rad)).toFloat(),
                )
                val bodySizePx = ((1f - frac * 0.55f) * 3.8.dp.toPx()).coerceAtLeast(1.6.dp.toPx())
                drawCircle(
                    color = color.copy(alpha = (1f - frac * 0.35f).coerceIn(0.4f, 1f)),
                    radius = bodySizePx,
                    center = segCenter,
                )
            }
        }

        ChargingAnimationStyle.ORBIT_PULSE -> {
            val arcTopLeft = Offset(center.x - outerRadius, center.y - outerRadius)
            val arcSize = Size(outerRadius * 2f, outerRadius * 2f)
            val sweep = 52f
            val start = -90f + phaseDeg
            drawArc(
                color = color,
                startAngle = start,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round),
            )
            val headRad = (start + sweep) * PI / 180.0
            drawCircle(
                color = color,
                radius = 4.2.dp.toPx(),
                center = Offset(
                    x = center.x + (outerRadius * cos(headRad)).toFloat(),
                    y = center.y + (outerRadius * sin(headRad)).toFloat(),
                ),
            )
        }

        ChargingAnimationStyle.BREATHING_GLOW -> {
            drawCircle(
                color = color.copy(alpha = 0.16f + pulse * 0.42f),
                radius = outerRadius + (1.5f + pulse * 2.5f).dp.toPx(),
                center = center,
                style = Stroke(width = (2.2f + pulse * 2.6f).dp.toPx()),
            )
        }

        ChargingAnimationStyle.PARTICLE_STREAM -> {
            val sparks = 7
            for (i in 0 until sparks) {
                val angle = -90f + phaseDeg - i * 16f
                val rad = angle * PI / 180.0
                val pt = Offset(
                    x = center.x + (outerRadius * cos(rad)).toFloat(),
                    y = center.y + (outerRadius * sin(rad)).toFloat(),
                )
                val alpha = (1f - i / sparks.toFloat()).coerceIn(0.2f, 1f)
                val radiusPx = ((1f - i * 0.1f) * 3.4.dp.toPx()).coerceAtLeast(1.4.dp.toPx())
                drawCircle(
                    color = color.copy(alpha = alpha),
                    radius = radiusPx,
                    center = pt,
                )
            }
        }

        ChargingAnimationStyle.NONE -> Unit
    }
}
