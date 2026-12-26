package com.minimalistic.craftlauncher.service

import android.accessibilityservice.AccessibilityService
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.TimeOverAction
import com.minimalistic.craftlauncher.data.repository.DataStorePreferencesRepository
import com.minimalistic.craftlauncher.util.LauncherUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Local on-device Accessibility Service ("Precision Mode") for:
 * - Detecting blocked apps and showing the "Ouch!" digital detox intercept
 * - Enforcing Mindful Launch Delay & In-App Time Reminders with floating progress bar
 * - Detecting & backing out of YouTube Shorts / Instagram Reels / Facebook Reels / Snapchat Spotlight
 * - Performing optional Double-Tap to Lock Screen and Swipe-Down Notifications actions
 */
class CraftAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var prefsRepository: DataStorePreferencesRepository
    private lateinit var overlayManager: MindfulOverlayManager

    private val mainHandler = Handler(Looper.getMainLooper())
    private var currentPrefs: LauncherPreferences = LauncherPreferences()
    private var currentForegroundPkg: String? = null
    private var foregroundStartMs: Long = 0L
    private var lastReelsBlockMs: Long = 0L
    private var reminderTriggeredForSession: Boolean = false
    private var tickerRunnable: Runnable? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        prefsRepository = DataStorePreferencesRepository(applicationContext)
        overlayManager = MindfulOverlayManager(applicationContext)
        WellbeingRuntimeState.setAccessibilityRunning(true)

        serviceScope.launch {
            prefsRepository.preferences.collectLatest { prefs ->
                currentPrefs = prefs
            }
        }

        serviceScope.launch {
            WellbeingRuntimeState.lockScreenRequests.collectLatest {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
                }
            }
        }

        serviceScope.launch {
            WellbeingRuntimeState.openNotificationsRequests.collectLatest {
                performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString() ?: return

        if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            if (pkg != applicationContext.packageName && !isSystemUiPackage(pkg)) {
                handleForegroundPackageChanged(pkg)
            } else if (pkg == applicationContext.packageName) {
                stopSessionTracking()
            }
        }

        if (currentPrefs.shortVideosMasterEnabled &&
            (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                event.eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED ||
                event.eventType == AccessibilityEvent.TYPE_VIEW_SCROLLED)
        ) {
            checkAndBlockShortVideos(pkg)
        }
    }

    private fun handleForegroundPackageChanged(pkg: String) {
        if (pkg == currentForegroundPkg) return
        currentForegroundPkg = pkg
        foregroundStartMs = System.currentTimeMillis()
        reminderTriggeredForSession = false
        stopProgressTicker()

        val label = resolveAppLabel(pkg)

        // 1. Check active Block Now & Blocking Schedules
        val activeBlock = LauncherUtils.evaluateActiveBlock(
            packageName = pkg,
            appLabel = label,
            preferences = currentPrefs,
        )
        if (activeBlock != null) {
            performGlobalAction(GLOBAL_ACTION_HOME)
            overlayManager.showBlockedIntercept(
                appLabel = activeBlock.appLabel,
                blockedUntilText = activeBlock.blockedUntilText,
                onClose = { performGlobalAction(GLOBAL_ACTION_HOME) },
            )
            return
        }

        // 2. Check Mindful Launch Delay if app is monitored and not just approved
        if (currentPrefs.mindfulLaunchDelayEnabled &&
            pkg in currentPrefs.mindfulMonitoredPackages &&
            !WellbeingRuntimeState.isTemporarilyApproved(pkg) &&
            overlayManager.canShowOverlay()
        ) {
            overlayManager.showMindfulDelayDialog(
                appLabel = label,
                delaySeconds = currentPrefs.mindfulDelaySeconds,
                onComplete = {
                    WellbeingRuntimeState.approveTemporaryAccess(
                        pkg,
                        durationMs = currentPrefs.reminderIntervalMinutes * 60_000L + 60_000L,
                    )
                    startInAppReminderSession(pkg, label)
                },
                onClose = {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                },
            )
            return
        }

        // 3. Start In-App Time Reminder & Floating Progress Bar if monitored
        if (currentPrefs.inAppReminderActive && pkg in currentPrefs.mindfulMonitoredPackages) {
            startInAppReminderSession(pkg, label)
        }
    }

    private fun startInAppReminderSession(pkg: String, label: String) {
        if (!currentPrefs.inAppReminderActive) return
        foregroundStartMs = System.currentTimeMillis()
        reminderTriggeredForSession = false
        stopProgressTicker()

        val ticker = object : Runnable {
            override fun run() {
                if (currentForegroundPkg != pkg || !currentPrefs.inAppReminderActive) {
                    overlayManager.hideFloatingProgressBar()
                    return
                }
                val limitMs = currentPrefs.reminderIntervalMinutes.coerceAtLeast(1) * 60_000L
                val elapsed = System.currentTimeMillis() - foregroundStartMs
                val pct = ((elapsed.toDouble() / limitMs.toDouble()) * 100.0).toInt().coerceIn(0, 100)

                if (currentPrefs.floatingProgressBar) {
                    overlayManager.updateFloatingProgressBar(pct)
                } else {
                    overlayManager.hideFloatingProgressBar()
                }

                if (elapsed >= limitMs && !reminderTriggeredForSession) {
                    reminderTriggeredForSession = true
                    triggerTimeOverAction(pkg, label)
                } else {
                    mainHandler.postDelayed(this, 1_000L)
                }
            }
        }
        tickerRunnable = ticker
        mainHandler.post(ticker)
    }

    private fun triggerTimeOverAction(pkg: String, label: String) {
        val action = currentPrefs.timeOverAction
        val exitMinutes = currentPrefs.exitAndBlockMinutes
        overlayManager.showTimeOverReminder(
            appLabel = label,
            action = action,
            exitBlockMinutes = exitMinutes,
            onExtend = {
                foregroundStartMs = System.currentTimeMillis()
                reminderTriggeredForSession = false
                WellbeingRuntimeState.approveTemporaryAccess(pkg)
                startInAppReminderSession(pkg, label)
            },
            onExitAndBlock = {
                stopSessionTracking()
                performGlobalAction(GLOBAL_ACTION_HOME)
                if (action == TimeOverAction.EXIT_AND_BLOCK) {
                    val blockUntil = System.currentTimeMillis() + exitMinutes * 60_000L
                    serviceScope.launch {
                        prefsRepository.blockApps(
                            listOf(
                                BlockedAppEntry(
                                    packageName = pkg,
                                    appLabel = label,
                                    blockedUntilEpochMs = blockUntil,
                                    reason = "In-app time limit",
                                ),
                            ),
                        )
                    }
                }
            },
            onOnlyRemind = {
                overlayManager.hideFloatingProgressBar()
            },
        )
    }

    private fun checkAndBlockShortVideos(pkg: String) {
        val shouldCheck = when (pkg) {
            PKG_YOUTUBE -> currentPrefs.blockYoutubeShorts
            PKG_INSTAGRAM -> currentPrefs.blockInstagramReels
            PKG_FACEBOOK -> currentPrefs.blockFacebookReels
            PKG_SNAPCHAT -> currentPrefs.blockSnapchatSpotlight
            else -> false
        }
        if (!shouldCheck) return

        val now = System.currentTimeMillis()
        if (now - lastReelsBlockMs < 1_200L) return

        val root = rootInActiveWindow ?: return
        val detected = when (pkg) {
            PKG_YOUTUBE -> detectYoutubeShorts(root)
            PKG_INSTAGRAM -> detectInstagramReels(root)
            PKG_FACEBOOK -> detectFacebookReels(root)
            PKG_SNAPCHAT -> detectSnapchatSpotlight(root)
            else -> false
        }

        if (detected) {
            lastReelsBlockMs = now
            performGlobalAction(GLOBAL_ACTION_BACK)
            val toastText = getString(R.string.short_videos_blocked_toast)
            if (overlayManager.canShowOverlay()) {
                overlayManager.showFloatingBanner(toastText)
            } else {
                mainHandler.post {
                    Toast.makeText(applicationContext, toastText, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun detectYoutubeShorts(root: AccessibilityNodeInfo): Boolean {
        return hasMatchingNode(root, maxNodes = 80) { node ->
            val id = node.viewIdResourceName.orEmpty().lowercase()
            val desc = node.contentDescription?.toString().orEmpty().lowercase()
            id.contains("reel_recycler") ||
                id.contains("reel_player") ||
                id.contains("reel_watch_fragment") ||
                id.contains("shorts_player") ||
                (node.isSelected && (desc == "shorts" || id.contains("pivot_shorts")))
        }
    }

    private fun detectInstagramReels(root: AccessibilityNodeInfo): Boolean {
        return hasMatchingNode(root, maxNodes = 80) { node ->
            val id = node.viewIdResourceName.orEmpty().lowercase()
            val desc = node.contentDescription?.toString().orEmpty().lowercase()
            id.contains("clips_viewer") ||
                id.contains("clips_video_container") ||
                id.contains("clips_swipe_refresh") ||
                (node.isSelected && (desc == "reels" || id.contains("clips_tab")))
        }
    }

    private fun detectFacebookReels(root: AccessibilityNodeInfo): Boolean {
        return hasMatchingNode(root, maxNodes = 70) { node ->
            val id = node.viewIdResourceName.orEmpty().lowercase()
            val desc = node.contentDescription?.toString().orEmpty().lowercase()
            id.contains("fb_shorts") ||
                id.contains("reels_viewer") ||
                (node.isSelected && desc == "reels")
        }
    }

    private fun detectSnapchatSpotlight(root: AccessibilityNodeInfo): Boolean {
        return hasMatchingNode(root, maxNodes = 70) { node ->
            val id = node.viewIdResourceName.orEmpty().lowercase()
            val desc = node.contentDescription?.toString().orEmpty().lowercase()
            id.contains("spotlight") || (node.isSelected && desc == "spotlight")
        }
    }

    private fun hasMatchingNode(
        root: AccessibilityNodeInfo,
        maxNodes: Int,
        predicate: (AccessibilityNodeInfo) -> Boolean,
    ): Boolean {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.add(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < maxNodes) {
            val node = queue.removeFirst()
            visited++
            if (predicate(node)) return true
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { queue.addLast(it) }
            }
        }
        return false
    }

    private fun stopSessionTracking() {
        currentForegroundPkg = null
        stopProgressTicker()
        overlayManager.hideFloatingProgressBar()
        overlayManager.dismissModal()
    }

    private fun stopProgressTicker() {
        tickerRunnable?.let { mainHandler.removeCallbacks(it) }
        tickerRunnable = null
    }

    private fun resolveAppLabel(packageName: String): String {
        return runCatching {
            val info = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(info).toString().ifBlank { packageName }
        }.getOrDefault(packageName)
    }

    private fun isSystemUiPackage(pkg: String): Boolean {
        return pkg == "com.android.systemui" ||
            pkg == "com.android.settings" ||
            pkg == "android"
    }

    override fun onInterrupt() {
        stopSessionTracking()
    }

    override fun onDestroy() {
        super.onDestroy()
        WellbeingRuntimeState.setAccessibilityRunning(false)
        stopSessionTracking()
        serviceScope.cancel()
    }

    private companion object {
        const val PKG_YOUTUBE = "com.google.android.youtube"
        const val PKG_INSTAGRAM = "com.instagram.android"
        const val PKG_FACEBOOK = "com.facebook.katana"
        const val PKG_SNAPCHAT = "com.snapchat.android"
    }
}
