package com.opengemini.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class GeminiColors(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceBubble: Color,
    val surfacePill: Color,
    val surfaceInput: Color,
    val border: Color,
    val divider: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accentBlue: Color,
    val accentBlueBright: Color,
    val accentBlueSurface: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val chipActiveBg: Color,
    val danger: Color,
    val drawerScrim: Color,
    val iconMuted: Color,
)

val GeminiDarkColors = GeminiColors(
    isDark = true,
    background = Color(0xFF000000),
    surface = Color(0xFF0E0F11),
    surfaceElevated = Color(0xFF1A1B1E),
    surfaceBubble = Color(0xFF1C1D20),
    surfacePill = Color(0xFF1E1F22),
    surfaceInput = Color(0xFF161719),
    border = Color(0xFF282A2E),
    divider = Color(0xFF232528),
    textPrimary = Color(0xFFECEEF1),
    textSecondary = Color(0xFF9EA3AA),
    textTertiary = Color(0xFF6B7078),
    accentBlue = Color(0xFF27367A),
    accentBlueBright = Color(0xFF4F86F7),
    accentBlueSurface = Color(0xFF1F2B63),
    glowPrimary = Color(0xFF14216B),
    glowSecondary = Color(0xFF1E114D),
    chipActiveBg = Color(0xFF232428),
    danger = Color(0xFFEF6B6B),
    drawerScrim = Color(0xAA000000),
    iconMuted = Color(0xFFBDC1C6),
)

val GeminiLightColors = GeminiColors(
    isDark = false,
    background = Color(0xFFFFFFFF),
    surface = Color(0xFFF6F7FA),
    surfaceElevated = Color(0xFFFFFFFF),
    surfaceBubble = Color(0xFFECEFF6),
    surfacePill = Color(0xFFEFF1F5),
    surfaceInput = Color(0xFFF2F4F8),
    border = Color(0xFFE0E3EA),
    divider = Color(0xFFE5E7EE),
    textPrimary = Color(0xFF17181C),
    textSecondary = Color(0xFF5A5F6B),
    textTertiary = Color(0xFF8C92A0),
    accentBlue = Color(0xFF2E54D4),
    accentBlueBright = Color(0xFF3B6EFF),
    accentBlueSurface = Color(0xFFE4EBFF),
    glowPrimary = Color(0xFFC7D8FF),
    glowSecondary = Color(0xFFDCD3FF),
    chipActiveBg = Color(0xFFE6E9F2),
    danger = Color(0xFFD93025),
    drawerScrim = Color(0x66000000),
    iconMuted = Color(0xFF4E535E),
)

val LocalGeminiColors = staticCompositionLocalOf { GeminiDarkColors }

private val GeminiTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 27.sp,
        lineHeight = 34.sp,
        fontWeight = FontWeight.Normal,
        letterSpacing = (-0.2).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Medium,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyLarge = TextStyle(
        fontSize = 15.5.sp,
        lineHeight = 23.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.Normal,
    ),
)

@Composable
fun OpenGeminiTheme(
    themeMode: String = "dark",
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        "light" -> false
        "system" -> isSystemInDarkTheme()
        else -> true
    }
    val colors = if (isDark) GeminiDarkColors else GeminiLightColors

    val materialScheme = if (isDark) {
        darkColorScheme(
            primary = colors.accentBlueBright,
            onPrimary = Color.White,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceElevated,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            error = colors.danger,
        )
    } else {
        lightColorScheme(
            primary = colors.accentBlue,
            onPrimary = Color.White,
            background = colors.background,
            onBackground = colors.textPrimary,
            surface = colors.surface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.surfaceElevated,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.border,
            error = colors.danger,
        )
    }

    CompositionLocalProvider(LocalGeminiColors provides colors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = GeminiTypography,
            content = content,
        )
    }
}

object GeminiTheme {
    val colors: GeminiColors
        @Composable get() = LocalGeminiColors.current
}
