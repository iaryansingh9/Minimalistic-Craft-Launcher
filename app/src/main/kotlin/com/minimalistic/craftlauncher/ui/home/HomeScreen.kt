package com.minimalistic.craftlauncher.ui.home

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.ActiveMediaSnapshot
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.AppShortcutInfo
import com.minimalistic.craftlauncher.data.model.BuiltInWidgetType
import com.minimalistic.craftlauncher.data.model.ChargingAnimationStyle
import com.minimalistic.craftlauncher.data.model.ClockRingShape
import com.minimalistic.craftlauncher.data.model.ClockStyle
import com.minimalistic.craftlauncher.data.model.ClockWeightOption
import com.minimalistic.craftlauncher.data.model.DeviceContactMatch
import com.minimalistic.craftlauncher.data.model.DeviceFileMatch
import com.minimalistic.craftlauncher.data.model.FavoritesDisplayMode
import com.minimalistic.craftlauncher.data.model.HabitEntry
import com.minimalistic.craftlauncher.data.model.HomeRingMode
import com.minimalistic.craftlauncher.data.model.HomeSearchPlacement
import com.minimalistic.craftlauncher.data.model.IconPackMode
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.QuickButtonAction
import com.minimalistic.craftlauncher.data.model.SearchBarMode
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary
import com.minimalistic.craftlauncher.data.model.WidgetSize
import com.minimalistic.craftlauncher.service.WellbeingRuntimeState
import com.minimalistic.craftlauncher.ui.components.LauncherSearchBarRow
import com.minimalistic.craftlauncher.ui.components.UnifiedSearchExtrasSection
import com.minimalistic.craftlauncher.ui.theme.LocalLauncherGlass
import com.minimalistic.craftlauncher.ui.theme.resolveLauncherFontFamily
import com.minimalistic.craftlauncher.ui.widgets.CraftBuiltInWidgetCard
import com.minimalistic.craftlauncher.ui.widgets.HostedAndroidWidgetCard
import com.minimalistic.craftlauncher.ui.widgets.WidgetGoalDotMatrix
import com.minimalistic.craftlauncher.util.AppIconLoader
import com.minimalistic.craftlauncher.util.AppWidgetHostManager
import com.minimalistic.craftlauncher.util.LauncherUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val HOME_ALPHABET_LETTERS: List<String> =
    listOf("#") + ('A'..'Z').map { it.toString() }

private data class UpcomingCalendarEvent(
    val id: Long,
    val title: String,
    val startMs: Long,
)

internal enum class DetectedHomeSwipe {
    UP, DOWN, LEFT, RIGHT
}

internal fun classifyHomeSwipe(
    dx: Float,
    dy: Float,
    thresholdPx: Float,
    canSwipeUpVertically: Boolean,
    canSwipeDownVertically: Boolean,
): DetectedHomeSwipe? {
    val absDx = abs(dx)
    val absDy = abs(dy)
    return when {
        dy < -thresholdPx && absDy > absDx * 1.15f && canSwipeUpVertically -> DetectedHomeSwipe.UP
        dy > thresholdPx && absDy > absDx * 1.15f && canSwipeDownVertically -> DetectedHomeSwipe.DOWN
        dx < -thresholdPx && absDx > absDy * 1.15f -> DetectedHomeSwipe.LEFT
        dx > thresholdPx && absDx > absDy * 1.15f -> DetectedHomeSwipe.RIGHT
        else -> null
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    pinnedApps: List<AppInfo>,
    installedApps: List<AppInfo>,
    filteredApps: List<AppInfo>,
    preferences: LauncherPreferences,
    systemIs24Hour: Boolean,
    batteryPercent: Int,
    isCharging: Boolean,
    filteredNotificationsCount: Int,
    packageNotificationCounts: Map<String, Int>,
    activeMedia: ActiveMediaSnapshot,
    usageSummary: UsageAnalyticsSummary,
    widgetHostManager: AppWidgetHostManager,
    searchQuery: String,
    contactSearchResults: List<DeviceContactMatch>,
    fileSearchResults: List<DeviceFileMatch>,
    shortcutSearchResults: List<AppShortcutInfo>,
    hasContactsPermission: Boolean,
    hasFilesPermission: Boolean,
    hasAllFilesAccess: Boolean = hasFilesPermission,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onAskGeminiClick: (String?) -> Unit,
    onLaunchShortcut: (AppShortcutInfo) -> Unit,
    onOpenContact: (DeviceContactMatch) -> Unit,
    onOpenFile: (DeviceFileMatch) -> Unit,
    onWebSearch: (String) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestFilesPermission: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    onDialerClick: () -> Unit,
    onCameraClick: () -> Unit,
    onQuickButtonClick: () -> Unit,
    onOpenDrawerAtLetter: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onTogglePrimaryHabitToday: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenBlockNow: () -> Unit,
    onOpenNotificationFilter: () -> Unit,
    onBuiltInWidgetDimensionsChange: (BuiltInWidgetType, Float, Int) -> Unit,
    onHostedWidgetDimensionsChange: (Int, Float, Int) -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrevious: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    onDoubleTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            val millisToNextSecond = 1000L - (System.currentTimeMillis() % 1000L)
            delay(millisToNextSecond.coerceAtLeast(200L))
        }
    }

    val formattedClock = remember(
        now.hour,
        now.minute,
        now.second,
        preferences.clockFormat,
        systemIs24Hour,
        preferences.dateFormat,
    ) {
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
    var editingWidgetKey by remember { mutableStateOf<String?>(null) }
    val homeScrollState = rememberScrollState()
    val swipeThresholdPx = with(density) { 34.dp.toPx() }
    val cornerExclusionWidthPx = with(density) { 96.dp.toPx() }
    val cornerExclusionHeightPx = with(density) { 130.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(
                swipeThresholdPx,
                editingWidgetKey,
                preferences.phoneShortcutPackage,
                preferences.cameraShortcutPackage,
            ) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    if (editingWidgetKey != null) return@awaitEachGesture

                    val inBottomZone = down.position.y >= size.height - cornerExclusionHeightPx
                    val inPhoneCorner = preferences.phoneShortcutPackage != LauncherPreferences.SHORTCUT_DISABLED &&
                        inBottomZone && down.position.x <= cornerExclusionWidthPx
                    val inCameraCorner = preferences.cameraShortcutPackage != LauncherPreferences.SHORTCUT_DISABLED &&
                        inBottomZone && down.position.x >= size.width - cornerExclusionWidthPx
                    if (inPhoneCorner || inCameraCorner) return@awaitEachGesture

                    val pointerId = down.id
                    val startPos = down.position
                    val wasAtTopAtDown = homeScrollState.value == 0
                    val wasAtBottomAtDown = !homeScrollState.canScrollForward

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break

                        val dx = change.position.x - startPos.x
                        val dy = change.position.y - startPos.y
                        val canSwipeVertically = homeScrollState.maxValue == 0
                        val detectedSwipe = classifyHomeSwipe(
                            dx = dx,
                            dy = dy,
                            thresholdPx = swipeThresholdPx,
                            canSwipeUpVertically = canSwipeVertically || wasAtBottomAtDown,
                            canSwipeDownVertically = canSwipeVertically || wasAtTopAtDown,
                        )

                        if (detectedSwipe != null) {
                            event.changes.forEach { it.consume() }
                            editingWidgetKey = null
                            when (detectedSwipe) {
                                DetectedHomeSwipe.UP -> onSwipeUp()
                                DetectedHomeSwipe.DOWN -> onSwipeDown()
                                DetectedHomeSwipe.LEFT -> onSwipeLeft()
                                DetectedHomeSwipe.RIGHT -> onSwipeRight()
                            }
                            while (true) {
                                val tailEvent = awaitPointerEvent(PointerEventPass.Initial)
                                tailEvent.changes.forEach { it.consume() }
                                if (tailEvent.changes.none { it.pressed }) break
                            }
                            break
                        }
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { editingWidgetKey = null },
                    onDoubleTap = { onDoubleTap() },
                    onLongPress = { onOpenSettings() },
                )
            }
            .statusBarsPadding()
            .displayCutoutPadding()
            .navigationBarsPadding(),
    ) {
        val parentWidthPx = with(density) { maxWidth.toPx() }
        val parentHeightPx = with(density) { maxHeight.toPx() }
        val clockTopSpacerDp = with(density) {
            (preferences.clockOffsetYFraction.coerceIn(0f, 0.38f) * parentHeightPx).toDp()
        }
        val clockXOffsetPx = (preferences.clockOffsetXFraction.coerceIn(-0.22f, 0.22f) * parentWidthPx).roundToInt()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = 24.dp,
                    top = 28.dp,
                    end = 24.dp,
                    bottom = 18.dp,
                ),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Central Flow (Balanced Top Clock + Universal Charging, Search, Favorites, Widgets)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(homeScrollState, enabled = homeScrollState.maxValue > 0),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!preferences.clockHidden && clockTopSpacerDp > 0.dp) {
                    Spacer(modifier = Modifier.height(clockTopSpacerDp))
                }
                HomeClockAndChargingSection(
                    preferences = preferences,
                    clock = formattedClock,
                    batteryPercent = batteryPercent,
                    isCharging = isCharging,
                    primaryHabit = primaryHabit,
                    onClockClick = onClockClick,
                    onDateClick = onDateClick,
                    onToggleHabit = onTogglePrimaryHabitToday,
                    modifier = Modifier.offset { IntOffset(clockXOffsetPx, 0) },
                )

                // Home Search Bar BELOW CLOCK (No Settings gear icon on Home)
                if (preferences.searchBarMode != SearchBarMode.OFF &&
                    preferences.homeSearchPlacement == HomeSearchPlacement.BELOW_CLOCK
                ) {
                    LauncherSearchBarRow(
                        query = searchQuery,
                        mode = preferences.searchBarMode,
                        searchEngine = preferences.searchEngine,
                        placeholderText = "Search apps, PDFs, folders, contacts…",
                        onQueryChange = onSearchQueryChange,
                        onSubmitSearch = onSubmitSearch,
                        onVoiceSearchClick = onVoiceSearchClick,
                        onGeminiClick = { onAskGeminiClick(searchQuery.ifBlank { null }) },
                        onOpenSettings = null,
                    )
                }

                // Live Unified Search Results Inline Preview whenever user typed in Home Search
                if (searchQuery.isNotBlank() && preferences.searchBarMode == SearchBarMode.UNIFIED_SEARCH) {
                    HomeInlineSearchResultsCard(
                        query = searchQuery,
                        preferences = preferences,
                        filteredApps = filteredApps,
                        contactResults = contactSearchResults,
                        fileResults = fileSearchResults,
                        shortcutResults = shortcutSearchResults,
                        hasContactsPermission = hasContactsPermission,
                        hasFilesPermission = hasFilesPermission,
                        hasAllFilesAccess = hasAllFilesAccess,
                        onAppClick = onAppClick,
                        onLaunchShortcut = onLaunchShortcut,
                        onOpenContact = onOpenContact,
                        onOpenFile = onOpenFile,
                        onWebSearch = onWebSearch,
                        onAskGemini = { q -> onAskGeminiClick(q) },
                        onRequestContactsPermission = onRequestContactsPermission,
                        onRequestFilesPermission = onRequestFilesPermission,
                        onClear = { onSearchQueryChange("") },
                    )
                } else {
                    // Freely Placeable Favorites List
                    if (preferences.showHomeFavorites) {
                        val favOffsetX = (preferences.favoritesOffsetXFraction.coerceIn(-0.15f, 0.65f) * parentWidthPx).roundToInt()
                        val favOffsetY = (preferences.favoritesOffsetYFraction.coerceIn(-0.20f, 0.60f) * parentHeightPx).roundToInt()
                        Box(modifier = Modifier.offset { IntOffset(favOffsetX, favOffsetY) }) {
                            HomeFavoritesSection(
                                pinnedApps = pinnedApps,
                                preferences = preferences,
                                packageNotificationCounts = packageNotificationCounts,
                                onAppClick = onAppClick,
                                onAppLongPress = onAppLongPress,
                                onOpenDrawer = { onOpenDrawerAtLetter("") },
                            )
                        }
                    }

                    // Placed Home Widgets (only shown on Home if NOT moved exclusively to Swipe-Up Drawer)
                    if (preferences.showHomeWidgets &&
                        !preferences.widgetsInSwipeUpDrawerOnly &&
                        (preferences.enabledBuiltInWidgets.isNotEmpty() || preferences.hostedWidgets.isNotEmpty())
                    ) {
                        HomePlacedWidgetsSection(
                            preferences = preferences,
                            usageSummary = usageSummary,
                            widgetHostManager = widgetHostManager,
                            batteryPercent = batteryPercent,
                            editingWidgetKey = editingWidgetKey,
                            onRequestEditWidget = { key -> editingWidgetKey = key },
                            onFinishEditWidget = { editingWidgetKey = null },
                            onTogglePrimaryHabitToday = onTogglePrimaryHabitToday,
                            onOpenHabits = onOpenHabits,
                            onOpenBlockNow = onOpenBlockNow,
                            onBuiltInWidgetDimensionsChange = { type, w, h ->
                                editingWidgetKey = null
                                onBuiltInWidgetDimensionsChange(type, w, h)
                            },
                            onHostedWidgetDimensionsChange = { id, w, h ->
                                editingWidgetKey = null
                                onHostedWidgetDimensionsChange(id, w, h)
                            },
                        )
                    }
                }
            }

            // Bottom Bar: Invisible Circular Swipe Corner Triggers + Bottom Search/Quick Action
            HomeBottomControlsRow(
                preferences = preferences,
                searchQuery = searchQuery,
                onSearchQueryChange = onSearchQueryChange,
                onSubmitSearch = onSubmitSearch,
                onVoiceSearchClick = onVoiceSearchClick,
                onAskGeminiClick = { onAskGeminiClick(searchQuery.ifBlank { null }) },
                onDialerTrigger = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onDialerClick()
                },
                onCameraTrigger = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCameraClick()
                },
                onQuickButtonClick = onQuickButtonClick,
            )
        }
    }
}

@Composable
private fun HomeClockAndChargingSection(
    preferences: LauncherPreferences,
    clock: LauncherUtils.FormattedClock,
    batteryPercent: Int,
    isCharging: Boolean,
    primaryHabit: HabitEntry?,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    onToggleHabit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeCharging = isCharging && preferences.showChargingAnimation &&
        preferences.chargingAnimationStyle != ChargingAnimationStyle.NONE
    val animTransition = rememberInfiniteTransition(label = "universal_charging")
    val animPhase by if (activeCharging) {
        animTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "charge_phase",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }
    val pulseAlpha by if (activeCharging) {
        animTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_300, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "charge_pulse",
        )
    } else {
        remember { mutableFloatStateOf(0.85f) }
    }

    val scale = preferences.homeFontSizeMultiplier.coerceIn(0.8f, 1.45f)
    val clockFamily = resolveLauncherFontFamily(preferences.clockFontFamily ?: preferences.fontFamily)
    val clockWeight = when (preferences.clockWeight) {
        ClockWeightOption.LIGHT -> FontWeight.Light
        ClockWeightOption.NORMAL -> FontWeight.Normal
        ClockWeightOption.BOLD -> FontWeight.Bold
    }

    val activeFraction = remember(preferences.homeRingMode, batteryPercent, clock.dayRemainingFraction, primaryHabit) {
        when (preferences.homeRingMode) {
            HomeRingMode.BATTERY -> (batteryPercent / 100f).coerceIn(0.03f, 1f)
            HomeRingMode.DAY_REMAINING -> clock.dayRemainingFraction.coerceIn(0.03f, 1f)
            HomeRingMode.DAY_NIGHT_CYCLE -> {
                val mins = LocalDateTime.now().let { it.hour * 60 + it.minute }
                val halfFrac = if (mins in 360 until 1080) {
                    (1080 - mins) / 720f
                } else {
                    val nightElapsed = if (mins >= 1080) mins - 1080 else mins + 360
                    (720 - nightElapsed) / 720f
                }
                halfFrac.coerceIn(0.03f, 1f)
            }
            HomeRingMode.HABIT_GOAL -> (primaryHabit?.remainingFraction() ?: 0.5f).coerceIn(0.03f, 1f)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (preferences.clockHidden) {
            // Even when Clock is hidden, Universal Charging Animation still renders cleanly when charging!
            if (isCharging || preferences.showChargingAnimation) {
                UniversalChargingLineIndicator(
                    batteryPercent = batteryPercent,
                    isCharging = isCharging,
                    style = preferences.chargingAnimationStyle,
                    animPhase = animPhase,
                    pulseAlpha = pulseAlpha,
                )
            }
            if (clock.dateText.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = clock.dateText,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = clockFamily,
                        fontSize = (16f * scale).sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onDateClick)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        } else {
            val isRingClock = preferences.clockStyle == ClockStyle.MINIMAL_RING ||
                preferences.clockStyle == ClockStyle.ORBITAL_CHRONO

            if (isRingClock) {
                RingClockVisual(
                    clock = clock,
                    style = preferences.clockStyle,
                    ringShape = preferences.clockRingShape,
                    clockFamily = clockFamily,
                    clockWeight = clockWeight,
                    scale = scale,
                    progressFraction = activeFraction,
                    batteryPercent = batteryPercent,
                    isCharging = isCharging,
                    chargingStyle = preferences.chargingAnimationStyle,
                    showChargingAnim = preferences.showChargingAnimation,
                    animPhase = animPhase,
                    pulseAlpha = pulseAlpha,
                    onClockClick = onClockClick,
                    onDateClick = onDateClick,
                )
            } else {
                NonRingClockVisual(
                    clock = clock,
                    style = preferences.clockStyle,
                    clockFamily = clockFamily,
                    clockWeight = clockWeight,
                    scale = scale,
                    batteryPercent = batteryPercent,
                    isCharging = isCharging,
                    chargingStyle = preferences.chargingAnimationStyle,
                    showChargingAnim = preferences.showChargingAnimation,
                    animPhase = animPhase,
                    pulseAlpha = pulseAlpha,
                    onClockClick = onClockClick,
                    onDateClick = onDateClick,
                )
            }
        }

        // Optional Home Goal Dots
        if (preferences.showHomeGoalDots && primaryHabit != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleHabit)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "${primaryHabit.remainingDays()}d",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                WidgetGoalDotMatrix(
                    totalDays = primaryHabit.targetDays.coerceAtMost(90),
                    elapsedDays = primaryHabit.completedCount.coerceAtMost(primaryHabit.targetDays),
                    maxRows = 2,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun RingClockVisual(
    clock: LauncherUtils.FormattedClock,
    style: ClockStyle,
    ringShape: ClockRingShape,
    clockFamily: androidx.compose.ui.text.font.FontFamily,
    clockWeight: FontWeight,
    scale: Float,
    progressFraction: Float,
    batteryPercent: Int,
    isCharging: Boolean,
    chargingStyle: ChargingAnimationStyle,
    showChargingAnim: Boolean,
    animPhase: Float,
    pulseAlpha: Float,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val boxW = when (ringShape) {
        ClockRingShape.HORIZONTAL_CAPSULE -> 252.dp
        ClockRingShape.WIDE_STADIUM -> 264.dp
        ClockRingShape.SMOOTH_OVAL -> 214.dp
        ClockRingShape.CIRCLE -> 196.dp
    }
    val boxH = when (ringShape) {
        ClockRingShape.HORIZONTAL_CAPSULE -> 132.dp
        ClockRingShape.WIDE_STADIUM -> 146.dp
        ClockRingShape.SMOOTH_OVAL -> 172.dp
        ClockRingShape.CIRCLE -> 196.dp
    }

    Box(
        modifier = Modifier.size(width = boxW, height = boxH),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val pad = 10.dp.toPx()
            val strokePx = 2.4.dp.toPx()
            val path = buildClosedClockTrackPath(
                width = size.width,
                height = size.height,
                pad = pad,
                shape = ringShape,
            )
            // Outer subtle charging breathing halo if active
            if (isCharging && showChargingAnim && chargingStyle == ChargingAnimationStyle.BREATHING_GLOW) {
                drawPath(
                    path = path,
                    color = accent.copy(alpha = 0.28f * pulseAlpha),
                    style = Stroke(width = strokePx * 3.8f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            // Background track
            drawPath(
                path = path,
                color = trackColor.copy(alpha = 0.45f),
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )
            // Main progressive closed path segment
            val measure = android.graphics.PathMeasure(
                android.graphics.Path().apply {
                    val cornerR = when (ringShape) {
                        ClockRingShape.CIRCLE -> (minOf(size.width, size.height) - pad * 2f) / 2f
                        ClockRingShape.HORIZONTAL_CAPSULE -> (size.height - pad * 2f) / 2f
                        ClockRingShape.SMOOTH_OVAL -> (size.height - pad * 2f) * 0.44f
                        ClockRingShape.WIDE_STADIUM -> (size.height - pad * 2f) * 0.36f
                    }
                    addRoundRect(
                        android.graphics.RectF(pad, pad, size.width - pad, size.height - pad),
                        cornerR,
                        cornerR,
                        android.graphics.Path.Direction.CW,
                    )
                },
                true,
            )
            val totalLen = measure.length
            val activeLen = totalLen * progressFraction.coerceIn(0.03f, 1f)
            val subAndroidPath = android.graphics.Path()
            measure.getSegment(0f, activeLen, subAndroidPath, true)
            drawPath(
                path = subAndroidPath.asComposePath(),
                color = accent,
                style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            // Universal Charging Spark / Wave on the perimeter
            if (isCharging && showChargingAnim && chargingStyle != ChargingAnimationStyle.NONE) {
                val sparkPos = FloatArray(2)
                when (chargingStyle) {
                    ChargingAnimationStyle.CLEAN_ORBIT -> {
                        measure.getPosTan((animPhase * totalLen) % totalLen, sparkPos, null)
                        drawCircle(
                            color = Color.White,
                            radius = 5.dp.toPx(),
                            center = Offset(sparkPos[0], sparkPos[1]),
                        )
                    }
                    ChargingAnimationStyle.AURORA_WAVE -> {
                        val s1 = ((animPhase * totalLen) % totalLen)
                        val s2 = (((animPhase + 0.5f) * totalLen) % totalLen)
                        measure.getPosTan(s1, sparkPos, null)
                        drawCircle(color = accent, radius = 5.5.dp.toPx(), center = Offset(sparkPos[0], sparkPos[1]))
                        measure.getPosTan(s2, sparkPos, null)
                        drawCircle(color = Color.White.copy(alpha = 0.7f), radius = 3.5.dp.toPx(), center = Offset(sparkPos[0], sparkPos[1]))
                    }
                    ChargingAnimationStyle.KINETIC_RIBBON -> {
                        val startD = (animPhase * totalLen) % totalLen
                        val segLen = totalLen * 0.14f
                        val segAndroid = android.graphics.Path()
                        if (startD + segLen <= totalLen) {
                            measure.getSegment(startD, startD + segLen, segAndroid, true)
                        } else {
                            measure.getSegment(startD, totalLen, segAndroid, true)
                            measure.getSegment(0f, (startD + segLen) - totalLen, segAndroid, true)
                        }
                        drawPath(
                            path = segAndroid.asComposePath(),
                            color = Color.White,
                            style = Stroke(width = strokePx * 1.6f, cap = StrokeCap.Round),
                        )
                    }
                    else -> Unit
                }
            }

            if (style == ClockStyle.ORBITAL_CHRONO) {
                val secFrac = (clock.secondsText.toIntOrNull() ?: 0) / 60f
                val secPos = FloatArray(2)
                measure.getPosTan((secFrac * totalLen) % totalLen, secPos, null)
                drawCircle(
                    color = accent,
                    radius = 4.5.dp.toPx(),
                    center = Offset(secPos[0], secPos[1]),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 18.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onClockClick)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = clock.timeText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = clockFamily,
                        fontWeight = clockWeight,
                        fontSize = (38f * scale).sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                )
                if (clock.periodText != null) {
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = clock.periodText,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = clockFamily,
                            fontSize = (12f * scale).sp,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 5.dp),
                    )
                }
            }
            if (clock.dateText.isNotEmpty()) {
                Text(
                    text = clock.dateText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = clockFamily,
                        fontSize = (12.5f * scale).sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDateClick)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            if (isCharging) {
                Text(
                    text = "⚡ $batteryPercent%",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                )
            }
        }
    }
}

@Composable
private fun NonRingClockVisual(
    clock: LauncherUtils.FormattedClock,
    style: ClockStyle,
    clockFamily: androidx.compose.ui.text.font.FontFamily,
    clockWeight: FontWeight,
    scale: Float,
    batteryPercent: Int,
    isCharging: Boolean,
    chargingStyle: ChargingAnimationStyle,
    showChargingAnim: Boolean,
    animPhase: Float,
    pulseAlpha: Float,
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
) {
    val onBg = MaterialTheme.colorScheme.onBackground
    val subText = MaterialTheme.colorScheme.onSurfaceVariant
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when (style) {
            ClockStyle.OUTLINE_BOLD -> {
                // Inspired by OpenLauncher's crisp white hollow outline digits + solid date & battery %
                Text(
                    text = clock.timeText,
                    style = TextStyle(
                        fontFamily = clockFamily,
                        fontWeight = clockWeight,
                        fontSize = (72f * scale).sp,
                        letterSpacing = 1.5.sp,
                        fontFeatureSettings = "tnum",
                        drawStyle = Stroke(
                            width = 3.4f,
                            join = StrokeJoin.Round,
                            cap = StrokeCap.Round,
                        ),
                    ),
                    color = onBg,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onClockClick)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onDateClick)
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                ) {
                    if (clock.dateText.isNotEmpty()) {
                        Text(
                            text = clock.dateText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = clockFamily,
                                fontSize = (15f * scale).sp,
                            ),
                            color = onBg,
                        )
                    }
                    Text(
                        text = "${batteryPercent}%",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = clockFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (isCharging) primary else subText,
                    )
                }
            }

            ClockStyle.DUAL_SPLIT_MATRIX -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onClockClick)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = clock.hoursText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = clockFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (60f * scale).sp,
                        ),
                        color = onBg,
                    )
                    Text(
                        text = ":",
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = clockFamily,
                            fontSize = (50f * scale).sp,
                        ),
                        color = primary,
                    )
                    Text(
                        text = clock.minutesText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = clockFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = (60f * scale).sp,
                        ),
                        color = onBg.copy(alpha = 0.84f),
                    )
                }
                if (clock.dateText.isNotEmpty()) {
                    Text(
                        text = clock.dateText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = clockFamily),
                        color = subText,
                        modifier = Modifier.clickable(onClick = onDateClick),
                    )
                }
            }

            ClockStyle.VERTICAL_CAPSULE_MOD, ClockStyle.PILL_DIGITAL -> {
                val isMod = style == ClockStyle.VERTICAL_CAPSULE_MOD
                Surface(
                    onClick = onClockClick,
                    shape = if (isMod) RoundedCornerShape(26.dp) else CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 30.dp, vertical = 16.dp),
                    ) {
                        Text(
                            text = clock.timeText,
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontFamily = clockFamily,
                                fontWeight = clockWeight,
                                fontSize = (48f * scale).sp,
                            ),
                            color = onBg,
                        )
                        if (clock.dateText.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = clock.dateText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = clockFamily),
                                color = subText,
                                modifier = Modifier.clickable(onClick = onDateClick),
                            )
                        }
                    }
                }
            }

            ClockStyle.STACKED_BOLD -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onClockClick)
                        .padding(horizontal = 12.dp),
                ) {
                    Text(
                        text = clock.hoursText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = clockFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (62f * scale).sp,
                            lineHeight = (58f * scale).sp,
                        ),
                        color = onBg,
                    )
                    Text(
                        text = clock.minutesText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = clockFamily,
                            fontWeight = clockWeight,
                            fontSize = (62f * scale).sp,
                            lineHeight = (58f * scale).sp,
                        ),
                        color = primary,
                    )
                    if (clock.dateText.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = clock.dateText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = clockFamily),
                            color = subText,
                            modifier = Modifier.clickable(onClick = onDateClick),
                        )
                    }
                }
            }

            ClockStyle.EDITORIAL_SPLIT -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Text(
                        text = clock.timeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = clockFamily,
                            fontWeight = clockWeight,
                            fontSize = (50f * scale).sp,
                        ),
                        color = onBg,
                        modifier = Modifier.clickable(onClick = onClockClick),
                    )
                    Column(horizontalAlignment = Alignment.End) {
                        if (clock.dateText.isNotEmpty()) {
                            Text(
                                text = clock.dateText,
                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = clockFamily),
                                color = subText,
                                modifier = Modifier.clickable(onClick = onDateClick),
                            )
                        }
                        Text(
                            text = "$batteryPercent%",
                            style = MaterialTheme.typography.labelLarge,
                            color = primary,
                        )
                    }
                }
            }

            ClockStyle.ARC_SECONDS, ClockStyle.PURE_TEXT, ClockStyle.MINIMAL_RING, ClockStyle.ORBITAL_CHRONO -> {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onClockClick)
                        .padding(horizontal = 8.dp),
                ) {
                    Text(
                        text = clock.timeText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = clockFamily,
                            fontWeight = clockWeight,
                            fontSize = (60f * scale).sp,
                        ),
                        color = onBg,
                    )
                    if (style == ClockStyle.ARC_SECONDS) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = clock.secondsText,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = clockFamily),
                            color = primary,
                            modifier = Modifier.padding(bottom = 8.dp),
                        )
                    }
                }
                if (clock.dateText.isNotEmpty()) {
                    Text(
                        text = clock.dateText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = clockFamily),
                        color = subText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onDateClick)
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }

        // Universal Charging Indicator integrated underneath EVERY non-ring clock!
        if (isCharging && showChargingAnim) {
            Spacer(modifier = Modifier.height(6.dp))
            UniversalChargingLineIndicator(
                batteryPercent = batteryPercent,
                isCharging = true,
                style = chargingStyle,
                animPhase = animPhase,
                pulseAlpha = pulseAlpha,
            )
        }
    }
}

@Composable
private fun UniversalChargingLineIndicator(
    batteryPercent: Int,
    isCharging: Boolean,
    style: ChargingAnimationStyle,
    animPhase: Float,
    pulseAlpha: Float,
) {
    val accent = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.outlineVariant
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.width(210.dp),
    ) {
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(6.dp),
        ) {
            val cy = size.height / 2f
            val fillW = size.width * (batteryPercent / 100f).coerceIn(0.06f, 1f)
            drawRoundRect(
                color = track.copy(alpha = 0.45f),
                topLeft = Offset(0f, cy - 1.5.dp.toPx()),
                size = Size(size.width, 3.dp.toPx()),
                cornerRadius = CornerRadius(99f, 99f),
            )
            if (isCharging && style == ChargingAnimationStyle.BREATHING_GLOW) {
                drawRoundRect(
                    color = accent.copy(alpha = 0.35f * pulseAlpha),
                    topLeft = Offset(0f, cy - 3.dp.toPx()),
                    size = Size(fillW, 6.dp.toPx()),
                    cornerRadius = CornerRadius(99f, 99f),
                )
            }
            drawRoundRect(
                color = accent,
                topLeft = Offset(0f, cy - 1.5.dp.toPx()),
                size = Size(fillW, 3.dp.toPx()),
                cornerRadius = CornerRadius(99f, 99f),
            )
            if (isCharging && style != ChargingAnimationStyle.NONE) {
                when (style) {
                    ChargingAnimationStyle.CLEAN_ORBIT -> {
                        val cx = size.width * animPhase
                        drawCircle(color = Color.White, radius = 3.2.dp.toPx(), center = Offset(cx, cy))
                    }
                    ChargingAnimationStyle.AURORA_WAVE -> {
                        val x1 = size.width * animPhase
                        val x2 = size.width * ((animPhase + 0.5f) % 1f)
                        drawCircle(color = Color.White, radius = 3.dp.toPx(), center = Offset(x1, cy))
                        drawCircle(color = accent, radius = 2.6.dp.toPx(), center = Offset(x2, cy))
                    }
                    ChargingAnimationStyle.KINETIC_RIBBON -> {
                        val beamStart = size.width * animPhase
                        val beamW = size.width * 0.22f
                        drawRoundRect(
                            color = Color.White,
                            topLeft = Offset(beamStart, cy - 1.8.dp.toPx()),
                            size = Size(minOf(beamW, size.width - beamStart), 3.6.dp.toPx()),
                            cornerRadius = CornerRadius(99f, 99f),
                        )
                    }
                    else -> Unit
                }
            }
        }
        Text(
            text = if (isCharging) "⚡ $batteryPercent%" else "$batteryPercent%",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = accent,
        )
    }
}

private fun buildClosedClockTrackPath(
    width: Float,
    height: Float,
    pad: Float,
    shape: ClockRingShape,
): Path {
    val androidPath = android.graphics.Path()
    val cornerR = when (shape) {
        ClockRingShape.CIRCLE -> (minOf(width, height) - pad * 2f) / 2f
        ClockRingShape.HORIZONTAL_CAPSULE -> (height - pad * 2f) / 2f
        ClockRingShape.SMOOTH_OVAL -> (height - pad * 2f) * 0.44f
        ClockRingShape.WIDE_STADIUM -> (height - pad * 2f) * 0.36f
    }
    androidPath.addRoundRect(
        android.graphics.RectF(pad, pad, width - pad, height - pad),
        cornerR,
        cornerR,
        android.graphics.Path.Direction.CW,
    )
    return androidPath.asComposePath()
}

@Composable
private fun HomeInlineSearchResultsCard(
    query: String,
    preferences: LauncherPreferences,
    filteredApps: List<AppInfo>,
    contactResults: List<DeviceContactMatch>,
    fileResults: List<DeviceFileMatch>,
    shortcutResults: List<AppShortcutInfo>,
    hasContactsPermission: Boolean,
    hasFilesPermission: Boolean,
    hasAllFilesAccess: Boolean = hasFilesPermission,
    onAppClick: (AppInfo) -> Unit,
    onLaunchShortcut: (AppShortcutInfo) -> Unit,
    onOpenContact: (DeviceContactMatch) -> Unit,
    onOpenFile: (DeviceFileMatch) -> Unit,
    onWebSearch: (String) -> Unit,
    onAskGemini: (String) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestFilesPermission: () -> Unit,
    onClear: () -> Unit,
) {
    val glass = LocalLauncherGlass.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (glass.isFrostedGlass) {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "APPS (${filteredApps.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "CLOSE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onClear)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
            filteredApps.take(5).forEach { app ->
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onAppClick(app) }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                )
            }
            UnifiedSearchExtrasSection(
                query = query,
                searchEngine = preferences.searchEngine,
                shortcuts = shortcutResults,
                contacts = contactResults,
                files = fileResults,
                webSearchEnabled = preferences.searchWebEnabled,
                contactsSearchEnabled = preferences.searchContactsEnabled,
                filesSearchEnabled = preferences.searchFilesEnabled,
                hasContactsPermission = hasContactsPermission,
                hasFilesPermission = hasFilesPermission,
                hasAllFilesAccess = hasAllFilesAccess,
                onLaunchShortcut = onLaunchShortcut,
                onOpenContact = onOpenContact,
                onOpenFile = onOpenFile,
                onWebSearch = onWebSearch,
                onAskGemini = onAskGemini,
                onRequestContactsPermission = onRequestContactsPermission,
                onRequestFilesPermission = onRequestFilesPermission,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeFavoritesSection(
    pinnedApps: List<AppInfo>,
    preferences: LauncherPreferences,
    packageNotificationCounts: Map<String, Int>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    onOpenDrawer: () -> Unit,
) {
    val context = LocalContext.current
    val strokeArgb = MaterialTheme.colorScheme.onBackground.toArgb()
    val scale = preferences.homeFontSizeMultiplier.coerceIn(0.8f, 1.45f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (pinnedApps.isEmpty()) {
            Text(
                text = "Swipe or tap to pin favorites",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = (16f * scale).sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onOpenDrawer)
                    .padding(vertical = 6.dp),
            )
        } else if (preferences.favoritesDisplayMode == FavoritesDisplayMode.PILL_CHIPS) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pinnedApps.forEach { app ->
                    val badgeCount = if (preferences.showNotificationBadges && preferences.showBadgesOnFavorites) {
                        packageNotificationCounts[app.packageName] ?: 0
                    } else {
                        0
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.combinedClickable(
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongPress(app) },
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge.copy(fontSize = (15f * scale).sp),
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (badgeCount > 0) {
                                NotificationCountBadge(count = badgeCount)
                            }
                        }
                    }
                }
            }
        } else {
            pinnedApps.forEach { app ->
                val badgeCount = if (preferences.showNotificationBadges && preferences.showBadgesOnFavorites) {
                    packageNotificationCounts[app.packageName] ?: 0
                } else {
                    0
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongPress(app) },
                        )
                        .padding(vertical = 4.dp, horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (preferences.favoritesDisplayMode == FavoritesDisplayMode.ICON_AND_TEXT) {
                        val iconOverride = preferences.customAppIconOverrides[app.packageName]
                            ?: com.minimalistic.craftlauncher.data.model.AppIconOverride.FOLLOW_PACK
                        val iconMode = if (preferences.iconPackMode == IconPackMode.SYSTEM_DEFAULT && !preferences.forceOutlineIcons) {
                            IconPackMode.OUTLINE_BUILTIN
                        } else {
                            preferences.iconPackMode
                        }
                        val iconBitmap by produceState<ImageBitmap?>(
                            initialValue = null,
                            app.packageName,
                            iconMode,
                            preferences.forceOutlineIcons,
                            iconOverride,
                            strokeArgb,
                        ) {
                            value = AppIconLoader.loadIcon(
                                context = context,
                                packageName = app.packageName,
                                iconPackMode = iconMode,
                                forceOutlineAll = preferences.forceOutlineIcons,
                                appOverride = iconOverride,
                                strokeArgb = strokeArgb,
                            )
                        }
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap!!,
                                contentDescription = app.label,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Normal,
                            fontSize = (22f * scale).sp,
                            lineHeight = (27f * scale).sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (badgeCount > 0) {
                        NotificationCountBadge(count = badgeCount)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationCountBadge(count: Int) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
    ) {
        Text(
            text = if (count > 99) "99+" else count.toString(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun HomePlacedWidgetsSection(
    preferences: LauncherPreferences,
    usageSummary: UsageAnalyticsSummary,
    widgetHostManager: AppWidgetHostManager,
    batteryPercent: Int,
    editingWidgetKey: String?,
    onRequestEditWidget: (String) -> Unit,
    onFinishEditWidget: () -> Unit,
    onTogglePrimaryHabitToday: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenBlockNow: () -> Unit,
    onBuiltInWidgetDimensionsChange: (BuiltInWidgetType, Float, Int) -> Unit,
    onHostedWidgetDimensionsChange: (Int, Float, Int) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (editingWidgetKey != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Drag corner handle to resize widget",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "DONE",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onFinishEditWidget)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }

        val carouselModifier = if (preferences.showWidgetCarouselOnHome) {
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
        } else {
            Modifier.fillMaxWidth()
        }

        val itemWidthModifier = if (preferences.showWidgetCarouselOnHome) {
            Modifier.width(304.dp)
        } else {
            Modifier.fillMaxWidth()
        }

        if (preferences.showWidgetCarouselOnHome) {
            Row(
                modifier = carouselModifier,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                preferences.enabledBuiltInWidgets.forEach { type ->
                    val key = "builtin_${type.name}"
                    val isEditing = editingWidgetKey == key
                    val defHeight = (preferences.builtInWidgetSizes[type] ?: WidgetSize.MEDIUM).heightDp
                    Box(modifier = itemWidthModifier) {
                        CraftBuiltInWidgetCard(
                            type = type,
                            preferences = preferences,
                            usageSummary = usageSummary,
                            batteryPercent = batteryPercent,
                            size = preferences.builtInWidgetSizes[type] ?: WidgetSize.MEDIUM,
                            widthPercent = preferences.builtInWidgetWidths[type] ?: 1.0f,
                            customHeightDp = preferences.builtInWidgetHeights[type] ?: defHeight,
                            showDragResizeHandle = isEditing,
                            onDimensionsDragCommit = { w, h -> onBuiltInWidgetDimensionsChange(type, w, h) },
                            onLongPressResize = { onRequestEditWidget(key) },
                            onTogglePrimaryHabitToday = onTogglePrimaryHabitToday,
                            onOpenHabits = onOpenHabits,
                            onOpenBlockNow = onOpenBlockNow,
                        )
                    }
                }
                preferences.hostedWidgets.forEach { record ->
                    val key = "hosted_${record.appWidgetId}"
                    val isEditing = editingWidgetKey == key
                    Box(modifier = itemWidthModifier) {
                        HostedAndroidWidgetCard(
                            record = record,
                            widgetHostManager = widgetHostManager,
                            monochromeMode = preferences.monochromeMode,
                            showDragResizeHandle = isEditing,
                            onDimensionsChange = { w, h -> onHostedWidgetDimensionsChange(record.appWidgetId, w, h) },
                            onLongPressResize = { onRequestEditWidget(key) },
                        )
                    }
                }
            }
        } else {
            preferences.enabledBuiltInWidgets.forEach { type ->
                val key = "builtin_${type.name}"
                val isEditing = editingWidgetKey == key
                val defHeight = (preferences.builtInWidgetSizes[type] ?: WidgetSize.MEDIUM).heightDp
                CraftBuiltInWidgetCard(
                    type = type,
                    preferences = preferences,
                    usageSummary = usageSummary,
                    batteryPercent = batteryPercent,
                    size = preferences.builtInWidgetSizes[type] ?: WidgetSize.MEDIUM,
                    widthPercent = preferences.builtInWidgetWidths[type] ?: 1.0f,
                    customHeightDp = preferences.builtInWidgetHeights[type] ?: defHeight,
                    showDragResizeHandle = isEditing,
                    onDimensionsDragCommit = { w, h -> onBuiltInWidgetDimensionsChange(type, w, h) },
                    onLongPressResize = { onRequestEditWidget(key) },
                    onTogglePrimaryHabitToday = onTogglePrimaryHabitToday,
                    onOpenHabits = onOpenHabits,
                    onOpenBlockNow = onOpenBlockNow,
                )
            }
            preferences.hostedWidgets.forEach { record ->
                val key = "hosted_${record.appWidgetId}"
                val isEditing = editingWidgetKey == key
                HostedAndroidWidgetCard(
                    record = record,
                    widgetHostManager = widgetHostManager,
                    monochromeMode = preferences.monochromeMode,
                    showDragResizeHandle = isEditing,
                    onDimensionsChange = { w, h -> onHostedWidgetDimensionsChange(record.appWidgetId, w, h) },
                    onLongPressResize = { onRequestEditWidget(key) },
                )
            }
        }
    }
}

@Composable
private fun HomeBottomControlsRow(
    preferences: LauncherPreferences,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onAskGeminiClick: () -> Unit,
    onDialerTrigger: () -> Unit,
    onCameraTrigger: () -> Unit,
    onQuickButtonClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (preferences.phoneShortcutPackage != LauncherPreferences.SHORTCUT_DISABLED) {
            InvisibleCircularSwipeTrigger(
                iconRes = R.drawable.ic_phone,
                contentDescription = "Swipe Phone icon in any direction to dial",
                onTrigger = onDialerTrigger,
            )
        } else {
            Spacer(modifier = Modifier.size(64.dp))
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (preferences.searchBarMode != SearchBarMode.OFF &&
                preferences.homeSearchPlacement == HomeSearchPlacement.BOTTOM_REPLACE_APPS
            ) {
                LauncherSearchBarRow(
                    query = searchQuery,
                    mode = preferences.searchBarMode,
                    searchEngine = preferences.searchEngine,
                    placeholderText = "Search…",
                    onQueryChange = onSearchQueryChange,
                    onSubmitSearch = onSubmitSearch,
                    onVoiceSearchClick = onVoiceSearchClick,
                    onGeminiClick = onAskGeminiClick,
                    onOpenSettings = null,
                )
            } else if (preferences.quickButtonAction != QuickButtonAction.NONE) {
                val quickLabel = when (preferences.quickButtonAction) {
                    QuickButtonAction.DRAWER -> if (preferences.showDockLabels) "Apps" else "•••"
                    QuickButtonAction.WIDGETS_DRAWER -> "Widgets"
                    QuickButtonAction.VOICE_SEARCH -> "Voice"
                    QuickButtonAction.ASK_GEMINI -> "Gemini"
                    QuickButtonAction.NOTIFICATIONS -> "Alerts"
                    QuickButtonAction.NONE -> ""
                }
                Surface(
                    onClick = onQuickButtonClick,
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = quickLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    )
                }
            }
        }

        if (preferences.cameraShortcutPackage != LauncherPreferences.SHORTCUT_DISABLED) {
            InvisibleCircularSwipeTrigger(
                iconRes = R.drawable.ic_camera,
                contentDescription = "Swipe Camera icon in any direction to open Camera",
                onTrigger = onCameraTrigger,
            )
        } else {
            Spacer(modifier = Modifier.size(64.dp))
        }
    }
}

/**
 * Invisible Circular Swipe Zone (~68dp circular hotspot around the corner icon):
 * Swiping in ANY radial direction past ~22dp triggers the shortcut cleanly without accidental taps.
 */
@Composable
private fun InvisibleCircularSwipeTrigger(
    iconRes: Int,
    contentDescription: String,
    onTrigger: () -> Unit,
) {
    val density = LocalDensity.current
    val triggerRadiusPx = with(density) { 22.dp.toPx() }
    var triggered by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .pointerInput(triggerRadiusPx) {
                var dx = 0f
                var dy = 0f
                detectDragGestures(
                    onDragStart = {
                        dx = 0f
                        dy = 0f
                        triggered = false
                    },
                    onDragEnd = { triggered = false },
                    onDragCancel = { triggered = false },
                ) { change, dragAmount ->
                    change.consume()
                    dx += dragAmount.x
                    dy += dragAmount.y
                    if (!triggered && hypot(dx, dy) >= triggerRadiusPx) {
                        triggered = true
                        onTrigger()
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
            modifier = Modifier.size(23.dp),
        )
    }
}

