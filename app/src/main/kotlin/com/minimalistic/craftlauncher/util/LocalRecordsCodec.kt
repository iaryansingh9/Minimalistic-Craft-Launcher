package com.minimalistic.craftlauncher.util

import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.BlockingSchedule
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Pure-Kotlin codec for persisting structured wellbeing records inside Jetpack DataStore
 * with zero external reflection/serialization dependencies.
 */
object LocalRecordsCodec {

    private const val RECORD_SEP = "\n"
    private const val FIELD_SEP = "|"
    private const val LIST_SEP = ","

    private fun enc(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name())

    private fun dec(value: String): String =
        runCatching { URLDecoder.decode(value, StandardCharsets.UTF_8.name()) }.getOrDefault(value)

    fun encodeStringSet(items: Set<String>): String =
        items.filter { it.isNotBlank() }.distinct().sorted().joinToString(LIST_SEP) { enc(it) }

    fun decodeStringSet(raw: String?): Set<String> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(LIST_SEP)
            .map { dec(it.trim()) }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    fun encodeBlockedApps(entries: List<BlockedAppEntry>): String =
        entries.joinToString(RECORD_SEP) { entry ->
            listOf(
                enc(entry.packageName),
                enc(entry.appLabel),
                entry.blockedUntilEpochMs.toString(),
                enc(entry.reason),
            ).joinToString(FIELD_SEP)
        }

    fun decodeBlockedApps(raw: String?): List<BlockedAppEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(RECORD_SEP)
            .mapNotNull { line ->
                val parts = line.split(FIELD_SEP)
                if (parts.size < 3) return@mapNotNull null
                val pkg = dec(parts[0])
                val label = dec(parts[1])
                val until = parts[2].toLongOrNull() ?: return@mapNotNull null
                val reason = if (parts.size >= 4) dec(parts[3]) else "Block now"
                if (pkg.isBlank()) return@mapNotNull null
                BlockedAppEntry(
                    packageName = pkg,
                    appLabel = label.ifBlank { pkg },
                    blockedUntilEpochMs = until,
                    reason = reason,
                )
            }
    }

    fun encodeSchedules(schedules: List<BlockingSchedule>): String =
        schedules.joinToString(RECORD_SEP) { s ->
            val days = s.daysOfWeek.sorted().joinToString(LIST_SEP)
            val pkgs = s.packageNames.sorted().joinToString(LIST_SEP) { enc(it) }
            listOf(
                enc(s.id),
                enc(s.name),
                s.startMinutesOfDay.toString(),
                s.endMinutesOfDay.toString(),
                days,
                pkgs,
                s.enabled.toString(),
            ).joinToString(FIELD_SEP)
        }

    fun decodeSchedules(raw: String?): List<BlockingSchedule>? {
        if (raw == null) return null
        if (raw.isBlank()) return emptyList()
        return raw.split(RECORD_SEP)
            .mapNotNull { line ->
                val parts = line.split(FIELD_SEP)
                if (parts.size < 7) return@mapNotNull null
                val id = dec(parts[0])
                val name = dec(parts[1])
                val startMin = parts[2].toIntOrNull() ?: return@mapNotNull null
                val endMin = parts[3].toIntOrNull() ?: return@mapNotNull null
                val days = parts[4]
                    .split(LIST_SEP)
                    .mapNotNull { it.trim().toIntOrNull() }
                    .filter { it in 1..7 }
                    .toSet()
                val pkgs = parts[5]
                    .split(LIST_SEP)
                    .map { dec(it.trim()) }
                    .filter { it.isNotEmpty() }
                    .toSet()
                val enabled = parts[6].toBooleanStrictOrNull() ?: false
                BlockingSchedule(
                    id = id,
                    name = name,
                    startMinutesOfDay = startMin,
                    endMinutesOfDay = endMin,
                    daysOfWeek = days,
                    packageNames = pkgs,
                    enabled = enabled,
                )
            }
    }
}
