package com.minimalistic.craftlauncher.ui.drawer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.util.LauncherUtils
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun AppDrawerSheet(
    apps: List<AppInfo>,
    recentlyInstalledApps: List<AppInfo>,
    pinnedPackageSet: Set<String>,
    preferences: LauncherPreferences,
    searchQuery: String,
    openWithKeyboard: Boolean,
    isDrawerFullyOpen: Boolean,
    isLoading: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onAppClick: (AppInfo) -> Unit,
    onAppLongPress: (AppInfo) -> Unit,
    onLaunchTopMatch: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val searchFocusRequester = remember { FocusRequester() }
    var activeLetterBubble by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isDrawerFullyOpen, openWithKeyboard) {
        if (isDrawerFullyOpen && openWithKeyboard) {
            runCatching { searchFocusRequester.requestFocus() }
        } else if (!isDrawerFullyOpen) {
            focusManager.clearFocus(force = true)
            activeLetterBubble = null
        }
    }

    val showRecentSection = searchQuery.isBlank() && recentlyInstalledApps.isNotEmpty()
    // Offset index into LazyColumn so A-Z scroll lands on the alphabetical app row
    val alphaOffset = if (showRecentSection) recentlyInstalledApps.size + 2 else 0
    val sectionIndices = remember(apps, alphaOffset) {
        LauncherUtils.buildSectionIndices(apps).mapValues { (_, idx) -> idx + alphaOffset }
    }

    var pullDownAccumulated by remember { mutableFloatStateOf(0f) }
    val nestedScrollConnection = remember {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (available.y < 0f) {
                    pullDownAccumulated = 0f
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }

            override fun onPostScroll(
                consumed: androidx.compose.ui.geometry.Offset,
                available: androidx.compose.ui.geometry.Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource,
            ): androidx.compose.ui.geometry.Offset {
                if (available.y > 0f && !listState.canScrollBackward) {
                    pullDownAccumulated += available.y
                    if (pullDownAccumulated > 140f) {
                        pullDownAccumulated = 0f
                        focusManager.clearFocus()
                        onCloseDrawer()
                    }
                } else {
                    pullDownAccumulated = 0f
                }
                return androidx.compose.ui.geometry.Offset.Zero
            }
        }
    }

    var headerDy by remember { mutableFloatStateOf(0f) }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(nestedScrollConnection),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top Search Bar (magnifying glass icon on the right); drag down closes drawer
                DrawerSearchBar(
                    query = searchQuery,
                    focusRequester = searchFocusRequester,
                    onQueryChange = onSearchQueryChange,
                    onClear = onClearSearch,
                    onSubmit = {
                        focusManager.clearFocus()
                        onLaunchTopMatch()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { headerDy = 0f },
                                onVerticalDrag = { _, dragAmount -> headerDy += dragAmount },
                                onDragEnd = {
                                    if (headerDy > 90f) {
                                        focusManager.clearFocus()
                                        onCloseDrawer()
                                    }
                                },
                            )
                        }
                        .padding(horizontal = 20.dp)
                        .padding(top = 14.dp, bottom = 10.dp),
                )

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        isLoading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.onBackground)
                            }
                        }

                        apps.isEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 32.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = if (searchQuery.isBlank()) {
                                        "No apps to display"
                                    } else {
                                        "No apps matching \"$searchQuery\""
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                )
                                if (searchQuery.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Surface(
                                        onClick = onClearSearch,
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.background,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    ) {
                                        Text(
                                            text = "CLEAR SEARCH",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp),
                                        )
                                    }
                                }
                            }
                        }

                        else -> {
                            val showAlphabetRail = searchQuery.isBlank() && sectionIndices.size >= 3
                            LazyColumn(
                                state = listState,
                                contentPadding = PaddingValues(
                                    start = 24.dp,
                                    end = if (showAlphabetRail) 46.dp else 24.dp,
                                    top = 4.dp,
                                    bottom = 76.dp,
                                ),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                if (showRecentSection) {
                                    item(key = "recent_header") {
                                        Text(
                                            text = stringResource(R.string.recently_installed),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 6.dp, bottom = 6.dp),
                                        )
                                    }

                                    items(
                                        items = recentlyInstalledApps,
                                        key = { "recent_${it.packageName}" },
                                    ) { app ->
                                        TextAppRow(
                                            app = app,
                                            isPinned = app.packageName in pinnedPackageSet,
                                            isBlocked = LauncherUtils.evaluateActiveBlock(
                                                app.packageName,
                                                app.label,
                                                preferences,
                                            ) != null,
                                            onClick = {
                                                focusManager.clearFocus()
                                                onAppClick(app)
                                            },
                                            onLongClick = {
                                                focusManager.clearFocus()
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onAppLongPress(app)
                                            },
                                        )
                                    }

                                    item(key = "recent_divider") {
                                        HorizontalDivider(
                                            thickness = 0.75.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                            modifier = Modifier.padding(vertical = 10.dp),
                                        )
                                    }
                                }

                                items(
                                    items = apps,
                                    key = { "${it.packageName}/${it.activityName}" },
                                ) { app ->
                                    val isBlocked = LauncherUtils.evaluateActiveBlock(
                                        app.packageName,
                                        app.label,
                                        preferences,
                                    ) != null
                                    TextAppRow(
                                        app = app,
                                        isPinned = app.packageName in pinnedPackageSet,
                                        isBlocked = isBlocked,
                                        onClick = {
                                            focusManager.clearFocus()
                                            onAppClick(app)
                                        },
                                        onLongClick = {
                                            focusManager.clearFocus()
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onAppLongPress(app)
                                        },
                                    )
                                }
                            }

                            if (showAlphabetRail) {
                                AlphabetIndexRail(
                                    letters = sectionIndices.keys.toList(),
                                    activeLetter = activeLetterBubble,
                                    onSelectLetter = { letter ->
                                        activeLetterBubble = letter
                                        val targetIndex = sectionIndices[letter] ?: return@AlphabetIndexRail
                                        coroutineScope.launch {
                                            listState.scrollToItem(targetIndex)
                                        }
                                    },
                                    onRelease = { activeLetterBubble = null },
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .padding(end = 6.dp, bottom = 52.dp),
                                )
                            }

                            androidx.compose.animation.AnimatedVisibility(
                                visible = activeLetterBubble != null,
                                enter = fadeIn(),
                                exit = fadeOut(),
                                modifier = Modifier.align(Alignment.Center),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.background,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.size(64.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = activeLetterBubble.orEmpty(),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onBackground,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom-Right Settings Gear Icon
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.background.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 20.dp, bottom = 16.dp),
            ) {
                IconButton(
                    onClick = {
                        focusManager.clearFocus()
                        onOpenSettings()
                    },
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_settings),
                        contentDescription = stringResource(R.string.settings_title),
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerSearchBar(
    query: String,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.search_apps_hint),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onBackground,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.onBackground),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }

            if (query.isNotEmpty()) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = "Clear search",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onClear),
                )
                Spacer(modifier = Modifier.width(10.dp))
            }

            // Magnifying glass icon on the right
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = "Search",
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(20.dp),
            )
        }
        HorizontalDivider(
            thickness = 1.dp,
            color = if (query.isNotEmpty()) {
                MaterialTheme.colorScheme.onBackground
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TextAppRow(
    app: AppInfo,
    isPinned: Boolean,
    isBlocked: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
            )
            .padding(vertical = 11.dp, horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = app.label,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = if (isPinned) FontWeight.SemiBold else FontWeight.Normal,
            ),
            color = if (isBlocked) {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.onBackground
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (isBlocked) {
            Text(
                text = "BLOCKED",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else if (isPinned) {
            Text(
                text = "•",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AlphabetIndexRail(
    letters: List<String>,
    activeLetter: String?,
    onSelectLetter: (String) -> Unit,
    onRelease: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var railHeightPx by remember { mutableIntStateOf(1) }

    Column(
        modifier = modifier
            .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
            .pointerInput(letters) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        val idx = ((offset.y / railHeightPx) * letters.size)
                            .roundToInt()
                            .coerceIn(0, letters.lastIndex)
                        onSelectLetter(letters[idx])
                    },
                    onVerticalDrag = { change, _ ->
                        val idx = ((change.position.y / railHeightPx) * letters.size)
                            .toInt()
                            .coerceIn(0, letters.lastIndex)
                        onSelectLetter(letters[idx])
                    },
                    onDragEnd = onRelease,
                    onDragCancel = onRelease,
                )
            }
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        letters.forEach { letter ->
            val isSelected = letter == activeLetter
            Text(
                text = letter,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                ),
                color = if (isSelected) {
                    MaterialTheme.colorScheme.onBackground
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        onSelectLetter(letter)
                        onRelease()
                    }
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    }
}
