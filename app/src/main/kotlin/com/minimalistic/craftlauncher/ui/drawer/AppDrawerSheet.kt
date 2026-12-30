package com.minimalistic.craftlauncher.ui.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppFolderRecord
import com.minimalistic.craftlauncher.data.model.AppIconOverride
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.AppShortcutInfo
import com.minimalistic.craftlauncher.data.model.DeviceContactMatch
import com.minimalistic.craftlauncher.data.model.DeviceFileMatch
import com.minimalistic.craftlauncher.data.model.DrawerLayoutMode
import com.minimalistic.craftlauncher.data.model.DrawerSearchPlacement
import com.minimalistic.craftlauncher.data.model.FolderDrawerPlacement
import com.minimalistic.craftlauncher.data.model.FolderIconStyle
import com.minimalistic.craftlauncher.data.model.FolderOpenStyle
import com.minimalistic.craftlauncher.data.model.IconPackMode
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.SearchBarMode
import com.minimalistic.craftlauncher.ui.components.LauncherSearchBarRow
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.UnifiedSearchExtrasSection
import com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor
import com.minimalistic.craftlauncher.util.AppIconLoader
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val DRAWER_ALPHABET_LETTERS: List<String> =
    listOf("#") + ('A'..'Z').map { it.toString() }

private sealed interface DrawerEntry {
    val sortKey: String

    data class AppEntry(val app: AppInfo) : DrawerEntry {
        override val sortKey: String = app.label.lowercase()
    }

    data class FolderEntry(val folder: AppFolderRecord) : DrawerEntry {
        override val sortKey: String = folder.name.lowercase()
    }
}

@Composable
fun AppDrawerSheet(
    recentlyInstalledApps: List<AppInfo>,
    pinnedApps: List<AppInfo>,
    allVisibleApps: List<AppInfo>,
    filteredApps: List<AppInfo>,
    sectionIndices: Map<String, Int>,
    folders: List<AppFolderRecord>,
    preferences: LauncherPreferences,
    packageNotificationCounts: Map<String, Int>,
    searchQuery: String,
    contactSearchResults: List<DeviceContactMatch>,
    fileSearchResults: List<DeviceFileMatch>,
    shortcutSearchResults: List<AppShortcutInfo>,
    hasContactsPermission: Boolean,
    hasFilesPermission: Boolean,
    hasAllFilesAccess: Boolean = hasFilesPermission,
    autoFocusSearch: Boolean,
    initialLetterToScroll: String? = null,
    onInitialLetterConsumed: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onAskGeminiClick: (String?) -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    onLaunchShortcut: (AppShortcutInfo) -> Unit,
    onOpenContact: (DeviceContactMatch) -> Unit,
    onOpenFile: (DeviceFileMatch) -> Unit,
    onWebSearch: (String) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestFilesPermission: () -> Unit,
    onRemoveAppFromFolder: (String, String) -> Unit,
    onOpenWidgetsDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    openOrigin: Int = 0,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val coroutineScope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val closeSwipeThresholdPx = with(density) { 44.dp.toPx() }
    val railExclusionPx = with(density) { 40.dp.toPx() }

    var activeRailLetter by remember { mutableStateOf<String?>(null) }
    var openSheetFolder by remember { mutableStateOf<AppFolderRecord?>(null) }
    var expandedFolderIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val appsByPkg = remember(allVisibleApps) { allVisibleApps.associateBy { it.packageName } }
    val visibleFolders = remember { emptyList<AppFolderRecord>() }

    val entriesForMainList = remember(filteredApps, visibleFolders, preferences.folderPlacement, searchQuery) {
        if (searchQuery.isBlank() && preferences.folderPlacement == FolderDrawerPlacement.SORTED_WITH_APPS) {
            val mixed = filteredApps.map { DrawerEntry.AppEntry(it) } +
                visibleFolders.map { DrawerEntry.FolderEntry(it) }
            mixed.sortedBy { it.sortKey }
        } else {
            filteredApps.map { DrawerEntry.AppEntry(it) }
        }
    }

    val sectionGroups = remember(filteredApps) {
        filteredApps.groupBy { it.indexLetter }
    }

    // Build accurate scroll-to-index lookup matching exact emitted items in LazyColumn
    val listLetterIndexMap = remember(
        searchQuery,
        preferences.drawerLayoutMode,
        preferences.showDrawerRecentApps,
        preferences.showDrawerFavoriteApps,
        preferences.folderPlacement,
        recentlyInstalledApps,
        pinnedApps,
        visibleFolders,
        entriesForMainList,
        sectionGroups,
    ) {
        val map = LinkedHashMap<String, Int>()
        var idx = 0
        if (searchQuery.isBlank() && preferences.showDrawerRecentApps && recentlyInstalledApps.isNotEmpty()) {
            idx += 1 + recentlyInstalledApps.size + 1 // header + items + divider
        }
        if (searchQuery.isBlank() && preferences.showDrawerFavoriteApps && pinnedApps.isNotEmpty()) {
            idx += 1 + pinnedApps.size + 1
        }
        if (visibleFolders.isNotEmpty() &&
            (preferences.folderPlacement == FolderDrawerPlacement.OWN_SECTION || searchQuery.isNotBlank())
        ) {
            idx += 1 + visibleFolders.size + 1
        }

        if (preferences.drawerLayoutMode == DrawerLayoutMode.OPEN_AZ_SECTIONS && searchQuery.isBlank()) {
            sectionGroups.forEach { (letter, groupApps) ->
                if (!map.containsKey(letter)) {
                    map[letter] = idx
                }
                idx += 1 + groupApps.size // letter header + apps
            }
        } else {
            entriesForMainList.forEach { entry ->
                val rawChar = entry.sortKey.firstOrNull()?.uppercaseChar()
                val letter = if (rawChar != null && rawChar in 'A'..'Z') rawChar.toString() else "#"
                if (!map.containsKey(letter)) {
                    map[letter] = idx
                }
                idx += 1
            }
        }
        map
    }

    fun jumpToLetter(letter: String) {
        activeRailLetter = letter
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (preferences.drawerLayoutMode == DrawerLayoutMode.GRID_COLUMNS) {
            val targetAppIdx = sectionIndices[letter] ?: return
            val headerCount = (if (searchQuery.isBlank() && preferences.showDrawerRecentApps && recentlyInstalledApps.isNotEmpty()) 1 + recentlyInstalledApps.size else 0) +
                (if (visibleFolders.isNotEmpty()) 1 + visibleFolders.size else 0)
            coroutineScope.launch {
                gridState.scrollToItem(targetAppIdx + headerCount)
            }
        } else {
            val target = listLetterIndexMap[letter] ?: sectionIndices[letter] ?: return
            coroutineScope.launch {
                listState.scrollToItem(target)
            }
        }
    }

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch && preferences.searchBarMode == SearchBarMode.UNIFIED_SEARCH) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    LaunchedEffect(initialLetterToScroll) {
        val letter = initialLetterToScroll
        if (!letter.isNullOrBlank()) {
            jumpToLetter(letter)
            delay(650L)
            activeRailLetter = null
            onInitialLetterConsumed()
        }
    }

    LaunchedEffect(activeRailLetter) {
        if (activeRailLetter != null) {
            delay(900L)
            activeRailLetter = null
        }
    }

    val effectiveSearchMode = if (preferences.searchBarMode == SearchBarMode.OFF) {
        SearchBarMode.UNIFIED_SEARCH
    } else {
        preferences.searchBarMode
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(launcherBackdropColor())
            .pointerInput(openOrigin, closeSwipeThresholdPx, preferences.drawerLayoutMode, preferences.alphabetRailBothSides) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    if (down.position.x >= size.width - railExclusionPx) return@awaitEachGesture
                    if (preferences.alphabetRailBothSides && down.position.x <= railExclusionPx) return@awaitEachGesture

                    val pointerId = down.id
                    val startPos = down.position
                    val isGrid = preferences.drawerLayoutMode == DrawerLayoutMode.GRID_COLUMNS
                    val wasAtTopAtDown = if (isGrid) !gridState.canScrollBackward else !listState.canScrollBackward
                    val wasAtBottomAtDown = if (isGrid) !gridState.canScrollForward else !listState.canScrollForward

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) break

                        val dx = change.position.x - startPos.x
                        val dy = change.position.y - startPos.y
                        val shouldClose = when (openOrigin) {
                            -1 -> dx < -closeSwipeThresholdPx && abs(dx) > abs(dy) * 1.15f
                            1 -> dx > closeSwipeThresholdPx && abs(dx) > abs(dy) * 1.15f
                            -2 -> wasAtBottomAtDown && dy < -closeSwipeThresholdPx && abs(dy) > abs(dx) * 1.15f
                            else -> wasAtTopAtDown && dy > closeSwipeThresholdPx && abs(dy) > abs(dx) * 1.15f
                        }
                        if (shouldClose) {
                            event.changes.forEach { it.consume() }
                            onClose()
                            while (true) {
                                val tail = awaitPointerEvent(PointerEventPass.Initial)
                                tail.changes.forEach { it.consume() }
                                if (tail.changes.none { it.pressed }) break
                            }
                            break
                        }
                    }
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (preferences.alphabetRailBothSides) 34.dp else 20.dp,
                    end = 34.dp,
                ),
        ) {
            // Drawer Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.Start,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (preferences.drawerLayoutMode == DrawerLayoutMode.OPEN_AZ_SECTIONS) {
                        "DIRECTORY"
                    } else {
                        "ALL APPS"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            if (preferences.drawerSearchPlacement == DrawerSearchPlacement.TOP) {
                LauncherSearchBarRow(
                    query = searchQuery,
                    mode = effectiveSearchMode,
                    searchEngine = preferences.searchEngine,
                    placeholderText = "Search apps, PDFs, folders, photos…",
                    onQueryChange = onSearchQueryChange,
                    onSubmitSearch = onSubmitSearch,
                    onVoiceSearchClick = onVoiceSearchClick,
                    onGeminiClick = { onAskGeminiClick(searchQuery.ifBlank { null }) },
                    onOpenSettings = onOpenSettings,
                    focusRequester = focusRequester,
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Main Drawer Body
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (preferences.drawerLayoutMode == DrawerLayoutMode.GRID_COLUMNS) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(preferences.gridColumns.coerceIn(3, 5)),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        if (searchQuery.isBlank() && preferences.showDrawerRecentApps && recentlyInstalledApps.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "grid_recent_hdr") {
                                DrawerSectionHeader("RECENTLY INSTALLED")
                            }
                            items(recentlyInstalledApps, key = { "grid_recent_${it.packageName}" }) { app ->
                                DrawerGridAppTile(
                                    app = app,
                                    preferences = preferences,
                                    badgeCount = badgeCountForApp(app.packageName, preferences, packageNotificationCounts),
                                    onClick = { onAppClick(app) },
                                    onLongPress = { onAppLongPress(app) },
                                )
                            }
                            item(span = { GridItemSpan(maxLineSpan) }, key = "grid_recent_div") {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }

                        if (visibleFolders.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "grid_folders_hdr") {
                                DrawerSectionHeader("FOLDERS")
                            }
                            items(visibleFolders, key = { "grid_folder_${it.id}" }) { folder ->
                                DrawerFolderGridTile(
                                    folder = folder,
                                    appsByPkg = appsByPkg,
                                    preferences = preferences,
                                    badgeCount = folderBadgeCount(folder, preferences, packageNotificationCounts),
                                    onClick = { openSheetFolder = folder },
                                )
                            }
                            item(span = { GridItemSpan(maxLineSpan) }, key = "grid_folders_div") {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }

                        items(filteredApps, key = { "grid_app_${it.packageName}" }) { app ->
                            DrawerGridAppTile(
                                app = app,
                                preferences = preferences,
                                badgeCount = badgeCountForApp(app.packageName, preferences, packageNotificationCounts),
                                onClick = { onAppClick(app) },
                                onLongPress = { onAppLongPress(app) },
                            )
                        }

                        if (searchQuery.isNotBlank()) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "grid_unified_extras") {
                                UnifiedSearchExtrasSection(
                                    query = searchQuery,
                                    searchEngine = preferences.searchEngine,
                                    shortcuts = shortcutSearchResults,
                                    contacts = contactSearchResults,
                                    files = fileSearchResults,
                                    webSearchEnabled = preferences.searchWebEnabled,
                                    contactsSearchEnabled = preferences.searchContactsEnabled,
                                    filesSearchEnabled = preferences.searchFilesEnabled,
                                    hasContactsPermission = hasContactsPermission,
                                    hasFilesPermission = hasFilesPermission,
                                    hasAllFilesAccess = hasAllFilesAccess,
                                    onLaunchShortcut = onLaunchShortcut,
                                    onOpenContact = onOpenContact,
                                    onOpenFile = onOpenFile,
                                    onWebSearch = onWebSearch,
                                    onAskGemini = { q -> onAskGeminiClick(q) },
                                    onRequestContactsPermission = onRequestContactsPermission,
                                    onRequestFilesPermission = onRequestFilesPermission,
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        // Recently Installed
                        if (searchQuery.isBlank() && preferences.showDrawerRecentApps && recentlyInstalledApps.isNotEmpty()) {
                            item(key = "hdr_recent") {
                                DrawerSectionHeader("RECENTLY INSTALLED")
                            }
                            items(recentlyInstalledApps, key = { "recent_${it.packageName}" }) { app ->
                                DrawerAppListRow(
                                    app = app,
                                    preferences = preferences,
                                    forceShowIcon = preferences.showDrawerAppIcons || preferences.drawerLayoutMode == DrawerLayoutMode.LIST_WITH_ICONS,
                                    badgeCount = badgeCountForApp(app.packageName, preferences, packageNotificationCounts),
                                    onClick = { onAppClick(app) },
                                    onLongPress = { onAppLongPress(app) },
                                )
                            }
                            item(key = "div_recent") {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                        }

                        // Pinned / Favorites section inside Drawer
                        if (searchQuery.isBlank() && preferences.showDrawerFavoriteApps && pinnedApps.isNotEmpty()) {
                            item(key = "hdr_fav") {
                                DrawerSectionHeader("FAVORITES")
                            }
                            items(pinnedApps, key = { "fav_${it.packageName}" }) { app ->
                                DrawerAppListRow(
                                    app = app,
                                    preferences = preferences,
                                    forceShowIcon = preferences.showDrawerAppIcons || preferences.drawerLayoutMode == DrawerLayoutMode.LIST_WITH_ICONS,
                                    badgeCount = badgeCountForApp(app.packageName, preferences, packageNotificationCounts),
                                    onClick = { onAppClick(app) },
                                    onLongPress = { onAppLongPress(app) },
                                )
                            }
                            item(key = "div_fav") {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                        }

                        // Dedicated Folders Section (when OWN_SECTION or searching)
                        if (visibleFolders.isNotEmpty() &&
                            (preferences.folderPlacement == FolderDrawerPlacement.OWN_SECTION || searchQuery.isNotBlank())
                        ) {
                            item(key = "hdr_folders") {
                                DrawerSectionHeader("FOLDERS")
                            }
                            items(visibleFolders, key = { "folder_${it.id}" }) { folder ->
                                DrawerFolderListItem(
                                    folder = folder,
                                    appsByPkg = appsByPkg,
                                    preferences = preferences,
                                    isInlineExpanded = folder.id in expandedFolderIds,
                                    badgeCount = folderBadgeCount(folder, preferences, packageNotificationCounts),
                                    onFolderClick = {
                                        if (preferences.folderOpenStyle == FolderOpenStyle.EXPANDED_CARD) {
                                            expandedFolderIds = if (folder.id in expandedFolderIds) {
                                                expandedFolderIds - folder.id
                                            } else {
                                                expandedFolderIds + folder.id
                                            }
                                        } else {
                                            openSheetFolder = folder
                                        }
                                    },
                                    onAppClick = onAppClick,
                                    onAppLongPress = onAppLongPress,
                                    onRemoveFromFolder = { pkg -> onRemoveAppFromFolder(pkg, folder.id) },
                                )
                            }
                            item(key = "div_folders") {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                )
                            }
                        }

                        // Main A-Z Directory or Classic / Icon List
                        if (preferences.drawerLayoutMode == DrawerLayoutMode.OPEN_AZ_SECTIONS && searchQuery.isBlank()) {
                            sectionGroups.forEach { (letter, groupApps) ->
                                item(key = "az_hdr_$letter") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 10.dp, bottom = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = letter,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                                items(groupApps, key = { "az_app_${it.packageName}" }) { app ->
                                    DrawerAppListRow(
                                        app = app,
                                        preferences = preferences,
                                        forceShowIcon = preferences.showDrawerAppIcons || preferences.iconPackMode != IconPackMode.SYSTEM_DEFAULT || preferences.forceOutlineIcons,
                                        badgeCount = badgeCountForApp(app.packageName, preferences, packageNotificationCounts),
                                        onClick = { onAppClick(app) },
                                        onLongPress = { onAppLongPress(app) },
                                    )
                                }
                            }
                        } else {
                            items(
                                entriesForMainList,
                                key = {
                                    when (it) {
                                        is DrawerEntry.AppEntry -> "main_${it.app.packageName}"
                                        is DrawerEntry.FolderEntry -> "main_folder_${it.folder.id}"
                                    }
                                },
                            ) { entry ->
                                when (entry) {
                                    is DrawerEntry.FolderEntry -> {
                                        DrawerFolderListItem(
                                            folder = entry.folder,
                                            appsByPkg = appsByPkg,
                                            preferences = preferences,
                                            isInlineExpanded = entry.folder.id in expandedFolderIds,
                                            badgeCount = folderBadgeCount(entry.folder, preferences, packageNotificationCounts),
                                            onFolderClick = {
                                                if (preferences.folderOpenStyle == FolderOpenStyle.EXPANDED_CARD) {
                                                    expandedFolderIds = if (entry.folder.id in expandedFolderIds) {
                                                        expandedFolderIds - entry.folder.id
                                                    } else {
                                                        expandedFolderIds + entry.folder.id
                                                    }
                                                } else {
                                                    openSheetFolder = entry.folder
                                                }
                                            },
                                            onAppClick = onAppClick,
                                            onAppLongPress = onAppLongPress,
                                            onRemoveFromFolder = { pkg -> onRemoveAppFromFolder(pkg, entry.folder.id) },
                                        )
                                    }
                                    is DrawerEntry.AppEntry -> {
                                        DrawerAppListRow(
                                            app = entry.app,
                                            preferences = preferences,
                                            forceShowIcon = preferences.showDrawerAppIcons || preferences.drawerLayoutMode == DrawerLayoutMode.LIST_WITH_ICONS,
                                            badgeCount = badgeCountForApp(entry.app.packageName, preferences, packageNotificationCounts),
                                            onClick = { onAppClick(entry.app) },
                                            onLongPress = { onAppLongPress(entry.app) },
                                        )
                                    }
                                }
                            }
                        }

                        // Unified Search Results Extras (Shortcuts, Contacts, Files, Web Engine, Ask Gemini)
                        if (searchQuery.isNotBlank()) {
                            item(key = "drawer_unified_extras") {
                                Spacer(modifier = Modifier.height(10.dp))
                                UnifiedSearchExtrasSection(
                                    query = searchQuery,
                                    searchEngine = preferences.searchEngine,
                                    shortcuts = shortcutSearchResults,
                                    contacts = contactSearchResults,
                                    files = fileSearchResults,
                                    webSearchEnabled = preferences.searchWebEnabled,
                                    contactsSearchEnabled = preferences.searchContactsEnabled,
                                    filesSearchEnabled = preferences.searchFilesEnabled,
                                    hasContactsPermission = hasContactsPermission,
                                    hasFilesPermission = hasFilesPermission,
                                    hasAllFilesAccess = hasAllFilesAccess,
                                    onLaunchShortcut = onLaunchShortcut,
                                    onOpenContact = onOpenContact,
                                    onOpenFile = onOpenFile,
                                    onWebSearch = onWebSearch,
                                    onAskGemini = { q -> onAskGeminiClick(q) },
                                    onRequestContactsPermission = onRequestContactsPermission,
                                    onRequestFilesPermission = onRequestFilesPermission,
                                )
                            }
                        }
                    }
                }
            }

            if (preferences.drawerSearchPlacement == DrawerSearchPlacement.BOTTOM) {
                Spacer(modifier = Modifier.height(8.dp))
                LauncherSearchBarRow(
                    query = searchQuery,
                    mode = effectiveSearchMode,
                    searchEngine = preferences.searchEngine,
                    placeholderText = "Search apps, PDFs, folders, photos…",
                    onQueryChange = onSearchQueryChange,
                    onSubmitSearch = onSubmitSearch,
                    onVoiceSearchClick = onVoiceSearchClick,
                    onGeminiClick = { onAskGeminiClick(searchQuery.ifBlank { null }) },
                    onOpenSettings = onOpenSettings,
                    focusRequester = focusRequester,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Right Edge Alphabet Rail (always visible in Drawer) + Left Edge when alphabetRailBothSides = true
        DrawerAlphabetRail(
            positionFraction = preferences.alphabetBarPosition,
            activeLetter = activeRailLetter,
            onSelectLetter = { jumpToLetter(it) },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 2.dp),
        )
        if (preferences.alphabetRailBothSides) {
            DrawerAlphabetRail(
                positionFraction = preferences.alphabetBarPosition,
                activeLetter = activeRailLetter,
                onSelectLetter = { jumpToLetter(it) },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 2.dp),
            )
        }

        // Floating Circular Letter Bubble Animation while scrubbing Alphabet Rail
        AnimatedVisibility(
            visible = activeRailLetter != null,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.size(78.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = activeRailLetter.orEmpty(),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }

        // Folder Bottom Sheet Overlay (when FolderOpenStyle.BOTTOM_SHEET is selected)
        if (openSheetFolder != null) {
            val targetFolder = openSheetFolder!!
            val liveFolder = visibleFolders.firstOrNull { it.id == targetFolder.id } ?: targetFolder
            val memberApps = liveFolder.packageNames.mapNotNull { appsByPkg[it] }
            FolderBottomSheetOverlay(
                folder = liveFolder,
                memberApps = memberApps,
                preferences = preferences,
                packageNotificationCounts = packageNotificationCounts,
                onAppClick = {
                    openSheetFolder = null
                    onAppClick(it)
                },
                onAppLongPress = {
                    openSheetFolder = null
                    onAppLongPress(it)
                },
                onRemoveFromFolder = { pkg -> onRemoveAppFromFolder(pkg, liveFolder.id) },
                onDismiss = { openSheetFolder = null },
            )
        }
    }
}

@Composable
private fun DrawerSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppListRow(
    app: AppInfo,
    preferences: LauncherPreferences,
    forceShowIcon: Boolean,
    badgeCount: Int,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val scale = preferences.drawerFontSizeMultiplier.coerceIn(0.8f, 1.45f)
    val isLocked = app.packageName in preferences.lockedPackages
    var swipeTriggered by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .pointerInput(app.packageName) {
                var dx = 0f
                detectHorizontalDragGestures(
                    onDragStart = {
                        dx = 0f
                        swipeTriggered = false
                    },
                    onDragEnd = { swipeTriggered = false },
                    onDragCancel = { swipeTriggered = false },
                ) { change, dragAmount ->
                    dx += dragAmount
                    if (!swipeTriggered && abs(dx) > 48f) {
                        change.consume()
                        swipeTriggered = true
                        onLongPress()
                    }
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress,
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (forceShowIcon) {
            DrawerAppIconBox(
                packageName = app.packageName,
                contentDescription = app.label,
                sizeDp = preferences.drawerIconSizeDp.dp,
                preferences = preferences,
            )
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = (18.5f * scale).sp,
                fontWeight = FontWeight.Normal,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (isLocked) {
            Icon(
                painter = painterResource(R.drawable.ic_lock),
                contentDescription = "Locked",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
        }
        if (badgeCount > 0) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
            ) {
                Text(
                    text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.background,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerGridAppTile(
    app: AppInfo,
    preferences: LauncherPreferences,
    badgeCount: Int,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val scale = preferences.drawerFontSizeMultiplier.coerceIn(0.8f, 1.45f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongPress,
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            DrawerAppIconBox(
                packageName = app.packageName,
                contentDescription = app.label,
                sizeDp = preferences.drawerIconSizeDp.dp,
                preferences = preferences,
            )
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                ) {
                    Text(
                        text = if (badgeCount > 9) "9+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = (12.5f * scale).sp),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DrawerFolderListItem(
    folder: AppFolderRecord,
    appsByPkg: Map<String, AppInfo>,
    preferences: LauncherPreferences,
    isInlineExpanded: Boolean,
    badgeCount: Int,
    onFolderClick: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    onRemoveFromFolder: (String) -> Unit,
) {
    val memberApps = folder.packageNames.mapNotNull { appsByPkg[it] }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onFolderClick)
                .padding(vertical = 8.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FolderIconVisual(
                folder = folder,
                memberApps = memberApps,
                style = preferences.folderIconStyle,
                preferences = preferences,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = folder.name,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${memberApps.size} app(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (badgeCount > 0) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }
            Icon(
                painter = painterResource(
                    if (isInlineExpanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_right,
                ),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }

        AnimatedVisibility(
            visible = isInlineExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            MinimalSectionCard(modifier = Modifier.padding(start = 12.dp, bottom = 6.dp)) {
                memberApps.forEach { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onAppClick(app) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "OPTIONS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onAppLongPress(app) }
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "×",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onRemoveFromFolder(app.packageName) }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerFolderGridTile(
    folder: AppFolderRecord,
    appsByPkg: Map<String, AppInfo>,
    preferences: LauncherPreferences,
    badgeCount: Int,
    onClick: () -> Unit,
) {
    val memberApps = folder.packageNames.mapNotNull { appsByPkg[it] }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            FolderIconVisual(
                folder = folder,
                memberApps = memberApps,
                style = preferences.folderIconStyle,
                preferences = preferences,
            )
            if (badgeCount > 0) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }
        }
        Text(
            text = folder.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun FolderIconVisual(
    folder: AppFolderRecord,
    memberApps: List<AppInfo>,
    style: FolderIconStyle,
    preferences: LauncherPreferences,
) {
    when (style) {
        FolderIconStyle.MINI_GRID -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.size(38.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    val previewApps = memberApps.take(4)
                    for (r in 0..1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            for (c in 0..1) {
                                val app = previewApps.getOrNull(r * 2 + c)
                                if (app != null) {
                                    DrawerAppIconBox(
                                        packageName = app.packageName,
                                        contentDescription = null,
                                        sizeDp = 12.dp,
                                        preferences = preferences,
                                    )
                                } else {
                                    Box(modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
        FolderIconStyle.OUTLINE_FOLDER -> {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_folder),
                        contentDescription = folder.name,
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        FolderIconStyle.COUNT_BADGE -> {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "${memberApps.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderBottomSheetOverlay(
    folder: AppFolderRecord,
    memberApps: List<AppInfo>,
    preferences: LauncherPreferences,
    packageNotificationCounts: Map<String, Int>,
    onAppClick: (AppInfo) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    onRemoveFromFolder: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = false) {}
                .padding(horizontal = 8.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = folder.name,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "CLOSE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onDismiss)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (memberApps.isEmpty()) {
                    Text(
                        text = "No visible apps in this folder",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    memberApps.forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onAppClick(app) }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            DrawerAppIconBox(
                                packageName = app.packageName,
                                contentDescription = app.label,
                                sizeDp = 28.dp,
                                preferences = preferences,
                            )
                            Text(
                                text = app.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.weight(1f),
                            )
                            val b = badgeCountForApp(app.packageName, preferences, packageNotificationCounts)
                            if (b > 0) {
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primary) {
                                    Text(
                                        text = b.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.background,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            Text(
                                text = "•••",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onAppLongPress(app) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                            Text(
                                text = "×",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onRemoveFromFolder(app.packageName) }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DrawerAppIconBox(
    packageName: String,
    contentDescription: String?,
    sizeDp: Dp,
    preferences: LauncherPreferences,
) {
    val context = LocalContext.current
    val strokeArgb = MaterialTheme.colorScheme.onBackground.toArgb()
    val override = preferences.customAppIconOverrides[packageName] ?: AppIconOverride.FOLLOW_PACK
    val bitmap by produceState<ImageBitmap?>(
        initialValue = null,
        packageName,
        preferences.iconPackMode,
        preferences.forceOutlineIcons,
        override,
        strokeArgb,
    ) {
        value = AppIconLoader.loadIcon(
            context = context,
            packageName = packageName,
            iconPackMode = preferences.iconPackMode,
            forceOutlineAll = preferences.forceOutlineIcons,
            appOverride = override,
            strokeArgb = strokeArgb,
        )
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!,
            contentDescription = contentDescription,
            modifier = Modifier
                .size(sizeDp)
                .clip(RoundedCornerShape(8.dp)),
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
    }
}

@Composable
private fun DrawerAlphabetRail(
    positionFraction: Float,
    activeLetter: String?,
    onSelectLetter: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val verticalBiasDp = ((positionFraction.coerceIn(0f, 1f) - 0.5f) * 140f).dp
    var lastLetter by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .offset(y = verticalBiasDp)
            .width(26.dp)
            .fillMaxHeight(0.68f)
            .pointerInput(DRAWER_ALPHABET_LETTERS.size) {
                detectVerticalDragGestures(
                    onDragEnd = { lastLetter = "" },
                    onDragCancel = { lastLetter = "" },
                ) { change, _ ->
                    val h = size.height.toFloat().coerceAtLeast(1f)
                    val frac = (change.position.y / h).coerceIn(0f, 1f)
                    val idx = (frac * (DRAWER_ALPHABET_LETTERS.size - 1)).roundToInt()
                    val letter = DRAWER_ALPHABET_LETTERS[idx]
                    if (letter != lastLetter) {
                        lastLetter = letter
                        onSelectLetter(letter)
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        DRAWER_ALPHABET_LETTERS.forEach { letter ->
            val selected = activeLetter == letter
            Text(
                text = letter,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (selected) 11.sp else 9.5.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable { onSelectLetter(letter) }
                    .padding(horizontal = 3.dp),
            )
        }
    }
}

private fun badgeCountForApp(
    packageName: String,
    preferences: LauncherPreferences,
    counts: Map<String, Int>,
): Int {
    if (!preferences.showNotificationBadges || !preferences.showBadgesOnAppList) return 0
    return counts[packageName] ?: 0
}

private fun folderBadgeCount(
    folder: AppFolderRecord,
    preferences: LauncherPreferences,
    counts: Map<String, Int>,
): Int {
    if (!preferences.showNotificationBadges || !preferences.showBadgesOnFolders) return 0
    return folder.packageNames.sumOf { counts[it] ?: 0 }
}
