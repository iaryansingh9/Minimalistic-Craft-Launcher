package com.minimalistic.craftlauncher.service

import android.graphics.Rect
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Lightweight snapshot of an accessibility node's identity, visibility, bounds, and selection state.
 * Keeps short-video heuristics pure and deterministic so unit tests can verify real UI trees.
 */
data class UiNodeSnapshot(
    val viewId: String = "",
    val text: String = "",
    val desc: String = "",
    val isSelectedOrChecked: Boolean = false,
    val isVisibleToUser: Boolean = true,
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 1080,
    val bottom: Int = 2400,
    val childLabels: List<String> = emptyList(),
) {
    val width: Int get() = (right - left).coerceAtLeast(0)
    val height: Int get() = (bottom - top).coerceAtLeast(0)

    fun isFullScreenLike(screenW: Int, screenH: Int): Boolean {
        if (!isVisibleToUser || screenW <= 0 || screenH <= 0) return false
        return width >= (screenW * 0.65f) && height >= (screenH * 0.55f)
    }

    fun isInBottomNav(screenH: Int): Boolean {
        if (!isVisibleToUser || screenH <= 0) return false
        return top >= (screenH * 0.74f) && height in 1..(screenH * 0.24f).toInt()
    }
}

enum class ShortVideoPlatform {
    YOUTUBE,
    INSTAGRAM,
    FACEBOOK,
    SNAPCHAT,
}

object ShortVideoDetector {

    fun collectSnapshots(
        roots: List<AccessibilityNodeInfo>,
        maxNodesPerRoot: Int = 650,
    ): List<UiNodeSnapshot> {
        val out = ArrayList<UiNodeSnapshot>(128)
        val rect = Rect()
        for (root in roots) {
            val queue = ArrayDeque<AccessibilityNodeInfo>()
            queue.add(root)
            var visited = 0
            while (queue.isNotEmpty() && visited < maxNodesPerRoot) {
                val node = queue.removeFirst()
                visited++
                runCatching { node.getBoundsInScreen(rect) }.onFailure { rect.setEmpty() }
                val childLabels = ArrayList<String>(4)
                val childCount = node.childCount
                for (i in 0 until childCount) {
                    val child = node.getChild(i) ?: continue
                    val cDesc = child.contentDescription?.toString()?.trim()?.lowercase().orEmpty()
                    val cText = child.text?.toString()?.trim()?.lowercase().orEmpty()
                    if (cDesc.isNotEmpty()) childLabels.add(cDesc)
                    if (cText.isNotEmpty()) childLabels.add(cText)
                    queue.addLast(child)
                }
                out.add(
                    UiNodeSnapshot(
                        viewId = node.viewIdResourceName.orEmpty().lowercase(),
                        text = node.text?.toString()?.trim()?.lowercase().orEmpty(),
                        desc = node.contentDescription?.toString()?.trim()?.lowercase().orEmpty(),
                        isSelectedOrChecked = isNodeSelectedOrChecked(node),
                        isVisibleToUser = node.isVisibleToUser,
                        left = rect.left,
                        top = rect.top,
                        right = rect.right,
                        bottom = rect.bottom,
                        childLabels = childLabels,
                    ),
                )
            }
        }
        return out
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

    fun isShortVideoActive(
        platform: ShortVideoPlatform,
        eventClassName: String,
        nodes: List<UiNodeSnapshot>,
        screenW: Int,
        screenH: Int,
    ): Boolean = when (platform) {
        ShortVideoPlatform.YOUTUBE -> detectYoutubeShorts(eventClassName, nodes, screenW, screenH)
        ShortVideoPlatform.INSTAGRAM -> detectInstagramReels(eventClassName, nodes, screenW, screenH)
        ShortVideoPlatform.FACEBOOK -> detectFacebookReels(eventClassName, nodes, screenW, screenH)
        ShortVideoPlatform.SNAPCHAT -> detectSnapchatSpotlight(eventClassName, nodes, screenW, screenH)
    }

    fun detectYoutubeShorts(
        eventClassName: String,
        nodes: List<UiNodeSnapshot>,
        screenW: Int,
        screenH: Int,
    ): Boolean {
        val lowerClass = eventClassName.lowercase()
        if (lowerClass.contains("reelwatch") ||
            lowerClass.contains("reel_watch") ||
            lowerClass.contains("shortsactivity")
        ) {
            return true
        }

        // Check selected bottom navigation "Shorts" tab first (user tapped Shorts tab).
        val shortsTabSelected = nodes.any { node ->
            node.isSelectedOrChecked &&
                node.isInBottomNav(screenH) &&
                (node.viewId.contains("pivot_shorts") ||
                    matchesTabLabel(node, setOf("shorts", "youtube shorts")))
        }
        if (shortsTabSelected) return true

        // Full-screen dedicated Shorts pager / watch root (explicitly visible on screen).
        val hasFullscreenShortsContainer = nodes.any { node ->
            node.isFullScreenLike(screenW, screenH) &&
                (node.viewId.contains("shorts_player_view_pager") ||
                    node.viewId.contains("reel_watch_fragment_root") ||
                    node.viewId.contains("reel_player_page_container") ||
                    node.viewId.contains("reel_vod_player"))
        }
        if (hasFullscreenShortsContainer) return true

        // Normal long-video watch player guard: if WatchWhile time bar or standard player controls
        // are visible (and no full-screen Shorts pager is active), DO NOT falsely trigger on "Remix"
        // buttons or recommended Shorts carousels (`reel_recycler`).
        val hasNormalWatchPlayer = nodes.any { node ->
            node.isVisibleToUser &&
                node.height >= 24 &&
                (node.viewId.contains("watch_while_time_bar_view") ||
                    node.viewId.contains("time_bar_scrub") ||
                    node.viewId.contains("player_control_play_pause_replay_button") ||
                    node.viewId.contains("next_gen_watch_layout") ||
                    node.desc.contains("seek bar"))
        }
        if (hasNormalWatchPlayer) return false

        // Require multiple visible Shorts-only HUD nodes (NEVER match Home carousel `reel_recycler`
        // and NEVER match standalone "Remix" button under regular videos).
        var shortsExclusiveSignals = 0
        var seenProgress = false
        var seenDynAction = false
        var seenVoiceHint = false
        for (node in nodes) {
            if (!node.isVisibleToUser) continue
            if (!seenProgress && (node.viewId.contains("reel_progress_bar") || node.viewId.contains("reel_time_bar"))) {
                seenProgress = true
                shortsExclusiveSignals++
            }
            if (!seenDynAction &&
                (node.viewId.contains("reel_dyn_remix") ||
                    node.viewId.contains("reel_dyn_like") ||
                    node.viewId.contains("reel_dyn_comment"))
            ) {
                seenDynAction = true
                shortsExclusiveSignals++
            }
            if (!seenVoiceHint &&
                (node.desc.contains("remix this short") ||
                    node.desc.contains("shorts player") ||
                    node.desc.contains("swipe up for next") ||
                    node.desc.contains("pause short") ||
                    node.desc.contains("play short"))
            ) {
                seenVoiceHint = true
                shortsExclusiveSignals++
            }
            if (shortsExclusiveSignals >= 2) return true
        }
        return false
    }

    fun detectInstagramReels(
        eventClassName: String,
        nodes: List<UiNodeSnapshot>,
        screenW: Int,
        screenH: Int,
    ): Boolean {
        val lowerClass = eventClassName.lowercase()
        if (lowerClass.contains("clipsviewer") || lowerClass.contains("reelsfragment")) {
            return true
        }

        val reelsTabSelected = nodes.any { node ->
            node.isSelectedOrChecked &&
                node.isInBottomNav(screenH) &&
                (node.viewId.contains("clips_tab") ||
                    matchesTabLabel(node, setOf("reels", "reels tab")))
        }
        if (reelsTabSelected) return true

        val hasFullscreenClipsViewer = nodes.any { node ->
            node.isFullScreenLike(screenW, screenH) &&
                (node.viewId.contains("clips_viewer_view_pager") ||
                    node.viewId.contains("root_clips_layout") ||
                    node.viewId.contains("clips_swipe_refresh_container"))
        }
        if (hasFullscreenClipsViewer) return true

        var seenClipsUfi = false
        var seenReelsHint = false
        for (node in nodes) {
            if (!node.isVisibleToUser) continue
            if (node.viewId.contains("clips_ufi_component") ||
                node.viewId.contains("clips_playback_progress_bar")
            ) {
                seenClipsUfi = true
            }
            if (node.desc.contains("reels viewer") ||
                node.desc.contains("reel by ") ||
                node.text == "reels camera" ||
                node.desc.contains("use audio")
            ) {
                seenReelsHint = true
            }
            if (seenClipsUfi && seenReelsHint) return true
        }
        return false
    }

    fun detectFacebookReels(
        eventClassName: String,
        nodes: List<UiNodeSnapshot>,
        screenW: Int,
        screenH: Int,
    ): Boolean {
        if (eventClassName.lowercase().contains("reels")) return true
        val tabSelected = nodes.any { node ->
            node.isSelectedOrChecked &&
                node.isInBottomNav(screenH) &&
                matchesTabLabel(node, setOf("reels", "reels tab"))
        }
        if (tabSelected) return true
        return nodes.any { node ->
            node.isFullScreenLike(screenW, screenH) &&
                (node.viewId.contains("fb_shorts_viewer") ||
                    node.viewId.contains("reels_viewer") ||
                    node.desc.contains("reels player"))
        }
    }

    fun detectSnapchatSpotlight(
        eventClassName: String,
        nodes: List<UiNodeSnapshot>,
        screenW: Int,
        screenH: Int,
    ): Boolean {
        if (eventClassName.lowercase().contains("spotlight")) return true
        val tabSelected = nodes.any { node ->
            node.isSelectedOrChecked &&
                node.isInBottomNav(screenH) &&
                matchesTabLabel(node, setOf("spotlight", "spotlight tab"))
        }
        if (tabSelected) return true
        return nodes.any { node ->
            node.isFullScreenLike(screenW, screenH) &&
                (node.viewId.contains("spotlight_feed") ||
                    node.viewId.contains("spotlight_page"))
        }
    }

    private fun matchesTabLabel(node: UiNodeSnapshot, expectedLabels: Set<String>): Boolean {
        val directMatch = node.desc in expectedLabels ||
            node.text in expectedLabels ||
            expectedLabels.any { node.desc.startsWith("$it,") || node.desc.startsWith("$it ") }
        if (directMatch) return true
        return node.childLabels.any { label ->
            label in expectedLabels ||
                expectedLabels.any { label.startsWith("$it,") || label.startsWith("$it ") }
        }
    }
}
