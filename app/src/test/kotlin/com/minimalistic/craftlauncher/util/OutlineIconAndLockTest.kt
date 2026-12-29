package com.minimalistic.craftlauncher.util

import com.minimalistic.craftlauncher.data.model.AppFolderRecord
import com.minimalistic.craftlauncher.data.model.AppIconOverride
import com.minimalistic.craftlauncher.data.model.ChargingAnimationStyle
import com.minimalistic.craftlauncher.data.model.ClockStyle
import com.minimalistic.craftlauncher.data.model.DrawerLayoutMode
import com.minimalistic.craftlauncher.data.model.DrawerSearchPlacement
import com.minimalistic.craftlauncher.data.model.HomeSearchPlacement
import com.minimalistic.craftlauncher.data.model.IconPackMode
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.SearchBarMode
import com.minimalistic.craftlauncher.data.model.SearchEngine
import com.minimalistic.craftlauncher.ui.components.AppLockSecurity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OutlineIconAndLockTest {

    @Test
    fun appLockSecurity_hashesPinDeterministically_andRejectsMismatch() {
        val hash = AppLockSecurity.hashPin("2468")
        assertEquals(64, hash.length)
        assertNotEquals("2468", hash)
        assertTrue(AppLockSecurity.verifyPin("2468", hash))
        assertTrue(AppLockSecurity.verifyPin(" 2468 ", hash))
        assertFalse(AppLockSecurity.verifyPin("1357", hash))
    }

    @Test
    fun localRecordsCodec_roundTripsRenamesIconOverridesAndFolders() {
        val renames = mapOf(
            "com.example.cam" to "Zen Camera",
            "com.example.chat" to "Notes | Direct",
        )
        val decodedRenames = LocalRecordsCodec.decodeStringMap(LocalRecordsCodec.encodeStringMap(renames))
        assertEquals(renames, decodedRenames)

        val overrides = mapOf(
            "com.example.a" to AppIconOverride.FORCE_OUTLINE,
            "com.example.b" to AppIconOverride.SYSTEM_ORIGINAL,
        )
        val decodedOverrides = LocalRecordsCodec.decodeAppIconOverrides(
            LocalRecordsCodec.encodeAppIconOverrides(overrides),
        )
        assertEquals(overrides, decodedOverrides)

        val folders = listOf(
            AppFolderRecord(
                id = "f1",
                name = "Work & Focus",
                packageNames = listOf("com.example.docs", "com.example.cal"),
            ),
            AppFolderRecord(
                id = "f2",
                name = "Media",
                packageNames = emptyList(),
            ),
        )
        val decodedFolders = LocalRecordsCodec.decodeAppFolders(LocalRecordsCodec.encodeAppFolders(folders))
        assertEquals(folders, decodedFolders)
    }

    @Test
    fun v240DefaultsAndExclusions_matchSpecificationStrictly() {
        val prefs = LauncherPreferences()
        assertEquals(SearchBarMode.UNIFIED_SEARCH, prefs.searchBarMode)
        assertEquals(SearchEngine.DUCKDUCKGO, prefs.searchEngine)
        assertEquals(HomeSearchPlacement.BELOW_CLOCK, prefs.homeSearchPlacement)
        assertEquals(DrawerSearchPlacement.TOP, prefs.drawerSearchPlacement)
        assertEquals(IconPackMode.SYSTEM_DEFAULT, prefs.iconPackMode)
        assertFalse(prefs.unifyDetailsIntoPunchHoleWhenBarOff)
        assertFalse(prefs.clockHidden)
        assertEquals(0, prefs.cameraRingOffsetX)
        assertEquals(0, prefs.cameraRingOffsetY)
        assertEquals(1.0f, prefs.cameraRingScale, 0.001f)

        // Confirm Outline Bold clock & Open A-Z Directory drawer are registered
        assertTrue(ClockStyle.OUTLINE_BOLD in ClockStyle.entries)
        assertTrue(DrawerLayoutMode.OPEN_AZ_SECTIONS in DrawerLayoutMode.entries)

        // Confirm NO snake charging animations remain anywhere
        assertFalse(
            ChargingAnimationStyle.entries.any {
                it.name.contains("SNAKE", ignoreCase = true) || it.label.contains("snake", ignoreCase = true)
            },
        )
    }

    @Test
    fun searchEngines_pointToValidHttpsUrls() {
        assertEquals(5, SearchEngine.entries.size)
        SearchEngine.entries.forEach { engine ->
            assertTrue(engine.searchUrlPrefix.startsWith("https://"))
        }
        assertTrue(SearchEngine.DUCKDUCKGO.searchUrlPrefix.contains("duckduckgo.com"))
        assertTrue(SearchEngine.GOOGLE.searchUrlPrefix.contains("google.com"))
        assertTrue(SearchEngine.STARTPAGE.searchUrlPrefix.contains("startpage.com"))
        assertTrue(SearchEngine.BRAVE.searchUrlPrefix.contains("search.brave.com"))
        assertTrue(SearchEngine.KAGI.searchUrlPrefix.contains("kagi.com"))
    }

    @Test
    fun mindfulDelayCooldownTracker_guardsActiveOverlayAndGracePeriodUntilHomeReturn() {
        val tracker = com.minimalistic.craftlauncher.service.MindfulDelayCooldownTracker(gracePeriodMs = 180_000L)
        val t0 = 1_000_000L
        assertTrue(tracker.shouldTriggerDelay("com.instagram.android", t0))

        // While delay overlay is showing, repeated accessibility events must NOT re-trigger
        tracker.onOverlayShown()
        assertFalse(tracker.shouldTriggerDelay("com.instagram.android", t0 + 500L))
        assertFalse(tracker.shouldTriggerDelay("com.instagram.android", t0 + 2_000L))

        // Pressing CLOSE cancels overlay and returns Home (no grace period left)
        tracker.onOverlayClosedByUser()
        assertTrue(tracker.shouldTriggerDelay("com.instagram.android", t0 + 3_000L))

        // Completing countdown enters grace period (ignores re-triggers for 3 mins)
        tracker.onOverlayShown()
        tracker.onOverlayCompleted("com.instagram.android", t0 + 10_000L)
        assertFalse(tracker.shouldTriggerDelay("com.instagram.android", t0 + 15_000L))
        assertFalse(tracker.shouldTriggerDelay("com.instagram.android", t0 + 189_999L))
        assertTrue(tracker.shouldTriggerDelay("com.instagram.android", t0 + 190_000L))

        // Returning to Launcher/Home resets grace period immediately
        tracker.onOverlayCompleted("com.instagram.android", t0 + 200_000L)
        assertFalse(tracker.shouldTriggerDelay("com.instagram.android", t0 + 205_000L))
        tracker.onReturnedToHome()
        assertTrue(tracker.shouldTriggerDelay("com.instagram.android", t0 + 206_000L))
    }

    @Test
    fun punchHoleToolsState_computesTimerAndStopwatchAccurately() {
        com.minimalistic.craftlauncher.service.WellbeingRuntimeState.resetPunchTimer()
        com.minimalistic.craftlauncher.service.WellbeingRuntimeState.resetPunchStopwatch()

        val t0 = 5_000_000L
        com.minimalistic.craftlauncher.service.WellbeingRuntimeState.startOrAddPunchTimer(addMinutes = 5, nowMs = t0)
        val runningTimer = com.minimalistic.craftlauncher.service.WellbeingRuntimeState.punchTools.value
        assertTrue(runningTimer.timerRunning)
        assertEquals(240_000L, runningTimer.effectiveTimerRemainingMs(t0 + 60_000L))

        com.minimalistic.craftlauncher.service.WellbeingRuntimeState.togglePunchStopwatch(nowMs = t0)
        com.minimalistic.craftlauncher.service.WellbeingRuntimeState.togglePunchStopwatch(nowMs = t0 + 12_500L)
        val pausedSw = com.minimalistic.craftlauncher.service.WellbeingRuntimeState.punchTools.value
        assertFalse(pausedSw.stopwatchRunning)
        assertEquals(12_500L, pausedSw.effectiveStopwatchElapsedMs(t0 + 90_000L))

        com.minimalistic.craftlauncher.service.WellbeingRuntimeState.resetPunchTimer()
        com.minimalistic.craftlauncher.service.WellbeingRuntimeState.resetPunchStopwatch()
        val resetState = com.minimalistic.craftlauncher.service.WellbeingRuntimeState.punchTools.value
        assertEquals(0L, resetState.effectiveTimerRemainingMs(t0 + 100_000L))
        assertEquals(0L, resetState.effectiveStopwatchElapsedMs(t0 + 100_000L))
    }

    @Test
    fun emptyHomeCanvasAndMediaOffHomeDefaults_areValid() {
        val prefs = LauncherPreferences()
        assertFalse(prefs.showMediaWidgetOnHome)
        assertFalse(prefs.showHomeNotificationBanner)
        assertEquals(0f, prefs.favoritesOffsetXFraction, 0.001f)
        assertEquals(0f, prefs.favoritesOffsetYFraction, 0.001f)
    }
}

