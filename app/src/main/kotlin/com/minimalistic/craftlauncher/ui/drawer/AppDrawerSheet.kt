package com.minimalistic.craftlauncher.ui.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.DrawerLayoutMode
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.ui.theme.LocalLauncherGlass
import com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor
import com.minimalistic.craftlauncher.util.AppIconLoader
import com.minimalistic.craftlauncher.util.LauncherUtils
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun AppDrawerSheet(
    apps: List<AppInfo>,
    pinnedPackages: List<String>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    preferences: LauncherPreferences,
    onAppClick: (AppInfo) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    focusSearchTrigger: Int = 0,
    isLoading: Boolean = false,
    dismissDirectionHint: Int = 0, // 0 = swipe down closes, -1 = left drawer, +1 = right drawer
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val glass = LocalLauncherGlass.current

    val filteredApps = remember(apps, searchQuery) {
        LauncherUtils.filterApps(apps, searchQuery)
    }
    val favoriteApps = remember(apps, pinnedPackages, searchQuery, preferences.showDrawerFavoriteApps) {
        if (searchQuery.isBlank() && preferences.showDrawerFavoriteApps) {
            LauncherUtils.resolvePinnedApps(apps, pinnedPackages)
        } else {
            emptyList()
        }
    }
    val recentApps = remember(apps, searchQuery, preferences.showDrawerRecentApps) {
        if (searchQuery.isBlank() && preferences.showDrawerRecentApps) {
            LauncherUtils.getRecentlyInstalledApps(apps, maxItems = 3)
        } else {
            emptyList()
        }
    }
    val sectionIndices = remember(filteredApps) {
        LauncherUtils.buildSectionIndices(filteredApps)
    }
    val alphabet = remember { ('A'..'Z').map { it.toString() } + "#" }

    val effectiveShowIcons = when (preferences.drawerLayoutMode) {
        DrawerLayoutMode.CLASSIC_TEXT_LIST -> preferences.showDrawerAppIcons
        DrawerLayoutMode.LIST_WITH_ICONS -> true
        DrawerLayoutMode.GRID_COLUMNS -> true
    }
    val isGridMode = preferences.drawerLayoutMode == DrawerLayoutMode.GRID_COLUMNS
    val gridColumns = preferences.gridColumns.coerceIn(
        LauncherPreferences.MIN_GRID_COLUMNS,
        LauncherPreferences.MAX_GRID_COLUMNS,
    )
    val iconSizeDp = preferences.drawerIconSizeDp.coerceIn(20, 56)

    var activeIndexLetter by remember { mutableStateOf<String?>(null) }
    var overscrollCloseAccumulator by remember { mutableFloatStateOf(0f) }
    val closeThresholdPx = remember(density) { with(density) { 60.dp.toPx() } }

    LaunchedEffect(preferences.autoFocusSearch, focusSearchTrigger) {
        if (preferences.autoFocusSearch || focusSearchTrigger > 0) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val pullToDismissConnection = remember(listState, closeThresholdPx, onDismiss) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val isAtTop = listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
                if (source == NestedScrollSource.UserInput && isAtTop && available.y > 0f) {
                    overscrollCloseAccumulator += available.y
                    if (overscrollCloseAccumulator >= closeThresholdPx * 1.35f) {
                        overscrollCloseAccumulator = 0f
                        onDismiss()
                    }
                } else if (available.y < 0f) {
                    overscrollCloseAccumulator = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val isAtTop = listState.firstVisibleItemIndex == 0 &&
                    listState.firstVisibleItemScrollOffset == 0
                if (isAtTop && (overscrollCloseAccumulator >= closeThresholdPx || available.y > 1250f)) {
                    overscrollCloseAccumulator = 0f
                    onDismiss()
                } else {
                    overscrollCloseAccumulator = 0f
                }
                return Velocity.Zero
            }
        }
    }

    val favoriteSectionOffset = if (favoriteApps.isNotEmpty()) 2 else 0
    val recentSectionOffset = if (recentApps.isNotEmpty()) {
        if (isGridMode) 3 else recentApps.size + 2
    } else {
        0
    }
    val mainListOffset = favoriteSectionOffset + recentSectionOffset

    val horizontalDismissModifier = if (dismissDirectionHint != 0) {
        Modifier.pointerInput(dismissDirectionHint, onDismiss) {
            var totalDx = 0f
            detectHorizontalDragGestures(
                onDragStart = { totalDx = 0f },
                onHorizontalDrag = { _, dragAmount -> totalDx += dragAmount },
                onDragEnd = {
                    val threshold = 64.dp.toPx()
                    if ((dismissDirectionHint < 0 && totalDx < -threshold) ||
                        (dismissDirectionHint > 0 && totalDx > threshold) ||
                        abs(totalDx) > 120.dp.toPx()
                    ) {
                        onDismiss()
                    }
                },
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(launcherBackdropColor(forOverlayDrawerOrScreen = true))
            .then(horizontalDismissModifier)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .nestedScroll(pullToDismissConnection),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top swipe handle to pull drawer down cleanly
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(onDismiss) {
                        var dy = 0f
                        detectVerticalDragGestures(
                            onDragStart = { dy = 0f },
                            onVerticalDrag = { _, dragAmount -> dy += dragAmount },
                            onDragEnd = { if (dy > 42.dp.toPx()) onDismiss() },
                        )
                    }
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                    modifier = Modifier
                        .width(42.dp)
                        .height(4.dp)
                        .clickable(onClick = onDismiss),
                ) {}
            }

            // Top Search Bar + Integrated Settings Gear Button cleanly aligned beside Search
            val searchContainer = when {
                glass.isFrostedGlass -> MaterialTheme.colorScheme.surfaceContainerLow.copy(
                    alpha = (0.44f + glass.glassBlurIntensity * 0.24f).coerceIn(0.42f, 0.72f),
                )
                glass.hasWallpaper -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.86f)
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            }
            val glassBorderColor = if (glass.isFrostedGlass) {
                MaterialTheme.colorScheme.onBackground.copy(alpha = 0.24f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = searchContainer,
                    border = BorderStroke(1.dp, glassBorderColor),
                    modifier = Modifier.weight(1f),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search apps…",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onBackground,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        filteredApps.firstOrNull()?.let(onAppClick)
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = "Clear search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onSearchQueryChange("") },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Icon(
                            painter = painterResource(R.drawable.ic_search),
                            contentDescription = "Search apps",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Settings Gear beside Search Bar (no bottom-right floating clutter)
                Surface(
                    shape = CircleShape,
                    color = searchContainer,
                    border = BorderStroke(1.dp, glassBorderColor),
                    modifier = Modifier.size(46.dp),
                ) {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = "Launcher settings",
                            tint = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                if (isLoading && apps.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Loading installed apps…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else if (filteredApps.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (searchQuery.isBlank()) "No launchable apps found." else "No apps matching \"$searchQuery\"",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    val rightContentPadding = if (isGridMode) 20.dp else 44.dp
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 20.dp,
                            end = rightContentPadding,
                            top = 10.dp,
                            bottom = 32.dp,
                        ),
                    ) {
                        // Optional Favorites Section at Top
                        if (favoriteApps.isNotEmpty()) {
                            item(key = "fav_header") {
                                Text(
                                    text = "FAVORITES",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                                )
                            }
                            item(key = "fav_row") {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        favoriteApps.take(4).forEach { fav ->
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = searchContainer,
                                                border = BorderStroke(0.9.dp, glassBorderColor),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .combinedClickable(
                                                        onClick = { onAppClick(fav) },
                                                        onLongClick = {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            onAppLongPress(fav)
                                                        },
                                                    ),
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                ) {
                                                    if (effectiveShowIcons) {
                                                        AppIconBox(
                                                            packageName = fav.packageName,
                                                            iconSizeDp = iconSizeDp.coerceAtMost(36),
                                                            monochromeMode = preferences.monochromeMode,
                                                        )
                                                        Spacer(modifier = Modifier.height(6.dp))
                                                    }
                                                    Text(
                                                        text = fav.label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = MaterialTheme.colorScheme.onBackground,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textAlign = TextAlign.Center,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        modifier = Modifier.padding(vertical = 12.dp),
                                    )
                                }
                            }
                        }

                        // Optional Recently Installed Section
                        if (recentApps.isNotEmpty()) {
                            item(key = "recent_header") {
                                Text(
                                    text = "RECENTLY INSTALLED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 6.dp),
                                )
                            }
                            if (isGridMode) {
                                item(key = "recent_grid") {
                                    DrawerGridRow(
                                        rowApps = recentApps,
                                        columns = gridColumns.coerceAtLeast(recentApps.size),
                                        pinnedPackages = pinnedPackages,
                                        iconSizeDp = iconSizeDp,
                                        monochromeMode = preferences.monochromeMode,
                                        fontScale = preferences.fontSizeScale.multiplier,
                                        onAppClick = onAppClick,
                                        onAppLongPress = { app ->
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onAppLongPress(app)
                                        },
                                    )
                                }
                            } else {
                                items(recentApps, key = { "recent_${it.packageName}" }) { recent ->
                                    DrawerAppRow(
                                        app = recent,
                                        isPinned = recent.packageName in pinnedPackages,
                                        showIcon = effectiveShowIcons,
                                        iconSizeDp = iconSizeDp,
                                        monochromeMode = preferences.monochromeMode,
                                        fontScale = preferences.fontSizeScale.multiplier,
                                        onClick = { onAppClick(recent) },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onAppLongPress(recent)
                                        },
                                    )
                                }
                            }
                            item(key = "recent_divider") {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                )
                            }
                        }

                        // Main Apps List OR Configurable Grid Columns (3 / 4 / 5)
                        if (isGridMode) {
                            val chunkedRows = filteredApps.chunked(gridColumns)
                            items(
                                items = chunkedRows,
                                key = { row -> row.joinToString("_") { it.packageName } },
                            ) { rowApps ->
                                DrawerGridRow(
                                    rowApps = rowApps,
                                    columns = gridColumns,
                                    pinnedPackages = pinnedPackages,
                                    iconSizeDp = iconSizeDp,
                                    monochromeMode = preferences.monochromeMode,
                                    fontScale = preferences.fontSizeScale.multiplier,
                                    onAppClick = onAppClick,
                                    onAppLongPress = { app ->
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAppLongPress(app)
                                    },
                                )
                            }
                        } else {
                            items(filteredApps, key = { it.packageName }) { app ->
                                DrawerAppRow(
                                    app = app,
                                    isPinned = app.packageName in pinnedPackages,
                                    showIcon = effectiveShowIcons,
                                    iconSizeDp = iconSizeDp,
                                    monochromeMode = preferences.monochromeMode,
                                    fontScale = preferences.fontSizeScale.multiplier,
                                    onClick = { onAppClick(app) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAppLongPress(app)
                                    },
                                )
                            }
                        }
                    }
                }

                // Right-edge A-Z fast scroll index bar (shown on Classic / List modes when search is empty)
                if (!isGridMode && searchQuery.isBlank() && filteredApps.isNotEmpty()) {
                    var scrubberHeightPx by remember { mutableIntStateOf(1) }
                    val jumpToY: (Float) -> Unit = { posY ->
                        val ratio = (posY / scrubberHeightPx.coerceAtLeast(1).toFloat()).coerceIn(0f, 0.9999f)
                        val letterIdx = (ratio * alphabet.size).toInt().coerceIn(0, alphabet.lastIndex)
                        val letter = alphabet[letterIdx]
                        if (activeIndexLetter != letter) {
                            activeIndexLetter = letter
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val targetAppIdx = sectionIndices[letter]
                            if (targetAppIdx != null) {
                                coroutineScope.launch {
                                    listState.scrollToItem(targetAppIdx + mainListOffset)
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(30.dp)
                            .padding(vertical = 14.dp)
                            .onSizeChanged { scrubberHeightPx = it.height }
                            .pointerInput(alphabet, sectionIndices, mainListOffset) {
                                detectTapGestures(
                                    onTap = { offset ->
                                        jumpToY(offset.y)
                                        activeIndexLetter = null
                                    },
                                )
                            }
                            .pointerInput(alphabet, sectionIndices, mainListOffset) {
                                detectVerticalDragGestures(
                                    onDragStart = { offset -> jumpToY(offset.y) },
                                    onVerticalDrag = { change, _ ->
                                        change.consume()
                                        jumpToY(change.position.y)
                                    },
                                    onDragEnd = { activeIndexLetter = null },
                                    onDragCancel = { activeIndexLetter = null },
                                )
                            },
                        verticalArrangement = Arrangement.SpaceEvenly,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        alphabet.forEach { letter ->
                            val hasApps = sectionIndices.containsKey(letter)
                            val isActive = activeIndexLetter == letter
                            Text(
                                text = letter,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = when {
                                    isActive -> MaterialTheme.colorScheme.onBackground
                                    hasApps -> MaterialTheme.colorScheme.onSurfaceVariant
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                },
                            )
                        }
                    }
                }

                // Floating active fast-scroll indicator pill
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeIndexLetter != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 48.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(52.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = activeIndexLetter.orEmpty(),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppIconBox(
    packageName: String,
    iconSizeDp: Int,
    monochromeMode: Boolean,
) {
    val context = LocalContext.current
    val monoFilter = remember(monochromeMode) {
        if (monochromeMode) {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
        } else {
            null
        }
    }
    val iconBitmap by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = packageName,
    ) {
        value = AppIconLoader.loadIcon(context, packageName)
    }

    Box(
        modifier = Modifier
            .size(iconSizeDp.dp)
            .clip(RoundedCornerShape((iconSizeDp * 0.24f).dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = iconBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = monoFilter,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerGridRow(
    rowApps: List<AppInfo>,
    columns: Int,
    pinnedPackages: List<String>,
    iconSizeDp: Int,
    monochromeMode: Boolean,
    fontScale: Float,
    onAppClick: (AppInfo) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (col in 0 until columns) {
            val app = rowApps.getOrNull(col)
            if (app != null) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .combinedClickable(
                            onClick = { onAppClick(app) },
                            onLongClick = { onAppLongPress(app) },
                        )
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AppIconBox(
                        packageName = app.packageName,
                        iconSizeDp = iconSizeDp,
                        monochromeMode = monochromeMode,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    val pinnedSuffix = if (app.packageName in pinnedPackages) " ·" else ""
                    Text(
                        text = "${app.label}$pinnedSuffix",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = (12f * fontScale).sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppRow(
    app: AppInfo,
    isPinned: Boolean,
    showIcon: Boolean,
    iconSizeDp: Int,
    monochromeMode: Boolean,
    fontScale: Float,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showIcon) {
            AppIconBox(
                packageName = app.packageName,
                iconSizeDp = iconSizeDp.coerceIn(22, 46),
                monochromeMode = monochromeMode,
            )
            Spacer(modifier = Modifier.width(12.dp))
        }

        Text(
            text = app.label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = (19f * fontScale).sp,
                fontWeight = FontWeight.Normal,
            ),
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )

        if (isPinned) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                painter = painterResource(R.drawable.ic_pin),
                contentDescription = "Pinned",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
        }
    }
}
