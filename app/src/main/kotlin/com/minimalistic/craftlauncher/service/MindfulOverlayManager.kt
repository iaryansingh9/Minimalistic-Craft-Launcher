package com.minimalistic.craftlauncher.service

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.minimalistic.craftlauncher.data.model.CameraRingVisibility
import com.minimalistic.craftlauncher.data.model.FloatingBarStyle
import com.minimalistic.craftlauncher.data.model.TimeOverAction
import com.minimalistic.craftlauncher.util.LauncherUtils

/**
 * Pure local WindowManager overlay presenter for:
 * - Selected-apps-only Floating In-App Progress Bar (4 non-cutout variants + reverse corner timer)
 * - Circular Camera-Hole Ring & tap-to-expand Camera Hub (Always / Auto-Hide / Hidden)
 * - Mindful Launch Delay dialog, Blocked App "Ouch!" intercept, Time-Over & Heavy-Usage warnings
 * - Short Videos blocked pill banners
 */
class MindfulOverlayManager(
    private val context: Context,
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var modalView: View? = null
    private var progressOverlayView: View? = null
    private var progressCountdownView: TextView? = null
    private var progressClipDrawable: ClipDrawable? = null
    private var currentBarStyle: FloatingBarStyle? = null
    private var currentBarAccentArgb: Int = Color.WHITE
    private var currentBarPureBlack: Boolean = false
    private var horizonFillView: View? = null
    private var horizonContainerWidthPx: Int = 0
    private var segmentedViews: List<View> = emptyList()

    private var cameraRingView: View? = null
    private var cameraHubView: View? = null
    private var cameraHubExpanded: Boolean = false
    private var lastCameraState: CameraRingSnapshot? = null
    private var cameraAutoHideRunnable: Runnable? = null
    private var cameraHubCollapseRunnable: Runnable? = null
    private var cameraHubTickRunnable: Runnable? = null
    private var hubMusicTv: TextView? = null
    private var hubTimerTv: TextView? = null
    private var hubAlarmTv: TextView? = null
    private var hubStopwatchTv: TextView? = null
    private var hubFooterTv: TextView? = null

    private var toastBannerView: View? = null
    private var countdownRunnable: Runnable? = null
    private var delayTimer: android.os.CountDownTimer? = null

    @Volatile
    private var isDelayOverlayVisible: Boolean = false

    @Volatile
    private var activeDelayPackage: String? = null

    fun isDelayOverlayShowing(): Boolean =
        isDelayOverlayVisible && modalView?.isAttachedToWindow == true

    private data class CameraRingSnapshot(
        val visibility: CameraRingVisibility,
        val accentArgb: Int,
        val isPureBlack: Boolean,
        val activeLabel: String?,
        val remainingText: String?,
        val progressFraction: Float,
        val batteryPercent: Int,
        val filteredNotificationsCount: Int,
        val offsetXDp: Int,
        val offsetYDp: Int,
        val scale: Float,
        val mediaSummary: String?,
        val unifiedNotice: String?,
    )

    fun canShowOverlay(): Boolean = Settings.canDrawOverlays(context)

    fun showMindfulDelayDialog(
        appLabel: String,
        delaySeconds: Int,
        onComplete: () -> Unit,
        onClose: () -> Unit,
        packageName: String = appLabel,
    ) {
        if (!canShowOverlay()) return
        mainHandler.post {
            if (isDelayOverlayVisible &&
                modalView?.isAttachedToWindow == true &&
                activeDelayPackage == packageName
            ) {
                return@post
            }
            dismissModalImmediate()
            isDelayOverlayVisible = true
            activeDelayPackage = packageName

            val root = FrameLayout(context).apply {
                setBackgroundColor(Color.argb(225, 0, 0, 0))
            }

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(28), dp(28), dp(28), dp(24))
                background = GradientDrawable().apply {
                    setColor(Color.BLACK)
                    cornerRadius = dp(24).toFloat()
                    setStroke(dp(1), Color.WHITE)
                }
            }

            val title = TextView(context).apply {
                text = appLabel
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            }

            val subtitle = TextView(context).apply {
                text = "Are you sure you want to open $appLabel?"
                setTextColor(Color.parseColor("#CFCFCF"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(22))
            }

            val spinner = ProgressBar(context).apply {
                isIndeterminate = true
                indeterminateTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
            }

            val timerLabel = TextView(context).apply {
                text = "${delaySeconds}s"
                setTextColor(Color.parseColor("#A8A8A8"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(24))
            }

            val closeBtn = createOutlinedPillButton("CLOSE") {
                dismissModalImmediate()
                onClose()
            }

            card.addView(title)
            card.addView(subtitle)
            card.addView(spinner, LinearLayout.LayoutParams(dp(48), dp(48)))
            card.addView(timerLabel)
            card.addView(closeBtn)

            val cardParams = FrameLayout.LayoutParams(
                dp(310),
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.CENTER,
            )
            root.addView(card, cardParams)

            addModalView(root)

            delayTimer?.cancel()
            val totalSeconds = delaySeconds.coerceAtLeast(1)
            timerLabel.text = "${totalSeconds}s"
            val timer = object : android.os.CountDownTimer(totalSeconds * 1_000L, 1_000L) {
                override fun onTick(millisUntilFinished: Long) {
                    if (modalView == null || !isDelayOverlayVisible) {
                        cancel()
                        return
                    }
                    val secsLeft = ((millisUntilFinished + 500L) / 1_000L).toInt().coerceAtLeast(1)
                    timerLabel.text = "${secsLeft}s"
                }

                override fun onFinish() {
                    delayTimer = null
                    if (modalView == null || !isDelayOverlayVisible) return
                    timerLabel.text = "0s"
                    dismissModalImmediate()
                    onComplete()
                }
            }
            delayTimer = timer
            timer.start()
        }
    }

    fun showBlockedIntercept(
        appLabel: String,
        blockedUntilText: String,
        onClose: () -> Unit,
    ) {
        if (!canShowOverlay()) return
        mainHandler.post {
            dismissModalImmediate()

            val root = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setBackgroundColor(Color.BLACK)
                setPadding(dp(32), dp(48), dp(32), dp(48))
            }

            val title = TextView(context).apply {
                text = "Ouch!"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 36f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            }

            val body = TextView(context).apply {
                text = "You have blocked $appLabel, remember? It was most likely for a good reason, so hold on. Your digital detox is in progress."
                setTextColor(Color.parseColor("#CFCFCF"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                gravity = Gravity.CENTER
                setPadding(0, dp(16), 0, dp(32))
            }

            val closeBtn = createOutlinedPillButton("CLOSE") {
                dismissModalImmediate()
                onClose()
            }

            val footer = TextView(context).apply {
                text = "Blocked until $blockedUntilText."
                setTextColor(Color.parseColor("#888888"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                gravity = Gravity.CENTER
                setPadding(0, dp(28), 0, 0)
            }

            root.addView(title)
            root.addView(body)
            root.addView(closeBtn)
            root.addView(footer)

            addModalView(root)
        }
    }

    fun showHeavyUsageWarning(
        appLabel: String,
        dailyMinutes: Int,
        onCloseApp: () -> Unit,
        onDismiss: () -> Unit,
    ) {
        if (!canShowOverlay()) return
        mainHandler.post {
            dismissModalImmediate()

            val root = FrameLayout(context).apply {
                setBackgroundColor(Color.argb(230, 0, 0, 0))
            }

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(26), dp(26), dp(26), dp(22))
                background = GradientDrawable().apply {
                    setColor(Color.BLACK)
                    cornerRadius = dp(24).toFloat()
                    setStroke(dp(1), Color.WHITE)
                }
            }

            val title = TextView(context).apply {
                text = "Too much time today"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            }

            val body = TextView(context).apply {
                text = "You have used $appLabel heavily today (${dailyMinutes}m). You've spent way too much time here — close it now!"
                setTextColor(Color.parseColor("#CFCFCF"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(22))
            }

            val closeBtn = createOutlinedPillButton("CLOSE $appLabel".uppercase()) {
                dismissModalImmediate()
                onCloseApp()
            }

            val continueTv = TextView(context).apply {
                text = "Dismiss warning"
                setTextColor(Color.parseColor("#888888"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                gravity = Gravity.CENTER
                setPadding(dp(16), dp(14), dp(16), dp(4))
                setOnClickListener {
                    dismissModalImmediate()
                    onDismiss()
                }
            }

            card.addView(title)
            card.addView(body)
            card.addView(closeBtn)
            card.addView(continueTv)

            root.addView(
                card,
                FrameLayout.LayoutParams(
                    dp(310),
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER,
                ),
            )
            addModalView(root)
        }
    }

    fun showTimeOverReminder(
        appLabel: String,
        action: TimeOverAction,
        exitBlockMinutes: Int,
        onExtend: () -> Unit,
        onExitAndBlock: () -> Unit,
        onOnlyRemind: () -> Unit,
    ) {
        if (!canShowOverlay()) return
        mainHandler.post {
            dismissModalImmediate()

            val root = FrameLayout(context).apply {
                setBackgroundColor(Color.argb(225, 0, 0, 0))
            }

            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(dp(26), dp(26), dp(26), dp(22))
                background = GradientDrawable().apply {
                    setColor(Color.BLACK)
                    cornerRadius = dp(24).toFloat()
                    setStroke(dp(1), Color.WHITE)
                }
            }

            val title = TextView(context).apply {
                text = "Time's up on $appLabel"
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
            }

            val msg = TextView(context).apply {
                text = when (action) {
                    TimeOverAction.MINDFUL_EXTENSION_DELAY ->
                        "Take a mindful breath before choosing to continue."
                    TimeOverAction.EXIT_AND_BLOCK ->
                        "Exit now and block $appLabel for $exitBlockMinutes min."
                    TimeOverAction.ONLY_REMIND ->
                        "Just a gentle reminder to stay mindful of your screen time."
                }
                setTextColor(Color.parseColor("#CFCFCF"))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(22))
            }

            val primaryBtn = when (action) {
                TimeOverAction.MINDFUL_EXTENSION_DELAY ->
                    createOutlinedPillButton("EXTEND SESSION") {
                        dismissModalImmediate()
                        onExtend()
                    }
                TimeOverAction.EXIT_AND_BLOCK ->
                    createOutlinedPillButton("EXIT & BLOCK (${exitBlockMinutes}M)") {
                        dismissModalImmediate()
                        onExitAndBlock()
                    }
                TimeOverAction.ONLY_REMIND ->
                    createOutlinedPillButton("CONTINUE") {
                        dismissModalImmediate()
                        onOnlyRemind()
                    }
            }

            val closeBtn = createOutlinedPillButton("CLOSE APP") {
                dismissModalImmediate()
                onExitAndBlock()
            }.apply {
                setPadding(dp(24), dp(10), dp(24), dp(10))
            }

            card.addView(title)
            card.addView(msg)
            card.addView(primaryBtn)
            if (action != TimeOverAction.EXIT_AND_BLOCK) {
                val spacer = View(context)
                card.addView(spacer, LinearLayout.LayoutParams(1, dp(10)))
                card.addView(closeBtn)
            }

            root.addView(
                card,
                FrameLayout.LayoutParams(
                    dp(310),
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER,
                ),
            )
            addModalView(root)
        }
    }

    fun updateFloatingProgressBar(
        elapsedMs: Long,
        limitMs: Long,
        style: FloatingBarStyle = FloatingBarStyle.SLIM_EDGE_LINE,
        accentArgb: Int = Color.parseColor("#A9E6C4"),
        isPureBlack: Boolean = false,
    ) {
        if (!canShowOverlay()) return
        val safeLimit = limitMs.coerceAtLeast(1_000L)
        val clampedElapsed = elapsedMs.coerceIn(0L, safeLimit)
        val remainingMs = (safeLimit - clampedElapsed).coerceAtLeast(0L)
        val reverseTimer = LauncherUtils.formatElapsedMmSs(remainingMs)
        val elapsedFraction = (clampedElapsed.toDouble() / safeLimit.toDouble()).toFloat().coerceIn(0f, 1f)
        val remainingFraction = (1f - elapsedFraction).coerceIn(0f, 1f)
        val clipLevel = (elapsedFraction * 10_000f).toInt().coerceIn(0, 10_000)

        val resolvedAccent = if (isPureBlack) Color.WHITE else accentArgb
        val resolvedConsume = if (isPureBlack) Color.BLACK else Color.argb(235, 8, 19, 27)

        mainHandler.post {
            val styleChanged = currentBarStyle != style ||
                currentBarAccentArgb != resolvedAccent ||
                currentBarPureBlack != isPureBlack
            if (progressOverlayView != null && styleChanged) {
                removeProgressViewImmediate()
            }

            if (progressOverlayView == null) {
                currentBarStyle = style
                currentBarAccentArgb = resolvedAccent
                currentBarPureBlack = isPureBlack
                createProgressBarOverlay(
                    style = style,
                    reverseTimer = reverseTimer,
                    clipLevel = clipLevel,
                    remainingFraction = remainingFraction,
                    accentColor = resolvedAccent,
                    consumeColor = resolvedConsume,
                    isPureBlack = isPureBlack,
                )
            } else {
                progressCountdownView?.text = reverseTimer
                when (style) {
                    FloatingBarStyle.SLIM_EDGE_LINE,
                    FloatingBarStyle.CORNER_PILL,
                    -> {
                        progressClipDrawable?.level = clipLevel
                    }
                    FloatingBarStyle.SEGMENTED_BLOCKS -> {
                        val total = segmentedViews.size.coerceAtLeast(1)
                        val activeCount = kotlin.math.ceil((remainingFraction * total).toDouble()).toInt()
                            .coerceIn(0, total)
                        segmentedViews.forEachIndexed { idx, seg ->
                            val isLit = idx < activeCount
                            seg.background = GradientDrawable().apply {
                                setColor(if (isLit) resolvedAccent else withAlpha(resolvedAccent, 52))
                                cornerRadius = dp(999).toFloat()
                            }
                        }
                    }
                    FloatingBarStyle.HORIZON_FADE -> {
                        horizonFillView?.let { fill ->
                            val lp = fill.layoutParams
                            lp.width = (horizonContainerWidthPx * remainingFraction).toInt().coerceAtLeast(dp(4))
                            fill.layoutParams = lp
                        }
                    }
                }
            }
        }
    }

    private fun createProgressBarOverlay(
        style: FloatingBarStyle,
        reverseTimer: String,
        clipLevel: Int,
        remainingFraction: Float,
        accentColor: Int,
        consumeColor: Int,
        isPureBlack: Boolean,
    ) {
        val statusBarOffset = statusBarHeightPx() + dp(2)
        when (style) {
            FloatingBarStyle.SLIM_EDGE_LINE -> {
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(12), dp(2), dp(12), dp(2))
                }
                val baseTrack = GradientDrawable().apply {
                    setColor(accentColor)
                    cornerRadius = dp(999).toFloat()
                    setStroke(1, Color.argb(120, 0, 0, 0))
                }
                val advancingConsume = GradientDrawable().apply {
                    setColor(consumeColor)
                    cornerRadius = dp(999).toFloat()
                }
                val clipDrawable = ClipDrawable(advancingConsume, Gravity.START, ClipDrawable.HORIZONTAL).apply {
                    level = clipLevel
                }
                val lineView = View(context).apply {
                    background = LayerDrawable(arrayOf(baseTrack, clipDrawable))
                }
                val countdownTv = TextView(context).apply {
                    text = reverseTimer
                    setTextColor(accentColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                    typeface = Typeface.MONOSPACE
                    setShadowLayer(4f, 0f, 1f, Color.BLACK)
                    maxLines = 1
                }
                row.addView(lineView, LinearLayout.LayoutParams(0, dp(3), 1f))
                row.addView(
                    countdownTv,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { marginStart = dp(8) },
                )
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    y = statusBarOffset
                }
                runCatching {
                    windowManager.addView(row, params)
                    progressOverlayView = row
                    progressCountdownView = countdownTv
                    progressClipDrawable = clipDrawable
                }
            }

            FloatingBarStyle.CORNER_PILL -> {
                val pill = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(10), dp(5), dp(10), dp(5))
                    background = GradientDrawable().apply {
                        setColor(if (isPureBlack) Color.argb(235, 0, 0, 0) else Color.argb(228, 10, 22, 30))
                        cornerRadius = dp(999).toFloat()
                        setStroke(dp(1), withAlpha(accentColor, 175))
                    }
                }
                val baseTrack = GradientDrawable().apply {
                    setColor(accentColor)
                    cornerRadius = dp(999).toFloat()
                }
                val advancingConsume = GradientDrawable().apply {
                    setColor(consumeColor)
                    cornerRadius = dp(999).toFloat()
                }
                val clipDrawable = ClipDrawable(advancingConsume, Gravity.START, ClipDrawable.HORIZONTAL).apply {
                    level = clipLevel
                }
                val lineView = View(context).apply {
                    background = LayerDrawable(arrayOf(baseTrack, clipDrawable))
                }
                val countdownTv = TextView(context).apply {
                    text = reverseTimer
                    setTextColor(accentColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                    typeface = Typeface.MONOSPACE
                    maxLines = 1
                }
                pill.addView(lineView, LinearLayout.LayoutParams(dp(56), dp(3)))
                pill.addView(
                    countdownTv,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { marginStart = dp(8) },
                )
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    gravity = Gravity.TOP or Gravity.END
                    x = dp(12)
                    y = statusBarOffset + dp(2)
                }
                runCatching {
                    windowManager.addView(pill, params)
                    progressOverlayView = pill
                    progressCountdownView = countdownTv
                    progressClipDrawable = clipDrawable
                }
            }

            FloatingBarStyle.SEGMENTED_BLOCKS -> {
                val row = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(12), dp(2), dp(12), dp(2))
                }
                val segmentsRow = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val count = 12
                val activeCount = kotlin.math.ceil((remainingFraction * count).toDouble()).toInt().coerceIn(0, count)
                val createdSegments = ArrayList<View>(count)
                for (i in 0 until count) {
                    val seg = View(context).apply {
                        val isLit = i < activeCount
                        background = GradientDrawable().apply {
                            setColor(if (isLit) accentColor else withAlpha(accentColor, 52))
                            cornerRadius = dp(999).toFloat()
                        }
                    }
                    val lp = LinearLayout.LayoutParams(0, dp(3), 1f).apply {
                        if (i > 0) marginStart = dp(3)
                    }
                    segmentsRow.addView(seg, lp)
                    createdSegments.add(seg)
                }
                val countdownTv = TextView(context).apply {
                    text = reverseTimer
                    setTextColor(accentColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
                    typeface = Typeface.MONOSPACE
                    setShadowLayer(4f, 0f, 1f, Color.BLACK)
                    maxLines = 1
                }
                row.addView(segmentsRow, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(
                    countdownTv,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { marginStart = dp(8) },
                )
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    y = statusBarOffset
                }
                runCatching {
                    windowManager.addView(row, params)
                    progressOverlayView = row
                    progressCountdownView = countdownTv
                    segmentedViews = createdSegments
                }
            }

            FloatingBarStyle.HORIZON_FADE -> {
                val containerW = (context.resources.displayMetrics.widthPixels * 0.72f).toInt().coerceAtLeast(dp(180))
                horizonContainerWidthPx = containerW
                val column = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER_HORIZONTAL
                    setPadding(dp(8), dp(2), dp(8), dp(2))
                }
                val trackFrame = FrameLayout(context).apply {
                    background = GradientDrawable().apply {
                        setColor(withAlpha(accentColor, 46))
                        cornerRadius = dp(999).toFloat()
                    }
                }
                val fillView = View(context).apply {
                    background = GradientDrawable().apply {
                        setColor(accentColor)
                        cornerRadius = dp(999).toFloat()
                    }
                }
                trackFrame.addView(
                    fillView,
                    FrameLayout.LayoutParams(
                        (containerW * remainingFraction).toInt().coerceAtLeast(dp(4)),
                        dp(3),
                        Gravity.CENTER,
                    ),
                )
                val countdownTv = TextView(context).apply {
                    text = reverseTimer
                    setTextColor(accentColor)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 9.5f)
                    typeface = Typeface.MONOSPACE
                    setShadowLayer(4f, 0f, 1f, Color.BLACK)
                    maxLines = 1
                }
                column.addView(trackFrame, LinearLayout.LayoutParams(containerW, dp(3)))
                column.addView(
                    countdownTv,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { topMargin = dp(2) },
                )
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    y = statusBarOffset
                }
                runCatching {
                    windowManager.addView(column, params)
                    progressOverlayView = column
                    progressCountdownView = countdownTv
                    horizonFillView = fillView
                }
            }
        }
    }

    fun hideFloatingProgressBar() {
        mainHandler.post { removeProgressViewImmediate() }
    }

    private fun removeProgressViewImmediate() {
        progressOverlayView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        progressOverlayView = null
        progressCountdownView = null
        progressClipDrawable = null
        horizonFillView = null
        segmentedViews = emptyList()
        currentBarStyle = null
    }

    /**
     * Calibrated Circular ring around front punch-hole camera cutout (X/Y/Scale aligned)
     * plus unified Hub displaying active/recent music, filtered alerts, and timer details.
     */
    fun updateCameraHoleRing(
        visibility: CameraRingVisibility,
        accentArgb: Int,
        isPureBlack: Boolean,
        activeLabel: String?,
        remainingText: String?,
        progressFraction: Float,
        batteryPercent: Int,
        filteredNotificationsCount: Int,
        wakeOnAutoHide: Boolean = false,
        offsetXDp: Int = 0,
        offsetYDp: Int = 0,
        scale: Float = 1.0f,
        mediaSummary: String? = null,
        unifiedNotice: String? = null,
    ) {
        if (!canShowOverlay()) return
        val resolvedAccent = if (isPureBlack) Color.WHITE else accentArgb
        val snapshot = CameraRingSnapshot(
            visibility = visibility,
            accentArgb = resolvedAccent,
            isPureBlack = isPureBlack,
            activeLabel = activeLabel,
            remainingText = remainingText,
            progressFraction = progressFraction.coerceIn(0f, 1f),
            batteryPercent = batteryPercent.coerceIn(0, 100),
            filteredNotificationsCount = filteredNotificationsCount.coerceAtLeast(0),
            offsetXDp = offsetXDp,
            offsetYDp = offsetYDp,
            scale = scale.coerceIn(0.65f, 1.85f),
            mediaSummary = mediaSummary,
            unifiedNotice = unifiedNotice,
        )
        mainHandler.post {
            lastCameraState = snapshot
            cameraAutoHideRunnable?.let { mainHandler.removeCallbacks(it) }
            cameraAutoHideRunnable = null

            when (visibility) {
                CameraRingVisibility.HIDDEN -> {
                    removeCameraOverlaysImmediate()
                    return@post
                }
                CameraRingVisibility.AUTO_HIDE -> {
                    val hasAlert = !activeLabel.isNullOrBlank() ||
                        !mediaSummary.isNullOrBlank() ||
                        !unifiedNotice.isNullOrBlank() ||
                        filteredNotificationsCount > 0 ||
                        wakeOnAutoHide
                    if (!hasAlert && !cameraHubExpanded) {
                        removeCameraOverlaysImmediate()
                        return@post
                    }
                    ensureCameraRingAttached(snapshot)
                    if (cameraHubExpanded) {
                        if (cameraHubView == null) {
                            refreshCameraHubCard(snapshot)
                        } else {
                            updateCameraHubDynamicLabels(snapshot)
                        }
                    } else {
                        val hideTask = Runnable {
                            if (!cameraHubExpanded) removeCameraOverlaysImmediate()
                        }
                        cameraAutoHideRunnable = hideTask
                        mainHandler.postDelayed(hideTask, 4_500L)
                    }
                }
                CameraRingVisibility.ALWAYS -> {
                    ensureCameraRingAttached(snapshot)
                    if (cameraHubExpanded) {
                        if (cameraHubView == null) {
                            refreshCameraHubCard(snapshot)
                        } else {
                            updateCameraHubDynamicLabels(snapshot)
                        }
                    }
                }
            }
        }
    }

    fun hideCameraHoleRing() {
        mainHandler.post { removeCameraOverlaysImmediate() }
    }

    private fun ensureCameraRingAttached(snapshot: CameraRingSnapshot) {
        val ringColor = if (snapshot.activeLabel != null) snapshot.accentArgb else withAlpha(snapshot.accentArgb, 210)
        val drawable = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.TRANSPARENT)
            setStroke(dp(2), ringColor)
        }
        val ringSize = (dp(32) * snapshot.scale).toInt().coerceIn(dp(20), dp(64))
        val targetX = dp(snapshot.offsetXDp)
        val targetY = (dp(6) + dp(snapshot.offsetYDp)).coerceAtLeast(0)

        val existing = cameraRingView
        if (existing != null) {
            existing.background = drawable
            (existing.layoutParams as? WindowManager.LayoutParams)?.let { lp ->
                if (lp.width != ringSize || lp.x != targetX || lp.y != targetY) {
                    lp.width = ringSize
                    lp.height = ringSize
                    lp.x = targetX
                    lp.y = targetY
                    runCatching { windowManager.updateViewLayout(existing, lp) }
                }
            }
            return
        }

        val ringView = View(context).apply {
            background = drawable
            contentDescription = "Camera Hole Dynamic Ring"
            setOnClickListener {
                cameraHubExpanded = !cameraHubExpanded
                val state = lastCameraState ?: return@setOnClickListener
                if (cameraHubExpanded) {
                    cameraAutoHideRunnable?.let { r -> mainHandler.removeCallbacks(r) }
                    refreshCameraHubCard(state)
                } else {
                    removeCameraHubImmediate()
                    if (state.visibility == CameraRingVisibility.AUTO_HIDE) {
                        val hideTask = Runnable {
                            if (!cameraHubExpanded) removeCameraOverlaysImmediate()
                        }
                        cameraAutoHideRunnable = hideTask
                        mainHandler.postDelayed(hideTask, 3_000L)
                    }
                }
            }
        }
        val params = WindowManager.LayoutParams(
            ringSize,
            ringSize,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = targetX
            y = targetY
        }
        runCatching {
            windowManager.addView(ringView, params)
            cameraRingView = ringView
        }
    }

    private fun rescheduleCameraHubAutoHide() {
        cameraHubCollapseRunnable?.let { mainHandler.removeCallbacks(it) }
        val hideHub = Runnable {
            cameraHubExpanded = false
            removeCameraHubImmediate()
        }
        cameraHubCollapseRunnable = hideHub
        mainHandler.postDelayed(hideHub, 5_500L)
    }

    private fun makeCompactActionButton(
        label: String,
        accent: Int,
        onTap: () -> Unit,
    ): TextView = TextView(context).apply {
        text = label
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        setPadding(dp(8), dp(4), dp(8), dp(4))
        background = GradientDrawable().apply {
            setColor(withAlpha(accent, 34))
            cornerRadius = dp(999).toFloat()
            setStroke(dp(1), withAlpha(accent, 140))
        }
        setOnClickListener {
            onTap()
            rescheduleCameraHubAutoHide()
            lastCameraState?.let { st -> updateCameraHubDynamicLabels(st) }
        }
    }

    private fun refreshCameraHubCard(snapshot: CameraRingSnapshot) {
        removeCameraHubImmediate()
        val accent = snapshot.accentArgb
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = GradientDrawable().apply {
                setColor(if (snapshot.isPureBlack) Color.argb(246, 0, 0, 0) else Color.argb(242, 10, 21, 29))
                cornerRadius = dp(22).toFloat()
                setStroke(dp(1), withAlpha(accent, 155))
            }
            setOnClickListener {
                cameraHubExpanded = false
                removeCameraHubImmediate()
            }
        }

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleTv = TextView(context).apply {
            text = "PUNCH-HOLE HUB"
            setTextColor(accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
        }
        val batteryTv = TextView(context).apply {
            text = "BAT ${snapshot.batteryPercent}%  •  ×"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
            typeface = Typeface.MONOSPACE
        }
        topRow.addView(titleTv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        topRow.addView(batteryTv)
        card.addView(topRow)

        // 1. Music Row with interactive Play/Pause/Prev/Next
        val musicRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, dp(4))
        }
        val musicTv = TextView(context).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        hubMusicTv = musicTv
        val prevBtn = makeCompactActionButton("⏮", accent) {
            WellbeingRuntimeState.dispatchMediaControlKey(context, android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
        val playBtn = makeCompactActionButton("▶❚❚", accent) {
            WellbeingRuntimeState.dispatchMediaControlKey(context, android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
        val nextBtn = makeCompactActionButton("⏭", accent) {
            WellbeingRuntimeState.dispatchMediaControlKey(context, android.view.KeyEvent.KEYCODE_MEDIA_NEXT)
        }
        musicRow.addView(musicTv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        musicRow.addView(prevBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(4) })
        musicRow.addView(playBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(4) })
        musicRow.addView(nextBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(4) })
        card.addView(musicRow)

        // 2. Timer Row (App limit + Quick Punch-Hole Timer)
        val timerRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(4), 0, dp(4))
        }
        val timerTv = TextView(context).apply {
            setTextColor(Color.parseColor("#E6ECEB"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.MONOSPACE
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        hubTimerTv = timerTv
        val addTimerBtn = makeCompactActionButton("+5m", accent) {
            WellbeingRuntimeState.startOrAddPunchTimer(5)
        }
        val toggleTimerBtn = makeCompactActionButton("▶/❚❚", accent) {
            WellbeingRuntimeState.togglePunchTimerPause()
        }
        val resetTimerBtn = makeCompactActionButton("↺", accent) {
            WellbeingRuntimeState.resetPunchTimer()
        }
        timerRow.addView(timerTv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        timerRow.addView(addTimerBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(4) })
        timerRow.addView(toggleTimerBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(4) })
        timerRow.addView(resetTimerBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(4) })
        card.addView(timerRow)

        // 3. Next Alarm Row
        val alarmTv = TextView(context).apply {
            setTextColor(accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            setPadding(0, dp(3), 0, dp(3))
            setOnClickListener {
                cameraHubExpanded = false
                removeCameraHubImmediate()
                runCatching {
                    val alarmIntent = android.content.Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS).apply {
                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(alarmIntent)
                }
            }
        }
        hubAlarmTv = alarmTv
        card.addView(alarmTv)

        // 4. Stopwatch Row
        val stopwatchRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(3), 0, dp(4))
        }
        val stopwatchTv = TextView(context).apply {
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            typeface = Typeface.MONOSPACE
        }
        hubStopwatchTv = stopwatchTv
        val swToggleBtn = makeCompactActionButton("Start/Pause", accent) {
            WellbeingRuntimeState.togglePunchStopwatch()
        }
        val swResetBtn = makeCompactActionButton("Reset", accent) {
            WellbeingRuntimeState.resetPunchStopwatch()
        }
        stopwatchRow.addView(stopwatchTv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        stopwatchRow.addView(swToggleBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(4) })
        stopwatchRow.addView(swResetBtn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginStart = dp(4) })
        card.addView(stopwatchRow)

        val footerTv = TextView(context).apply {
            setTextColor(Color.parseColor("#A8B4B2"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 10.5f)
        }
        hubFooterTv = footerTv
        card.addView(footerTv)

        updateCameraHubDynamicLabels(snapshot)

        val params = WindowManager.LayoutParams(
            dp(308),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = dp(snapshot.offsetXDp)
            y = statusBarHeightPx() + dp(10) + dp(snapshot.offsetYDp).coerceAtLeast(0)
        }
        runCatching {
            windowManager.addView(card, params)
            cameraHubView = card
            rescheduleCameraHubAutoHide()
            val liveTicker = object : Runnable {
                override fun run() {
                    if (!cameraHubExpanded || cameraHubView == null) return
                    lastCameraState?.let { updateCameraHubDynamicLabels(it) }
                    mainHandler.postDelayed(this, 1_000L)
                }
            }
            cameraHubTickRunnable?.let { mainHandler.removeCallbacks(it) }
            cameraHubTickRunnable = liveTicker
            mainHandler.postDelayed(liveTicker, 1_000L)
        }
    }

    private fun updateCameraHubDynamicLabels(snapshot: CameraRingSnapshot) {
        val activeMedia = WellbeingRuntimeState.activeMedia.value
        val mediaLine = when {
            activeMedia.hasMedia -> {
                val track = activeMedia.title.ifBlank { activeMedia.appLabel }
                if (activeMedia.isPlaying) "♪ $track" else "♪ $track (Paused)"
            }
            !snapshot.mediaSummary.isNullOrBlank() -> "♪ ${snapshot.mediaSummary}"
            else -> "♪ No active media"
        }
        hubMusicTv?.text = mediaLine

        val tools = WellbeingRuntimeState.punchTools.value
        val quickRemainingMs = tools.effectiveTimerRemainingMs()
        val quickTimerText = LauncherUtils.formatElapsedMmSs(quickRemainingMs)
        hubTimerTv?.text = when {
            snapshot.activeLabel != null && snapshot.remainingText != null ->
                "◷ ${snapshot.activeLabel} ${snapshot.remainingText} | $quickTimerText"
            else -> "◷ Timer: $quickTimerText"
        }

        val alarmText = WellbeingRuntimeState.readNextAlarmText(context)
        hubAlarmTv?.text = "⏰ Alarm: $alarmText"

        val swMs = tools.effectiveStopwatchElapsedMs()
        hubStopwatchTv?.text = "⏱ ${LauncherUtils.formatElapsedMmSs(swMs)}"

        val dayLeft = (LauncherUtils.dayRemainingFraction() * 100).toInt()
        hubFooterTv?.text = "Day left $dayLeft%  •  Filtered ${snapshot.filteredNotificationsCount}  •  Auto-hides"
    }

    private fun removeCameraHubImmediate() {
        cameraHubCollapseRunnable?.let { mainHandler.removeCallbacks(it) }
        cameraHubCollapseRunnable = null
        cameraHubTickRunnable?.let { mainHandler.removeCallbacks(it) }
        cameraHubTickRunnable = null
        hubMusicTv = null
        hubTimerTv = null
        hubAlarmTv = null
        hubStopwatchTv = null
        hubFooterTv = null
        cameraHubView?.let { runCatching { windowManager.removeView(it) } }
        cameraHubView = null
    }

    private fun removeCameraOverlaysImmediate() {
        cameraAutoHideRunnable?.let { mainHandler.removeCallbacks(it) }
        cameraAutoHideRunnable = null
        cameraHubExpanded = false
        removeCameraHubImmediate()
        cameraRingView?.let { runCatching { windowManager.removeView(it) } }
        cameraRingView = null
    }

    private fun statusBarHeightPx(): Int {
        val id = context.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) context.resources.getDimensionPixelSize(id) else dp(28)
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    fun showFloatingBanner(message: String) {
        if (!canShowOverlay()) return
        mainHandler.post {
            toastBannerView?.let { runCatching { windowManager.removeView(it) } }
            val tv = TextView(context).apply {
                text = message
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(dp(18), dp(10), dp(18), dp(10))
                background = GradientDrawable().apply {
                    setColor(Color.BLACK)
                    cornerRadius = dp(999).toFloat()
                    setStroke(dp(1), Color.WHITE)
                }
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT,
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
                y = dp(72)
            }
            runCatching {
                windowManager.addView(tv, params)
                toastBannerView = tv
            }
            mainHandler.postDelayed({
                toastBannerView?.let {
                    if (it === tv) {
                        runCatching { windowManager.removeView(it) }
                        toastBannerView = null
                    }
                }
            }, 2_200L)
        }
    }

    fun dismissModal() {
        mainHandler.post { dismissModalImmediate() }
    }

    private fun dismissModalImmediate() {
        countdownRunnable?.let { mainHandler.removeCallbacks(it) }
        countdownRunnable = null
        delayTimer?.cancel()
        delayTimer = null
        isDelayOverlayVisible = false
        activeDelayPackage = null
        modalView?.let { view ->
            runCatching { windowManager.removeView(view) }
        }
        modalView = null
    }

    private fun addModalView(view: View) {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT,
        )
        runCatching {
            windowManager.addView(view, params)
            modalView = view
        }
    }

    private fun createOutlinedPillButton(label: String, onClick: () -> Unit): TextView {
        return TextView(context).apply {
            text = label
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.08f
            gravity = Gravity.CENTER
            setPadding(dp(26), dp(11), dp(26), dp(11))
            background = GradientDrawable().apply {
                setColor(Color.BLACK)
                cornerRadius = dp(999).toFloat()
                setStroke(dp(1), Color.WHITE)
            }
            setOnClickListener { onClick() }
        }
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value.toFloat(),
            context.resources.displayMetrics,
        ).toInt()
}
