package com.animide.audiototext.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class NeoColors(
    val background: Color,
    val backgroundFacet: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val border: Color,
    val borderSubtle: Color,
    val shadow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val primary: Color,
    val primaryDark: Color,
    val primaryOn: Color,
    val lavenderBg: Color,
    val lavenderStripe: Color,
    val lavenderMid: Color,
    val successBg: Color,
    val successText: Color,
    val successBorder: Color,
    val destructive: Color,
    val destructiveBg: Color,
    val isDark: Boolean,
)

val LightNeoColors = NeoColors(
    background = Color(0xFFF2F2F5),
    backgroundFacet = Color(0xFFE9E9EE),
    surface = Color(0xFFFFFFFF),
    surfaceMuted = Color(0xFFF6F6FA),
    border = Color(0xFF111111),
    borderSubtle = Color(0xFFD6D6E0),
    shadow = Color(0xFF111111),
    textPrimary = Color(0xFF0E0E12),
    textSecondary = Color(0xFF555562),
    primary = Color(0xFF4F46E5),
    primaryDark = Color(0xFF3F37C9),
    primaryOn = Color(0xFFFFFFFF),
    lavenderBg = Color(0xFFE6E1FD),
    lavenderStripe = Color(0xFFB3A7FA),
    lavenderMid = Color(0xFF9F91F7),
    successBg = Color(0xFFE8FAEF),
    successText = Color(0xFF15803D),
    successBorder = Color(0xFF86EFAC),
    destructive = Color(0xFFDC2626),
    destructiveBg = Color(0xFFFEE2E2),
    isDark = false,
)

val DarkNeoColors = NeoColors(
    background = Color(0xFF111117),
    backgroundFacet = Color(0xFF181822),
    surface = Color(0xFF1C1C27),
    surfaceMuted = Color(0xFF252534),
    border = Color(0xFFDCDCEB),
    borderSubtle = Color(0xFF36364A),
    shadow = Color(0xFF050508),
    textPrimary = Color(0xFFF7F7FB),
    textSecondary = Color(0xFFA6A6BC),
    primary = Color(0xFF7468F7),
    primaryDark = Color(0xFF5E52E5),
    primaryOn = Color(0xFFFFFFFF),
    lavenderBg = Color(0xFF2D2757),
    lavenderStripe = Color(0xFF4B3F9E),
    lavenderMid = Color(0xFF8B7FF9),
    successBg = Color(0xFF143524),
    successText = Color(0xFF4ADE80),
    successBorder = Color(0xFF22C55E),
    destructive = Color(0xFFF87171),
    destructiveBg = Color(0xFF3D191B),
    isDark = true,
)

val LocalNeoColors = staticCompositionLocalOf { LightNeoColors }

private val NeoTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
        letterSpacing = (-0.2).sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 19.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
    ),
)

@Composable
fun AudioToTextTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val neoColors = if (darkTheme) DarkNeoColors else LightNeoColors
    val m3Scheme = if (darkTheme) {
        darkColorScheme(
            primary = neoColors.primary,
            onPrimary = neoColors.primaryOn,
            background = neoColors.background,
            onBackground = neoColors.textPrimary,
            surface = neoColors.surface,
            onSurface = neoColors.textPrimary,
            secondaryContainer = neoColors.lavenderBg,
            onSecondaryContainer = neoColors.textPrimary,
            error = neoColors.destructive,
        )
    } else {
        lightColorScheme(
            primary = neoColors.primary,
            onPrimary = neoColors.primaryOn,
            background = neoColors.background,
            onBackground = neoColors.textPrimary,
            surface = neoColors.surface,
            onSurface = neoColors.textPrimary,
            secondaryContainer = neoColors.lavenderBg,
            onSecondaryContainer = neoColors.textPrimary,
            error = neoColors.destructive,
        )
    }

    CompositionLocalProvider(LocalNeoColors provides neoColors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = NeoTypography,
            content = content,
        )
    }
}

object NeoTheme {
    val colors: NeoColors
        @Composable
        get() = LocalNeoColors.current
}
