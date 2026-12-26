package com.minimalistic.craftlauncher.util

import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.BlockingSchedule
import com.minimalistic.craftlauncher.data.model.BuiltInWidgetType
import com.minimalistic.craftlauncher.data.model.GestureAction
import com.minimalistic.craftlauncher.data.model.HabitEntry
import com.minimalistic.craftlauncher.data.model.HostedWidgetRecord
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

    @Test
    fun gestureActionsAndHabitsAndWidgets_roundTripCleanly() {
        val launch = GestureAction.launchApp("com.example.notes")
        val decodedLaunch = LocalRecordsCodec.decodeGestureAction(
            LocalRecordsCodec.encodeGestureAction(launch),
            GestureAction.none(),
        )
        assertEquals(launch, decodedLaunch)

        val aiAction = GestureAction.openAiAssistant()
        assertEquals(
            aiAction,
            LocalRecordsCodec.decodeGestureAction(
                LocalRecordsCodec.encodeGestureAction(aiAction),
                GestureAction.none(),
            ),
        )

        val habits = listOf(
            HabitEntry(
                id = "detox30",
                title = "No Sugar | 30 Days",
                targetDays = 30,
                completedDates = setOf("2026-12-24", "2026-12-25"),
                isPrimary = true,
            ),
        )
        assertEquals(habits, LocalRecordsCodec.decodeHabits(LocalRecordsCodec.encodeHabits(habits)))

        val builtIn = setOf(BuiltInWidgetType.HABIT_COUNTDOWN, BuiltInWidgetType.BATTERY_AND_DAY)
        assertEquals(
            builtIn,
            LocalRecordsCodec.decodeBuiltInWidgets(LocalRecordsCodec.encodeBuiltInWidgets(builtIn)),
        )

        val hosted = listOf(
            HostedWidgetRecord(
                appWidgetId = 42,
                providerPackage = "com.example.calendar",
                providerClass = "com.example.calendar.MonthWidget",
                label = "Calendar",
            ),
        )
        assertEquals(
            hosted,
            LocalRecordsCodec.decodeHostedWidgets(LocalRecordsCodec.encodeHostedWidgets(hosted)),
        )
    }
}
