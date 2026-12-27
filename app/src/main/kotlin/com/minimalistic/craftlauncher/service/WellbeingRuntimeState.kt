package com.minimalistic.craftlauncher.service

import android.content.Context
import android.content.SharedPreferences
import com.minimalistic.craftlauncher.data.model.ActiveMediaSnapshot
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.LocalDate
import java.util.concurrent.ConcurrentHashMap

/**
 * Process-local runtime coordinator between Launcher UI and local Accessibility/Notification services.
 * Also maintains persistent per-app elapsed session timers, today's usage totals, live media snapshots,
 * and per-package notification badge counts completely on-device.
 */
object WellbeingRuntimeState {

    private val _isAccessibilityRunning = MutableStateFlow(false)
    val isAccessibilityRunning: StateFlow<Boolean> = _isAccessibilityRunning.asStateFlow()

    private val _lockScreenRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val lockScreenRequests: SharedFlow<Unit> = _lockScreenRequests.asSharedFlow()

    private val _openNotificationsRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val openNotificationsRequests: SharedFlow<Unit> = _openNotificationsRequests.asSharedFlow()

    private val _activeMedia = MutableStateFlow(ActiveMediaSnapshot())
    val activeMedia: StateFlow<ActiveMediaSnapshot> = _activeMedia.asStateFlow()

    private val _packageNotificationCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
    val packageNotificationCounts: StateFlow<Map<String, Int>> = _packageNotificationCounts.asStateFlow()

    // Packages temporarily approved after completing Mindful Launch Delay or Time Extension
    private val approvedUntilMs = ConcurrentHashMap<String, Long>()

    // Persistent per-app elapsed milliseconds within current active reminder window
    private val sessionElapsedMs = ConcurrentHashMap<String, Long>()

    // Cumulative foreground milliseconds per package for the current calendar day
    private val dailyElapsedMs = ConcurrentHashMap<String, Long>()
    private val lastHeavyWarningMinuteBucket = ConcurrentHashMap<String, Int>()
    private var trackedDayIso: String = LocalDate.now().toString()
    private var timerPrefs: SharedPreferences? = null

    fun ensureInitialized(context: Context) {
        if (timerPrefs != null) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        timerPrefs = prefs
        val savedDay = prefs.getString(KEY_DAY_ISO, null)
        val today = LocalDate.now().toString()
        trackedDayIso = today
        prefs.all.forEach { (key, value) ->
            if (key.startsWith(PREFIX_SESSION) && value is Long) {
                sessionElapsedMs[key.removePrefix(PREFIX_SESSION)] = value
            } else if (key.startsWith(PREFIX_DAILY) && value is Long && savedDay == today) {
                dailyElapsedMs[key.removePrefix(PREFIX_DAILY)] = value
            }
        }
        if (savedDay != today) {
            prefs.edit().apply {
                putString(KEY_DAY_ISO, today)
                prefs.all.keys.filter { it.startsWith(PREFIX_DAILY) }.forEach { remove(it) }
            }.apply()
        }
    }

    fun updateActiveMedia(snapshot: ActiveMediaSnapshot) {
        _activeMedia.value = snapshot
    }

    fun markMediaPausedIfSame(packageName: String) {
        val current = _activeMedia.value
        if (current.packageName == packageName && current.hasMedia) {
            _activeMedia.value = current.copy(isPlaying = false)
        }
    }

    fun updatePackageNotificationCounts(counts: Map<String, Int>) {
        _packageNotificationCounts.value = counts
    }

    fun getSessionElapsedMs(packageName: String): Long =
        sessionElapsedMs[packageName] ?: 0L

    fun addSessionElapsedMs(packageName: String, deltaMs: Long): Long {
        if (deltaMs <= 0L) return getSessionElapsedMs(packageName)
        ensureCurrentDay()
        val nextSession = (sessionElapsedMs[packageName] ?: 0L) + deltaMs
        sessionElapsedMs[packageName] = nextSession

        val nextDaily = (dailyElapsedMs[packageName] ?: 0L) + deltaMs
        dailyElapsedMs[packageName] = nextDaily

        timerPrefs?.edit()
            ?.putLong("$PREFIX_SESSION$packageName", nextSession)
            ?.putLong("$PREFIX_DAILY$packageName", nextDaily)
            ?.apply()
        return nextSession
    }

    fun resetSessionElapsedMs(packageName: String) {
        sessionElapsedMs.remove(packageName)
        timerPrefs?.edit()?.remove("$PREFIX_SESSION$packageName")?.apply()
    }

    fun getDailyElapsedMinutes(packageName: String): Int {
        ensureCurrentDay()
        return ((dailyElapsedMs[packageName] ?: 0L) / 60_000L).toInt()
    }

    fun shouldTriggerHeavyUseWarning(packageName: String, thresholdMinutes: Int): Boolean {
        if (thresholdMinutes <= 0) return false
        val dailyMinutes = getDailyElapsedMinutes(packageName)
        if (dailyMinutes < thresholdMinutes) return false
        val bucket = thresholdMinutes + ((dailyMinutes - thresholdMinutes) / 30) * 30
        val prevBucket = lastHeavyWarningMinuteBucket[packageName] ?: -1
        return if (bucket > prevBucket) {
            lastHeavyWarningMinuteBucket[packageName] = bucket
            true
        } else {
            false
        }
    }

    private fun ensureCurrentDay() {
        val today = LocalDate.now().toString()
        if (today != trackedDayIso) {
            trackedDayIso = today
            dailyElapsedMs.clear()
            lastHeavyWarningMinuteBucket.clear()
            timerPrefs?.edit()?.let { editor ->
                editor.putString(KEY_DAY_ISO, today)
                timerPrefs?.all?.keys?.filter { it.startsWith(PREFIX_DAILY) }?.forEach { editor.remove(it) }
                editor.apply()
            }
        }
    }

    fun setAccessibilityRunning(running: Boolean) {
        _isAccessibilityRunning.value = running
    }

    fun requestScreenLock() {
        _lockScreenRequests.tryEmit(Unit)
    }

    fun requestOpenNotifications() {
        _openNotificationsRequests.tryEmit(Unit)
    }

    fun approveTemporaryAccess(packageName: String, durationMs: Long = 2 * 60_000L) {
        approvedUntilMs[packageName] = System.currentTimeMillis() + durationMs
    }

    fun isTemporarilyApproved(packageName: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val until = approvedUntilMs[packageName] ?: return false
        return if (until > nowMs) {
            true
        } else {
            approvedUntilMs.remove(packageName)
            false
        }
    }

    fun clearApproval(packageName: String) {
        approvedUntilMs.remove(packageName)
    }

    data class PunchHoleToolsState(
        val timerEndEpochMs: Long = 0L,
        val timerDurationMs: Long = 0L,
        val timerPausedRemainingMs: Long = 0L,
        val timerRunning: Boolean = false,
        val stopwatchRunning: Boolean = false,
        val stopwatchAccumulatedMs: Long = 0L,
        val stopwatchStartedEpochMs: Long = 0L,
    ) {
        fun effectiveTimerRemainingMs(nowMs: Long = System.currentTimeMillis()): Long = when {
            timerRunning && timerEndEpochMs > nowMs -> timerEndEpochMs - nowMs
            timerRunning -> 0L
            else -> timerPausedRemainingMs.coerceAtLeast(0L)
        }

        fun effectiveStopwatchElapsedMs(nowMs: Long = System.currentTimeMillis()): Long =
            if (stopwatchRunning && stopwatchStartedEpochMs > 0L) {
                (stopwatchAccumulatedMs + (nowMs - stopwatchStartedEpochMs)).coerceAtLeast(0L)
            } else {
                stopwatchAccumulatedMs.coerceAtLeast(0L)
            }
    }

    private val _punchTools = kotlinx.coroutines.flow.MutableStateFlow(PunchHoleToolsState())
    val punchTools: kotlinx.coroutines.flow.StateFlow<PunchHoleToolsState> = _punchTools

    fun startOrAddPunchTimer(addMinutes: Int = 5, nowMs: Long = System.currentTimeMillis()) {
        val addMs = addMinutes.coerceAtLeast(1) * 60_000L
        val current = _punchTools.value
        val rem = current.effectiveTimerRemainingMs(nowMs)
        val nextTotal = (rem + addMs).coerceAtMost(99 * 60_000L)
        _punchTools.value = current.copy(
            timerEndEpochMs = nowMs + nextTotal,
            timerDurationMs = (if (current.timerDurationMs > 0L && rem > 0L) current.timerDurationMs + addMs else nextTotal)
                .coerceAtMost(99 * 60_000L),
            timerPausedRemainingMs = nextTotal,
            timerRunning = true,
        )
    }

    fun togglePunchTimerPause(nowMs: Long = System.currentTimeMillis()) {
        val current = _punchTools.value
        val rem = current.effectiveTimerRemainingMs(nowMs)
        if (current.timerRunning) {
            _punchTools.value = current.copy(
                timerRunning = false,
                timerPausedRemainingMs = rem,
            )
        } else if (rem > 0L) {
            _punchTools.value = current.copy(
                timerRunning = true,
                timerEndEpochMs = nowMs + rem,
            )
        } else {
            startOrAddPunchTimer(5, nowMs)
        }
    }

    fun resetPunchTimer() {
        _punchTools.value = _punchTools.value.copy(
            timerEndEpochMs = 0L,
            timerDurationMs = 0L,
            timerPausedRemainingMs = 0L,
            timerRunning = false,
        )
    }

    fun togglePunchStopwatch(nowMs: Long = System.currentTimeMillis()) {
        val current = _punchTools.value
        if (current.stopwatchRunning) {
            _punchTools.value = current.copy(
                stopwatchRunning = false,
                stopwatchAccumulatedMs = current.effectiveStopwatchElapsedMs(nowMs),
                stopwatchStartedEpochMs = 0L,
            )
        } else {
            _punchTools.value = current.copy(
                stopwatchRunning = true,
                stopwatchStartedEpochMs = nowMs,
            )
        }
    }

    fun resetPunchStopwatch() {
        _punchTools.value = _punchTools.value.copy(
            stopwatchRunning = false,
            stopwatchAccumulatedMs = 0L,
            stopwatchStartedEpochMs = 0L,
        )
    }

    fun readNextAlarmText(context: Context): String {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return "No alarm set"
        val next = am.nextAlarmClock ?: return "No alarm set"
        val fmt = java.text.SimpleDateFormat("EEE h:mm a", java.util.Locale.getDefault())
        return fmt.format(java.util.Date(next.triggerTime))
    }

    fun dispatchMediaControlKey(context: Context, keyCode: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager ?: return
        val down = android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, keyCode)
        val up = android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, keyCode)
        audioManager.dispatchMediaKeyEvent(down)
        audioManager.dispatchMediaKeyEvent(up)
    }

    private const val PREFS_NAME = "craft_wellbeing_session_timers"
    private const val KEY_DAY_ISO = "day_iso"
    private const val PREFIX_SESSION = "session_"
    private const val PREFIX_DAILY = "daily_"
}

class MindfulDelayCooldownTracker(
    private val gracePeriodMs: Long = 180_000L,
) {
    @Volatile
    var isOverlayShowing: Boolean = false
        private set

    var lastAllowedPackage: String? = null
        private set

    var lastAllowedTimestampMs: Long = 0L
        private set

    fun onOverlayShown() {
        isOverlayShowing = true
    }

    fun onOverlayClosedByUser() {
        isOverlayShowing = false
    }

    fun onOverlayCompleted(packageName: String, nowMs: Long = System.currentTimeMillis()) {
        isOverlayShowing = false
        lastAllowedPackage = packageName
        lastAllowedTimestampMs = nowMs
    }

    fun onReturnedToHome() {
        isOverlayShowing = false
        lastAllowedPackage = null
        lastAllowedTimestampMs = 0L
    }

    fun shouldTriggerDelay(packageName: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (isOverlayShowing) return false
        if (packageName == lastAllowedPackage && (nowMs - lastAllowedTimestampMs) in 0L until gracePeriodMs) {
            return false
        }
        return true
    }
}

