package com.minimalistic.craftlauncher.util

import com.minimalistic.craftlauncher.data.model.BlockedAppEntry
import com.minimalistic.craftlauncher.data.model.BlockingSchedule
import com.minimalistic.craftlauncher.data.model.BuiltInWidgetType
import com.minimalistic.craftlauncher.data.model.GestureAction
import com.minimalistic.craftlauncher.data.model.GestureActionType
import com.minimalistic.craftlauncher.data.model.HabitEntry
import com.minimalistic.craftlauncher.data.model.HostedWidgetRecord
import com.minimalistic.craftlauncher.data.model.WidgetSize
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

    fun encodeBuiltInWidgets(widgets: Set<BuiltInWidgetType>): String =
        widgets.map { it.name }.sorted().joinToString(LIST_SEP)

    fun decodeBuiltInWidgets(raw: String?): Set<BuiltInWidgetType> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(LIST_SEP)
            .mapNotNull { token ->
                runCatching { BuiltInWidgetType.valueOf(token.trim()) }.getOrNull()
            }
            .toSet()
    }

    fun encodeBuiltInWidgetSizes(sizes: Map<BuiltInWidgetType, WidgetSize>): String =
        sizes.entries.sortedBy { it.key.name }.joinToString(LIST_SEP) { (k, v) -> "${k.name}:${v.name}" }

    fun decodeBuiltInWidgetSizes(raw: String?): Map<BuiltInWidgetType, WidgetSize> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<BuiltInWidgetType, WidgetSize>()
        raw.split(LIST_SEP).forEach { pair ->
            val parts = pair.split(":")
            if (parts.size == 2) {
                val type = runCatching { BuiltInWidgetType.valueOf(parts[0].trim()) }.getOrNull()
                val size = runCatching { WidgetSize.valueOf(parts[1].trim()) }.getOrNull()
                if (type != null && size != null) {
                    result[type] = size
                }
            }
        }
        return result
    }

    fun encodeBuiltInWidgetWidths(widths: Map<BuiltInWidgetType, Float>): String =
        widths.entries.sortedBy { it.key.name }.joinToString(LIST_SEP) { (k, v) ->
            "${k.name}:${v.coerceIn(0.55f, 1.0f)}"
        }

    fun decodeBuiltInWidgetWidths(raw: String?): Map<BuiltInWidgetType, Float> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<BuiltInWidgetType, Float>()
        raw.split(LIST_SEP).forEach { pair ->
            val parts = pair.split(":")
            if (parts.size == 2) {
                val type = runCatching { BuiltInWidgetType.valueOf(parts[0].trim()) }.getOrNull()
                val width = parts[1].trim().toFloatOrNull()?.coerceIn(0.55f, 1.0f)
                if (type != null && width != null) {
                    result[type] = width
                }
            }
        }
        return result
    }

    fun encodeBuiltInWidgetHeights(heights: Map<BuiltInWidgetType, Int>): String =
        heights.entries.sortedBy { it.key.name }.joinToString(LIST_SEP) { (k, v) ->
            "${k.name}:${v.coerceIn(72, 340)}"
        }

    fun decodeBuiltInWidgetHeights(raw: String?): Map<BuiltInWidgetType, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<BuiltInWidgetType, Int>()
        raw.split(LIST_SEP).forEach { pair ->
            val parts = pair.split(":")
            if (parts.size == 2) {
                val type = runCatching { BuiltInWidgetType.valueOf(parts[0].trim()) }.getOrNull()
                val h = parts[1].trim().toIntOrNull()?.coerceIn(72, 340)
                if (type != null && h != null) {
                    result[type] = h
                }
            }
        }
        return result
    }

    fun encodeGestureAction(action: GestureAction): String {
        val pkg = action.packageName.orEmpty()
        return "${action.type.name}$FIELD_SEP${enc(pkg)}"
    }

    fun decodeGestureAction(raw: String?, defaultAction: GestureAction): GestureAction {
        if (raw.isNullOrBlank()) return defaultAction
        val parts = raw.split(FIELD_SEP)
        val rawType = parts[0].trim()
        if (rawType == "OPEN_AI_ASSISTANT") return GestureAction.none()
        val type = runCatching { GestureActionType.valueOf(rawType) }.getOrNull()
            ?: return defaultAction
        val pkg = if (parts.size >= 2) dec(parts[1]).takeIf { it.isNotBlank() } else null
        return GestureAction(type = type, packageName = pkg)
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

    fun encodeHabits(habits: List<HabitEntry>): String =
        habits.joinToString(RECORD_SEP) { h ->
            val dates = h.completedDates.filter { it.isNotBlank() }.sorted().joinToString(LIST_SEP) { enc(it) }
            listOf(
                enc(h.id),
                enc(h.title),
                h.targetDays.coerceAtLeast(1).toString(),
                dates,
                h.isPrimary.toString(),
                enc(h.startDateIso),
            ).joinToString(FIELD_SEP)
        }

    fun decodeHabits(raw: String?): List<HabitEntry>? {
        if (raw == null) return null
        if (raw.isBlank()) return emptyList()
        return raw.split(RECORD_SEP)
            .mapNotNull { line ->
                val parts = line.split(FIELD_SEP)
                if (parts.size < 5) return@mapNotNull null
                val id = dec(parts[0])
                val title = dec(parts[1])
                val targetDays = parts[2].toIntOrNull()?.coerceAtLeast(1) ?: return@mapNotNull null
                val dates = parts[3]
                    .split(LIST_SEP)
                    .map { dec(it.trim()) }
                    .filter { it.isNotEmpty() }
                    .toSet()
                val isPrimary = parts[4].toBooleanStrictOrNull() ?: false
                val startDateIso = if (parts.size >= 6) dec(parts[5]) else ""
                if (id.isBlank() || title.isBlank()) return@mapNotNull null
                HabitEntry(
                    id = id,
                    title = title,
                    targetDays = targetDays,
                    completedDates = dates,
                    isPrimary = isPrimary,
                    startDateIso = startDateIso,
                )
            }
    }

    fun encodeHostedWidgets(widgets: List<HostedWidgetRecord>): String =
        widgets.joinToString(RECORD_SEP) { w ->
            listOf(
                w.appWidgetId.toString(),
                enc(w.providerPackage),
                enc(w.providerClass),
                enc(w.label),
                w.size.name,
                w.widthPercent.coerceIn(0.55f, 1.0f).toString(),
                w.customHeightDp.coerceIn(72, 340).toString(),
            ).joinToString(FIELD_SEP)
        }

    fun decodeHostedWidgets(raw: String?): List<HostedWidgetRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(RECORD_SEP)
            .mapNotNull { line ->
                val parts = line.split(FIELD_SEP)
                if (parts.size < 4) return@mapNotNull null
                val id = parts[0].toIntOrNull() ?: return@mapNotNull null
                val pkg = dec(parts[1])
                val cls = dec(parts[2])
                val label = dec(parts[3])
                val size = if (parts.size >= 5) {
                    runCatching { WidgetSize.valueOf(parts[4].trim()) }.getOrDefault(WidgetSize.MEDIUM)
                } else {
                    WidgetSize.MEDIUM
                }
                val widthPercent = if (parts.size >= 6) {
                    parts[5].trim().toFloatOrNull()?.coerceIn(0.55f, 1.0f) ?: 1.0f
                } else {
                    1.0f
                }
                val customHeight = if (parts.size >= 7) {
                    parts[6].trim().toIntOrNull()?.coerceIn(72, 340) ?: size.heightDp
                } else {
                    size.heightDp
                }
                if (pkg.isBlank() || cls.isBlank()) return@mapNotNull null
                HostedWidgetRecord(
                    appWidgetId = id,
                    providerPackage = pkg,
                    providerClass = cls,
                    label = label.ifBlank { pkg },
                    size = size,
                    widthPercent = widthPercent,
                    customHeightDp = customHeight,
                )
            }
    }

    fun encodeStringMap(map: Map<String, String>): String =
        map.entries
            .filter { it.key.isNotBlank() && it.value.isNotBlank() }
            .sortedBy { it.key }
            .joinToString(RECORD_SEP) { (k, v) -> "${enc(k)}$FIELD_SEP${enc(v)}" }

    fun decodeStringMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        raw.split(RECORD_SEP).forEach { line ->
            val parts = line.split(FIELD_SEP)
            if (parts.size == 2) {
                val k = dec(parts[0])
                val v = dec(parts[1])
                if (k.isNotBlank() && v.isNotBlank()) {
                    result[k] = v
                }
            }
        }
        return result
    }

    fun encodeAppIconOverrides(map: Map<String, com.minimalistic.craftlauncher.data.model.AppIconOverride>): String =
        map.entries
            .filter { it.key.isNotBlank() }
            .sortedBy { it.key }
            .joinToString(RECORD_SEP) { (k, v) -> "${enc(k)}$FIELD_SEP${v.name}" }

    fun decodeAppIconOverrides(raw: String?): Map<String, com.minimalistic.craftlauncher.data.model.AppIconOverride> {
        if (raw.isNullOrBlank()) return emptyMap()
        val result = LinkedHashMap<String, com.minimalistic.craftlauncher.data.model.AppIconOverride>()
        raw.split(RECORD_SEP).forEach { line ->
            val parts = line.split(FIELD_SEP)
            if (parts.size == 2) {
                val k = dec(parts[0])
                val v = runCatching {
                    com.minimalistic.craftlauncher.data.model.AppIconOverride.valueOf(parts[1].trim())
                }.getOrNull()
                if (k.isNotBlank() && v != null) {
                    result[k] = v
                }
            }
        }
        return result
    }

    fun encodeAppFolders(folders: List<com.minimalistic.craftlauncher.data.model.AppFolderRecord>): String =
        folders.joinToString(RECORD_SEP) { f ->
            val pkgs = f.packageNames.filter { it.isNotBlank() }.distinct().joinToString(LIST_SEP) { enc(it) }
            listOf(enc(f.id), enc(f.name), pkgs).joinToString(FIELD_SEP)
        }

    fun decodeAppFolders(raw: String?): List<com.minimalistic.craftlauncher.data.model.AppFolderRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { line ->
            val parts = line.split(FIELD_SEP)
            if (parts.size < 2) return@mapNotNull null
            val id = dec(parts[0])
            val name = dec(parts[1])
            if (id.isBlank() || name.isBlank()) return@mapNotNull null
            val pkgs = if (parts.size >= 3 && parts[2].isNotBlank()) {
                parts[2].split(LIST_SEP).map { dec(it.trim()) }.filter { it.isNotBlank() }.distinct()
            } else {
                emptyList()
            }
            com.minimalistic.craftlauncher.data.model.AppFolderRecord(
                id = id,
                name = name,
                packageNames = pkgs,
            )
        }
    }
}
