package com.minimalistic.craftlauncher.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.graphics.Color
import android.graphics.Rect
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.local.NotificationDbHelper
import com.minimalistic.craftlauncher.data.model.ActiveMediaSnapshot
import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.ThemeMode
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
 * - Enforcing Mindful Launch Delay & Persistent In-App Time Reminders (resumes across Recents/reopens)
 * - Rendering selected-apps-only Floating Progress Bar (4 non-cutout styles) + reverse corner countdown
 * - Maintaining the calibrated Circular Camera-Hole Ring & Unified Hub across apps (Always / Auto-Hide / Hidden)
 * - Detecting & backing out of full-screen YouTube Shorts / Instagram Reels without false-triggering long videos
 * - Performing optional Double-Tap to Lock Screen and Swipe-Down Notifications actions
 */
class CraftAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var prefsRepository: DataStorePreferencesRepository
    private lateinit var overlayManager: MindfulOverlayManager

    private val mainHandler = Handler(Looper.getMainLooper())
    private var currentPrefs: LauncherPreferences = LauncherPreferences()
    private var currentForegroundPkg: String? = null
    private var currentForegroundLabel: String = ""

    private val delayTracker = MindfulDelayCooldownTracker(gracePeriodMs = 180_000L)

    private val isDelayOverlayShowing: Boolean
        get() = delayTracker.isOverlayShowing

    private fun isWithinAllowedGracePeriod(pkg: String, nowMs: Long = System.currentTimeMillis()): Boolean =
        !delayTracker.shouldTriggerDelay(pkg, nowMs)

    private fun resetDelayGracePeriod() {
        delayTracker.lastAllowedPackage?.let { WellbeingRuntimeState.clearApproval(it) }
        delayTracker.onReturnedToHome()
    }
    private var cachedFilteredNotifCount: Int = 0
    private var cachedMediaSnapshot: ActiveMediaSnapshot = ActiveMediaSnapshot()
    private var lastTickMs: Long = 0L
    private var lastReelsBlockMs: Long = 0L
    private var reminderTriggeredForSession: Boolean = false
    private var tickerRunnable: Runnable? = null
    private var delayedReelsCheckRunnable: Runnable? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        WellbeingRuntimeState.ensureInitialized(applicationContext)
        prefsRepository = DataStorePreferencesRepository(applicationContext)
        overlayManager = MindfulOverlayManager(applicationContext)
        WellbeingRuntimeState.setAccessibilityRunning(true)

        serviceScope.launch {
            prefsRepository.preferences.collectLatest { prefs ->
                currentPrefs = prefs
                evaluateActiveWindowOnPreferenceUpdate()
            }
        }

        serviceScope.launch {
            NotificationDbHelper.getInstance(applicationContext).notifications.collectLatest { items ->
                cachedFilteredNotifCount = items.size
                refreshCameraOverlayIdleState(wakeOnAutoHide = !currentPrefs.floatingProgressBar && currentPrefs.unifyDetailsIntoPunchHoleWhenBarOff && items.isNotEmpty())
            }
        }

        serviceScope.launch {
            WellbeingRuntimeState.activeMedia.collectLatest { media ->
                cachedMediaSnapshot = media
                refreshCameraOverlayIdleState(
                    wakeOnAutoHide = !currentPrefs.floatingProgressBar &&
                        currentPrefs.unifyDetailsIntoPunchHoleWhenBarOff &&
                        media.hasMedia,
                )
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

        mainHandler.postDelayed({
            resolveActiveAppPackage()?.let { pkg ->
                handleForegroundPackageChanged(pkg)
            } ?: refreshCameraOverlayIdleState(wakeOnAutoHide = false)
        }, 250L)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val eventPkg = event.packageName?.toString() ?: return
        val eventType = event.eventType

        // Returning to launcher stops active ticking UI cleanly (without erasing persisted session progress)
        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventPkg == applicationContext.packageName
        ) {
            val cls = event.className?.toString().orEmpty()
            if (cls.contains("MainActivity")) {
                resetDelayGracePeriod()
                stopSessionTracking()
                // On launcher home screen Compose renders its own integrated interactive Camera Ring
                overlayManager.hideCameraHoleRing()
                return
            }
            // Do not treat our own WindowManager overlays as leaving the active app
            return
        }

        if (isDelayOverlayShowing || overlayManager.isDelayOverlayShowing()) {
            return
        }

        // Ignore transient overlays (keyboards/IME, SystemUI shade, permission dialogs) so active app HUD continues seamlessly
        val resolvedPkg = if (isTransientOverlayPackage(eventPkg)) {
            resolveActiveAppPackage()
        } else {
            eventPkg
        }

        if (resolvedPkg != null && !isTransientOverlayPackage(resolvedPkg)) {
            if (isHomeScreenPackage(resolvedPkg)) {
                resetDelayGracePeriod()
                stopSessionTracking()
                if (resolvedPkg == applicationContext.packageName) {
                    overlayManager.hideCameraHoleRing()
                }
                return
            }
            if (resolvedPkg != currentForegroundPkg &&
                (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
                    eventType == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED)
            ) {
                handleForegroundPackageChanged(resolvedPkg)
            }
        }

        val checkShortVideosPkg = when {
            isShortVideoCandidatePackage(eventPkg) -> eventPkg
            resolvedPkg != null && isShortVideoCandidatePackage(resolvedPkg) -> resolvedPkg
            else -> null
        }

        if (currentPrefs.shortVideosMasterEnabled && checkShortVideosPkg != null) {
            val className = event.className?.toString().orEmpty()
            checkAndBlockShortVideos(checkShortVideosPkg, className, allowDelayedRecheck = true)
        }
    }

    private fun isHomeScreenPackage(pkg: String): Boolean {
        if (pkg == applicationContext.packageName) return true
        val homeIntent = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_HOME)
        val defaultHomePkg = runCatching {
            packageManager.resolveActivity(homeIntent, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
                ?.activityInfo
                ?.packageName
        }.getOrNull()
        return pkg == defaultHomePkg
    }

    private fun evaluateActiveWindowOnPreferenceUpdate() {
        if (isDelayOverlayShowing || overlayManager.isDelayOverlayShowing()) return
        val activePkg = currentForegroundPkg ?: resolveActiveAppPackage()
        if (activePkg == null || activePkg == applicationContext.packageName || isTransientOverlayPackage(activePkg)) {
            if (activePkg == applicationContext.packageName) {
                overlayManager.hideCameraHoleRing()
            } else {
                refreshCameraOverlayIdleState(wakeOnAutoHide = false)
            }
            return
        }

        val label = resolveAppLabel(activePkg)
        if (!shouldRunFloatingOrReminder(activePkg) || !currentPrefs.floatingProgressBar) {
            overlayManager.hideFloatingProgressBar()
        }
        if (!shouldRunFloatingOrReminder(activePkg)) {
            stopProgressTicker()
            refreshCameraOverlayIdleState(wakeOnAutoHide = false)
        } else if (tickerRunnable == null) {
            currentForegroundPkg = activePkg
            currentForegroundLabel = label
            startInAppReminderSession(activePkg, label)
        } else {
            refreshCameraOverlayIdleState(wakeOnAutoHide = false)
        }

        if (currentPrefs.shortVideosMasterEnabled && isShortVideoCandidatePackage(activePkg)) {
            checkAndBlockShortVideos(activePkg, eventClassName = "", allowDelayedRecheck = false)
        }
    }

    private fun handleForegroundPackageChanged(pkg: String) {
        if (pkg == applicationContext.packageName || isTransientOverlayPackage(pkg)) return
        if (isDelayOverlayShowing || overlayManager.isDelayOverlayShowing()) return
        if (pkg == currentForegroundPkg && tickerRunnable != null) return

        currentForegroundPkg = pkg
        val label = resolveAppLabel(pkg)
        currentForegroundLabel = label
        reminderTriggeredForSession = false
        stopProgressTicker()

        // 1. Check active Block Now & Blocking Schedules
        val activeBlock = LauncherUtils.evaluateActiveBlock(
            packageName = pkg,
            appLabel = label,
            preferences = currentPrefs,
        )
        if (activeBlock != null) {
            overlayManager.hideFloatingProgressBar()
            performGlobalAction(GLOBAL_ACTION_HOME)
            overlayManager.showBlockedIntercept(
                appLabel = activeBlock.appLabel,
                blockedUntilText = activeBlock.blockedUntilText,
                onClose = { performGlobalAction(GLOBAL_ACTION_HOME) },
            )
            return
        }

        // 2. Check Mindful Launch Delay if app is monitored and not already allowed in grace period
        if (currentPrefs.mindfulLaunchDelayEnabled &&
            pkg in currentPrefs.mindfulMonitoredPackages &&
            !isWithinAllowedGracePeriod(pkg) &&
            !WellbeingRuntimeState.isTemporarilyApproved(pkg) &&
            overlayManager.canShowOverlay()
        ) {
            delayTracker.onOverlayShown()
            overlayManager.hideFloatingProgressBar()
            overlayManager.showMindfulDelayDialog(
                appLabel = label,
                delaySeconds = currentPrefs.mindfulDelaySeconds,
                onComplete = {
                    delayTracker.onOverlayCompleted(pkg)
                    WellbeingRuntimeState.approveTemporaryAccess(
                        pkg,
                        durationMs = currentPrefs.reminderIntervalMinutes * 60_000L + 60_000L,
                    )
                    startInAppReminderSession(pkg, label)
                },
                onClose = {
                    delayTracker.onOverlayClosedByUser()
                    currentForegroundPkg = null
                    performGlobalAction(GLOBAL_ACTION_HOME)
                },
                packageName = pkg,
            )
            return
        }

        // 3. Resume persistent In-App Time Reminder & Floating Progress Bar HUD
        if (shouldRunFloatingOrReminder(pkg)) {
            startInAppReminderSession(pkg, label)
        } else {
            overlayManager.hideFloatingProgressBar()
            refreshCameraOverlayIdleState(wakeOnAutoHide = false)
        }
    }

    private fun shouldRunFloatingOrReminder(pkg: String): Boolean {
        if (isUtilitySystemPackage(pkg)) return false
        if (pkg in currentPrefs.mindfulMonitoredPackages) {
            return currentPrefs.inAppReminderActive || currentPrefs.floatingProgressBar
        }
        return currentPrefs.inAppReminderActive &&
            currentPrefs.floatingProgressBar &&
            currentPrefs.floatingProgressBarAllApps
    }

    private fun startInAppReminderSession(pkg: String, label: String) {
        if (!shouldRunFloatingOrReminder(pkg)) {
            overlayManager.hideFloatingProgressBar()
            return
        }
        WellbeingRuntimeState.ensureInitialized(applicationContext)
        lastTickMs = System.currentTimeMillis()
        reminderTriggeredForSession = false
        stopProgressTicker()

        var firstTick = true
        val ticker = object : Runnable {
            override fun run() {
                if (!shouldRunFloatingOrReminder(pkg)) {
                    overlayManager.hideFloatingProgressBar()
                    return
                }
                if (isDelayOverlayShowing || overlayManager.isDelayOverlayShowing()) {
                    return
                }
                val activeWindowPkg = resolveActiveAppPackage()
                if (activeWindowPkg == applicationContext.packageName) {
                    stopSessionTracking()
                    overlayManager.hideCameraHoleRing()
                    return
                }
                if (currentForegroundPkg != pkg) {
                    overlayManager.hideFloatingProgressBar()
                    return
                }

                val now = System.currentTimeMillis()
                val delta = if (firstTick) 0L else (now - lastTickMs).coerceIn(0L, 2_500L)
                lastTickMs = now

                val limitMs = currentPrefs.reminderIntervalMinutes.coerceAtLeast(1) * 60_000L
                val totalElapsed = WellbeingRuntimeState.addSessionElapsedMs(pkg, delta)
                val accentColor = resolveThemeAccentArgb(currentPrefs)
                val pureBlack = isPureBlackTheme(currentPrefs)

                if (currentPrefs.floatingProgressBar) {
                    overlayManager.updateFloatingProgressBar(
                        elapsedMs = totalElapsed,
                        limitMs = limitMs,
                        style = currentPrefs.floatingBarStyle,
                        accentArgb = accentColor,
                        isPureBlack = pureBlack,
                    )
                } else {
                    overlayManager.hideFloatingProgressBar()
                }

                val remainingMs = (limitMs - totalElapsed).coerceAtLeast(0L)
                val unifyInHole = !currentPrefs.floatingProgressBar && currentPrefs.unifyDetailsIntoPunchHoleWhenBarOff
                val unifiedTimerNotice = if (unifyInHole) {
                    "$label · ${LauncherUtils.formatElapsedMmSs(remainingMs)} left"
                } else {
                    null
                }
                overlayManager.updateCameraHoleRing(
                    visibility = currentPrefs.cameraRingVisibility,
                    accentArgb = accentColor,
                    isPureBlack = pureBlack,
                    activeLabel = label,
                    remainingText = LauncherUtils.formatElapsedMmSs(remainingMs),
                    progressFraction = (totalElapsed.toFloat() / limitMs.coerceAtLeast(1L)).coerceIn(0f, 1f),
                    batteryPercent = readBatteryPercent(),
                    filteredNotificationsCount = cachedFilteredNotifCount,
                    wakeOnAutoHide = firstTick,
                    offsetXDp = currentPrefs.cameraRingOffsetX,
                    offsetYDp = currentPrefs.cameraRingOffsetY,
                    scale = currentPrefs.cameraRingScale,
                    mediaSummary = formatActiveMediaSummary(),
                    unifiedNotice = unifiedTimerNotice,
                )
                firstTick = false

                // Heavy daily use alert across cumulative foreground usage today
                if (currentPrefs.inAppReminderActive &&
                    WellbeingRuntimeState.shouldTriggerHeavyUseWarning(
                        pkg,
                        currentPrefs.dailyHeavyUseWarningMinutes,
                    )
                ) {
                    val dailyMins = WellbeingRuntimeState.getDailyElapsedMinutes(pkg)
                    overlayManager.showHeavyUsageWarning(
                        appLabel = label,
                        dailyMinutes = dailyMins,
                        onCloseApp = {
                            stopSessionTracking()
                            performGlobalAction(GLOBAL_ACTION_HOME)
                        },
                        onDismiss = {},
                    )
                }

                if (totalElapsed >= limitMs && !reminderTriggeredForSession) {
                    if (currentPrefs.inAppReminderActive &&
                        (pkg in currentPrefs.mindfulMonitoredPackages || !currentPrefs.floatingProgressBarAllApps)
                    ) {
                        reminderTriggeredForSession = true
                        triggerTimeOverAction(pkg, label)
                    } else {
                        // Reset cleanly for next cycle on All-Apps HUD or non-interrupt bar mode
                        WellbeingRuntimeState.resetSessionElapsedMs(pkg)
                        mainHandler.postDelayed(this, 1_000L)
                    }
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

        // Session limit reached — clear accumulated timer so post-block/extension cycle starts cleanly at 0
        WellbeingRuntimeState.resetSessionElapsedMs(pkg)
        WellbeingRuntimeState.clearApproval(pkg)

        if (action == TimeOverAction.EXIT_AND_BLOCK) {
            stopSessionTracking()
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
            performGlobalAction(GLOBAL_ACTION_HOME)
            overlayManager.showBlockedIntercept(
                appLabel = label,
                blockedUntilText = LauncherUtils.formatEpochToBlockedUntil(blockUntil),
                onClose = { performGlobalAction(GLOBAL_ACTION_HOME) },
            )
            return
        }

        overlayManager.showTimeOverReminder(
            appLabel = label,
            action = action,
            exitBlockMinutes = exitMinutes,
            onExtend = {
                WellbeingRuntimeState.resetSessionElapsedMs(pkg)
                reminderTriggeredForSession = false
                delayTracker.onOverlayCompleted(pkg)
                WellbeingRuntimeState.approveTemporaryAccess(
                    pkg,
                    durationMs = currentPrefs.reminderIntervalMinutes * 60_000L + 60_000L,
                )
                startInAppReminderSession(pkg, label)
            },
            onExitAndBlock = {
                WellbeingRuntimeState.resetSessionElapsedMs(pkg)
                stopSessionTracking()
                performGlobalAction(GLOBAL_ACTION_HOME)
            },
            onOnlyRemind = {
                WellbeingRuntimeState.resetSessionElapsedMs(pkg)
                reminderTriggeredForSession = false
                startInAppReminderSession(pkg, label)
            },
        )
    }

    private fun checkAndBlockShortVideos(
        pkg: String,
        eventClassName: String,
        allowDelayedRecheck: Boolean,
    ) {
        val platform = resolveShortVideoPlatform(pkg) ?: return
        val shouldCheck = when (platform) {
            ShortVideoPlatform.YOUTUBE -> currentPrefs.blockYoutubeShorts
            ShortVideoPlatform.INSTAGRAM -> currentPrefs.blockInstagramReels
            ShortVideoPlatform.FACEBOOK -> currentPrefs.blockFacebookReels
            ShortVideoPlatform.SNAPCHAT -> currentPrefs.blockSnapchatSpotlight
        }
        if (!shouldCheck) return

        val now = System.currentTimeMillis()
        if (now - lastReelsBlockMs < SHORT_BLOCK_COOLDOWN_MS) return

        val roots = collectCandidateRoots(pkg)
        if (roots.isEmpty()) return
        val dm = resources.displayMetrics
        val snapshots = ShortVideoDetector.collectSnapshots(roots)
        val detected = ShortVideoDetector.isShortVideoActive(
            platform = platform,
            eventClassName = eventClassName,
            nodes = snapshots,
            screenW = dm.widthPixels,
            screenH = dm.heightPixels,
        )

        if (detected) {
            performShortVideoBlock(pkg, roots, showBanner = true)
            if (allowDelayedRecheck) {
                scheduleFollowUpShortVideoExit(pkg, platform)
            }
        } else if (allowDelayedRecheck) {
            delayedReelsCheckRunnable?.let { mainHandler.removeCallbacks(it) }
            val recheck = Runnable {
                if (!currentPrefs.shortVideosMasterEnabled) return@Runnable
                val activePkg = resolveActiveAppPackage() ?: return@Runnable
                if (activePkg != pkg) return@Runnable
                val activeRoots = collectCandidateRoots(pkg)
                if (activeRoots.isEmpty()) return@Runnable
                val recheckSnapshots = ShortVideoDetector.collectSnapshots(activeRoots)
                val stillDetected = ShortVideoDetector.isShortVideoActive(
                    platform = platform,
                    eventClassName = "",
                    nodes = recheckSnapshots,
                    screenW = dm.widthPixels,
                    screenH = dm.heightPixels,
                )
                if (stillDetected) {
                    performShortVideoBlock(pkg, activeRoots, showBanner = true)
                }
            }
            delayedReelsCheckRunnable = recheck
            mainHandler.postDelayed(recheck, 360L)
        }
    }

    private fun performShortVideoBlock(
        pkg: String,
        roots: List<AccessibilityNodeInfo>,
        showBanner: Boolean,
    ) {
        val now = System.currentTimeMillis()
        if (now - lastReelsBlockMs < SHORT_BLOCK_COOLDOWN_MS) return
        lastReelsBlockMs = now

        val switchedViaTab = trySwitchToBottomHomeTab(roots)
        if (!switchedViaTab) {
            performGlobalAction(GLOBAL_ACTION_BACK)
        }
        if (showBanner) {
            val toastText = getString(R.string.short_videos_blocked_toast)
            if (overlayManager.canShowOverlay()) {
                if (!currentPrefs.floatingProgressBar && currentPrefs.unifyDetailsIntoPunchHoleWhenBarOff) {
                    overlayManager.updateCameraHoleRing(
                        visibility = currentPrefs.cameraRingVisibility,
                        accentArgb = resolveThemeAccentArgb(currentPrefs),
                        isPureBlack = isPureBlackTheme(currentPrefs),
                        activeLabel = currentForegroundLabel.ifBlank { null },
                        remainingText = null,
                        progressFraction = 0f,
                        batteryPercent = readBatteryPercent(),
                        filteredNotificationsCount = cachedFilteredNotifCount,
                        wakeOnAutoHide = true,
                        offsetXDp = currentPrefs.cameraRingOffsetX,
                        offsetYDp = currentPrefs.cameraRingOffsetY,
                        scale = currentPrefs.cameraRingScale,
                        mediaSummary = formatActiveMediaSummary(),
                        unifiedNotice = toastText,
                    )
                } else {
                    overlayManager.showFloatingBanner(toastText)
                }
            } else {
                mainHandler.post {
                    Toast.makeText(applicationContext, toastText, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun scheduleFollowUpShortVideoExit(
        pkg: String,
        platform: ShortVideoPlatform,
    ) {
        mainHandler.postDelayed({
            if (!currentPrefs.shortVideosMasterEnabled) return@postDelayed
            val activePkg = resolveActiveAppPackage() ?: return@postDelayed
            if (activePkg != pkg) return@postDelayed
            val activeRoots = collectCandidateRoots(pkg)
            if (activeRoots.isEmpty()) return@postDelayed
            val dm = resources.displayMetrics
            val snapshots = ShortVideoDetector.collectSnapshots(activeRoots)
            val stillInShorts = ShortVideoDetector.isShortVideoActive(
                platform = platform,
                eventClassName = "",
                nodes = snapshots,
                screenW = dm.widthPixels,
                screenH = dm.heightPixels,
            )
            if (stillInShorts) {
                if (!trySwitchToBottomHomeTab(activeRoots)) {
                    performGlobalAction(GLOBAL_ACTION_BACK)
                }
            }
        }, 560L)
    }

    /**
     * When user tapped the Shorts/Reels bottom tab inside an already-open app, clicking the
     * "Home" tab leaves Shorts safely without accidentally closing the entire app via BACK.
     */
    private fun trySwitchToBottomHomeTab(roots: List<AccessibilityNodeInfo>): Boolean {
        val screenH = resources.displayMetrics.heightPixels
        if (screenH <= 0) return false
        val rect = Rect()
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        for (root in roots) {
            queue.clear()
            queue.add(root)
            var visited = 0
            while (queue.isNotEmpty() && visited < 400) {
                val node = queue.removeFirst()
                visited++
                runCatching { node.getBoundsInScreen(rect) }.onFailure { rect.setEmpty() }
                if (node.isVisibleToUser &&
                    rect.top >= (screenH * 0.74f) &&
                    rect.height() in 1..(screenH * 0.24f).toInt()
                ) {
                    val id = node.viewIdResourceName.orEmpty().lowercase()
                    val desc = node.contentDescription?.toString()?.trim()?.lowercase().orEmpty()
                    val text = node.text?.toString()?.trim()?.lowercase().orEmpty()
                    val isHomeTab = id.contains("pivot_home") ||
                        id.contains("feed_tab") ||
                        desc == "home" ||
                        desc.startsWith("home,") ||
                        text == "home"
                    if (isHomeTab && node.isClickable && !node.isSelected) {
                        if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                            return true
                        }
                    }
                }
                for (i in 0 until node.childCount) {
                    node.getChild(i)?.let { queue.addLast(it) }
                }
            }
        }
        return false
    }

    private fun collectCandidateRoots(pkg: String): List<AccessibilityNodeInfo> {
        val list = ArrayList<AccessibilityNodeInfo>(3)
        rootInActiveWindow?.let { root ->
            if (root.packageName?.toString() == pkg || list.isEmpty()) {
                list.add(root)
            }
        }
        runCatching {
            windows?.forEach { window ->
                val winRoot = window.root ?: return@forEach
                if (winRoot.packageName?.toString() == pkg && list.none { it == winRoot }) {
                    list.add(winRoot)
                }
            }
        }
        return list
    }

    private fun refreshCameraOverlayIdleState(wakeOnAutoHide: Boolean) {
        val activePkg = currentForegroundPkg ?: resolveActiveAppPackage()
        if (activePkg == applicationContext.packageName) {
            overlayManager.hideCameraHoleRing()
            return
        }
        val unifyInHole = !currentPrefs.floatingProgressBar && currentPrefs.unifyDetailsIntoPunchHoleWhenBarOff
        val unifiedNotice = if (unifyInHole && cachedFilteredNotifCount > 0) {
            "$cachedFilteredNotifCount notification(s) filtered"
        } else {
            null
        }
        overlayManager.updateCameraHoleRing(
            visibility = currentPrefs.cameraRingVisibility,
            accentArgb = resolveThemeAccentArgb(currentPrefs),
            isPureBlack = isPureBlackTheme(currentPrefs),
            activeLabel = null,
            remainingText = null,
            progressFraction = 0f,
            batteryPercent = readBatteryPercent(),
            filteredNotificationsCount = cachedFilteredNotifCount,
            wakeOnAutoHide = wakeOnAutoHide,
            offsetXDp = currentPrefs.cameraRingOffsetX,
            offsetYDp = currentPrefs.cameraRingOffsetY,
            scale = currentPrefs.cameraRingScale,
            mediaSummary = formatActiveMediaSummary(),
            unifiedNotice = unifiedNotice,
        )
    }

    private fun formatActiveMediaSummary(): String? {
        if (!cachedMediaSnapshot.hasMedia) return null
        val stateTag = if (cachedMediaSnapshot.isPlaying) "Playing" else "Paused"
        val artistPart = if (cachedMediaSnapshot.artist.isNotBlank()) {
            " — ${cachedMediaSnapshot.artist}"
        } else {
            ""
        }
        return "$stateTag · ${cachedMediaSnapshot.title}$artistPart"
    }

    private fun resolveThemeAccentArgb(prefs: LauncherPreferences): Int {
        if (prefs.monochromeMode) return Color.WHITE
        return when (prefs.themeMode) {
            ThemeMode.AURORA_DARK -> Color.parseColor("#A9E6C4")
            ThemeMode.AURORA_LIGHT, ThemeMode.LIGHT -> Color.parseColor("#18795B")
            ThemeMode.GREEN_TINT -> Color.parseColor("#9CE5B4")
            ThemeMode.CUSTOM -> prefs.customAccentColorArgb.toInt()
            ThemeMode.OLED_BLACK, ThemeMode.GRAY_SLATE, ThemeMode.DARK -> Color.WHITE
            ThemeMode.SYSTEM -> Color.parseColor("#A9E6C4")
        }
    }

    private fun isPureBlackTheme(prefs: LauncherPreferences): Boolean {
        return prefs.monochromeMode ||
            prefs.themeMode == ThemeMode.OLED_BLACK ||
            prefs.themeMode == ThemeMode.GRAY_SLATE ||
            prefs.themeMode == ThemeMode.DARK
    }

    private fun readBatteryPercent(): Int {
        val bm = getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return 100
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
    }

    private fun resolveShortVideoPlatform(pkg: String): ShortVideoPlatform? = when {
        isYouTubePackage(pkg) -> ShortVideoPlatform.YOUTUBE
        isInstagramPackage(pkg) -> ShortVideoPlatform.INSTAGRAM
        isFacebookPackage(pkg) -> ShortVideoPlatform.FACEBOOK
        isSnapchatPackage(pkg) -> ShortVideoPlatform.SNAPCHAT
        else -> null
    }

    private fun resolveActiveAppPackage(): String? {
        val activeRootPkg = rootInActiveWindow?.packageName?.toString()
        if (activeRootPkg != null && !isTransientOverlayPackage(activeRootPkg)) {
            return activeRootPkg
        }
        val windowList = runCatching { windows }.getOrNull() ?: return activeRootPkg
        for (window in windowList) {
            val pkg = window.root?.packageName?.toString() ?: continue
            if (!isTransientOverlayPackage(pkg) && pkg != applicationContext.packageName) {
                return pkg
            }
        }
        return activeRootPkg
    }

    private fun stopSessionTracking() {
        currentForegroundPkg = null
        currentForegroundLabel = ""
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

    private fun isTransientOverlayPackage(pkg: String): Boolean {
        if (pkg == "com.android.systemui" || pkg == "android") return true
        val lower = pkg.lowercase()
        return lower.contains("inputmethod") ||
            lower.contains("keyboard") ||
            lower.contains("gboard") ||
            lower.contains("honeyboard") ||
            lower.contains("swiftkey") ||
            lower.contains("permissioncontroller") ||
            lower.contains("packageinstaller")
    }

    private fun isUtilitySystemPackage(pkg: String): Boolean {
        return pkg == applicationContext.packageName ||
            pkg == "com.android.settings" ||
            isTransientOverlayPackage(pkg)
    }

    private fun isShortVideoCandidatePackage(pkg: String): Boolean =
        resolveShortVideoPlatform(pkg) != null

    private fun isYouTubePackage(pkg: String): Boolean =
        pkg == PKG_YOUTUBE || pkg == "app.revanced.android.youtube"

    private fun isInstagramPackage(pkg: String): Boolean =
        pkg == PKG_INSTAGRAM

    private fun isFacebookPackage(pkg: String): Boolean =
        pkg == PKG_FACEBOOK || pkg == "com.facebook.lite"

    private fun isSnapchatPackage(pkg: String): Boolean =
        pkg == PKG_SNAPCHAT

    override fun onInterrupt() {
        stopSessionTracking()
        overlayManager.hideCameraHoleRing()
    }

    override fun onDestroy() {
        super.onDestroy()
        WellbeingRuntimeState.setAccessibilityRunning(false)
        delayedReelsCheckRunnable?.let { mainHandler.removeCallbacks(it) }
        stopSessionTracking()
        overlayManager.hideCameraHoleRing()
        serviceScope.cancel()
    }

    private companion object {
        const val SHORT_BLOCK_COOLDOWN_MS = 1_400L
        const val PKG_YOUTUBE = "com.google.android.youtube"
        const val PKG_INSTAGRAM = "com.instagram.android"
        const val PKG_FACEBOOK = "com.facebook.katana"
        const val PKG_SNAPCHAT = "com.snapchat.android"
    }
}
