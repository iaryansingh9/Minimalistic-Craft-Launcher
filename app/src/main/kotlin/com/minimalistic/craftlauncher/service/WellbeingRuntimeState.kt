package com.minimalistic.craftlauncher.service

import android.content.Context
import android.content.SharedPreferences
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
 * Also maintains persistent per-app elapsed session timers and today's usage totals on-device so
 * switching away/back via Recents resumes exactly where the session left off rather than resetting.
 */
object WellbeingRuntimeState {

    private val _isAccessibilityRunning = MutableStateFlow(false)
    val isAccessibilityRunning: StateFlow<Boolean> = _isAccessibilityRunning.asStateFlow()

    private val _lockScreenRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val lockScreenRequests: SharedFlow<Unit> = _lockScreenRequests.asSharedFlow()

    private val _openNotificationsRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val openNotificationsRequests: SharedFlow<Unit> = _openNotificationsRequests.asSharedFlow()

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
        // Trigger first at thresholdMinutes, then every +30 min of further use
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

    private const val PREFS_NAME = "craft_wellbeing_session_timers"
    private const val KEY_DAY_ISO = "day_iso"
    private const val PREFIX_SESSION = "session_"
    private const val PREFIX_DAILY = "daily_"
}
