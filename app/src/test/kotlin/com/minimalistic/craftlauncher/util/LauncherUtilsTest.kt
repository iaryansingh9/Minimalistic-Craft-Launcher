package com.minimalistic.craftlauncher.util

import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.ClockFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class LauncherUtilsTest {

    private val sampleApps = listOf(
        app("1Password", "com.onepassword"),
        app("Browser", "com.example.browser"),
        app("Calculator", "com.example.calc"),
        app("Camera", "com.example.camera"),
        app("CamScanner", "com.example.camscanner"),
        app("Pro Camera", "com.example.procamera"),
        app("Steam", "com.valvesoftware.steam"),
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
    fun buildSectionIndices_mapsFirstIndexPerLetterAndHashForDigits() {
        val indices = LauncherUtils.buildSectionIndices(sampleApps)
        assertEquals(0, indices["#"])
        assertEquals(1, indices["B"])
        assertEquals(2, indices["C"])
        assertEquals(5, indices["P"])
        assertEquals(6, indices["S"])
    }

    @Test
    fun formatClock_respects24HourAnd12HourOverrides() {
        val afternoon = LocalDateTime.of(2026, 12, 25, 14, 5)

        val format24 = LauncherUtils.formatClock(
            now = afternoon,
            clockFormat = ClockFormat.H24,
            systemIs24Hour = false,
        )
        assertEquals("14:05", format24.timeText)
        assertNull(format24.periodText)

        val format12 = LauncherUtils.formatClock(
            now = afternoon,
            clockFormat = ClockFormat.H12,
            systemIs24Hour = true,
        )
        assertEquals("2:05", format12.timeText)
        assertEquals("PM", format12.periodText?.uppercase())
    }

    private fun app(label: String, packageName: String) = AppInfo(
        label = label,
        packageName = packageName,
        activityName = "$packageName.MainActivity",
        isSystemApp = false,
        canUninstall = true,
    )
}
