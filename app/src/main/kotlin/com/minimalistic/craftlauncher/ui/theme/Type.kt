package com.minimalistic.craftlauncher.ui.theme

import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.minimalistic.craftlauncher.R
import com.minimalistic.craftlauncher.data.model.FontFamilyOption
import com.minimalistic.craftlauncher.data.model.FontSizeScale

val NothingDotFontFamily: FontFamily = FontFamily(
    Font(R.font.nothing_dot, FontWeight.Light),
    Font(R.font.nothing_dot, FontWeight.Normal),
    Font(R.font.nothing_dot, FontWeight.Medium),
    Font(R.font.nothing_dot, FontWeight.SemiBold),
    Font(R.font.nothing_dot, FontWeight.Bold),
)

private val CondensedFontFamily: FontFamily =
    FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))

private val UltraLightFontFamily: FontFamily =
    FontFamily(Typeface.create("sans-serif-light", Typeface.NORMAL))

fun resolveLauncherFontFamily(fontOption: FontFamilyOption): FontFamily =
    when (fontOption) {
        FontFamilyOption.NOTHING_DOT -> NothingDotFontFamily
        FontFamilyOption.SANS_SERIF -> FontFamily.SansSerif
        FontFamilyOption.CONDENSED -> CondensedFontFamily
        FontFamilyOption.MONOSPACE -> FontFamily.Monospace
        FontFamilyOption.SERIF -> FontFamily.Serif
        FontFamilyOption.ULTRA_LIGHT -> UltraLightFontFamily
    }

fun buildLauncherTypography(
    fontScale: FontSizeScale = FontSizeScale.MEDIUM,
    fontOption: FontFamilyOption = FontFamilyOption.NOTHING_DOT,
): Typography {
    val s = fontScale.multiplier
    val isDot = fontOption == FontFamilyOption.NOTHING_DOT
    val isLight = fontOption == FontFamilyOption.ULTRA_LIGHT
    val family = resolveLauncherFontFamily(fontOption)

    return Typography(
        displayLarge = TextStyle(
            fontFamily = family,
            fontWeight = if (isDot) FontWeight.Normal else FontWeight.Light,
            fontSize = ((if (isDot) 48f else 46f) * s).sp,
            lineHeight = (54f * s).sp,
            letterSpacing = if (isDot) 1.5.sp else (-1.5).sp,
            fontFeatureSettings = "tnum",
        ),
        headlineMedium = TextStyle(
            fontFamily = family,
            fontWeight = if (isDot || isLight) FontWeight.Normal else FontWeight.Bold,
            fontSize = (28f * s).sp,
            lineHeight = (34f * s).sp,
            letterSpacing = if (isDot) 0.8.sp else (-0.5).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = family,
            fontWeight = if (isDot || isLight) FontWeight.Normal else FontWeight.SemiBold,
            fontSize = (20f * s).sp,
            lineHeight = (26f * s).sp,
            letterSpacing = if (isDot) 0.5.sp else 0.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = family,
            fontWeight = if (isDot || isLight) FontWeight.Normal else FontWeight.Medium,
            fontSize = (17f * s).sp,
            lineHeight = (23f * s).sp,
            letterSpacing = if (isDot) 0.4.sp else 0.1.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = (16f * s).sp,
            lineHeight = (22f * s).sp,
            letterSpacing = if (isDot) 0.4.sp else 0.15.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = family,
            fontWeight = FontWeight.Normal,
            fontSize = (13.5f * s).sp,
            lineHeight = (19f * s).sp,
            letterSpacing = if (isDot) 0.35.sp else 0.15.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = family,
            fontWeight = if (isDot) FontWeight.Normal else FontWeight.SemiBold,
            fontSize = (13f * s).sp,
            lineHeight = (16f * s).sp,
            letterSpacing = if (isDot) 1.0.sp else 0.9.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = family,
            fontWeight = if (isDot) FontWeight.Normal else FontWeight.Medium,
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp,
            letterSpacing = if (isDot) 0.5.sp else 0.35.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = family,
            fontWeight = if (isDot) FontWeight.Normal else FontWeight.SemiBold,
            fontSize = (11f * s).sp,
            lineHeight = (14f * s).sp,
            letterSpacing = if (isDot) 1.0.sp else 1.0.sp,
        ),
    )
}
