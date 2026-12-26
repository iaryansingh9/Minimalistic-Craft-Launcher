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
 * - Enforcing Mindful Launch Delay & Persistent In-App Time Reminders (resumes across Recents/reopens)
 * - Rendering frameless thin Floating Progress Line + Reverse Countdown HUD + Daily Heavy Use warnings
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
    private var currentForegroundLabel: String = ""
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
            }
        }, 250L)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val eventPkg = event.packageName?.toString() ?: return
        val eventType = event.eventType

        // Returning to launcher stops active ticking UI cleanly (WITHOUT erasing persistent elapsed progress)
        if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventPkg == applicationContext.packageName
        ) {
            val cls = event.className?.toString().orEmpty()
            if (cls.contains("MainActivity") || rootInActiveWindow?.packageName?.toString() == applicationContext.packageName) {
                stopSessionTracking()
                return
            }
        }

        // Ignore transient overlays (keyboards/IME, SystemUI shade, permission dialogs) so active app HUD continues seamlessly
        val resolvedPkg = if (isTransientOverlayPackage(eventPkg)) {
            resolveActiveAppPackage()
        } else {
            eventPkg
        }

        if (resolvedPkg != null && !isTransientOverlayPackage(resolvedPkg)) {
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

    private fun evaluateActiveWindowOnPreferenceUpdate() {
        val activePkg = currentForegroundPkg ?: resolveActiveAppPackage() ?: return
        if (activePkg == applicationContext.packageName || isTransientOverlayPackage(activePkg)) return

        val label = resolveAppLabel(activePkg)
        if (!currentPrefs.inAppReminderActive || !currentPrefs.floatingProgressBar) {
            overlayManager.hideFloatingProgressBar()
        } else if (shouldRunFloatingOrReminder(activePkg) && tickerRunnable == null) {
            currentForegroundPkg = activePkg
            currentForegroundLabel = label
            startInAppReminderSession(activePkg, label)
        }

        if (currentPrefs.shortVideosMasterEnabled && isShortVideoCandidatePackage(activePkg)) {
            checkAndBlockShortVideos(activePkg, eventClassName = "", allowDelayedRecheck = false)
        }
    }

    private fun handleForegroundPackageChanged(pkg: String) {
        if (pkg == applicationContext.packageName || isTransientOverlayPackage(pkg)) return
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

        // 2. Check Mindful Launch Delay if app is monitored and not just approved
        if (currentPrefs.mindfulLaunchDelayEnabled &&
            pkg in currentPrefs.mindfulMonitoredPackages &&
            !WellbeingRuntimeState.isTemporarilyApproved(pkg) &&
            overlayManager.canShowOverlay()
        ) {
            overlayManager.hideFloatingProgressBar()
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

        // 3. Resume persistent In-App Time Reminder & thin Floating Progress Line HUD
        if (shouldRunFloatingOrReminder(pkg)) {
            startInAppReminderSession(pkg, label)
        } else {
            overlayManager.hideFloatingProgressBar()
        }
    }

    private fun shouldRunFloatingOrReminder(pkg: String): Boolean {
        if (!currentPrefs.inAppReminderActive) return false
        if (pkg in currentPrefs.mindfulMonitoredPackages) return true
        return currentPrefs.floatingProgressBar &&
            currentPrefs.floatingProgressBarAllApps &&
            !isUtilitySystemPackage(pkg)
    }

    private fun startInAppReminderSession(pkg: String, label: String) {
        if (!currentPrefs.inAppReminderActive) return
        WellbeingRuntimeState.ensureInitialized(applicationContext)
        lastTickMs = System.currentTimeMillis()
        reminderTriggeredForSession = false
        stopProgressTicker()

        val ticker = object : Runnable {
            override fun run() {
                if (!currentPrefs.inAppReminderActive) {
                    overlayManager.hideFloatingProgressBar()
                    return
                }
                val activeWindowPkg = resolveActiveAppPackage()
                if (activeWindowPkg == applicationContext.packageName) {
                    stopSessionTracking()
                    return
                }
                if (currentForegroundPkg != pkg) {
                    overlayManager.hideFloatingProgressBar()
                    return
                }

                val now = System.currentTimeMillis()
                val delta = (now - lastTickMs).coerceIn(0L, 2_500L)
                lastTickMs = now

                val limitMs = currentPrefs.reminderIntervalMinutes.coerceAtLeast(1) * 60_000L
                val totalElapsed = WellbeingRuntimeState.addSessionElapsedMs(pkg, delta)

                if (currentPrefs.floatingProgressBar) {
                    overlayManager.updateFloatingProgressBar(
                        elapsedMs = totalElapsed,
                        limitMs = limitMs,
                    )
                } else {
                    overlayManager.hideFloatingProgressBar()
                }

                // Heavy daily use alert across cumulative foreground usage today
                if (WellbeingRuntimeState.shouldTriggerHeavyUseWarning(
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
                    if (pkg in currentPrefs.mindfulMonitoredPackages || !currentPrefs.floatingProgressBarAllApps) {
                        reminderTriggeredForSession = true
                        triggerTimeOverAction(pkg, label)
                    } else {
                        // Reset cleanly for next cycle on non-monitored apps using All-Apps HUD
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
        val shouldCheck = when {
            isYouTubePackage(pkg) -> currentPrefs.blockYoutubeShorts
            isInstagramPackage(pkg) -> currentPrefs.blockInstagramReels
            isFacebookPackage(pkg) -> currentPrefs.blockFacebookReels
            isSnapchatPackage(pkg) -> currentPrefs.blockSnapchatSpotlight
            else -> false
        }
        if (!shouldCheck) return

        val now = System.currentTimeMillis()
        if (now - lastReelsBlockMs < 900L) return

        val roots = collectCandidateRoots(pkg)
        val detected = when {
            isYouTubePackage(pkg) -> detectYoutubeShorts(pkg, eventClassName, roots)
            isInstagramPackage(pkg) -> detectInstagramReels(pkg, eventClassName, roots)
            isFacebookPackage(pkg) -> detectFacebookReels(pkg, eventClassName, roots)
            isSnapchatPackage(pkg) -> detectSnapchatSpotlight(pkg, eventClassName, roots)
            else -> false
        }

        if (detected) {
            performShortVideoBlock(pkg, showBanner = true)
            if (allowDelayedRecheck) {
                scheduleFollowUpShortVideoExit(pkg)
            }
        } else if (allowDelayedRecheck) {
            delayedReelsCheckRunnable?.let { mainHandler.removeCallbacks(it) }
            val recheck = Runnable {
                if (!currentPrefs.shortVideosMasterEnabled) return@Runnable
                val activeRoots = collectCandidateRoots(pkg)
                val stillDetected = when {
                    isYouTubePackage(pkg) -> detectYoutubeShorts(pkg, "", activeRoots)
                    isInstagramPackage(pkg) -> detectInstagramReels(pkg, "", activeRoots)
                    isFacebookPackage(pkg) -> detectFacebookReels(pkg, "", activeRoots)
                    isSnapchatPackage(pkg) -> detectSnapchatSpotlight(pkg, "", activeRoots)
                    else -> false
                }
                if (stillDetected) {
                    performShortVideoBlock(pkg, showBanner = true)
                }
            }
            delayedReelsCheckRunnable = recheck
            mainHandler.postDelayed(recheck, 280L)
        }
    }

    private fun performShortVideoBlock(pkg: String, showBanner: Boolean) {
        val now = System.currentTimeMillis()
        if (now - lastReelsBlockMs < 900L) return
        lastReelsBlockMs = now

        performGlobalAction(GLOBAL_ACTION_BACK)
        if (showBanner) {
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

    private fun scheduleFollowUpShortVideoExit(pkg: String) {
        mainHandler.postDelayed({
            if (!currentPrefs.shortVideosMasterEnabled) return@postDelayed
            val activePkg = resolveActiveAppPackage() ?: return@postDelayed
            if (activePkg != pkg) return@postDelayed
            val activeRoots = collectCandidateRoots(pkg)
            val stillInShorts = when {
                isYouTubePackage(pkg) -> detectYoutubeShorts(pkg, "", activeRoots)
                isInstagramPackage(pkg) -> detectInstagramReels(pkg, "", activeRoots)
                isFacebookPackage(pkg) -> detectFacebookReels(pkg, "", activeRoots)
                isSnapchatPackage(pkg) -> detectSnapchatSpotlight(pkg, "", activeRoots)
                else -> false
            }
            if (stillInShorts) {
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        }, 420L)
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

    private fun detectYoutubeShorts(
        pkg: String,
        eventClassName: String,
        roots: List<AccessibilityNodeInfo>,
    ): Boolean {
        val lowerClass = eventClassName.lowercase()
        if (lowerClass.contains("reelwatch") || lowerClass.contains("reel_watch") || lowerClass.contains("shortsactivity")) {
            return true
        }

        val youtubeViewIds = listOf(
            "$pkg:id/reel_recycler",
            "$pkg:id/reel_watch_fragment_root",
            "$pkg:id/reel_player_page_container",
            "$pkg:id/reel_player_overlay",
            "$pkg:id/reel_progress_bar",
            "$pkg:id/reel_time_bar",
            "$pkg:id/shorts_player_view_pager",
            "$pkg:id/reel_dyn_like",
            "$pkg:id/reel_dyn_dislike",
            "$pkg:id/reel_dyn_comment",
            "$pkg:id/reel_dyn_share",
            "$pkg:id/reel_dyn_remix",
            "$pkg:id/reel_vod_player",
        )
        for (root in roots) {
            if (hasAnyViewId(root, youtubeViewIds)) return true
        }

        for (root in roots) {
            var remixDetected = false
            var shortsPlayerLabelDetected = false
            val matched = hasMatchingNode(root, maxNodes = 600) { node ->
                val id = node.viewIdResourceName.orEmpty().lowercase()
                val desc = node.contentDescription?.toString().orEmpty().lowercase()
                val text = node.text?.toString().orEmpty().lowercase()

                if (id.contains("reel_recycler") ||
                    id.contains("reel_player") ||
                    id.contains("reel_watch_fragment") ||
                    id.contains("shorts_player") ||
                    id.contains("reel_dyn_remix") ||
                    id.contains("reel_progress_bar")
                ) {
                    return@hasMatchingNode true
                }

                if (isSelectedTabMatching(node, setOf("shorts", "youtube shorts")) ||
                    (isNodeSelectedOrChecked(node) && id.contains("pivot_shorts"))
                ) {
                    return@hasMatchingNode true
                }

                if (desc.contains("remix this short") ||
                    desc.contains("remix this video") ||
                    text == "remix" ||
                    desc == "remix"
                ) {
                    remixDetected = true
                }
                if (desc.contains("shorts player") ||
                    desc.contains("swipe up for next") ||
                    desc.contains("play short") ||
                    desc.contains("pause short")
                ) {
                    shortsPlayerLabelDetected = true
                }

                remixDetected || shortsPlayerLabelDetected
            }
            if (matched) return true
        }
        return false
    }

    private fun detectInstagramReels(
        pkg: String,
        eventClassName: String,
        roots: List<AccessibilityNodeInfo>,
    ): Boolean {
        val lowerClass = eventClassName.lowercase()
        if (lowerClass.contains("clipsviewer") || lowerClass.contains("reelsfragment")) {
            return true
        }

        val igViewIds = listOf(
            "$pkg:id/clips_viewer_view_pager",
            "$pkg:id/clips_video_container",
            "$pkg:id/clips_swipe_refresh_container",
            "$pkg:id/clips_ufi_component",
            "$pkg:id/root_clips_layout",
            "$pkg:id/clips_author_username",
            "$pkg:id/clips_media_component",
            "$pkg:id/clips_caption_component",
            "$pkg:id/clips_playback_progress_bar",
        )
        for (root in roots) {
            if (hasAnyViewId(root, igViewIds)) return true
        }

        for (root in roots) {
            var hasOriginalAudio = false
            var hasReelsControls = false
            val matched = hasMatchingNode(root, maxNodes = 600) { node ->
                val id = node.viewIdResourceName.orEmpty().lowercase()
                val desc = node.contentDescription?.toString().orEmpty().lowercase()
                val text = node.text?.toString().orEmpty().lowercase()

                if (id.contains("clips_viewer") ||
                    id.contains("clips_video_container") ||
                    id.contains("clips_swipe_refresh") ||
                    id.contains("clips_ufi") ||
                    id.contains("root_clips_layout")
                ) {
                    return@hasMatchingNode true
                }

                if (isSelectedTabMatching(node, setOf("reels", "reels tab")) ||
                    (isNodeSelectedOrChecked(node) && id.contains("clips_tab"))
                ) {
                    return@hasMatchingNode true
                }

                if (desc.contains("reels viewer") ||
                    desc.contains("reel by ") ||
                    text == "reels camera" ||
                    desc.contains("use audio")
                ) {
                    return@hasMatchingNode true
                }

                if (desc.contains("original audio") || text.contains("original audio")) {
                    hasOriginalAudio = true
                }
                if (desc.contains("remix") || desc.contains("double tap to play or pause")) {
                    hasReelsControls = true
                }

                hasOriginalAudio && hasReelsControls
            }
            if (matched) return true
        }
        return false
    }

    private fun detectFacebookReels(
        pkg: String,
        eventClassName: String,
        roots: List<AccessibilityNodeInfo>,
    ): Boolean {
        if (eventClassName.lowercase().contains("reels")) return true
        val fbViewIds = listOf(
            "$pkg:id/fb_shorts_viewer",
            "$pkg:id/reels_viewer",
        )
        for (root in roots) {
            if (hasAnyViewId(root, fbViewIds)) return true
            val matched = hasMatchingNode(root, maxNodes = 550) { node ->
                val id = node.viewIdResourceName.orEmpty().lowercase()
                val desc = node.contentDescription?.toString().orEmpty().lowercase()
                id.contains("fb_shorts") ||
                    id.contains("reels_viewer") ||
                    isSelectedTabMatching(node, setOf("reels", "reels tab")) ||
                    desc.contains("reels player")
            }
            if (matched) return true
        }
        return false
    }

    private fun detectSnapchatSpotlight(
        pkg: String,
        eventClassName: String,
        roots: List<AccessibilityNodeInfo>,
    ): Boolean {
        if (eventClassName.lowercase().contains("spotlight")) return true
        val snapIds = listOf(
            "$pkg:id/spotlight_feed",
            "$pkg:id/spotlight_page",
        )
        for (root in roots) {
            if (hasAnyViewId(root, snapIds)) return true
            val matched = hasMatchingNode(root, maxNodes = 550) { node ->
                val id = node.viewIdResourceName.orEmpty().lowercase()
                id.contains("spotlight") ||
                    isSelectedTabMatching(node, setOf("spotlight", "spotlight tab"))
            }
            if (matched) return true
        }
        return false
    }

    private fun hasAnyViewId(root: AccessibilityNodeInfo, fullIds: List<String>): Boolean {
        for (fullId in fullIds) {
            val found = runCatching { root.findAccessibilityNodeInfosByViewId(fullId) }.getOrNull()
            if (!found.isNullOrEmpty()) return true
        }
        return false
    }

    @Suppress("DEPRECATION")
    private fun isNodeSelectedOrChecked(node: AccessibilityNodeInfo): Boolean {
        val checkedState = if (Build.VERSION.SDK_INT >= 36) {
            node.checked != 0
        } else {
            node.isChecked
        }
        return node.isSelected || checkedState
    }

    private fun isSelectedTabMatching(node: AccessibilityNodeInfo, expectedLabels: Set<String>): Boolean {
        val desc = node.contentDescription?.toString().orEmpty().trim().lowercase()
        val text = node.text?.toString().orEmpty().trim().lowercase()
        val labelMatch = desc in expectedLabels || text in expectedLabels ||
            expectedLabels.any { desc.startsWith("$it,") || desc.startsWith("$it ") }

        if (labelMatch && isNodeSelectedOrChecked(node)) return true

        if (isNodeSelectedOrChecked(node)) {
            for (i in 0 until node.childCount) {
                val child = node.getChild(i) ?: continue
                val cDesc = child.contentDescription?.toString().orEmpty().trim().lowercase()
                val cText = child.text?.toString().orEmpty().trim().lowercase()
                if (cDesc in expectedLabels || cText in expectedLabels) return true
            }
        }
        return false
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
        isYouTubePackage(pkg) || isInstagramPackage(pkg) || isFacebookPackage(pkg) || isSnapchatPackage(pkg)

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
    }

    override fun onDestroy() {
        super.onDestroy()
        WellbeingRuntimeState.setAccessibilityRunning(false)
        delayedReelsCheckRunnable?.let { mainHandler.removeCallbacks(it) }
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
