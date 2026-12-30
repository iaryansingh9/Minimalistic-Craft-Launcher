package com.minimalistic.craftlauncher.util

import com.minimalistic.craftlauncher.data.model.DeviceFileMatch
import java.io.File
import java.util.Locale

data class IndexedFileEntry(
    val displayName: String,
    val normalizedName: String,
    val relativePath: String,
    val normalizedPath: String,
    val absolutePath: String,
    val isDirectory: Boolean,
    val mimeType: String,
    val lastModifiedMs: Long,
    val sizeBytes: Long,
    val depth: Int,
)

/**
 * Pure Kotlin offline file, folder, PDF, document, photo, and video indexer & ranker.
 * Works directly on device storage directories and merges cleanly with Android MediaStore results.
 */
object LocalFileSearchEngine {
    const val DIRECTORY_MIME = "vnd.android.document/directory"
    const val DEFAULT_SEARCH_LIMIT = 18
    private const val DEFAULT_MAX_ENTRIES = 45_000
    private const val DEFAULT_MAX_DEPTH = 9

    private val PRIORITY_TOP_FOLDERS = mapOf(
        "download" to 0,
        "downloads" to 1,
        "documents" to 2,
        "pictures" to 3,
        "dcim" to 4,
        "movies" to 5,
        "music" to 6,
        "recordings" to 7,
        "whatsapp" to 8,
        "android" to 50,
    )

    private val SEPARATOR_REGEX = Regex("[_./\\\\\\-]+")
    private val WHITESPACE_REGEX = Regex("\\s+")

    fun normalizeSearchText(raw: String): String {
        if (raw.isBlank()) return ""
        return raw
            .lowercase(Locale.ROOT)
            .replace(SEPARATOR_REGEX, " ")
            .replace(WHITESPACE_REGEX, " ")
            .trim()
    }

    fun inferMimeTypeFromFileName(name: String, isDirectory: Boolean): String {
        if (isDirectory) return DIRECTORY_MIME
        val ext = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when (ext) {
            "pdf" -> "application/pdf"
            "doc" -> "application/msword"
            "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            "xls" -> "application/vnd.ms-excel"
            "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            "ppt" -> "application/vnd.ms-powerpoint"
            "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
            "txt", "log", "md", "ini", "conf" -> "text/plain"
            "csv" -> "text/csv"
            "json" -> "application/json"
            "xml" -> "text/xml"
            "html", "htm" -> "text/html"
            "rtf" -> "application/rtf"
            "epub" -> "application/epub+zip"
            "jpg", "jpeg" -> "image/jpeg"
            "png" -> "image/png"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "heic", "heif" -> "image/heic"
            "bmp" -> "image/bmp"
            "svg" -> "image/svg+xml"
            "dng", "raw" -> "image/x-adobe-dng"
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "mov" -> "video/quicktime"
            "avi" -> "video/x-msvideo"
            "webm" -> "video/webm"
            "3gp" -> "video/3gpp"
            "mp3" -> "audio/mpeg"
            "m4a", "aac" -> "audio/mp4"
            "wav" -> "audio/wav"
            "ogg", "opus" -> "audio/ogg"
            "flac" -> "audio/flac"
            "apk" -> "application/vnd.android.package-archive"
            "zip" -> "application/zip"
            "rar" -> "application/x-rar-compressed"
            "7z" -> "application/x-7z-compressed"
            else -> "*/*"
        }
    }

    fun categoryLabel(file: DeviceFileMatch): String {
        if (file.isDirectory || file.mimeType == DIRECTORY_MIME) return "Folder"
        val mime = file.mimeType.lowercase(Locale.ROOT)
        val ext = file.displayName.substringAfterLast('.', "").lowercase(Locale.ROOT)
        return when {
            mime == "application/pdf" || ext == "pdf" -> "PDF"
            mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "heic", "gif") -> "Photo"
            mime.startsWith("video/") || ext in setOf("mp4", "mkv", "mov", "avi", "webm", "3gp") -> "Video"
            mime.startsWith("audio/") || ext in setOf("mp3", "m4a", "wav", "ogg", "opus", "flac", "aac") -> "Audio"
            mime == "application/vnd.android.package-archive" || ext == "apk" -> "APK"
            ext in setOf("doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "rtf", "epub", "md") ||
                mime.startsWith("text/") || mime.contains("word") || mime.contains("excel") || mime.contains("spreadsheet") || mime.contains("presentation") -> "Document"
            ext in setOf("zip", "rar", "7z", "tar", "gz") -> "Archive"
            else -> "File"
        }
    }

    fun formatFileMetadataLine(file: DeviceFileMatch): String {
        val category = categoryLabel(file)
        val cleanPath = file.relativePath.trim().trim('/')
        val location = cleanPath.ifBlank { "Internal storage" }
        return if (file.isDirectory || file.sizeBytes <= 0L) {
            "$category · $location"
        } else {
            "$category · $location · ${formatSize(file.sizeBytes)}"
        }
    }

    private fun formatSize(bytes: Long): String {
        return when {
            bytes < 1024L -> "${bytes} B"
            bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
            bytes < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            else -> String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        }
    }

    fun scanStorageRoots(
        roots: List<File>,
        maxEntries: Int = DEFAULT_MAX_ENTRIES,
        maxDepth: Int = DEFAULT_MAX_DEPTH,
    ): List<IndexedFileEntry> {
        val entries = ArrayList<IndexedFileEntry>(2048)
        val seenPaths = HashSet<String>(4096)

        for (root in roots) {
            if (!root.exists() || !root.isDirectory || !root.canRead()) continue
            val rootAbs = runCatching { root.canonicalPath }.getOrDefault(root.absolutePath).trimEnd('/')
            val queue = ArrayDeque<Pair<File, Int>>()
            queue.addLast(root to 0)

            while (queue.isNotEmpty() && entries.size < maxEntries) {
                val (dir, depth) = queue.removeFirst()
                val children = runCatching { dir.listFiles() }.getOrNull() ?: continue

                // Prioritize key top-level user directories cleanly before deep media subtrees
                val orderedChildren = if (depth == 0) {
                    children.sortedBy { child ->
                        PRIORITY_TOP_FOLDERS[child.name.lowercase(Locale.ROOT)] ?: 20
                    }
                } else {
                    children.toList()
                }

                for (child in orderedChildren) {
                    if (entries.size >= maxEntries) break
                    val name = child.name
                    if (name.isBlank() || name.startsWith('.')) continue
                    if (name.equals("LOST.DIR", ignoreCase = true)) continue

                    val childIsDir = child.isDirectory
                    val abs = child.absolutePath
                    val rel = if (abs.startsWith(rootAbs)) {
                        abs.removePrefix(rootAbs).trimStart('/')
                    } else {
                        name
                    }

                    // Skip Android/data and Android/obb (sandboxed & system app cache),
                    // while KEEPING Android/media (where WhatsApp Documents/Images live on Android 11+).
                    val relLower = rel.lowercase(Locale.ROOT)
                    if (childIsDir) {
                        if (relLower == "android/data" || relLower == "android/obb") continue
                        if (name.equals("cache", ignoreCase = true) && depth >= 2) continue
                    } else if (name.startsWith("thumbdata", ignoreCase = true)) {
                        continue
                    }

                    if (!seenPaths.add(abs)) continue

                    val parentRel = rel.substringBeforeLast('/', "")
                    val displayParent = if (childIsDir) rel else parentRel
                    val mime = inferMimeTypeFromFileName(name, childIsDir)

                    entries.add(
                        IndexedFileEntry(
                            displayName = name,
                            normalizedName = normalizeSearchText(name),
                            relativePath = displayParent,
                            normalizedPath = normalizeSearchText(displayParent),
                            absolutePath = abs,
                            isDirectory = childIsDir,
                            mimeType = mime,
                            lastModifiedMs = child.lastModified(),
                            sizeBytes = if (childIsDir) 0L else child.length(),
                            depth = depth + 1,
                        ),
                    )

                    if (childIsDir && depth + 1 < maxDepth) {
                        if (relLower == "android") {
                            val mediaDir = File(child, "media")
                            if (mediaDir.exists() && mediaDir.isDirectory && mediaDir.canRead()) {
                                queue.addLast(mediaDir to (depth + 1))
                            }
                        } else {
                            queue.addLast(child to (depth + 1))
                        }
                    }
                }
            }
        }
        return entries
    }

    fun queryEntries(
        entries: List<IndexedFileEntry>,
        rawQuery: String,
        limit: Int = DEFAULT_SEARCH_LIMIT,
    ): List<DeviceFileMatch> {
        val rawTrimmed = rawQuery.trim()
        if (rawTrimmed.length < 2) return emptyList()
        val rawLower = rawTrimmed.lowercase(Locale.ROOT)
        val normalizedQuery = normalizeSearchText(rawTrimmed)
        val tokens = normalizedQuery.split(' ').filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()

        val scored = ArrayList<Pair<Int, DeviceFileMatch>>(minOf(64, entries.size))

        for (entry in entries) {
            val score = scoreEntry(
                displayName = entry.displayName,
                normalizedName = entry.normalizedName,
                normalizedPath = entry.normalizedPath,
                isDirectory = entry.isDirectory,
                mimeType = entry.mimeType,
                depth = entry.depth,
                rawLower = rawLower,
                tokens = tokens,
            )
            if (score > 0) {
                scored.add(
                    score to DeviceFileMatch(
                        id = "file:${entry.absolutePath}",
                        displayName = entry.displayName,
                        relativePath = entry.relativePath,
                        contentUri = "file://${entry.absolutePath}",
                        mimeType = entry.mimeType,
                        isDirectory = entry.isDirectory,
                        filePath = entry.absolutePath,
                        lastModifiedMs = entry.lastModifiedMs,
                        sizeBytes = entry.sizeBytes,
                    ),
                )
            }
        }

        return scored
            .sortedWith(
                compareByDescending<Pair<Int, DeviceFileMatch>> { it.first }
                    .thenByDescending { it.second.lastModifiedMs }
                    .thenBy { it.second.displayName.lowercase(Locale.ROOT) },
            )
            .take(limit)
            .map { it.second }
    }

    fun mergeFileMatches(
        diskMatches: List<DeviceFileMatch>,
        mediaStoreMatches: List<DeviceFileMatch>,
        rawQuery: String,
        limit: Int = DEFAULT_SEARCH_LIMIT,
    ): List<DeviceFileMatch> {
        val rawTrimmed = rawQuery.trim()
        if (rawTrimmed.length < 2) return emptyList()
        val rawLower = rawTrimmed.lowercase(Locale.ROOT)
        val tokens = normalizeSearchText(rawTrimmed).split(' ').filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()

        val deduped = LinkedHashMap<String, DeviceFileMatch>()

        fun keyFor(match: DeviceFileMatch): String {
            val fp = match.filePath?.trim()?.takeIf { it.isNotBlank() }
            if (fp != null) return "path:${fp.lowercase(Locale.ROOT)}"
            val cleanRel = match.relativePath.trim().trim('/').lowercase(Locale.ROOT)
            val cleanName = match.displayName.trim().lowercase(Locale.ROOT)
            return "${if (match.isDirectory) "dir" else "file"}:$cleanRel/$cleanName"
        }

        for (m in diskMatches) {
            deduped[keyFor(m)] = m
        }
        for (m in mediaStoreMatches) {
            val key = keyFor(m)
            val existing = deduped[key]
            if (existing == null) {
                deduped[key] = m
            } else {
                // Keep MediaStore contentUri alongside existing filePath when helpful
                val preferredUri = if (m.contentUri.startsWith("content://") && existing.contentUri.startsWith("file://")) {
                    m.contentUri
                } else {
                    existing.contentUri
                }
                deduped[key] = existing.copy(
                    contentUri = preferredUri,
                    mimeType = if (existing.mimeType == "*/*" && m.mimeType != "*/*") m.mimeType else existing.mimeType,
                    lastModifiedMs = maxOf(existing.lastModifiedMs, m.lastModifiedMs),
                    sizeBytes = if (existing.sizeBytes > 0L) existing.sizeBytes else m.sizeBytes,
                )
            }
        }

        return deduped.values
            .mapNotNull { match ->
                val normName = normalizeSearchText(match.displayName)
                val normPath = normalizeSearchText(match.relativePath)
                val depth = match.relativePath.trim('/').count { it == '/' } + 1
                val score = scoreEntry(
                    displayName = match.displayName,
                    normalizedName = normName,
                    normalizedPath = normPath,
                    isDirectory = match.isDirectory,
                    mimeType = match.mimeType,
                    depth = depth,
                    rawLower = rawLower,
                    tokens = tokens,
                )
                if (score > 0) score to match else null
            }
            .sortedWith(
                compareByDescending<Pair<Int, DeviceFileMatch>> { it.first }
                    .thenByDescending { it.second.lastModifiedMs }
                    .thenBy { it.second.displayName.lowercase(Locale.ROOT) },
            )
            .take(limit)
            .map { it.second }
    }

    fun listFolderChildren(
        folder: File,
        rootBase: File? = null,
        limit: Int = 80,
    ): List<DeviceFileMatch> {
        if (!folder.exists() || !folder.isDirectory || !folder.canRead()) return emptyList()
        val rootAbs = rootBase?.let { runCatching { it.canonicalPath }.getOrDefault(it.absolutePath).trimEnd('/') }
        val children = runCatching { folder.listFiles() }.getOrNull() ?: return emptyList()
        return children
            .asSequence()
            .filter { child ->
                val name = child.name
                name.isNotBlank() && !name.startsWith('.') && !name.equals("LOST.DIR", ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<File> { it.isDirectory }
                    .thenByDescending { if (it.isDirectory) 0L else it.lastModified() }
                    .thenBy { it.name.lowercase(Locale.ROOT) },
            )
            .take(limit)
            .map { child ->
                val abs = child.absolutePath
                val isDir = child.isDirectory
                val rel = if (rootAbs != null && abs.startsWith(rootAbs)) {
                    val trimmed = abs.removePrefix(rootAbs).trimStart('/')
                    if (isDir) trimmed else trimmed.substringBeforeLast('/', "")
                } else {
                    if (isDir) child.name else folder.name
                }
                DeviceFileMatch(
                    id = "file:$abs",
                    displayName = child.name,
                    relativePath = rel,
                    contentUri = "file://$abs",
                    mimeType = inferMimeTypeFromFileName(child.name, isDir),
                    isDirectory = isDir,
                    filePath = abs,
                    lastModifiedMs = child.lastModified(),
                    sizeBytes = if (isDir) 0L else child.length(),
                )
            }
            .toList()
    }

    internal fun scoreEntry(
        displayName: String,
        normalizedName: String,
        normalizedPath: String,
        isDirectory: Boolean,
        mimeType: String,
        depth: Int,
        rawLower: String,
        tokens: List<String>,
    ): Int {
        val nameLower = displayName.lowercase(Locale.ROOT)
        val stemLower = if (isDirectory) nameLower else nameLower.substringBeforeLast('.', nameLower)

        var baseScore = when {
            nameLower == rawLower || stemLower == rawLower -> 10_000
            nameLower.startsWith(rawLower) -> 4_500
            nameLower.contains(rawLower) -> 2_600
            tokens.all { tok -> normalizedName.contains(tok) } -> 1_700
            tokens.size > 1 && tokens.all { tok ->
                normalizedName.contains(tok) || normalizedPath.contains(tok)
            } -> 650
            tokens.size == 1 && normalizedPath.split(' ').any { seg -> seg == tokens[0] || seg.startsWith(tokens[0]) } -> {
                // Only match by exact/prefix folder segment if filename didn't match directly,
                // so searching a folder name also surfaces files directly inside it below the Folder itself.
                if (depth <= 4) 380 else 180
            }
            else -> return 0
        }

        val categoryBoost = when {
            isDirectory -> 380
            mimeType == "application/pdf" -> 320
            mimeType.startsWith("text/") || mimeType.contains("word") || mimeType.contains("excel") ||
                mimeType.contains("spreadsheet") || mimeType.contains("presentation") || mimeType == "application/msword" -> 240
            mimeType.startsWith("image/") || mimeType.startsWith("video/") -> 160
            mimeType.startsWith("audio/") -> 110
            else -> 60
        }

        val pathPenalty = (depth - 1).coerceAtLeast(0) * 18
        val sentPenalty = if (normalizedPath.contains("whatsapp") && normalizedPath.contains("sent")) 120 else 0

        baseScore = (baseScore + categoryBoost - pathPenalty - sentPenalty).coerceAtLeast(1)
        return baseScore
    }
}
