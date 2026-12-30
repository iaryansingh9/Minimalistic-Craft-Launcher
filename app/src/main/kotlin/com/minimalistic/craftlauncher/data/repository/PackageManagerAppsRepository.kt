package com.minimalistic.craftlauncher.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.WallpaperManager
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Process
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppCategory
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.AppShortcutInfo
import com.minimalistic.craftlauncher.data.model.DeviceContactMatch
import com.minimalistic.craftlauncher.data.model.DeviceFileMatch
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.SearchEngine
import com.minimalistic.craftlauncher.data.model.ThemeMode
import com.minimalistic.craftlauncher.data.model.WallpaperPreset
import com.minimalistic.craftlauncher.util.IndexedFileEntry
import com.minimalistic.craftlauncher.util.LocalFileSearchEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

class PackageManagerAppsRepository(
    private val context: Context,
) : AppsRepository {

    private val packageManager: PackageManager = context.packageManager
    private val fileIndexLock = Any()

    @Volatile
    private var cachedFileIndex: List<IndexedFileEntry> = emptyList()

    @Volatile
    private var cachedFileIndexAtMs: Long = 0L

    override suspend fun getInstalledApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                mainIntent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(mainIntent, 0)
        }

        resolveInfos
            .asSequence()
            .filter { it.activityInfo != null }
            .filter { it.activityInfo.packageName != context.packageName }
            .map { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo
                val appInfo = activityInfo.applicationInfo
                val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystemApp =
                    (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                val label = resolveInfo.loadLabel(packageManager).toString().trim()
                    .ifEmpty { activityInfo.packageName }
                val firstInstallTime = runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        packageManager.getPackageInfo(
                            activityInfo.packageName,
                            PackageManager.PackageInfoFlags.of(0L),
                        ).firstInstallTime
                    } else {
                        @Suppress("DEPRECATION")
                        packageManager.getPackageInfo(activityInfo.packageName, 0).firstInstallTime
                    }
                }.getOrDefault(0L)

                AppInfo(
                    label = label,
                    packageName = activityInfo.packageName,
                    activityName = activityInfo.name,
                    isSystemApp = isSystemApp,
                    canUninstall = !isSystemApp || isUpdatedSystemApp,
                    firstInstallTime = firstInstallTime,
                    category = resolveAppCategory(appInfo),
                )
            }
            .distinctBy { it.packageName }
            .sortedWith(
                compareBy<AppInfo> { it.label.lowercase() }
                    .thenBy { it.label }
                    .thenBy { it.packageName },
            )
            .toList()
    }

    private fun resolveAppCategory(appInfo: ApplicationInfo): AppCategory {
        if (appInfo.category == ApplicationInfo.CATEGORY_PRODUCTIVITY ||
            appInfo.category == ApplicationInfo.CATEGORY_MAPS ||
            appInfo.category == ApplicationInfo.CATEGORY_NEWS
        ) {
            return AppCategory.PRODUCTIVITY
        }
        val pkg = appInfo.packageName.lowercase()
        val productivityHints = listOf(
            "docs", "sheets", "slides", "calendar", "notes", "keep", "notion",
            "todo", "tasks", "obsidian", "mail", "gmail", "outlook", "slack",
            "teams", "zoom", "calculator", "files", "drive", "terminal",
            "termux", "github", "office", "clock", "contacts", "phone", "dialer",
        )
        return if (productivityHints.any { pkg.contains(it) }) {
            AppCategory.PRODUCTIVITY
        } else {
            AppCategory.OTHER
        }
    }

    override fun observePackageChanges(): Flow<Unit> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(Unit)
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }

        ContextCompat.registerReceiver(
            context,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    override fun launchApp(app: AppInfo): Boolean =
        launchAppWithSlide(app, SwipeLaunchDirection.NONE)

    override fun launchAppWithSlide(
        app: AppInfo,
        slideDirection: SwipeLaunchDirection,
    ): Boolean {
        val options = buildSlideOptions(slideDirection)
        val explicitIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        if (startActivitySafely(explicitIntent, options)) return true

        return launchPackageWithSlide(app.packageName, slideDirection)
    }

    override fun launchPackage(packageName: String): Boolean =
        launchPackageWithSlide(packageName, SwipeLaunchDirection.NONE)

    override fun launchPackageWithSlide(
        packageName: String,
        slideDirection: SwipeLaunchDirection,
    ): Boolean {
        val options = buildSlideOptions(slideDirection)
        val fallbackIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        } ?: return false
        return startActivitySafely(fallbackIntent, options)
    }

    private fun buildSlideOptions(direction: SwipeLaunchDirection): Bundle? {
        val enterRes = when (direction) {
            SwipeLaunchDirection.FROM_LEFT -> R.anim.slide_in_from_left
            SwipeLaunchDirection.FROM_RIGHT -> R.anim.slide_in_from_right
            SwipeLaunchDirection.BOTTOM_TO_TOP -> R.anim.slide_in_from_bottom
            SwipeLaunchDirection.TOP_TO_BOTTOM -> R.anim.slide_in_from_top
            SwipeLaunchDirection.NONE -> return null
        }
        return runCatching {
            ActivityOptions.makeCustomAnimation(context, enterRes, R.anim.slide_out_stay).toBundle()
        }.getOrNull()
    }

    override fun openAppInfo(packageName: String): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(intent)
    }

    override fun openOwnAppInfo(): Boolean = openAppInfo(context.packageName)

    override fun requestUninstall(packageName: String): Boolean {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(intent)
    }

    override fun isDefaultLauncher(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = context.getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                return roleManager.isRoleHeld(RoleManager.ROLE_HOME)
            }
        }
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.resolveActivity(
                homeIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved?.activityInfo?.packageName == context.packageName
    }

    override fun openHomeSettings(): Boolean {
        val homeSettingsIntent = Intent(Settings.ACTION_HOME_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startActivitySafely(homeSettingsIntent)) return true

        val fallback = Intent(Settings.ACTION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(fallback)
    }

    override fun openWallpaperPicker(): Boolean {
        val intent = Intent.createChooser(
            Intent(Intent.ACTION_SET_WALLPAPER),
            null,
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(intent)
    }

    override fun openColorCorrectionSettings(): Boolean {
        val daltonizerIntent = Intent("com.android.settings.ACCESSIBILITY_COLOR_SPACE_SETTINGS").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startActivitySafely(daltonizerIntent)) return true
        return openAccessibilitySettings()
    }

    override fun hasWriteSecureSettingsPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    override fun setSystemGrayscaleIfPermitted(enabled: Boolean): Boolean {
        if (!hasWriteSecureSettingsPermission()) return false
        return runCatching {
            Settings.Secure.putInt(
                context.contentResolver,
                "accessibility_display_daltonizer_enabled",
                if (enabled) 1 else 0,
            )
            if (enabled) {
                Settings.Secure.putInt(
                    context.contentResolver,
                    "accessibility_display_daltonizer",
                    0, // Monochromacy (grayscale)
                )
            }
            true
        }.getOrDefault(false)
    }

    override fun applyMatchingLockScreenWallpaper(preferences: LauncherPreferences): Boolean {
        val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull() ?: return false
        val bmp = generateMatchingWallpaperBitmap(preferences) ?: return false
        return try {
            wm.setBitmap(bmp, null, true, WallpaperManager.FLAG_LOCK)
            true
        } catch (_: Throwable) {
            false
        } finally {
            bmp.recycle()
        }
    }

    private fun generateMatchingWallpaperBitmap(prefs: LauncherPreferences): Bitmap? {
        val width = 1080
        val height = 2400

        if (prefs.wallpaperPreset == WallpaperPreset.CUSTOM_IMAGE && !prefs.customWallpaperPath.isNullOrBlank()) {
            val loaded = runCatching { BitmapFactory.decodeFile(prefs.customWallpaperPath) }.getOrNull()
            if (loaded != null) {
                if (!prefs.monochromeMode) return loaded
                val mono = Bitmap.createBitmap(loaded.width, loaded.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(mono)
                val paint = Paint().apply {
                    colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
                }
                canvas.drawBitmap(loaded, 0f, 0f, paint)
                loaded.recycle()
                return mono
            }
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        when {
            prefs.wallpaperPreset == WallpaperPreset.PURE_BLACK || prefs.themeMode == ThemeMode.OLED_BLACK -> {
                canvas.drawColor(Color.BLACK)
            }
            prefs.wallpaperPreset == WallpaperPreset.AURORA_LIGHT || prefs.themeMode == ThemeMode.AURORA_LIGHT -> {
                paint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(0xFFEEF5F1.toInt(), 0xFFE6EEF6.toInt(), 0xFFF4EDE6.toInt()),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                paint.shader = RadialGradient(
                    width * 0.25f, height * 0.22f, width * 0.72f,
                    0x9064CC9D.toInt(), 0x0064CC9D, Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(width * 0.25f, height * 0.22f, width * 0.72f, paint)
            }
            prefs.wallpaperPreset == WallpaperPreset.AURORA_DARK || prefs.themeMode == ThemeMode.AURORA_DARK -> {
                paint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    intArrayOf(0xFF091618.toInt(), 0xFF08121D.toInt(), 0xFF0E1019.toInt()),
                    floatArrayOf(0f, 0.52f, 1f),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                paint.shader = RadialGradient(
                    width * 0.26f, height * 0.20f, width * 0.70f,
                    0xBB2C8466.toInt(), 0x002C8466, Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(width * 0.26f, height * 0.20f, width * 0.70f, paint)
                paint.shader = RadialGradient(
                    width * 0.80f, height * 0.58f, width * 0.72f,
                    0xB0245494.toInt(), 0x00245494, Shader.TileMode.CLAMP,
                )
                canvas.drawCircle(width * 0.80f, height * 0.58f, width * 0.72f, paint)
            }
            prefs.themeMode == ThemeMode.CUSTOM -> {
                canvas.drawColor(prefs.customBgColorArgb.toInt())
            }
            prefs.themeMode == ThemeMode.GRAY_SLATE -> canvas.drawColor(0xFF15171A.toInt())
            prefs.themeMode == ThemeMode.GREEN_TINT -> canvas.drawColor(0xFF08110C.toInt())
            prefs.themeMode == ThemeMode.LIGHT -> canvas.drawColor(0xFFF6F4EE.toInt())
            else -> canvas.drawColor(Color.BLACK)
        }
        return bitmap
    }

    override fun openClockApp(customPackage: String?): Boolean {
        if (customPackage == LauncherPreferences.SHORTCUT_DISABLED) return false
        if (!customPackage.isNullOrBlank() && customPackage != LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT) {
            if (launchPackage(customPackage)) return true
        }
        val clockIntent = Intent(AlarmClock.ACTION_SHOW_ALARMS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(clockIntent)
    }

    override fun openCalendarApp(): Boolean {
        val calendarIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_CALENDAR)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startActivitySafely(calendarIntent)) return true

        val fallback = Intent(Intent.ACTION_VIEW).apply {
            data = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(fallback)
    }

    override fun openDialerApp(customPackage: String?): Boolean {
        if (customPackage == LauncherPreferences.SHORTCUT_DISABLED) return false
        if (!customPackage.isNullOrBlank() && customPackage != LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT) {
            if (launchPackage(customPackage)) return true
        }
        val dialIntent = Intent(Intent.ACTION_DIAL).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(dialIntent)
    }

    override fun openCameraApp(customPackage: String?): Boolean {
        if (customPackage == LauncherPreferences.SHORTCUT_DISABLED) return false
        if (!customPackage.isNullOrBlank() && customPackage != LauncherPreferences.SHORTCUT_SYSTEM_DEFAULT) {
            if (launchPackage(customPackage)) return true
        }
        val cameraIntent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(cameraIntent)
    }

    @SuppressLint("WrongConstant", "PrivateApi")
    override fun expandNotificationsPanel(): Boolean {
        return runCatching {
            val sbService = context.getSystemService("statusbar") ?: return false
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val expand = statusBarManager.getMethod("expandNotificationsPanel")
            expand.invoke(sbService)
            true
        }.getOrDefault(false)
    }

    override fun openDeviceSettings(): Boolean {
        return startActivitySafely(
            Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
        )
    }

    override fun openLanguageSettings(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val appLocale = Intent(Settings.ACTION_APP_LOCALE_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (startActivitySafely(appLocale)) return true
        }
        val localeSettings = Intent(Settings.ACTION_LOCALE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(localeSettings) || openDeviceSettings()
    }

    override fun hasContactsPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS,
        ) == PackageManager.PERMISSION_GRANTED

    override fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    override fun hasFilesPermission(): Boolean {
        if (hasAllFilesAccess()) return true
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val visualSelected = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
                ) == PackageManager.PERMISSION_GRANTED
            visualSelected ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_AUDIO) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        }
    }

    override fun openAllFilesAccessSettings(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pkgIntent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.fromParts("package", context.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (startActivitySafely(pkgIntent)) return true
            val allFilesIntent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (startActivitySafely(allFilesIntent)) return true
        }
        return openOwnAppInfo()
    }

    override fun invalidateFileSearchCache() {
        synchronized(fileIndexLock) {
            cachedFileIndex = emptyList()
            cachedFileIndexAtMs = 0L
        }
    }

    override fun hasAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

    override suspend fun searchContacts(query: String, limit: Int): List<DeviceContactMatch> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            if (q.length < 2 || !hasContactsPermission()) return@withContext emptyList()
            val results = ArrayList<DeviceContactMatch>(limit)
            val seen = HashSet<String>()
            runCatching {
                val uri = ContactsContract.CommonDataKinds.Phone.CONTENT_URI
                val projection = arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
                )
                val selection =
                    "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} LIKE ? OR ${ContactsContract.CommonDataKinds.Phone.NUMBER} LIKE ?"
                val args = arrayOf("%$q%", "%$q%")
                context.contentResolver.query(
                    uri,
                    projection,
                    selection,
                    args,
                    "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} ASC",
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                    val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
                    val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val keyIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
                    while (cursor.moveToNext() && results.size < limit) {
                        val cid = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                        val key = if (keyIdx >= 0) cursor.getString(keyIdx).orEmpty() else ""
                        if (name.isBlank() || !seen.add("$cid|$name")) continue
                        val phone = if (numIdx >= 0) cursor.getString(numIdx)?.trim() else null
                        val lookupUri = ContactsContract.Contacts.getLookupUri(cid, key)?.toString()
                            ?: ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, cid).toString()
                        results.add(
                            DeviceContactMatch(
                                id = cid.toString(),
                                displayName = name,
                                phoneNumber = phone,
                                lookupUri = lookupUri,
                            ),
                        )
                    }
                }
            }
            results
        }

    private fun resolveStorageRoots(): List<File> {
        val roots = LinkedHashMap<String, File>()
        runCatching {
            val primary = Environment.getExternalStorageDirectory()
            val canonical = runCatching { primary.canonicalPath }.getOrDefault(primary.absolutePath)
            if (primary.exists() && primary.canRead()) {
                roots[canonical] = primary
            }
        }
        runCatching {
            context.getExternalFilesDirs(null).orEmpty().forEach { appDir ->
                val abs = appDir?.absolutePath ?: return@forEach
                val markerIdx = abs.indexOf("/Android/data/")
                if (markerIdx > 0) {
                    val volumeRoot = File(abs.substring(0, markerIdx))
                    val canonical = runCatching { volumeRoot.canonicalPath }.getOrDefault(volumeRoot.absolutePath)
                    if (volumeRoot.exists() && volumeRoot.canRead()) {
                        roots.putIfAbsent(canonical, volumeRoot)
                    }
                }
            }
        }
        return roots.values.toList()
    }

    private fun getOrBuildFileIndex(): List<IndexedFileEntry> {
        val now = SystemClock.elapsedRealtime()
        val existing = cachedFileIndex
        if (existing.isNotEmpty() && now - cachedFileIndexAtMs < 30_000L) {
            return existing
        }
        synchronized(fileIndexLock) {
            val lockedNow = SystemClock.elapsedRealtime()
            if (cachedFileIndex.isNotEmpty() && lockedNow - cachedFileIndexAtMs < 30_000L) {
                return cachedFileIndex
            }
            val built = LocalFileSearchEngine.scanStorageRoots(resolveStorageRoots())
            cachedFileIndex = built
            cachedFileIndexAtMs = SystemClock.elapsedRealtime()
            return built
        }
    }

    override suspend fun searchLocalFiles(query: String, limit: Int): List<DeviceFileMatch> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            if (q.length < 2 || !hasFilesPermission()) return@withContext emptyList()

            val diskMatches = if (hasAllFilesAccess()) {
                runCatching {
                    val index = getOrBuildFileIndex()
                    LocalFileSearchEngine.queryEntries(index, q, limit = limit * 2)
                }.getOrDefault(emptyList())
            } else {
                emptyList()
            }

            val mediaMatches = queryMediaStoreCollections(q, perCollectionLimit = 35)
            LocalFileSearchEngine.mergeFileMatches(
                diskMatches = diskMatches,
                mediaStoreMatches = mediaMatches,
                rawQuery = q,
                limit = limit,
            )
        }

    private fun queryMediaStoreCollections(
        rawQuery: String,
        perCollectionLimit: Int,
    ): List<DeviceFileMatch> {
        val tokens = LocalFileSearchEngine.normalizeSearchText(rawQuery)
            .split(' ')
            .filter { it.isNotBlank() }
        val anchorToken = tokens.maxByOrNull { it.length } ?: rawQuery.trim()
        if (anchorToken.isBlank()) return emptyList()

        val collections = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Downloads.EXTERNAL_CONTENT_URI)
            }
            add(MediaStore.Files.getContentUri("external"))
            add(MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
            add(MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            add(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI)
        }

        val hasRelCol = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
        @Suppress("DEPRECATION")
        val dataCol = MediaStore.MediaColumns.DATA
        val relPathCol = if (hasRelCol) MediaStore.MediaColumns.RELATIVE_PATH else dataCol
        val projection = buildList {
            add(MediaStore.MediaColumns._ID)
            add(MediaStore.MediaColumns.DISPLAY_NAME)
            add(MediaStore.MediaColumns.MIME_TYPE)
            add(MediaStore.MediaColumns.DATE_MODIFIED)
            add(MediaStore.MediaColumns.SIZE)
            add(dataCol)
            if (hasRelCol) add(relPathCol)
        }.toTypedArray()

        val likeArg = "%$anchorToken%"
        val selection = if (hasRelCol) {
            "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? OR $relPathCol LIKE ? OR $dataCol LIKE ?"
        } else {
            "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ? OR $dataCol LIKE ?"
        }
        val selectionArgs = if (hasRelCol) {
            arrayOf(likeArg, likeArg, likeArg)
        } else {
            arrayOf(likeArg, likeArg)
        }

        val matches = ArrayList<DeviceFileMatch>(64)
        val seenFolderPaths = HashSet<String>()
        val primaryRootAbs = runCatching { Environment.getExternalStorageDirectory().absolutePath.trimEnd('/') }
            .getOrDefault("/storage/emulated/0")

        for (collection in collections) {
            runCatching {
                context.contentResolver.query(
                    collection,
                    projection,
                    selection,
                    selectionArgs,
                    "${MediaStore.MediaColumns.DATE_MODIFIED} DESC",
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                    val nameIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                    val dateIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                    val sizeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                    val dataIdx = cursor.getColumnIndex(dataCol)
                    val relIdx = if (hasRelCol) cursor.getColumnIndex(relPathCol) else -1
                    var count = 0

                    while (cursor.moveToNext() && count < perCollectionLimit) {
                        val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                        val absPath = if (dataIdx >= 0) cursor.getString(dataIdx)?.trim() else null
                        var name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                        if (name.isBlank() && !absPath.isNullOrBlank()) {
                            name = absPath.substringAfterLast('/', "")
                        }
                        if (name.isBlank()) continue

                        val relRaw = if (relIdx >= 0) cursor.getString(relIdx)?.trim().orEmpty() else ""
                        val relPath = when {
                            relRaw.isNotBlank() -> relRaw.trimEnd('/')
                            !absPath.isNullOrBlank() && absPath.startsWith(primaryRootAbs) ->
                                absPath.removePrefix(primaryRootAbs).trimStart('/').substringBeforeLast('/', "")
                            else -> ""
                        }

                        val rawMime = if (mimeIdx >= 0) cursor.getString(mimeIdx)?.trim().orEmpty() else ""
                        val mime = if (rawMime.isBlank() || rawMime == "application/octet-stream") {
                            LocalFileSearchEngine.inferMimeTypeFromFileName(name, isDirectory = false)
                        } else {
                            rawMime
                        }
                        val modifiedSec = if (dateIdx >= 0) cursor.getLong(dateIdx) else 0L
                        val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                        val itemUri = ContentUris.withAppendedId(collection, id).toString()

                        matches.add(
                            DeviceFileMatch(
                                id = "ms:$id:$collection",
                                displayName = name,
                                relativePath = relPath,
                                contentUri = itemUri,
                                mimeType = mime,
                                isDirectory = false,
                                filePath = absPath,
                                lastModifiedMs = modifiedSec * 1000L,
                                sizeBytes = size,
                            ),
                        )
                        count += 1

                        // Also synthesize matching parent folder cleanly even if MediaStore hides directory entries
                        val cleanFolderRel = relPath.trim().trim('/')
                        val folderName = cleanFolderRel.substringAfterLast('/', cleanFolderRel)
                        if (folderName.isNotBlank() &&
                            LocalFileSearchEngine.normalizeSearchText(folderName).contains(anchorToken.lowercase(Locale.ROOT)) &&
                            seenFolderPaths.add(cleanFolderRel.lowercase(Locale.ROOT))
                        ) {
                            val folderAbs = "$primaryRootAbs/$cleanFolderRel"
                            matches.add(
                                DeviceFileMatch(
                                    id = "msfolder:$cleanFolderRel",
                                    displayName = folderName,
                                    relativePath = cleanFolderRel,
                                    contentUri = "file://$folderAbs",
                                    mimeType = LocalFileSearchEngine.DIRECTORY_MIME,
                                    isDirectory = true,
                                    filePath = folderAbs,
                                    lastModifiedMs = modifiedSec * 1000L,
                                    sizeBytes = 0L,
                                ),
                            )
                        }
                    }
                }
            }
        }
        return matches
    }

    override suspend fun listLocalFolderChildren(folder: DeviceFileMatch): List<DeviceFileMatch> =
        withContext(Dispatchers.IO) {
            val primaryRoot = runCatching { Environment.getExternalStorageDirectory() }.getOrNull()
            val dirFile = folder.filePath?.takeIf { it.isNotBlank() }?.let(::File)
                ?: primaryRoot?.let { root ->
                    if (folder.relativePath.isNotBlank()) File(root, folder.relativePath.trim('/')) else root
                }
            if (dirFile != null && dirFile.exists() && dirFile.isDirectory && dirFile.canRead()) {
                val listed = LocalFileSearchEngine.listFolderChildren(dirFile, primaryRoot)
                if (listed.isNotEmpty()) return@withContext listed
            }

            // Fallback via MediaStore for scoped media folders when All Files Access isn't enabled yet
            if (!hasFilesPermission() || folder.relativePath.isBlank()) return@withContext emptyList()
            val prefix = folder.relativePath.trim().trim('/') + "/"
            val fallback = ArrayList<DeviceFileMatch>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    val collection = MediaStore.Files.getContentUri("external")
                    val projection = arrayOf(
                        MediaStore.MediaColumns._ID,
                        MediaStore.MediaColumns.DISPLAY_NAME,
                        MediaStore.MediaColumns.MIME_TYPE,
                        MediaStore.MediaColumns.DATE_MODIFIED,
                        MediaStore.MediaColumns.SIZE,
                        MediaStore.MediaColumns.RELATIVE_PATH,
                    )
                    context.contentResolver.query(
                        collection,
                        projection,
                        "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?",
                        arrayOf("$prefix%"),
                        "${MediaStore.MediaColumns.DATE_MODIFIED} DESC",
                    )?.use { cursor ->
                        val idIdx = cursor.getColumnIndex(MediaStore.MediaColumns._ID)
                        val nameIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DISPLAY_NAME)
                        val mimeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)
                        val dateIdx = cursor.getColumnIndex(MediaStore.MediaColumns.DATE_MODIFIED)
                        val sizeIdx = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                        val relIdx = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH)
                        while (cursor.moveToNext() && fallback.size < 60) {
                            val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                            val name = if (nameIdx >= 0) cursor.getString(nameIdx)?.trim().orEmpty() else ""
                            if (name.isBlank()) continue
                            val rel = if (relIdx >= 0) cursor.getString(relIdx)?.trim().orEmpty().trimEnd('/') else ""
                            val rawMime = if (mimeIdx >= 0) cursor.getString(mimeIdx)?.trim().orEmpty() else ""
                            val mime = if (rawMime.isBlank() || rawMime == "application/octet-stream") {
                                LocalFileSearchEngine.inferMimeTypeFromFileName(name, false)
                            } else {
                                rawMime
                            }
                            fallback.add(
                                DeviceFileMatch(
                                    id = "mschild:$id",
                                    displayName = name,
                                    relativePath = rel,
                                    contentUri = ContentUris.withAppendedId(collection, id).toString(),
                                    mimeType = mime,
                                    isDirectory = false,
                                    filePath = null,
                                    lastModifiedMs = if (dateIdx >= 0) cursor.getLong(dateIdx) * 1000L else 0L,
                                    sizeBytes = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L,
                                ),
                            )
                        }
                    }
                }
            }
            fallback
        }

    override suspend fun searchAppShortcuts(
        query: String,
        apps: List<AppInfo>,
        limit: Int,
    ): List<AppShortcutInfo> = withContext(Dispatchers.IO) {
        val q = query.trim().lowercase()
        if (q.length < 2) return@withContext emptyList()
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return@withContext emptyList()
        val hasAccess = runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)
        if (!hasAccess) return@withContext emptyList()
        val results = ArrayList<AppShortcutInfo>(limit)
        runCatching {
            val shortcutQuery = LauncherApps.ShortcutQuery().apply {
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
            }
            val list = launcherApps.getShortcuts(shortcutQuery, Process.myUserHandle()).orEmpty()
            for (sc in list) {
                val lbl = (sc.shortLabel ?: sc.longLabel)?.toString()?.trim().orEmpty()
                if (lbl.isNotBlank() && lbl.lowercase().contains(q)) {
                    results.add(
                        AppShortcutInfo(
                            id = sc.id,
                            packageName = sc.`package`,
                            label = lbl,
                        ),
                    )
                    if (results.size >= limit) break
                }
            }
        }
        results
    }

    override fun getShortcutsForPackage(packageName: String): List<AppShortcutInfo> {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return emptyList()
        val hasAccess = runCatching { launcherApps.hasShortcutHostPermission() }.getOrDefault(false)
        if (!hasAccess) return emptyList()
        return runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setPackage(packageName)
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
                )
            }
            launcherApps.getShortcuts(query, Process.myUserHandle()).orEmpty().mapNotNull { sc ->
                val lbl = (sc.shortLabel ?: sc.longLabel)?.toString()?.trim().orEmpty()
                if (lbl.isBlank()) null else AppShortcutInfo(id = sc.id, packageName = packageName, label = lbl)
            }.take(5)
        }.getOrDefault(emptyList())
    }

    override fun launchAppShortcut(packageName: String, shortcutId: String): Boolean {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
            ?: return launchPackage(packageName)
        return runCatching {
            launcherApps.startShortcut(packageName, shortcutId, null, null, Process.myUserHandle())
            true
        }.getOrDefault(false)
    }

    override fun openWebSearch(query: String, engine: SearchEngine): Boolean {
        val q = query.trim()
        if (q.isEmpty()) return false
        val url = "${engine.searchUrlPrefix}${Uri.encode(q)}"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(intent)
    }

    override fun openGeminiAssistant(initialPrompt: String?): Boolean {
        val bardIntent = packageManager.getLaunchIntentForPackage("com.google.android.apps.bard")?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            if (!initialPrompt.isNullOrBlank()) {
                putExtra(Intent.EXTRA_TEXT, initialPrompt)
            }
        }
        if (bardIntent != null && startActivitySafely(bardIntent)) return true

        val assistIntent = Intent(Intent.ACTION_ASSIST).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startActivitySafely(assistIntent)) return true

        val voiceIntent = Intent(Intent.ACTION_VOICE_COMMAND).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startActivitySafely(voiceIntent)) return true

        val webFallback = Intent(Intent.ACTION_VIEW, Uri.parse("https://gemini.google.com/app")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(webFallback)
    }

    override fun openContact(lookupUri: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(lookupUri)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(intent)
    }

    override fun openLocalFile(contentUri: String, mimeType: String): Boolean {
        val parsed = Uri.parse(contentUri)
        val resolvedUri = if (parsed.scheme == "file" && !parsed.path.isNullOrBlank()) {
            val fileObj = File(parsed.path!!)
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", fileObj)
            }.getOrDefault(parsed)
        } else {
            parsed
        }
        val cleanMime = mimeType.ifBlank {
            LocalFileSearchEngine.inferMimeTypeFromFileName(parsed.lastPathSegment.orEmpty(), isDirectory = false)
        }
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(resolvedUri, cleanMime)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        if (startActivitySafely(intent)) return true
        val chooser = Intent.createChooser(intent, "Open file").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(chooser)
    }

    override fun openLocalFile(file: DeviceFileMatch): Boolean {
        if (file.isDirectory) return openFolderInSystemFiles(file)

        val candidates = ArrayList<Uri>(2)
        val path = file.filePath?.takeIf { it.isNotBlank() }
        if (path != null) {
            val ioFile = File(path)
            if (ioFile.exists()) {
                runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", ioFile)
                }.getOrNull()?.let { candidates.add(it) }
            }
        }
        if (file.contentUri.isNotBlank() && !file.contentUri.startsWith("file://")) {
            candidates.add(Uri.parse(file.contentUri))
        }
        if (candidates.isEmpty() && file.contentUri.isNotBlank()) {
            candidates.add(Uri.parse(file.contentUri))
        }

        val mime = file.mimeType.takeIf { it.isNotBlank() && it != "*/*" }
            ?: LocalFileSearchEngine.inferMimeTypeFromFileName(file.displayName, isDirectory = false)

        for (uri in candidates) {
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            if (startActivitySafely(viewIntent)) return true
        }
        val primary = candidates.firstOrNull() ?: return false
        val fallbackIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(primary, "*/*")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return startActivitySafely(Intent.createChooser(fallbackIntent, "Open ${file.displayName}").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    override fun openFolderInSystemFiles(folder: DeviceFileMatch): Boolean {
        val cleanRel = folder.relativePath.trim().trim('/')
        val docId = if (cleanRel.isBlank()) "primary:" else "primary:$cleanRel"
        val docUri = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", docId)
        val intents = listOf(
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(docUri, DocumentsContract.Document.MIME_TYPE_DIR)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(docUri, "resource/folder")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
        )
        for (intent in intents) {
            if (startActivitySafely(intent)) return true
        }
        return launchPackage("com.google.android.documentsui") || launchPackage("com.android.documentsui")
    }

    override fun dispatchMediaKey(keyCode: Int): Boolean {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return runCatching {
            val now = SystemClock.uptimeMillis()
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0))
            audioManager.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0))
            true
        }.getOrDefault(false)
    }

    override fun openUsageAccessSettings(): Boolean {
        val withPackage = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startActivitySafely(withPackage)) return true
        return startActivitySafely(
            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    override fun openOverlayPermissionSettings(): Boolean {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return startActivitySafely(intent)
    }

    override fun openAccessibilitySettings(): Boolean {
        return startActivitySafely(
            Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    override fun openNotificationListenerSettings(): Boolean {
        return startActivitySafely(
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    @SuppressLint("BatteryLife")
    override fun openBatteryOptimizationSettings(): Boolean {
        val requestIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (startActivitySafely(requestIntent)) return true
        return startActivitySafely(
            Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }

    private fun startActivitySafely(
        intent: Intent,
        options: Bundle? = null,
    ): Boolean {
        return try {
            context.startActivity(intent, options)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
