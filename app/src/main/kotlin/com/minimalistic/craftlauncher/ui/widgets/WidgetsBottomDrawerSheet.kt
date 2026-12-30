package com.minimalistic.craftlauncher.ui.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.AppShortcutInfo
import com.minimalistic.craftlauncher.data.model.BuiltInWidgetType
import com.minimalistic.craftlauncher.data.model.DeviceContactMatch
import com.minimalistic.craftlauncher.data.model.DeviceFileMatch
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.SearchBarMode
import com.minimalistic.craftlauncher.data.model.UsageAnalyticsSummary
import com.minimalistic.craftlauncher.data.model.WidgetSize
import com.minimalistic.craftlauncher.ui.components.LauncherSearchBarRow
import com.minimalistic.craftlauncher.ui.components.MinimalSectionCard
import com.minimalistic.craftlauncher.ui.components.OutlinedPillButton
import com.minimalistic.craftlauncher.ui.components.UnifiedSearchExtrasSection
import com.minimalistic.craftlauncher.ui.theme.launcherBackdropColor
import com.minimalistic.craftlauncher.util.AppWidgetHostManager
import kotlin.math.abs

/**
 * Swipe-Up Widgets & Search Drawer opening cleanly from bottom to top:
 * - Top section: Search Bar (apps, contacts, files, shortcuts, web search, Ask Gemini) + Settings icon beside it
 * - Bottom section: User's pinned built-in & Android AppWidgets with auto-hide resize borders
 */
@Composable
fun WidgetsBottomDrawerSheet(
    preferences: LauncherPreferences,
    searchQuery: String,
    filteredApps: List<AppInfo>,
    contactResults: List<DeviceContactMatch>,
    fileResults: List<DeviceFileMatch>,
    shortcutResults: List<AppShortcutInfo>,
    hasContactsPermission: Boolean,
    hasFilesPermission: Boolean,
    hasAllFilesAccess: Boolean = hasFilesPermission,
    usageSummary: UsageAnalyticsSummary,
    widgetHostManager: AppWidgetHostManager,
    batteryPercent: Int,
    autoFocusSearch: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onVoiceSearchClick: () -> Unit,
    onAskGeminiClick: (String?) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchShortcut: (AppShortcutInfo) -> Unit,
    onOpenContact: (DeviceContactMatch) -> Unit,
    onOpenFile: (DeviceFileMatch) -> Unit,
    onWebSearch: (String) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestFilesPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAllApps: () -> Unit,
    onOpenWidgetsManager: () -> Unit,
    onOpenHabits: () -> Unit,
    onOpenBlockNow: () -> Unit,
    onTogglePrimaryHabitToday: () -> Unit,
    onBuiltInWidgetDimensionsChange: (BuiltInWidgetType, Float, Int) -> Unit,
    onHostedWidgetDimensionsChange: (Int, Float, Int) -> Unit,
    onClose: () -> Unit,
    openOrigin: Int = 0,
    modifier: Modifier = Modifier,
) {
    val searchFocusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    var editingWidgetKey by remember { mutableStateOf<String?>(null) }
    val closeSwipeThresholdPx = with(density) { 44.dp.toPx() }

    LaunchedEffect(autoFocusSearch) {
        if (autoFocusSearch && preferences.searchBarMode == SearchBarMode.UNIFIED_SEARCH) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val effectiveSearchMode = if (preferences.searchBarMode == SearchBarMode.OFF) {
        SearchBarMode.UNIFIED_SEARCH
    } else {
        preferences.searchBarMode
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(launcherBackdropColor())
            .pointerInput(openOrigin, closeSwipeThresholdPx, editingWidgetKey) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    if (editingWidgetKey != null) return@awaitEachGesture
                    val pointerId = down.id
                    val startPos = down.position
                    val wasAtTopAtDown = !listState.canScrollBackward
                    val wasAtBottomAtDown = !listState.canScrollForward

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
            .pointerInput(Unit) {
                detectTapGestures(onTap = { editingWidgetKey = null })
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        // Handle bar & header actions
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outlineVariant)
                    .padding(horizontal = 20.dp, vertical = 2.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "SEARCH & WIDGETS",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = onOpenAllApps,
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "ALL APPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                Surface(
                    onClick = onClose,
                    shape = CircleShape,
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = "CLOSE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }

        // Unified Search Bar + dynamic Settings Gear beside it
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
            focusRequester = searchFocusRequester,
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (searchQuery.isNotBlank()) {
                item(key = "unified_search_hits") {
                    MinimalSectionCard {
                        Text(
                            text = "APPS (${filteredApps.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (filteredApps.isEmpty()) {
                            Text(
                                text = "No matching apps",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            filteredApps.take(6).forEach { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onLaunchApp(app) }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "OPEN →",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        UnifiedSearchExtrasSection(
                            query = searchQuery,
                            searchEngine = preferences.searchEngine,
                            shortcuts = shortcutResults,
                            contacts = contactResults,
                            files = fileResults,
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

            // Bottom Widgets Area
            item(key = "widgets_area_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (editingWidgetKey != null) "RESIZE MODE (DRAG HANDLE)" else "YOUR WIDGETS",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (editingWidgetKey != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "ADD / MANAGE",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onOpenWidgetsManager)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            val hasAnyWidget = preferences.enabledBuiltInWidgets.isNotEmpty() || preferences.hostedWidgets.isNotEmpty()
            if (!hasAnyWidget) {
                item(key = "empty_widgets_prompt") {
                    MinimalSectionCard {
                        Text(
                            text = "Clean widget shelf",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add Goal Dot Matrix, Battery & Day, Screen Usage, or any installed Android widget here to keep your Home screen calm.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedPillButton(
                            text = "ADD WIDGETS",
                            iconRes = R.drawable.ic_plus,
                            onClick = onOpenWidgetsManager,
                        )
                    }
                }
            } else {
                preferences.enabledBuiltInWidgets.forEach { type ->
                    item(key = "drawer_builtin_${type.name}") {
                        val key = "drawer_builtin_${type.name}"
                        val isEditing = editingWidgetKey == key
                        val defHeight = (preferences.builtInWidgetSizes[type] ?: WidgetSize.MEDIUM).heightDp
                        CraftBuiltInWidgetCard(
                            type = type,
                            preferences = preferences,
                            usageSummary = usageSummary,
                            batteryPercent = batteryPercent,
                            size = preferences.builtInWidgetSizes[type] ?: WidgetSize.MEDIUM,
                            widthPercent = preferences.builtInWidgetWidths[type] ?: 1.0f,
                            customHeightDp = preferences.builtInWidgetHeights[type] ?: defHeight,
                            showDragResizeHandle = isEditing,
                            onDimensionsDragCommit = { w, h ->
                                editingWidgetKey = null
                                onBuiltInWidgetDimensionsChange(type, w, h)
                            },
                            onLongPressResize = { editingWidgetKey = key },
                            onTogglePrimaryHabitToday = onTogglePrimaryHabitToday,
                            onOpenHabits = onOpenHabits,
                            onOpenBlockNow = onOpenBlockNow,
                        )
                    }
                }
                preferences.hostedWidgets.forEach { hosted ->
                    item(key = "drawer_hosted_${hosted.appWidgetId}") {
                        val key = "drawer_hosted_${hosted.appWidgetId}"
                        val isEditing = editingWidgetKey == key
                        HostedAndroidWidgetCard(
                            record = hosted,
                            widgetHostManager = widgetHostManager,
                            monochromeMode = preferences.monochromeMode,
                            showDragResizeHandle = isEditing,
                            onDimensionsChange = { w, h ->
                                editingWidgetKey = null
                                onHostedWidgetDimensionsChange(hosted.appWidgetId, w, h)
                            },
                            onLongPressResize = { editingWidgetKey = key },
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }
}
