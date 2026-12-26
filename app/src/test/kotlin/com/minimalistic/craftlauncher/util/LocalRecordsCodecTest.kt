package com.minimalistic.craftlauncher.util

import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.BlockingSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalRecordsCodecTest {

    @Test
    fun blockedApps_roundTripPreservesSpecialCharacters() {
        val entries = listOf(
            BlockedAppEntry(
                packageName = "com.instagram.android",
                appLabel = "Instagram | Reels & Stories",
                blockedUntilEpochMs = 1_900_000_000_000L,
                reason = "Block now (7d)",
            ),
            BlockedAppEntry(
                packageName = "com.google.android.youtube",
                appLabel = "YouTube",
                blockedUntilEpochMs = 1_900_050_000_000L,
                reason = "In-app time limit",
            ),
        )

        val encoded = LocalRecordsCodec.encodeBlockedApps(entries)
        val decoded = LocalRecordsCodec.decodeBlockedApps(encoded)
        assertEquals(entries, decoded)
    }

    @Test
    fun schedules_roundTripPreservesDaysPackagesAndTime() {
        val schedules = listOf(
            BlockingSchedule(
                id = "sched_1",
                name = "Mindful morning",
                startMinutesOfDay = 390,
                endMinutesOfDay = 510,
                daysOfWeek = setOf(1, 2, 3, 4, 5),
                packageNames = setOf("com.instagram.android", "com.google.android.youtube"),
                enabled = true,
            ),
        )

        val encoded = LocalRecordsCodec.encodeSchedules(schedules)
        val decoded = LocalRecordsCodec.decodeSchedules(encoded)
        assertEquals(schedules, decoded)
        assertNull(LocalRecordsCodec.decodeSchedules(null))
    }

    @Test
    fun stringSet_roundTripSortsAndDeduplicates() {
        val original = setOf("com.b", "com.a", "com.b")
        val decoded = LocalRecordsCodec.decodeStringSet(LocalRecordsCodec.encodeStringSet(original))
        assertEquals(setOf("com.a", "com.b"), decoded)
    }
}
