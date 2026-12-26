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
    fontSizeScale: FontSizeScale = FontSizeScale.MEDIUM,
    fontFamily: FontFamilyOption = FontFamilyOption.SANS_SERIF,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useLightBars: Boolean
    val colorScheme = when (themeMode) {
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
