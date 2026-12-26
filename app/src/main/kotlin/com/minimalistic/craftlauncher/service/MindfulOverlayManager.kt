package com.minimalistic.craftlauncher.service

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.ClipDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import com.minimalistic.craftlauncher.data.model.TimeOverAction
import com.minimalistic.craftlauncher.util.LauncherUtils

/**
 * Pure local WindowManager overlay presenter for Mindful Launch Delay,
 * Blocked App Intercept, Floating In-App Progress Bar HUD, Time-Over Reminders,
 * and Short Videos blocked pill toasts when SYSTEM_ALERT_WINDOW is granted.
 */
class MindfulOverlayManager(
    private val context: Context,
) {
    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var modalView: View? = null
    private var progressOverlayView: View? = null
    private var progressLabelView: TextView? = null
    private var progressTimeView: TextView? = null
    private var progressClipDrawable: ClipDrawable? = null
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

    /**
     * Renders a sleek pure-black pill HUD cleanly below the system status bar so progress is
     * unmistakably visible inside any foreground app from second 0 to 100%, unaffected by theme
     * ProgressBar quirks or display cutouts.
     */
    fun updateFloatingProgressBar(
        appLabel: String,
        elapsedMs: Long,
        limitMs: Long,
    ) {
        if (!canShowOverlay()) return
        val safeLimit = limitMs.coerceAtLeast(1_000L)
        val pct = ((elapsedMs.toDouble() / safeLimit.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        val elapsedStr = LauncherUtils.formatElapsedMmSs(elapsedMs)
        val limitMinutes = (safeLimit / 60_000L).coerceAtLeast(1L)
        val timeSummary = "$elapsedStr / ${limitMinutes}m · ${pct}%"
        // Keep a crisp visible notch even in early seconds (min level 250 / 10000 = 2.5%)
        val clipLevel = (pct * 100).coerceIn(250, 10_000)

        mainHandler.post {
            if (progressOverlayView == null) {
                val wrapper = FrameLayout(context).apply {
                    setPadding(dp(14), 0, dp(14), 0)
                }

                val capsule = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(12), dp(6), dp(12), dp(7))
                    background = GradientDrawable().apply {
                        setColor(Color.argb(238, 0, 0, 0))
                        cornerRadius = dp(14).toFloat()
                        setStroke(dp(1), Color.argb(135, 255, 255, 255))
                    }
                }

                val headerRow = LinearLayout(context).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                val nameTv = TextView(context).apply {
                    text = appLabel
                    setTextColor(Color.WHITE)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    typeface = Typeface.DEFAULT_BOLD
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }

                val timeTv = TextView(context).apply {
                    text = timeSummary
                    setTextColor(Color.parseColor("#CFCFCF"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    typeface = Typeface.MONOSPACE
                    gravity = Gravity.END
                    maxLines = 1
                }

                headerRow.addView(
                    nameTv,
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f),
                )
                headerRow.addView(
                    timeTv,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { marginStart = dp(8) },
                )

                val trackBg = GradientDrawable().apply {
                    setColor(Color.argb(65, 255, 255, 255))
                    cornerRadius = dp(999).toFloat()
                }
                val fillDrawable = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    cornerRadius = dp(999).toFloat()
                }
                val clipDrawable = ClipDrawable(fillDrawable, Gravity.START, ClipDrawable.HORIZONTAL).apply {
                    level = clipLevel
                }
                val barView = View(context).apply {
                    background = LayerDrawable(arrayOf(trackBg, clipDrawable))
                }

                capsule.addView(headerRow)
                capsule.addView(
                    barView,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        dp(4),
                    ).apply { topMargin = dp(5) },
                )

                wrapper.addView(
                    capsule,
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.WRAP_CONTENT,
                    ),
                )

                // Omit FLAG_LAYOUT_IN_SCREEN so Android positions Gravity.TOP cleanly below the status bar / cutout
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.WRAP_CONTENT,
                    WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.TRANSLUCENT,
                ).apply {
                    gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                    y = dp(4)
                }

                runCatching {
                    windowManager.addView(wrapper, params)
                    progressOverlayView = wrapper
                    progressLabelView = nameTv
                    progressTimeView = timeTv
                    progressClipDrawable = clipDrawable
                }
            } else {
                progressLabelView?.text = appLabel
                progressTimeView?.text = timeSummary
                progressClipDrawable?.level = clipLevel
            }
        }
    }

    fun hideFloatingProgressBar() {
        mainHandler.post {
            progressOverlayView?.let { view ->
                runCatching { windowManager.removeView(view) }
            }
            progressOverlayView = null
            progressLabelView = null
            progressTimeView = null
            progressClipDrawable = null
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
