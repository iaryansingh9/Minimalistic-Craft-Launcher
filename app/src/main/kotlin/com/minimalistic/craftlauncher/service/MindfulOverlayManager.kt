package com.minimalistic.craftlauncher.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
import com.minimalistic.craftlauncher.data.model.TimeOverAction

/**
 * Pure local WindowManager overlay presenter for Mindful Launch Delay,
 * Blocked App Intercept, Floating In-App Progress Bar, Time-Over Reminders,
 * and Short Videos blocked pill toasts when SYSTEM_ALERT_WINDOW is granted.
 */
class MindfulOverlayManager(
    private val context: Context,
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var modalView: View? = null
    private var progressOverlayView: View? = null
    private var progressBarView: ProgressBar? = null
    private var toastBannerView: View? = null
    private var countdownRunnable: Runnable? = null

    fun canShowOverlay(): Boolean = Settings.canDrawOverlays(context)

    fun showMindfulDelayDialog(
        appLabel: String,
        delaySeconds: Int,
        onComplete: () -> Unit,
        onClose: () -> Unit,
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

            var remaining = delaySeconds.coerceAtLeast(1)
            val tick = object : Runnable {
                override fun run() {
                    if (modalView == null) return
                    if (remaining <= 0) {
                        dismissModalImmediate()
                        onComplete()
                    } else {
                        timerLabel.text = "${remaining}s"
                        remaining -= 1
                        mainHandler.postDelayed(this, 1_000L)
                    }
                }
            }
            countdownRunnable = tick
            mainHandler.post(tick)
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

    fun updateFloatingProgressBar(progressPercent: Int) {
        if (!canShowOverlay()) return
        mainHandler.post {
            if (progressOverlayView == null) {
                val container = FrameLayout(context)
                val bar = ProgressBar(
                    context,
                    null,
                    android.R.attr.progressBarStyleHorizontal,
                ).apply {
                    max = 100
                    progress = progressPercent.coerceIn(0, 100)
                    progressTintList = android.content.res.ColorStateList.valueOf(Color.WHITE)
                    progressBackgroundTintList = android.content.res.ColorStateList.valueOf(
                        Color.parseColor("#33FFFFFF"),
                    )
                }
                container.addView(
                    bar,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        dp(4),
                        Gravity.TOP,
                    ),
                )
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    dp(6),
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    gravity = Gravity.TOP
                }
                runCatching {
                    windowManager.addView(container, params)
                    progressOverlayView = container
                    progressBarView = bar
                }
            } else {
                progressBarView?.progress = progressPercent.coerceIn(0, 100)
            }
        }
    }

    fun hideFloatingProgressBar() {
        mainHandler.post {
            progressOverlayView?.let { view ->
                runCatching { windowManager.removeView(view) }
            }
            progressOverlayView = null
            progressBarView = null
        }
    }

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
