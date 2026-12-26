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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.ui.theme.LocalLauncherGlass
import com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor
import com.minimalistic.craftlauncher.util.AppIconLoader
import com.minimalistic.craftlauncher.util.LauncherUtils
import kotlinx.coroutines.launch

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
    val recentApps = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) LauncherUtils.getRecentlyInstalledApps(apps, maxItems = 3)
        else emptyList()
    }
    val sectionIndices = remember(filteredApps) {
        LauncherUtils.buildSectionIndices(filteredApps)
    }
    val alphabet = remember { ('A'..'Z').map { it.toString() } + "#" }

    var activeIndexLetter by remember { mutableStateOf<String?>(null) }
    var overscrollCloseAccumulator by remember { mutableFloatStateOf(0f) }
    val closeThresholdPx = remember(density) { with(density) { 64.dp.toPx() } }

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
                    if (overscrollCloseAccumulator >= closeThresholdPx * 1.4f) {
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
                if (isAtTop && (overscrollCloseAccumulator >= closeThresholdPx || available.y > 1400f)) {
                    overscrollCloseAccumulator = 0f
                    onDismiss()
                } else {
                    overscrollCloseAccumulator = 0f
                }
                return Velocity.Zero
            }
        }
    }

    // Offset for items above main alphabetical list: recent header (1) + recent items (N) + divider (1)
    val recentSectionOffset = if (recentApps.isNotEmpty()) recentApps.size + 2 else 0

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(launcherBackdropColor(forOverlayDrawerOrScreen = true))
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
                            onVerticalDrag = { _, dragAmount ->
                                dy += dragAmount
                            },
                            onDragEnd = {
                                if (dy > 42.dp.toPx()) onDismiss()
                            },
                        )
                    }
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clickable(onClick = onDismiss),
                ) {}
            }

            // Search bar with magnifying glass icon on the right
            val searchContainer = when {
                glass.isFrostedGlass -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.52f)
                glass.hasWallpaper -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.86f)
                else -> MaterialTheme.colorScheme.surfaceContainerLow
            }
            Surface(
                shape = CircleShape,
                color = searchContainer,
                border = BorderStroke(
                    1.dp,
                    if (glass.isFrostedGlass) Color.White.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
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
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 24.dp,
                            end = 44.dp,
                            top = 10.dp,
                            bottom = 84.dp,
                        ),
                    ) {
                        if (recentApps.isNotEmpty()) {
                            item(key = "recent_header") {
                                Text(
                                    text = "RECENTLY INSTALLED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
                                )
                            }
                            items(recentApps, key = { "recent_${it.packageName}" }) { recent ->
                                DrawerAppRow(
                                    app = recent,
                                    isPinned = recent.packageName in pinnedPackages,
                                    showIcon = preferences.showDrawerAppIcons,
                                    monochromeMode = preferences.monochromeMode,
                                    fontScale = preferences.fontSizeScale.multiplier,
                                    onClick = { onAppClick(recent) },
                                    onLongClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onAppLongPress(recent)
                                    },
                                )
                            }
                            item(key = "recent_divider") {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                )
                            }
                        }

                        items(filteredApps, key = { it.packageName }) { app ->
                            DrawerAppRow(
                                app = app,
                                isPinned = app.packageName in pinnedPackages,
                                showIcon = preferences.showDrawerAppIcons,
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

                // Right-edge A-Z fast scroll index bar (shown when search is empty)
                if (searchQuery.isBlank() && filteredApps.isNotEmpty()) {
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
                                    listState.scrollToItem(targetAppIdx + recentSectionOffset)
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
                            .pointerInput(alphabet, sectionIndices, recentSectionOffset) {
                                detectTapGestures(
                                    onTap = { offset ->
                                        jumpToY(offset.y)
                                        activeIndexLetter = null
                                    },
                                )
                            }
                            .pointerInput(alphabet, sectionIndices, recentSectionOffset) {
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

        // Bottom-right Settings gear button
        Surface(
            shape = CircleShape,
            color = if (glass.isFrostedGlass) {
                MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
                1.dp,
                if (glass.isFrostedGlass) Color.White.copy(alpha = 0.28f) else MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 36.dp, bottom = 20.dp),
        ) {
            IconButton(onClick = onOpenSettings) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = "Launcher settings",
                    tint = MaterialTheme.colorScheme.onBackground,
                )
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
    monochromeMode: Boolean,
    fontScale: Float,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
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
        key1 = app.packageName,
        key2 = showIcon,
    ) {
        value = if (showIcon) {
            AppIconLoader.loadIcon(context, app.packageName)
        } else {
            null
        }
    }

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
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(7.dp))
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
