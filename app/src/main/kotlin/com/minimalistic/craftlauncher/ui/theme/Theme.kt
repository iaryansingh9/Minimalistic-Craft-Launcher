package com.minimalistic.craftlauncher.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.minimalistic.craftlauncher.data.model.FontFamilyOption
import com.minimalistic.craftlauncher.data.model.FontSizeScale
import com.minimalistic.craftlauncher.data.model.ThemeMode

@Immutable
data class LauncherGlassState(
    val hasWallpaper: Boolean = false,
    val glassEnabled: Boolean = false,
    val glassBlurIntensity: Float = 0.65f,
    val isPureBlackTheme: Boolean = false,
) {
    val isFrostedGlass: Boolean get() = hasWallpaper && glassEnabled && glassBlurIntensity > 0.02f
}

val LocalLauncherGlass = staticCompositionLocalOf { LauncherGlassState() }

@Composable
fun launcherBackdropColor(forOverlayDrawerOrScreen: Boolean = false): Color {
    val glass = LocalLauncherGlass.current
    val base = MaterialTheme.colorScheme.background
    return when {
        glass.isFrostedGlass -> {
            if (forOverlayDrawerOrScreen) {
                val veilAlpha = (0.44f + glass.glassBlurIntensity * 0.30f).coerceIn(0.42f, 0.78f)
                base.copy(alpha = veilAlpha)
            } else {
                base.copy(alpha = 0.08f)
            }
        }
        glass.hasWallpaper -> {
            if (forOverlayDrawerOrScreen) base.copy(alpha = 0.68f) else base.copy(alpha = 0.14f)
        }
        else -> base
    }
}

private val OledBlackColorScheme = darkColorScheme(
    primary = OledWhite,
    onPrimary = OledBlack,
    primaryContainer = OledSurfaceHigh,
    onPrimaryContainer = OledWhite,
    secondary = OledMuted,
    onSecondary = OledBlack,
    secondaryContainer = OledSurface,
    onSecondaryContainer = OledWhite,
    error = OledError,
    onError = OledBlack,
    errorContainer = OledErrorContainer,
    onErrorContainer = OledError,
    background = OledBlack,
    onBackground = OledWhite,
    surface = OledBlack,
    onSurface = OledWhite,
    surfaceVariant = OledSurface,
    onSurfaceVariant = OledMuted,
    outline = OledWhite,
    outlineVariant = OledHairline,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = OledSurfaceLow,
    surfaceContainer = OledSurface,
    surfaceContainerHigh = OledSurfaceHigh,
    surfaceContainerHighest = OledSurfaceHigh,
)

private val GraySlateColorScheme = darkColorScheme(
    primary = GrayOnBackground,
    onPrimary = GrayBackground,
    primaryContainer = GraySurfaceHigh,
    onPrimaryContainer = GrayOnBackground,
    secondary = GrayMuted,
    onSecondary = GrayBackground,
    secondaryContainer = GraySurface,
    onSecondaryContainer = GrayOnBackground,
    error = OledError,
    onError = OledBlack,
    errorContainer = OledErrorContainer,
    onErrorContainer = OledError,
    background = GrayBackground,
    onBackground = GrayOnBackground,
    surface = GrayBackground,
    onSurface = GrayOnBackground,
    surfaceVariant = GraySurface,
    onSurfaceVariant = GrayMuted,
    outline = GrayOnBackground,
    outlineVariant = GrayHairline,
    surfaceContainerLowest = GrayBackground,
    surfaceContainerLow = GraySurfaceLow,
    surfaceContainer = GraySurface,
    surfaceContainerHigh = GraySurfaceHigh,
    surfaceContainerHighest = GraySurfaceHigh,
)

private val GreenTintColorScheme = darkColorScheme(
    primary = GreenPrimaryAccent,
    onPrimary = GreenBackground,
    primaryContainer = GreenSurfaceHigh,
    onPrimaryContainer = GreenOnBackground,
    secondary = GreenMuted,
    onSecondary = GreenBackground,
    secondaryContainer = GreenSurface,
    onSecondaryContainer = GreenOnBackground,
    error = OledError,
    onError = OledBlack,
    errorContainer = OledErrorContainer,
    onErrorContainer = OledError,
    background = GreenBackground,
    onBackground = GreenOnBackground,
    surface = GreenBackground,
    onSurface = GreenOnBackground,
    surfaceVariant = GreenSurface,
    onSurfaceVariant = GreenMuted,
    outline = GreenPrimaryAccent,
    outlineVariant = GreenHairline,
    surfaceContainerLowest = GreenBackground,
    surfaceContainerLow = GreenSurfaceLow,
    surfaceContainer = GreenSurface,
    surfaceContainerHigh = GreenSurfaceHigh,
    surfaceContainerHighest = GreenSurfaceHigh,
)

private val DarkSlateColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkSurfaceHigh,
    onPrimaryContainer = DarkOnBackground,
    secondary = DarkMuted,
    onSecondary = DarkBackground,
    secondaryContainer = DarkSurface,
    onSecondaryContainer = DarkOnBackground,
    error = OledError,
    onError = OledBlack,
    errorContainer = OledErrorContainer,
    onErrorContainer = OledError,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkBackground,
    onSurface = DarkOnBackground,
    surfaceVariant = DarkSurface,
    onSurfaceVariant = DarkMuted,
    outline = DarkOnBackground,
    outlineVariant = DarkHairline,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurfaceLow,
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceHigh,
    surfaceContainerHighest = DarkSurfaceHigh,
)

private val LightPaperColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightSurfaceHigh,
    onPrimaryContainer = LightOnBackground,
    secondary = LightMuted,
    onSecondary = LightOnPrimary,
    secondaryContainer = LightSurface,
    onSecondaryContainer = LightOnBackground,
    error = LightError,
    onError = LightOnPrimary,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightError,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightBackground,
    onSurface = LightOnBackground,
    surfaceVariant = LightSurface,
    onSurfaceVariant = LightMuted,
    outline = LightPrimary,
    outlineVariant = LightHairline,
    surfaceContainerLowest = LightBackground,
    surfaceContainerLow = LightSurfaceLow,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHigh,
)

private fun buildCustomColorScheme(bgArgb: Long, accentArgb: Long): Pair<ColorScheme, Boolean> {
    val bg = Color(bgArgb.toInt())
    val accent = Color(accentArgb.toInt())
    val bgLight = bg.luminance() > 0.55f
    val onBg = if (bgLight) Color(0xFF111111) else Color(0xFFF6F6F6)
    val onAccent = if (accent.luminance() > 0.55f) Color(0xFF0A0A0A) else Color(0xFFFFFFFF)
    val mixTarget = if (bgLight) Color.Black else Color.White
    val surfLow = lerp(bg, mixTarget, 0.06f)
    val surf = lerp(bg, mixTarget, 0.11f)
    val surfHigh = lerp(bg, mixTarget, 0.17f)
    val muted = lerp(onBg, bg, 0.36f)
    val hairline = lerp(bg, mixTarget, 0.22f)

    val scheme = if (bgLight) {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = surfHigh,
            onPrimaryContainer = onBg,
            secondary = muted,
            onSecondary = bg,
            secondaryContainer = surf,
            onSecondaryContainer = onBg,
            error = LightError,
            onError = LightOnPrimary,
            errorContainer = LightErrorContainer,
            onErrorContainer = LightError,
            background = bg,
            onBackground = onBg,
            surface = bg,
            onSurface = onBg,
            surfaceVariant = surf,
            onSurfaceVariant = muted,
            outline = accent,
            outlineVariant = hairline,
            surfaceContainerLowest = bg,
            surfaceContainerLow = surfLow,
            surfaceContainer = surf,
            surfaceContainerHigh = surfHigh,
            surfaceContainerHighest = surfHigh,
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            primaryContainer = surfHigh,
            onPrimaryContainer = onBg,
            secondary = muted,
            onSecondary = bg,
            secondaryContainer = surf,
            onSecondaryContainer = onBg,
            error = OledError,
            onError = OledBlack,
            errorContainer = OledErrorContainer,
            onErrorContainer = OledError,
            background = bg,
            onBackground = onBg,
            surface = bg,
            onSurface = onBg,
            surfaceVariant = surf,
            onSurfaceVariant = muted,
            outline = accent,
            outlineVariant = hairline,
            surfaceContainerLowest = bg,
            surfaceContainerLow = surfLow,
            surfaceContainer = surf,
            surfaceContainerHigh = surfHigh,
            surfaceContainerHighest = surfHigh,
        )
    }
    return scheme to bgLight
}

private val AuroraDarkColorScheme = darkColorScheme(
    primary = AuroraDarkAccent,
    onPrimary = AuroraDarkBg,
    primaryContainer = AuroraDarkSurfaceHigh,
    onPrimaryContainer = AuroraDarkOnBg,
    secondary = AuroraDarkMuted,
    onSecondary = AuroraDarkBg,
    secondaryContainer = AuroraDarkSurface,
    onSecondaryContainer = AuroraDarkOnBg,
    error = OledError,
    onError = OledBlack,
    errorContainer = OledErrorContainer,
    onErrorContainer = OledError,
    background = AuroraDarkBg,
    onBackground = AuroraDarkOnBg,
    surface = AuroraDarkBg,
    onSurface = AuroraDarkOnBg,
    surfaceVariant = AuroraDarkSurface,
    onSurfaceVariant = AuroraDarkMuted,
    outline = AuroraDarkAccent,
    outlineVariant = AuroraDarkHairline,
    surfaceContainerLowest = AuroraDarkBg,
    surfaceContainerLow = AuroraDarkSurfaceLow,
    surfaceContainer = AuroraDarkSurface,
    surfaceContainerHigh = AuroraDarkSurfaceHigh,
    surfaceContainerHighest = AuroraDarkSurfaceHigh,
)

private val AuroraLightColorScheme = lightColorScheme(
    primary = AuroraLightAccent,
    onPrimary = Color.White,
    primaryContainer = AuroraLightSurfaceHigh,
    onPrimaryContainer = AuroraLightOnBg,
    secondary = AuroraLightMuted,
    onSecondary = Color.White,
    secondaryContainer = AuroraLightSurface,
    onSecondaryContainer = AuroraLightOnBg,
    error = LightError,
    onError = Color.White,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightError,
    background = AuroraLightBg,
    onBackground = AuroraLightOnBg,
    surface = AuroraLightBg,
    onSurface = AuroraLightOnBg,
    surfaceVariant = AuroraLightSurface,
    onSurfaceVariant = AuroraLightMuted,
    outline = AuroraLightAccent,
    outlineVariant = AuroraLightHairline,
    surfaceContainerLowest = AuroraLightBg,
    surfaceContainerLow = AuroraLightSurfaceLow,
    surfaceContainer = AuroraLightSurface,
    surfaceContainerHigh = AuroraLightSurfaceHigh,
    surfaceContainerHighest = AuroraLightSurfaceHigh,
)

@Composable
fun MinimalisticCraftLauncherTheme(
    themeMode: ThemeMode = ThemeMode.AURORA_DARK,
    customBgColorArgb: Long = 0xFF0A0D10L,
    customAccentColorArgb: Long = 0xFFA9E6C4L,
    hasWallpaper: Boolean = false,
    hasCustomImage: Boolean = false,
    glassEffectEnabled: Boolean = true,
    glassBlurIntensity: Float = 0.65f,
    monochromeMode: Boolean = false,
    fontSizeScale: FontSizeScale = FontSizeScale.MEDIUM,
    fontFamily: FontFamilyOption = FontFamilyOption.NOTHING_DOT,
    hideStatusBar: Boolean = false,
    hideNavBar: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useLightBars: Boolean
    val baseColorScheme = when (themeMode) {
        ThemeMode.AURORA_DARK -> {
            useLightBars = false
            AuroraDarkColorScheme
        }
        ThemeMode.AURORA_LIGHT -> {
            useLightBars = true
            AuroraLightColorScheme
        }
        ThemeMode.OLED_BLACK -> {
            useLightBars = false
            OledBlackColorScheme
        }
        ThemeMode.GRAY_SLATE -> {
            useLightBars = false
            GraySlateColorScheme
        }
        ThemeMode.GREEN_TINT -> {
            useLightBars = false
            GreenTintColorScheme
        }
        ThemeMode.DARK -> {
            useLightBars = false
            DarkSlateColorScheme
        }
        ThemeMode.LIGHT -> {
            useLightBars = true
            LightPaperColorScheme
        }
        ThemeMode.SYSTEM -> {
            if (systemDark) {
                useLightBars = false
                AuroraDarkColorScheme
            } else {
                useLightBars = true
                AuroraLightColorScheme
            }
        }
        ThemeMode.CUSTOM -> {
            val (customScheme, isLight) = buildCustomColorScheme(customBgColorArgb, customAccentColorArgb)
            useLightBars = isLight
            customScheme
        }
    }
    val colorScheme = if (monochromeMode) baseColorScheme.toMonochrome() else baseColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = useLightBars && !hasCustomImage
                controller.isAppearanceLightNavigationBars = useLightBars && !hasCustomImage
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (hideStatusBar) {
                    controller.hide(WindowInsetsCompat.Type.statusBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.statusBars())
                }
                if (hideNavBar) {
                    controller.hide(WindowInsetsCompat.Type.navigationBars())
                } else {
                    controller.show(WindowInsetsCompat.Type.navigationBars())
                }
            }
        }
    }

    val isPureBlack = monochromeMode || themeMode == ThemeMode.OLED_BLACK
    val glassState = LauncherGlassState(
        hasWallpaper = hasWallpaper,
        glassEnabled = glassEffectEnabled,
        glassBlurIntensity = glassBlurIntensity.coerceIn(0f, 1f),
        isPureBlackTheme = isPureBlack,
    )

    CompositionLocalProvider(LocalLauncherGlass provides glassState) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildLauncherTypography(fontSizeScale, fontFamily),
            content = content,
        )
    }
}

private fun Color.toGrayscale(): Color {
    val luma = (0.299f * red + 0.587f * green + 0.114f * blue).coerceIn(0f, 1f)
    return Color(red = luma, green = luma, blue = luma, alpha = alpha)
}

private fun ColorScheme.toMonochrome(): ColorScheme =
    copy(
        primary = primary.toGrayscale(),
        onPrimary = onPrimary.toGrayscale(),
        primaryContainer = primaryContainer.toGrayscale(),
        onPrimaryContainer = onPrimaryContainer.toGrayscale(),
        secondary = secondary.toGrayscale(),
        onSecondary = onSecondary.toGrayscale(),
        secondaryContainer = secondaryContainer.toGrayscale(),
        onSecondaryContainer = onSecondaryContainer.toGrayscale(),
        error = error.toGrayscale(),
        onError = onError.toGrayscale(),
        errorContainer = errorContainer.toGrayscale(),
        onErrorContainer = onErrorContainer.toGrayscale(),
        background = background.toGrayscale(),
        onBackground = onBackground.toGrayscale(),
        surface = surface.toGrayscale(),
        onSurface = onSurface.toGrayscale(),
        surfaceVariant = surfaceVariant.toGrayscale(),
        onSurfaceVariant = onSurfaceVariant.toGrayscale(),
        outline = outline.toGrayscale(),
        outlineVariant = outlineVariant.toGrayscale(),
        surfaceContainerLowest = surfaceContainerLowest.toGrayscale(),
        surfaceContainerLow = surfaceContainerLow.toGrayscale(),
        surfaceContainer = surfaceContainer.toGrayscale(),
        surfaceContainerHigh = surfaceContainerHigh.toGrayscale(),
        surfaceContainerHighest = surfaceContainerHighest.toGrayscale(),
    )
