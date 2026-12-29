package com.minimalistic.craftlauncher.util

import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.BlockingSchedule
import com.minimalistic.craftlauncher.data.model.ClockFormat
import com.minimalistic.craftlauncher.data.model.DateFormatStyle
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.util.Locale

class LauncherUtilsTest {

    private val sampleApps = listOf(
        app("1Password", "com.onepassword", firstInstallTime = 1_000L),
        app("Browser", "com.example.browser", firstInstallTime = 2_000L),
        app("Calculator", "com.example.calc", firstInstallTime = 5_000L),
        app("Camera", "com.example.camera", firstInstallTime = 3_000L),
        app("CamScanner", "com.example.camscanner", firstInstallTime = 9_000L),
        app("Pro Camera", "com.example.procamera", firstInstallTime = 4_000L),
        app("Steam", "com.valvesoftware.steam", firstInstallTime = 8_000L),
    )

    @Test
    fun filterApps_blankQueryReturnsAllApps() {
        assertEquals(sampleApps, LauncherUtils.filterApps(sampleApps, ""))
        assertEquals(sampleApps, LauncherUtils.filterApps(sampleApps, "   "))
    }

    @Test
    fun filterApps_ranksPrefixThenWordPrefixThenSubstring() {
        val apps = listOf(
            app("XCamTool", "com.example.xcam"),
            app("Pro Camera", "com.example.procamera"),
            app("Camera", "com.example.camera"),
            app("CamScanner", "com.example.camscanner"),
        )
        val result = LauncherUtils.filterApps(apps, "cam")
        assertEquals(
            listOf("Camera", "CamScanner", "Pro Camera", "XCamTool"),
            result.map { it.label },
        )
    }

    @Test
    fun filterApps_isCaseInsensitiveAndHandlesNoMatch() {
        val matched = LauncherUtils.filterApps(sampleApps, "CALC")
        assertEquals(listOf("Calculator"), matched.map { it.label })

        val empty = LauncherUtils.filterApps(sampleApps, "zzzzz")
        assertEquals(emptyList<AppInfo>(), empty)
    }

    @Test
    fun resolvePinnedApps_preservesOrderAndSkipsMissing() {
        val pinned = LauncherUtils.resolvePinnedApps(
            installedApps = sampleApps,
            pinnedPackages = listOf(
                "com.example.camera",
                "com.missing.app",
                "com.example.browser",
            ),
        )
        assertEquals(
            listOf("com.example.camera", "com.example.browser"),
            pinned.map { it.packageName },
        )
    }

    @Test
    fun getRecentlyInstalledApps_ordersNewestFirst() {
        val recent = LauncherUtils.getRecentlyInstalledApps(
            installedApps = sampleApps,
            nowMs = 10_000L,
            maxItems = 3,
        )
        assertEquals(
            listOf("CamScanner", "Steam", "Calculator"),
            recent.map { it.label },
        )
    }

    @Test
    fun buildSectionIndices_mapsFirstIndexPerLetterAndHashForDigits() {
        val indices = LauncherUtils.buildSectionIndices(sampleApps)
        assertEquals(0, indices["#"])
        assertEquals(1, indices["B"])
        assertEquals(2, indices["C"])
        assertEquals(5, indices["P"])
        assertEquals(6, indices["S"])
    }

    @Test
    fun formatClock_formatsOrdinalDateAndTimeModes() {
        val sat26 = LocalDateTime.of(2026, 12, 26, 11, 47)
        val clock = LauncherUtils.formatClock(
            now = sat26,
            clockFormat = ClockFormat.H24,
            systemIs24Hour = false,
            dateFormat = DateFormatStyle.FULL_ORDINAL,
            locale = Locale.US,
        )
        assertEquals("11:47", clock.timeText)
        assertEquals("11", clock.hoursText)
        assertEquals("47", clock.minutesText)
        assertNull(clock.periodText)
        assertEquals("Saturday, 26th December", clock.dateText)
        assertEquals("12h 13m left", clock.dayRemainingText)

        assertEquals("1st", LauncherUtils.dayOrdinal(1))
        assertEquals("2nd", LauncherUtils.dayOrdinal(2))
        assertEquals("3rd", LauncherUtils.dayOrdinal(3))
        assertEquals("11th", LauncherUtils.dayOrdinal(11))
        assertEquals("21st", LauncherUtils.dayOrdinal(21))
    }

    @Test
    fun evaluateActiveBlock_handlesManualAndOvernightSchedule() {
        val nowMs = 1_000_000L
        val overnightSchedule = BlockingSchedule(
            id = "evening",
            name = "No screen evening",
            startMinutesOfDay = 22 * 60,
            endMinutesOfDay = 7 * 60,
            daysOfWeek = setOf(5), // Friday night -> Saturday morning
            packageNames = setOf("com.instagram.android"),
            enabled = true,
        )
        val prefs = LauncherPreferences(
            blockedApps = listOf(
                BlockedAppEntry("com.youtube", "YouTube", nowMs + 60_000L),
                BlockedAppEntry("com.expired", "Expired", nowMs - 1_000L),
            ),
            blockingSchedules = listOf(overnightSchedule),
        )

        // Manual block active vs expired
        assertNotNull(LauncherUtils.evaluateActiveBlock("com.youtube", "YouTube", prefs, nowMs))
        assertNull(LauncherUtils.evaluateActiveBlock("com.expired", "Expired", prefs, nowMs))

        // Friday 22:30 -> blocked
        val fridayNight = LocalDateTime.of(2026, 12, 25, 22, 30)
        assertNotNull(
            LauncherUtils.evaluateActiveBlock("com.instagram.android", "Instagram", prefs, nowMs, fridayNight),
        )

        // Saturday 06:15 (from Friday night schedule) -> blocked
        val saturdayEarly = LocalDateTime.of(2026, 12, 26, 6, 15)
        assertNotNull(
            LauncherUtils.evaluateActiveBlock("com.instagram.android", "Instagram", prefs, nowMs, saturdayEarly),
        )

        // Saturday 08:00 -> unblocked
        val saturdayMorning = LocalDateTime.of(2026, 12, 26, 8, 0)
        assertNull(
            LauncherUtils.evaluateActiveBlock("com.instagram.android", "Instagram", prefs, nowMs, saturdayMorning),
        )
    }

    @Test
    fun formatDurations_rendersHoursDaysAndElapsedMmSsCleanly() {
        assertEquals("4h", LauncherUtils.formatBlockDurationLabel(4))
        assertEquals("7d", LauncherUtils.formatBlockDurationLabel(168))
        assertEquals("30d", LauncherUtils.formatBlockDurationLabel(720))
        assertEquals("2h 15m", LauncherUtils.formatDurationShort((2 * 60 + 15) * 60_000L))
        assertEquals("1:05", LauncherUtils.formatElapsedMmSs(65_000L))
    }

    @Test
    fun wellbeingRuntimeState_resumesElapsedSessionAndTriggersHeavyUseWarning() {
        val pkg = "com.example.social.test"
        com.minimalistic.craftlauncher.service.WellbeingRuntimeState.resetSessionElapsedMs(pkg)

        // First open accumulates 3 minutes
        assertEquals(
            180_000L,
            com.minimalistic.craftlauncher.service.WellbeingRuntimeState.addSessionElapsedMs(pkg, 180_000L),
        )
        // Switching via Recents and returning preserves 3 minutes rather than resetting to 0
        assertEquals(
            180_000L,
            com.minimalistic.craftlauncher.service.WellbeingRuntimeState.getSessionElapsedMs(pkg),
        )
        // Adding 3 more minutes hits 6 minutes and fires heavy-use warning for a 5m threshold
        com.minimalistic.craftlauncher.service.WellbeingRuntimeState.addSessionElapsedMs(pkg, 180_000L)
        assertEquals(
            true,
            com.minimalistic.craftlauncher.service.WellbeingRuntimeState.shouldTriggerHeavyUseWarning(pkg, 5),
        )
        // Subsequent tick in the same bucket should not spam duplicate warnings
        assertEquals(
            false,
            com.minimalistic.craftlauncher.service.WellbeingRuntimeState.shouldTriggerHeavyUseWarning(pkg, 5),
        )

        com.minimalistic.craftlauncher.service.WellbeingRuntimeState.resetSessionElapsedMs(pkg)
        assertEquals(
            0L,
            com.minimalistic.craftlauncher.service.WellbeingRuntimeState.getSessionElapsedMs(pkg),
        )
    }

    @Test
    fun goalDotMatrix_computesCalendarElapsedDaysForYearGoal() {
        val yearGoal = com.minimalistic.craftlauncher.data.model.HabitEntry(
            id = "yr",
            title = "365 Focus",
            targetDays = 365,
            completedDates = setOf("2026-12-20"),
            isPrimary = true,
            startDateIso = "2026-12-20",
        )
        val elapsed = com.minimalistic.craftlauncher.ui.widgets.computeWidgetGoalElapsedDays(
            habit = yearGoal,
            today = java.time.LocalDate.of(2026, 12, 26),
        )
        assertEquals(6, elapsed)
    }

    @Test
    fun homeSwipeDirection_andOriginMappings_strictlyMatchSwipeSide() {
        // Left -> Right drag (dx > 0) opens RIGHT callback from LEFT edge (-width)
        val swipeFromLeft = com.minimalistic.craftlauncher.ui.home.classifyHomeSwipe(
            dx = 90f,
            dy = 8f,
            thresholdPx = 34f,
            canSwipeUpVertically = true,
            canSwipeDownVertically = true,
        )
        assertEquals(com.minimalistic.craftlauncher.ui.home.DetectedHomeSwipe.RIGHT, swipeFromLeft)
        val fromLeftOrigin = com.minimalistic.craftlauncher.ui.originForSwipeCallback(isSwipeRight = true)
        assertEquals(com.minimalistic.craftlauncher.ui.DIR_FROM_LEFT, fromLeftOrigin)
        assertEquals(-1 to 0, com.minimalistic.craftlauncher.ui.initialOffsetSignForOrigin(fromLeftOrigin))

        // Right -> Left drag (dx < 0) opens LEFT callback from RIGHT edge (+width)
        val swipeFromRight = com.minimalistic.craftlauncher.ui.home.classifyHomeSwipe(
            dx = -90f,
            dy = -5f,
            thresholdPx = 34f,
            canSwipeUpVertically = true,
            canSwipeDownVertically = true,
        )
        assertEquals(com.minimalistic.craftlauncher.ui.home.DetectedHomeSwipe.LEFT, swipeFromRight)
        val fromRightOrigin = com.minimalistic.craftlauncher.ui.originForSwipeCallback(isSwipeLeft = true)
        assertEquals(com.minimalistic.craftlauncher.ui.DIR_FROM_RIGHT, fromRightOrigin)
        assertEquals(1 to 0, com.minimalistic.craftlauncher.ui.initialOffsetSignForOrigin(fromRightOrigin))

        // Bottom -> Top (dy < 0) enters strictly from BOTTOM (+height)
        val swipeUp = com.minimalistic.craftlauncher.ui.home.classifyHomeSwipe(
            dx = 4f,
            dy = -80f,
            thresholdPx = 34f,
            canSwipeUpVertically = true,
            canSwipeDownVertically = true,
        )
        assertEquals(com.minimalistic.craftlauncher.ui.home.DetectedHomeSwipe.UP, swipeUp)
        val bottomOrigin = com.minimalistic.craftlauncher.ui.originForSwipeCallback(isSwipeUp = true)
        assertEquals(com.minimalistic.craftlauncher.ui.DIR_BOTTOM_TO_TOP, bottomOrigin)
        assertEquals(0 to 1, com.minimalistic.craftlauncher.ui.initialOffsetSignForOrigin(bottomOrigin))

        // Top -> Bottom (dy > 0) enters strictly from TOP (-height)
        val swipeDown = com.minimalistic.craftlauncher.ui.home.classifyHomeSwipe(
            dx = -6f,
            dy = 80f,
            thresholdPx = 34f,
            canSwipeUpVertically = true,
            canSwipeDownVertically = true,
        )
        assertEquals(com.minimalistic.craftlauncher.ui.home.DetectedHomeSwipe.DOWN, swipeDown)
        val topOrigin = com.minimalistic.craftlauncher.ui.originForSwipeCallback(isSwipeDown = true)
        assertEquals(com.minimalistic.craftlauncher.ui.DIR_TOP_TO_BOTTOM, topOrigin)
        assertEquals(0 to -1, com.minimalistic.craftlauncher.ui.initialOffsetSignForOrigin(topOrigin))

        // Scroll-gated vertical check when home content overflows vertically
        assertNull(
            com.minimalistic.craftlauncher.ui.home.classifyHomeSwipe(
                dx = 0f,
                dy = 80f,
                thresholdPx = 34f,
                canSwipeUpVertically = true,
                canSwipeDownVertically = false,
            ),
        )
    }

    @Test
    fun clockSizing_andMediumRingLabel_meetDefaults() {
        val defaultPrefs = LauncherPreferences()
        assertEquals(0.08f, defaultPrefs.clockOffsetYFraction, 0.001f)
        assertEquals("Medium Circle", com.minimalistic.craftlauncher.data.model.ClockRingShape.CIRCLE.label)
        assertEquals(
            com.minimalistic.craftlauncher.data.repository.SwipeLaunchDirection.FROM_RIGHT,
            com.minimalistic.craftlauncher.data.repository.SwipeLaunchDirection.valueOf("FROM_RIGHT"),
        )
    }

    private fun app(
        label: String,
        packageName: String,
        firstInstallTime: Long = 0L,
    ) = AppInfo(
        label = label,
        packageName = packageName,
        activityName = "$packageName.MainActivity",
        isSystemApp = false,
        canUninstall = true,
        firstInstallTime = firstInstallTime,
    )
}
