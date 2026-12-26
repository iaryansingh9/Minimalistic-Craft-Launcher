package com.minimalistic.craftlauncher.ui.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PathMeasure
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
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
import com.minimalistic.craftlauncher.data.model.CameraRingVisibility
import com.minimalistic.craftlauncher.data.model.ChargingAnimationStyle
import com.minimalistic.craftlauncher.data.model.ClockRingShape
import com.minimalistic.craftlauncher.data.model.ClockStyle
import com.minimalistic.craftlauncher.data.model.GestureActionType
import com.minimalistic.craftlauncher.data.model.HomeRingMode
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary
import com.minimalistic.craftlauncher.data.model.WidgetSize
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.theme.LocalLauncherGlass
import com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor
import com.minimalistic.craftlauncher.ui.widgets.CraftBuiltInWidgetCard
import com.minimalistic.craftlauncher.ui.widgets.HostedAndroidWidgetCard
import com.minimalistic.craftlauncher.ui.widgets.WidgetFreeDimensionControls
import com.minimalistic.craftlauncher.ui.widgets.WidgetGoalDotMatrix
import com.minimalistic.craftlauncher.ui.widgets.computeWidgetGoalElapsedDays
import com.minimalistic.craftlauncher.util.AppWidgetHostManager
import com.minimalistic.craftlauncher.util.LauncherUtils
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.abs
import kotlin.math.roundToInt

private sealed interface HomeResizeTarget {
    data class BuiltIn(val type: BuiltInWidgetType) : HomeResizeTarget
    data class Hosted(
        val appWidgetId: Int,
        val label: String,
        val size: WidgetSize,
        val widthPercent: Float,
        val customHeightDp: Int,
    ) : HomeResizeTarget
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    pinnedApps: List<AppInfo>,
    preferences: LauncherPreferences,
    usageSummary: UsageAnalyticsSummary,
    widgetHostManager: AppWidgetHostManager,
    filteredNotificationsCount: Int = 0,
    onAppClick: (AppInfo) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwipeUpGesture: () -> Unit,
    onSwipeDownGesture: () -> Unit,
    onSwipeLeftGesture: () -> Unit,
    onSwipeRightGesture: () -> Unit,
    onDrawerDragStart: (origin: Int) -> Unit = {}, // 0=Bottom, -1=Left, 1=Right
    onDrawerDragDelta: (fraction: Float) -> Unit = {},
    onDrawerDragEnd: (shouldOpen: Boolean) -> Unit = {},
    onDoubleTapLock: () -> Unit,
    onOpenDialer: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenAlarm: () -> Unit,
    onTogglePrimaryHabitToday: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenBlockNow: () -> Unit,
    onCameraRingVisibilityChange: (CameraRingVisibility) -> Unit = {},
    onBuiltInWidgetSizeChange: (BuiltInWidgetType, WidgetSize) -> Unit = { _, _ -> },
    onBuiltInWidgetDimensionsChange: (BuiltInWidgetType, Float, Int) -> Unit = { _, _, _ -> },
    onHostedWidgetSizeChange: (Int, WidgetSize) -> Unit = { _, _ -> },
    onHostedWidgetDimensionsChange: (Int, Float, Int) -> Unit = { _, _, _ -> },
    onRemoveHostedWidget: (Int) -> Unit = {},
    onToggleBuiltInWidget: (BuiltInWidgetType) -> Unit = {},
    onBatteryPercentChange: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    val systemIs24Hour = remember(context) { DateFormat.is24HourFormat(context) }

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    var batteryPercent by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }
    var resizeTarget by remember { mutableStateOf<HomeResizeTarget?>(null) }
    var cameraHubExpanded by remember { mutableStateOf(false) }
    var autoHideWoken by remember { mutableStateOf(false) }

    LaunchedEffect(preferences.clockStyle) {
        val tickInterval = if (preferences.clockStyle == ClockStyle.ARC_SECONDS) 1_000L else 10_000L
        while (true) {
            now = LocalDateTime.now()
            delay(tickInterval)
        }
    }

    // Wake punch-hole ring briefly when charging, low battery, or filtered alerts exist
    LaunchedEffect(
        preferences.cameraRingVisibility,
        isCharging,
        batteryPercent,
        filteredNotificationsCount,
        cameraHubExpanded,
    ) {
        if (preferences.cameraRingVisibility == CameraRingVisibility.AUTO_HIDE) {
            val alertWake = isCharging || batteryPercent <= 20 || filteredNotificationsCount > 0 || cameraHubExpanded
            autoHideWoken = alertWake
            if (alertWake && !cameraHubExpanded) {
                delay(4_500L)
                autoHideWoken = false
            }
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

    val batteryFraction = (batteryPercent / 100f).coerceIn(0f, 1f)
    val dayRemainingFraction = clockDisplay.dayRemainingFraction.coerceIn(0f, 1f)
    val (dayNightFraction, dayNightLabel) = remember(now.hour, now.minute) {
        val minuteOfDay = now.hour * 60 + now.minute
        if (minuteOfDay in 360 until 1080) {
            val left = (1080 - minuteOfDay).toFloat() / 720f
            left.coerceIn(0f, 1f) to "Day phase · ${(left * 12).roundToInt()}h left"
        } else {
            val nightElapsed = if (minuteOfDay >= 1080) minuteOfDay - 1080 else (1440 - 1080) + minuteOfDay
            val left = (720 - nightElapsed).toFloat() / 720f
            left.coerceIn(0f, 1f) to "Night phase · ${(left * 12).roundToInt()}h left"
        }
    }

    // Single crisp ring metric around the clock (clean zero overlap!)
    val singleRingFraction = when (preferences.homeRingMode) {
        HomeRingMode.BATTERY -> batteryFraction
        HomeRingMode.DAY_REMAINING -> dayRemainingFraction
        HomeRingMode.DAY_NIGHT_CYCLE -> dayNightFraction
        HomeRingMode.HABIT_GOAL -> habitRemainingFraction
    }
    val singleRingCaption = when (preferences.homeRingMode) {
        HomeRingMode.BATTERY -> if (isCharging) "⚡ $batteryPercent% Charging" else "$batteryPercent% Battery"
        HomeRingMode.DAY_REMAINING -> "${clockDisplay.dayRemainingText} left today"
        HomeRingMode.DAY_NIGHT_CYCLE -> dayNightLabel
        HomeRingMode.HABIT_GOAL -> if (primaryHabit != null) {
            "${primaryHabit.title}: ${habitRemainingDays}d left"
        } else {
            "Goal Countdown"
        }
    }

    // Finger-following drawer & full-screen swipe metrics
    val swipeThresholdPx = remember(density) { with(density) { 42.dp.toPx() } }
    val dragRangePx = remember(density, config) {
        with(density) { (config.screenHeightDp * 0.44f).dp.toPx() }.coerceAtLeast(280f)
    }
    val dragRangeXPx = remember(density, config) {
        with(density) { (config.screenWidthDp * 0.65f).dp.toPx() }.coerceAtLeast(240f)
    }
    var activeDragY by remember { mutableFloatStateOf(0f) }
    var overscrollAccumulatorY by remember { mutableFloatStateOf(0f) }
    var nestedDraggingDrawer by remember { mutableStateOf(false) }

    val smoothDragY by animateFloatAsState(
        targetValue = activeDragY.coerceIn(-120f, 120f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "home_gesture_parallax",
    )

    val middleScrollState = rememberScrollState()

    val rootNestedScrollConnection = remember(
        middleScrollState,
        preferences.swipeUpGesture,
        swipeThresholdPx,
        dragRangePx,
    ) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source == NestedScrollSource.UserInput && abs(available.y) > 0.5f) {
                    val atBottomPushingUp = !middleScrollState.canScrollForward && available.y < 0f
                    val atTopPullingDown = !middleScrollState.canScrollBackward && available.y > 0f
                    if (atBottomPushingUp || atTopPullingDown) {
                        overscrollAccumulatorY += available.y
                        if (preferences.swipeUpGesture.type == GestureActionType.OPEN_DRAWER &&
                            overscrollAccumulatorY < -12f
                        ) {
                            if (!nestedDraggingDrawer) {
                                nestedDraggingDrawer = true
                                onDrawerDragStart(0)
                            }
                            onDrawerDragDelta((-overscrollAccumulatorY / dragRangePx).coerceIn(0f, 1f))
                        } else {
                            activeDragY = overscrollAccumulatorY * 0.35f
                        }
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val triggeredY = overscrollAccumulatorY
                val wasDraggingDrawer = nestedDraggingDrawer
                overscrollAccumulatorY = 0f
                nestedDraggingDrawer = false
                activeDragY = 0f
                if (wasDraggingDrawer) {
                    val open = (-triggeredY >= swipeThresholdPx) || available.y < -1100f
                    onDrawerDragEnd(open)
                } else {
                    when {
                        (triggeredY <= -swipeThresholdPx || available.y < -1200f) &&
                            !middleScrollState.canScrollForward -> onSwipeUpGesture()
                        (triggeredY >= swipeThresholdPx || available.y > 1200f) &&
                            !middleScrollState.canScrollBackward -> onSwipeDownGesture()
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

    val rootGestureModifier = Modifier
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
        .pointerInput(
            preferences.swipeUpGesture,
            preferences.swipeDownGesture,
            preferences.swipeLeftGesture,
            preferences.swipeRightGesture,
            dragRangePx,
            dragRangeXPx,
        ) {
            var totalDx = 0f
            var totalDy = 0f
            var activeAxis = 0 // 0=unset, 1=vertical, 2=horizontal
            var drawerOriginActive: Int? = null // 0=Bottom, -1=Left, 1=Right
            var lastFrac = 0f

            detectDragGestures(
                onDragStart = {
                    totalDx = 0f
                    totalDy = 0f
                    activeAxis = 0
                    drawerOriginActive = null
                    lastFrac = 0f
                },
                onDrag = { change, dragAmount ->
                    totalDx += dragAmount.x
                    totalDy += dragAmount.y
                    if (activeAxis == 0 && (abs(totalDx) > 10f || abs(totalDy) > 10f)) {
                        activeAxis = if (abs(totalDy) >= abs(totalDx)) 1 else 2
                        val candidateOrigin = when {
                            activeAxis == 1 && totalDy < 0f &&
                                preferences.swipeUpGesture.type == GestureActionType.OPEN_DRAWER -> 0
                            activeAxis == 2 && totalDx < 0f &&
                                preferences.swipeLeftGesture.type == GestureActionType.OPEN_DRAWER -> 1
                            activeAxis == 2 && totalDx > 0f &&
                                preferences.swipeRightGesture.type == GestureActionType.OPEN_DRAWER -> -1
                            else -> null
                        }
                        if (candidateOrigin != null) {
                            drawerOriginActive = candidateOrigin
                            onDrawerDragStart(candidateOrigin)
                        }
                    }

                    val origin = drawerOriginActive
                    if (origin != null) {
                        val frac = when (origin) {
                            0 -> (-totalDy / dragRangePx).coerceIn(0f, 1f)
                            1 -> (-totalDx / dragRangeXPx).coerceIn(0f, 1f)
                            else -> (totalDx / dragRangeXPx).coerceIn(0f, 1f)
                        }
                        lastFrac = frac
                        onDrawerDragDelta(frac)
                    } else if (activeAxis == 1) {
                        activeDragY = (totalDy * 0.35f).coerceIn(-120f, 120f)
                    }
                    change.consume()
                },
                onDragEnd = {
                    activeDragY = 0f
                    val origin = drawerOriginActive
                    if (origin != null) {
                        val shouldOpen = lastFrac >= 0.22f ||
                            when (origin) {
                                0 -> -totalDy >= swipeThresholdPx
                                1 -> -totalDx >= swipeThresholdPx
                                else -> totalDx >= swipeThresholdPx
                            }
                        if (shouldOpen) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onDrawerDragEnd(shouldOpen)
                    } else {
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
                    }
                    drawerOriginActive = null
                },
                onDragCancel = {
                    activeDragY = 0f
                    if (drawerOriginActive != null) {
                        onDrawerDragEnd(false)
                    }
                    drawerOriginActive = null
                },
            )
        }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(launcherBackdropColor(forOverlayDrawerOrScreen = false))
            .nestedScroll(rootNestedScrollConnection)
            .then(rootGestureModifier),
    ) {
        // Circular Punch-Hole Camera Ring at exact top center (Always / Auto-Hide / Hidden)
        if (preferences.cameraRingVisibility != CameraRingVisibility.HIDDEN) {
            val ringVisible = when (preferences.cameraRingVisibility) {
                CameraRingVisibility.ALWAYS -> true
                CameraRingVisibility.AUTO_HIDE -> autoHideWoken || cameraHubExpanded
                CameraRingVisibility.HIDDEN -> false
            }
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val ringColor = MaterialTheme.colorScheme.primary
                Surface(
                    onClick = { cameraHubExpanded = !cameraHubExpanded },
                    shape = CircleShape,
                    color = if (cameraHubExpanded) {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f)
                    } else {
                        Color.Transparent
                    },
                    border = BorderStroke(
                        width = if (ringVisible) 1.8.dp else 0.75.dp,
                        color = ringColor.copy(alpha = if (ringVisible) 0.92f else 0.14f),
                    ),
                    modifier = Modifier.size(30.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (isCharging || cameraHubExpanded) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(ringColor),
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = cameraHubExpanded,
                    enter = fadeIn(tween(160)) + expandVertically(),
                    exit = fadeOut(tween(140)) + shrinkVertically(),
                ) {
                    CameraHoleHubCard(
                        batteryPercent = batteryPercent,
                        isCharging = isCharging,
                        dayRemainingText = clockDisplay.dayRemainingText,
                        dayRemainingPct = (dayRemainingFraction * 100).roundToInt(),
                        filteredNotificationsCount = filteredNotificationsCount,
                        primaryHabitTitle = primaryHabit?.title,
                        habitDoneToday = habitDoneToday,
                        visibility = preferences.cameraRingVisibility,
                        onCycleVisibility = {
                            val next = when (preferences.cameraRingVisibility) {
                                CameraRingVisibility.ALWAYS -> CameraRingVisibility.AUTO_HIDE
                                CameraRingVisibility.AUTO_HIDE -> CameraRingVisibility.HIDDEN
                                CameraRingVisibility.HIDDEN -> CameraRingVisibility.ALWAYS
                            }
                            onCameraRingVisibilityChange(next)
                            if (next == CameraRingVisibility.HIDDEN) cameraHubExpanded = false
                        },
                        onCheckInGoal = onTogglePrimaryHabitToday,
                        onOpenBlockNow = {
                            cameraHubExpanded = false
                            onOpenBlockNow()
                        },
                        onClose = { cameraHubExpanded = false },
                        modifier = Modifier.padding(top = 6.dp, start = 20.dp, end = 20.dp),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .graphicsLayer {
                    translationY = smoothDragY * 0.45f
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Spacious Top Clock + Single Clean Progressive Ring (4 Closed Shapes, zero clutter)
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
                    ringShape = preferences.clockRingShape,
                    clockDisplay = clockDisplay,
                    fontScale = preferences.fontSizeScale.multiplier,
                    singleRingFraction = singleRingFraction,
                    isCharging = isCharging && preferences.showChargingAnimation,
                    chargingStyle = preferences.chargingAnimationStyle,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Single concise active metric badge below the ring
            Surface(
                shape = CircleShape,
                color = if (glass.isFrostedGlass) {
                    MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.46f)
                } else {
                    Color.Transparent
                },
                border = BorderStroke(
                    0.8.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                ),
            ) {
                Text(
                    text = singleRingCaption,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                )
            }

            // Optional Home Goal Dot Matrix Card (separate from clock ring)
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

            // Middle Pinned Favorites + Free-Drag Resizable Widgets (center gestures work seamlessly!)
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
                        val fallbackSize = preferences.builtInWidgetSizes[type] ?: WidgetSize.MEDIUM
                        CraftBuiltInWidgetCard(
                            type = type,
                            preferences = preferences,
                            usageSummary = usageSummary,
                            batteryPercent = batteryPercent,
                            size = fallbackSize,
                            widthPercent = preferences.builtInWidgetWidths[type] ?: 1.0f,
                            customHeightDp = preferences.builtInWidgetHeights[type] ?: fallbackSize.heightDp,
                            showDragResizeHandle = true,
                            onDimensionsDragCommit = { w, h ->
                                onBuiltInWidgetDimensionsChange(type, w, h)
                            },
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
                            showDragResizeHandle = true,
                            onDimensionsChange = { w, h ->
                                onHostedWidgetDimensionsChange(record.appWidgetId, w, h)
                            },
                            onLongPressResize = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                resizeTarget = HomeResizeTarget.Hosted(
                                    appWidgetId = record.appWidgetId,
                                    label = record.label,
                                    size = record.size,
                                    widthPercent = record.widthPercent,
                                    customHeightDp = record.customHeightDp,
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

    // Long-press free custom Width & Height Resize Dialog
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
                val initW = when (target) {
                    is HomeResizeTarget.BuiltIn -> preferences.builtInWidgetWidths[target.type] ?: 1.0f
                    is HomeResizeTarget.Hosted -> target.widthPercent
                }
                val initH = when (target) {
                    is HomeResizeTarget.BuiltIn ->
                        preferences.builtInWidgetHeights[target.type]
                            ?: (preferences.builtInWidgetSizes[target.type] ?: WidgetSize.MEDIUM).heightDp
                    is HomeResizeTarget.Hosted -> target.customHeightDp
                }
                var widthPct by remember(target) { mutableFloatStateOf(initW) }
                var heightDp by remember(target) { mutableIntStateOf(initH) }

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Drag handles on Home OR adjust exact custom dimensions below:",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    WidgetFreeDimensionControls(
                        widthPercent = widthPct,
                        heightDp = heightDp,
                        onDimensionsChange = { w, h ->
                            widthPct = w
                            heightDp = h
                            when (target) {
                                is HomeResizeTarget.BuiltIn -> onBuiltInWidgetDimensionsChange(target.type, w, h)
                                is HomeResizeTarget.Hosted -> onHostedWidgetDimensionsChange(target.appWidgetId, w, h)
                            }
                        },
                        onPresetSizeSelect = { preset ->
                            heightDp = preset.heightDp
                            when (target) {
                                is HomeResizeTarget.BuiltIn -> {
                                    onBuiltInWidgetSizeChange(target.type, preset)
                                    onBuiltInWidgetDimensionsChange(target.type, widthPct, preset.heightDp)
                                }
                                is HomeResizeTarget.Hosted -> {
                                    onHostedWidgetSizeChange(target.appWidgetId, preset)
                                    onHostedWidgetDimensionsChange(target.appWidgetId, widthPct, preset.heightDp)
                                }
                            }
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
private fun CameraHoleHubCard(
    batteryPercent: Int,
    isCharging: Boolean,
    dayRemainingText: String,
    dayRemainingPct: Int,
    filteredNotificationsCount: Int,
    primaryHabitTitle: String?,
    habitDoneToday: Boolean,
    visibility: CameraRingVisibility,
    onCycleVisibility: () -> Unit,
    onCheckInGoal: () -> Unit,
    onOpenBlockNow: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        modifier = modifier.width(292.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CAMERA HUB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = if (isCharging) "⚡ $batteryPercent%" else "BAT $batteryPercent%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "$dayRemainingPct% day remaining · $dayRemainingText",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = "Filtered notifications: $filteredNotificationsCount",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (primaryHabitTitle != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = primaryHabitTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Surface(
                        onClick = onCheckInGoal,
                        shape = CircleShape,
                        color = if (habitDoneToday) MaterialTheme.colorScheme.primary else Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    ) {
                        Text(
                            text = if (habitDoneToday) "DONE ✓" else "CHECK IN",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (habitDoneToday) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    onClick = onCycleVisibility,
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "Ring: ${visibility.label.substringBefore(" (")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Block",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenBlockNow)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                    Text(
                        text = "Close",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onClose)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeClockSection(
    clockStyle: ClockStyle,
    ringShape: ClockRingShape,
    clockDisplay: LauncherUtils.FormattedClock,
    fontScale: Float,
    singleRingFraction: Float,
    isCharging: Boolean,
    chargingStyle: ChargingAnimationStyle,
) {
    val ringColor = MaterialTheme.colorScheme.primary
    val textColor = MaterialTheme.colorScheme.onBackground
    val trackColor = MaterialTheme.colorScheme.outlineVariant

    val infiniteTransition = rememberInfiniteTransition(label = "charging_ring_anim")
    val animFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "charging_orbit_frac",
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

    val useFramedRing = clockStyle == ClockStyle.MINIMAL_RING ||
        clockStyle == ClockStyle.ARC_SECONDS

    if (useFramedRing) {
        val (boxW, boxH) = when (ringShape) {
            ClockRingShape.CIRCLE -> 222.dp to 222.dp
            ClockRingShape.HORIZONTAL_CAPSULE -> 266.dp to 124.dp
            ClockRingShape.SMOOTH_OVAL -> 256.dp to 156.dp
            ClockRingShape.WIDE_STADIUM -> 282.dp to 114.dp
        }
        Box(
            modifier = Modifier.size(width = boxW, height = boxH),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = 9.dp.toPx()
                val rect = Rect(
                    left = inset,
                    top = inset,
                    right = size.width - inset,
                    bottom = size.height - inset,
                )
                val closedPath = buildClosedClockwisePath(ringShape, rect)
                val androidPath = closedPath.asAndroidPath()
                val measure = PathMeasure(androidPath, false)
                val pathLen = measure.length

                // Breathing charging outer glow if BREATHING_GLOW active
                if (isCharging && chargingStyle == ChargingAnimationStyle.BREATHING_GLOW) {
                    drawPath(
                        path = closedPath,
                        color = ringColor.copy(alpha = 0.14f + pulseProgress * 0.34f),
                        style = Stroke(width = (5.0f + pulseProgress * 3.5f).dp.toPx(), cap = StrokeCap.Round),
                    )
                }

                // Subtle closed base track
                drawPath(
                    path = closedPath,
                    color = trackColor.copy(alpha = 0.34f),
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                )

                // Exact single continuous progress arc via PathMeasure (zero cutouts, zero overlaps)
                val clamped = singleRingFraction.coerceIn(0.015f, 1f)
                val segAndroid = android.graphics.Path()
                measure.getSegment(0f, pathLen * clamped, segAndroid, true)
                drawPath(
                    path = segAndroid.asComposePath(),
                    color = ringColor,
                    style = Stroke(width = 3.0.dp.toPx(), cap = StrokeCap.Round),
                )

                // Clean orbital dot without any extra partial overlapping rings
                if (isCharging && chargingStyle == ChargingAnimationStyle.CLEAN_ORBIT && pathLen > 1f) {
                    val pos = FloatArray(2)
                    measure.getPosTan(pathLen * animFraction, pos, null)
                    drawCircle(
                        color = ringColor.copy(alpha = 0.35f),
                        radius = 7.dp.toPx(),
                        center = Offset(pos[0], pos[1]),
                    )
                    drawCircle(
                        color = ringColor,
                        radius = 4.2.dp.toPx(),
                        center = Offset(pos[0], pos[1]),
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp),
            ) {
                val timeLabel = if (clockStyle == ClockStyle.ARC_SECONDS) {
                    "${clockDisplay.timeText}:${clockDisplay.secondsText}"
                } else {
                    clockDisplay.timeText
                }
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = (
                            when {
                                clockStyle == ClockStyle.ARC_SECONDS -> 32f
                                ringShape == ClockRingShape.WIDE_STADIUM || ringShape == ClockRingShape.HORIZONTAL_CAPSULE -> 36f
                                else -> 44f
                            } * fontScale
                        ).sp,
                        fontWeight = FontWeight.Light,
                    ),
                    color = textColor,
                )
                if (clockDisplay.periodText != null) {
                    Text(
                        text = clockDisplay.periodText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (clockDisplay.dateText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = clockDisplay.dateText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    } else {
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
                        color = textColor,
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
                            color = textColor,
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
                            color = textColor,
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
                        color = textColor,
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
                    end = Offset(size.width * singleRingFraction.coerceIn(0f, 1f), size.height / 2f),
                    strokeWidth = size.height,
                )
            }
        }
    }
}

/**
 * Builds a smooth closed clockwise Path starting at top-center (12 o'clock)
 * for all 4 closed clock ring shapes with ZERO cutouts.
 */
private fun buildClosedClockwisePath(
    shape: ClockRingShape,
    bounds: Rect,
): Path {
    val cx = bounds.center.x
    val w = bounds.width
    val h = bounds.height
    return when (shape) {
        ClockRingShape.CIRCLE -> {
            val r = minOf(w, h) / 2f
            val sq = Rect(cx - r, bounds.center.y - r, cx + r, bounds.center.y + r)
            Path().apply {
                addArc(sq, startAngleDegrees = -90f, sweepAngleDegrees = 359.9f)
            }
        }
        ClockRingShape.SMOOTH_OVAL -> {
            Path().apply {
                addArc(bounds, startAngleDegrees = -90f, sweepAngleDegrees = 359.9f)
            }
        }
        ClockRingShape.HORIZONTAL_CAPSULE,
        ClockRingShape.WIDE_STADIUM,
        -> {
            val r = (h / 2f).coerceAtMost(w / 2f)
            val leftCenter = bounds.left + r
            val rightCenter = bounds.right - r
            val top = bounds.top
            val bottom = bounds.bottom
            Path().apply {
                moveTo(cx, top)
                lineTo(rightCenter, top)
                arcTo(
                    rect = Rect(rightCenter - r, top, bounds.right, bottom),
                    startAngleDegrees = -90f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false,
                )
                lineTo(leftCenter, bottom)
                arcTo(
                    rect = Rect(bounds.left, top, leftCenter + r, bottom),
                    startAngleDegrees = 90f,
                    sweepAngleDegrees = 180f,
                    forceMoveTo = false,
                )
                lineTo(cx, top)
                close()
            }
        }
    }
}
