package com.minimalistic.craftlauncher.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.AppInfo
import com.minimalistic.craftlauncher.data.model.CameraRingVisibility
import com.minimalistic.craftlauncher.data.model.ClockRingShape
import com.minimalistic.craftlauncher.data.model.ClockStyle
import com.minimalistic.craftlauncher.data.model.ClockWeightOption
import com.minimalistic.craftlauncher.data.model.DrawerLayoutMode
import com.minimalistic.craftlauncher.data.model.DrawerSearchPlacement
import com.minimalistic.craftlauncher.data.model.FavoritesDisplayMode
import com.minimalistic.craftlauncher.data.model.HomeSearchPlacement
import com.minimalistic.craftlauncher.data.model.IconPackMode
import com.minimalistic.craftlauncher.data.model.LauncherPreferences
import com.minimalistic.craftlauncher.data.model.SearchBarMode
import com.minimalistic.craftlauncher.ui.theme.LauncherWallpaperLayer
import com.minimalistic.craftlauncher.ui.theme.resolveLauncherFontFamily
import com.minimalistic.craftlauncher.util.LauncherUtils
import java.time.LocalDateTime

/**
 * Interactive A-to-Z Settings Live Preview card pinned at top of Settings:
 * reflects clock style/weight/font/position/hide, universal charging line/ring,
 * wallpaper dim, frosted glass, punch-hole X/Y/scale, search mode/placement,
 * icon pack (System / Outline / Force Outline), separate Home/Drawer font sizes,
 * status/nav bar hiding, favorites display, and dual alphabet rail in real time.
 */
@Composable
fun SettingsLivePreviewCard(
    preferences: LauncherPreferences,
    pinnedApps: List<AppInfo>,
    customWallpaperBitmap: ImageBitmap?,
    batteryPercent: Int,
    systemIs24Hour: Boolean,
    modifier: Modifier = Modifier,
) {
    var previewTab by remember { mutableIntStateOf(0) } // 0 = Home, 1 = Drawer
    val now = remember { LocalDateTime.now() }
    val clock = remember(preferences.clockFormat, systemIs24Hour, preferences.dateFormat) {
        LauncherUtils.formatClock(
            now = now,
            clockFormat = preferences.clockFormat,
            systemIs24Hour = systemIs24Hour,
            dateFormat = preferences.dateFormat,
        )
    }

    val homeScale = preferences.homeFontSizeMultiplier.coerceIn(0.8f, 1.35f)
    val drawerScale = preferences.drawerFontSizeMultiplier.coerceIn(0.8f, 1.35f)
    val clockFamily = resolveLauncherFontFamily(preferences.clockFontFamily ?: preferences.fontFamily)
    val clockWeight = when (preferences.clockWeight) {
        ClockWeightOption.LIGHT -> FontWeight.Light
        ClockWeightOption.NORMAL -> FontWeight.Normal
        ClockWeightOption.BOLD -> FontWeight.Bold
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "LIVE A-TO-Z PREVIEW",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Changes update live as you customize",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0 to "Home", 1 to "Drawer").forEach { (idx, label) ->
                    val active = previewTab == idx
                    Surface(
                        onClick = { previewTab = idx },
                        shape = CircleShape,
                        color = if (active) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier
                .fillMaxWidth()
                .height(254.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Live Wallpaper + Dimming + Glass
                LauncherWallpaperLayer(
                    preferences = preferences,
                    customWallpaperBitmap = customWallpaperBitmap,
                    applyOverlayBlur = previewTab == 1,
                    modifier = Modifier.fillMaxSize(),
                )

                val fg = MaterialTheme.colorScheme.onBackground
                val sub = MaterialTheme.colorScheme.onSurfaceVariant
                val accent = MaterialTheme.colorScheme.primary

                if (previewTab == 0) {
                    // MINI HOME PREVIEW
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            // Top status + Punch hole indicator
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (preferences.hideStatusBarOnHome) "Status hidden" else clock.timeText,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = sub.copy(alpha = if (preferences.hideStatusBarOnHome) 0.45f else 0.85f),
                                )
                                if (preferences.cameraRingVisibility != CameraRingVisibility.HIDDEN) {
                                    val holeSize = (13f * preferences.cameraRingScale.coerceIn(0.65f, 1.85f)).dp
                                    Box(
                                        modifier = Modifier
                                            .offset(
                                                x = (preferences.cameraRingOffsetX * 0.35f).dp,
                                                y = (preferences.cameraRingOffsetY * 0.35f).dp,
                                            )
                                            .size(holeSize),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawCircle(
                                                color = accent,
                                                style = Stroke(width = 1.6.dp.toPx()),
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.width(12.dp))
                                }
                                Text(
                                    text = "$batteryPercent%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = sub,
                                )
                            }

                            // Mini Movable Clock
                            val offsetX = (preferences.clockOffsetXFraction * 90f).dp
                            val offsetY = (preferences.clockOffsetYFraction * 54f).dp
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .offset(x = offsetX, y = offsetY),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                if (!preferences.clockHidden) {
                                    when (preferences.clockStyle) {
                                        ClockStyle.OUTLINE_BOLD -> {
                                            Text(
                                                text = clock.timeText,
                                                style = TextStyle(
                                                    fontFamily = clockFamily,
                                                    fontWeight = clockWeight,
                                                    fontSize = (28f * homeScale).sp,
                                                    drawStyle = Stroke(width = 2.1f, join = StrokeJoin.Round, cap = StrokeCap.Round),
                                                ),
                                                color = fg,
                                            )
                                        }
                                        ClockStyle.MINIMAL_RING, ClockStyle.ORBITAL_CHRONO -> {
                                            Box(
                                                modifier = Modifier
                                                    .width(if (preferences.clockRingShape == ClockRingShape.CIRCLE) 72.dp else 108.dp)
                                                    .height(if (preferences.clockRingShape == ClockRingShape.CIRCLE) 72.dp else 44.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    drawRoundRect(
                                                        color = accent,
                                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(99f, 99f),
                                                        style = Stroke(width = 1.8.dp.toPx()),
                                                    )
                                                }
                                                Text(
                                                    text = clock.timeText,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = clockFamily,
                                                        fontWeight = clockWeight,
                                                        fontSize = (18f * homeScale).sp,
                                                    ),
                                                    color = fg,
                                                )
                                            }
                                        }
                                        else -> {
                                            Text(
                                                text = clock.timeText,
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    fontFamily = clockFamily,
                                                    fontWeight = clockWeight,
                                                    fontSize = (24f * homeScale).sp,
                                                ),
                                                color = fg,
                                            )
                                        }
                                    }
                                    if (clock.dateText.isNotEmpty()) {
                                        Text(
                                            text = clock.dateText,
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = clockFamily, fontSize = (9.5f * homeScale).sp),
                                            color = sub,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                // Universal Charging Preview bar on EVERY clock style
                                if (preferences.showChargingAnimation) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 3.dp)
                                            .width(78.dp)
                                            .height(2.5.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.85f)),
                                    )
                                }
                            }

                            // Mini Search Below Clock
                            if (preferences.searchBarMode != SearchBarMode.OFF &&
                                preferences.homeSearchPlacement == HomeSearchPlacement.BELOW_CLOCK
                            ) {
                                MiniSearchBarStrip(
                                    mode = preferences.searchBarMode,
                                    engineLabel = preferences.searchEngine.label,
                                )
                            }

                            // Mini Favorites (Free X/Y Positionable)
                            if (preferences.showHomeFavorites) {
                                val sampleNames = if (pinnedApps.isNotEmpty()) {
                                    pinnedApps.take(3).map { it.label }
                                } else {
                                    listOf("Phone", "Messages", "Notes")
                                }
                                val favOffsetX = (preferences.favoritesOffsetXFraction.coerceIn(-0.15f, 0.65f) * 86f).dp
                                val favOffsetY = (preferences.favoritesOffsetYFraction.coerceIn(-0.20f, 0.60f) * 72f).dp
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .offset(x = favOffsetX, y = favOffsetY),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    sampleNames.forEach { label ->
                                        val isOutline = preferences.favoritesDisplayMode == FavoritesDisplayMode.ICON_AND_TEXT ||
                                            preferences.iconPackMode != IconPackMode.SYSTEM_DEFAULT ||
                                            preferences.forceOutlineIcons
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.Transparent,
                                            border = if (preferences.favoritesDisplayMode == FavoritesDisplayMode.PILL_CHIPS) {
                                                BorderStroke(0.8.dp, sub.copy(alpha = 0.5f))
                                            } else {
                                                null
                                            },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                if (isOutline) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(8.dp)
                                                            .clip(RoundedCornerShape(2.dp))
                                                            .background(Color.Transparent),
                                                    ) {
                                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                                            drawCircle(color = fg, style = Stroke(width = 1.dp.toPx()))
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontSize = (11f * homeScale).sp),
                                                    color = fg,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Bottom Row + optional bottom search + Nav bar indicator
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (preferences.phoneShortcutPackage != LauncherPreferences.SHORTCUT_DISABLED) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_phone),
                                            contentDescription = null,
                                            tint = fg,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.size(13.dp))
                                    }
                                    if (preferences.searchBarMode != SearchBarMode.OFF &&
                                        preferences.homeSearchPlacement == HomeSearchPlacement.BOTTOM_REPLACE_APPS
                                    ) {
                                        Box(modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                                            MiniSearchBarStrip(
                                                mode = preferences.searchBarMode,
                                                engineLabel = preferences.searchEngine.label,
                                            )
                                        }
                                    } else if (preferences.quickButtonAction != com.minimalistic.craftlauncher.data.model.QuickButtonAction.NONE) {
                                        Text(
                                            text = preferences.quickButtonAction.label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = sub,
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    if (preferences.cameraShortcutPackage != LauncherPreferences.SHORTCUT_DISABLED) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_camera),
                                            contentDescription = null,
                                            tint = fg,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    } else {
                                        Spacer(modifier = Modifier.size(13.dp))
                                    }
                                }
                                if (!preferences.hideNavBarOnHome) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.CenterHorizontally)
                                            .width(46.dp)
                                            .height(2.5.dp)
                                            .clip(CircleShape)
                                            .background(sub.copy(alpha = 0.55f)),
                                    )
                                }
                            }
                        }

                        // Optional Home Alphabet Rail preview
                        if (preferences.showAlphabetBarOnHome) {
                            MiniAlphabetStrip(
                                positionFraction = preferences.alphabetBarPosition,
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 3.dp),
                            )
                            if (preferences.alphabetRailBothSides) {
                                MiniAlphabetStrip(
                                    positionFraction = preferences.alphabetBarPosition,
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(start = 3.dp),
                                )
                            }
                        }
                    }
                } else {
                    // MINI DRAWER PREVIEW
                    Box(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = preferences.drawerLayoutMode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                )
                                Text(
                                    text = if (preferences.forceOutlineIcons) {
                                        "Force Outline"
                                    } else {
                                        preferences.iconPackMode.label
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = sub,
                                )
                            }

                            if (preferences.drawerSearchPlacement == DrawerSearchPlacement.TOP &&
                                preferences.searchBarMode != SearchBarMode.OFF
                            ) {
                                MiniSearchBarStrip(
                                    mode = preferences.searchBarMode,
                                    engineLabel = preferences.searchEngine.label,
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                if (preferences.drawerLayoutMode == DrawerLayoutMode.OPEN_AZ_SECTIONS) {
                                    Text(
                                        text = "A",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = accent,
                                    )
                                }
                                listOf("Alarm", "Browser", "Calendar", "Notes").forEach { name ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        val showIcon = preferences.showDrawerAppIcons ||
                                            preferences.drawerLayoutMode != DrawerLayoutMode.CLASSIC_TEXT_LIST ||
                                            preferences.forceOutlineIcons
                                        if (showIcon) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(RoundedCornerShape(4.dp)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val col = if (preferences.iconPackMode == IconPackMode.SYSTEM_DEFAULT && !preferences.forceOutlineIcons) {
                                                        accent
                                                    } else {
                                                        fg
                                                    }
                                                    drawRoundRect(
                                                        color = col,
                                                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f),
                                                        style = Stroke(width = 1.4.dp.toPx()),
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = (12.5f * drawerScale).sp),
                                            color = fg,
                                        )
                                    }
                                }
                            }

                            if (preferences.drawerSearchPlacement == DrawerSearchPlacement.BOTTOM &&
                                preferences.searchBarMode != SearchBarMode.OFF
                            ) {
                                MiniSearchBarStrip(
                                    mode = preferences.searchBarMode,
                                    engineLabel = preferences.searchEngine.label,
                                )
                            } else {
                                Spacer(modifier = Modifier.height(6.dp))
                            }
                        }

                        MiniAlphabetStrip(
                            positionFraction = preferences.alphabetBarPosition,
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 3.dp),
                        )
                        if (preferences.alphabetRailBothSides) {
                            MiniAlphabetStrip(
                                positionFraction = preferences.alphabetBarPosition,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(start = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniSearchBarStrip(
    mode: SearchBarMode,
    engineLabel: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (mode == SearchBarMode.ASK_GEMINI) "Ask Gemini…" else "Search ($engineLabel)…",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    painter = painterResource(if (mode == SearchBarMode.ASK_GEMINI) R.drawable.ic_sparkle else R.drawable.ic_mic),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(10.dp),
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.72f),
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.size(20.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

@Composable
private fun MiniAlphabetStrip(
    positionFraction: Float,
    modifier: Modifier = Modifier,
) {
    val biasDp = ((positionFraction.coerceIn(0f, 1f) - 0.5f) * 32f).dp
    Column(
        modifier = modifier
            .offset(y = biasDp)
            .fillMaxHeight(0.62f),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        listOf("A", "G", "M", "S", "Z").forEach { l ->
            Text(
                text = l,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 7.sp),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
