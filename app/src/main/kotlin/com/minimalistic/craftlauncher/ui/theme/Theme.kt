package com.minimalistic.craftlauncher.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.minimalistic.craftlauncher.data.model.FontFamilyOption
import com.minimalistic.craftlauncher.data.model.FontSizeScale
import com.minimalistic.craftlauncher.data.model.ThemeMode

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

@Composable
fun MinimalisticCraftLauncherTheme(
    themeMode: ThemeMode = ThemeMode.OLED_BLACK,
    monochromeMode: Boolean = false,
    fontSizeScale: FontSizeScale = FontSizeScale.MEDIUM,
    fontFamily: FontFamilyOption = FontFamilyOption.SANS_SERIF,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useLightBars: Boolean
    val baseColorScheme = when (themeMode) {
        ThemeMode.OLED_BLACK -> {
            useLightBars = false
            OledBlackColorScheme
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
                OledBlackColorScheme
            } else {
                useLightBars = true
                LightPaperColorScheme
            }
        }
    }
    val colorScheme = if (monochromeMode) baseColorScheme.toMonochrome() else baseColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = useLightBars
                controller.isAppearanceLightNavigationBars = useLightBars
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildLauncherTypography(fontSizeScale, fontFamily),
        content = content,
    )
}

private fun androidx.compose.ui.graphics.Color.toGrayscale(): androidx.compose.ui.graphics.Color {
    val luma = (0.299f * red + 0.587f * green + 0.114f * blue).coerceIn(0f, 1f)
    return androidx.compose.ui.graphics.Color(red = luma, green = luma, blue = luma, alpha = alpha)
}

private fun androidx.compose.material3.ColorScheme.toMonochrome(): androidx.compose.material3.ColorScheme =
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
