package com.minimalistic.craftlauncher.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortVideoDetectorTest {

    private val screenW = 1080
    private val screenH = 2400

    @Test
    fun youtubeHomeFeedWithShortsCarousel_doesNotBlock() {
        val nodes = listOf(
            UiNodeSnapshot(
                viewId = "com.google.android.youtube:id/reel_recycler",
                isVisibleToUser = true,
                left = 0,
                top = 750,
                right = 1080,
                bottom = 1350, // carousel height = 600 (< 55% of 2400)
            ),
            UiNodeSnapshot(
                viewId = "com.google.android.youtube:id/pivot_home",
                text = "Home",
                desc = "home",
                isSelectedOrChecked = true,
                isVisibleToUser = true,
                left = 0,
                top = 2220,
                right = 270,
                bottom = 2400,
            ),
            UiNodeSnapshot(
                viewId = "com.google.android.youtube:id/pivot_shorts",
                text = "Shorts",
                desc = "shorts",
                isSelectedOrChecked = false,
                isVisibleToUser = true,
                left = 270,
                top = 2220,
                right = 540,
                bottom = 2400,
            ),
        )

        assertFalse(ShortVideoDetector.detectYoutubeShorts("", nodes, screenW, screenH))
    }

    @Test
    fun youtubeLongVideoWithRemixButton_doesNotBlock() {
        val nodes = listOf(
            UiNodeSnapshot(
                viewId = "com.google.android.youtube:id/watch_while_time_bar_view",
                desc = "seek bar",
                isVisibleToUser = true,
                left = 0,
                top = 600,
                right = 1080,
                bottom = 660,
            ),
            UiNodeSnapshot(
                text = "remix",
                desc = "remix this video",
                isVisibleToUser = true,
                left = 500,
                top = 1100,
                right = 680,
                bottom = 1180,
            ),
            UiNodeSnapshot(
                viewId = "com.google.android.youtube:id/reel_recycler",
                isVisibleToUser = true,
                left = 0,
                top = 1300,
                right = 1080,
                bottom = 1850,
            ),
        )

        assertFalse(ShortVideoDetector.detectYoutubeShorts("", nodes, screenW, screenH))
    }

    @Test
    fun youtubeFullscreenShortsPlayer_andSelectedTab_blockCleanly() {
        val fullscreenShorts = listOf(
            UiNodeSnapshot(
                viewId = "com.google.android.youtube:id/shorts_player_view_pager",
                isVisibleToUser = true,
                left = 0,
                top = 0,
                right = 1080,
                bottom = 2250,
            ),
        )
        assertTrue(ShortVideoDetector.detectYoutubeShorts("", fullscreenShorts, screenW, screenH))

        val selectedTab = listOf(
            UiNodeSnapshot(
                viewId = "com.google.android.youtube:id/pivot_shorts",
                desc = "shorts",
                isSelectedOrChecked = true,
                isVisibleToUser = true,
                left = 270,
                top = 2220,
                right = 540,
                bottom = 2400,
            ),
        )
        assertTrue(ShortVideoDetector.detectYoutubeShorts("", selectedTab, screenW, screenH))
    }

    @Test
    fun instagramFeedDoesNotTrigger_butClipsViewerBlocksCleanly() {
        val normalFeed = listOf(
            UiNodeSnapshot(
                desc = "original audio",
                isVisibleToUser = true,
                left = 40,
                top = 420,
                right = 600,
                bottom = 480,
            ),
            UiNodeSnapshot(
                viewId = "com.instagram.android:id/clips_tab",
                desc = "reels",
                isSelectedOrChecked = false,
                isVisibleToUser = true,
                left = 540,
                top = 2220,
                right = 810,
                bottom = 2400,
            ),
        )
        assertFalse(ShortVideoDetector.detectInstagramReels("", normalFeed, screenW, screenH))

        val fullscreenReels = listOf(
            UiNodeSnapshot(
                viewId = "com.instagram.android:id/clips_viewer_view_pager",
                isVisibleToUser = true,
                left = 0,
                top = 0,
                right = 1080,
                bottom = 2200,
            ),
        )
        assertTrue(ShortVideoDetector.detectInstagramReels("", fullscreenReels, screenW, screenH))
    }
}
