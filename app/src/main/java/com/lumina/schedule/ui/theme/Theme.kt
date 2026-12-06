package com.lumina.schedule.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.lumina.schedule.data.preferences.AppearanceSettings

data class LuminaExtendedColors(
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val subtleText: Color,
    val isDark: Boolean
)

val LocalLuminaColors = staticCompositionLocalOf {
    LuminaExtendedColors(
        backgroundTop = LuminaThemeId.MORNING_MIST.lightBackgroundTop,
        backgroundBottom = LuminaThemeId.MORNING_MIST.lightBackgroundBottom,
        glassSurface = Color.White.copy(alpha = 0.72f),
        glassBorder = Color.White.copy(alpha = 0.65f),
        subtleText = Color(0xFF667687),
        isDark = false
    )
}

val LocalAppearanceSettings = staticCompositionLocalOf { AppearanceSettings() }

private val LuminaTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun LuminaTheme(
    appearance: AppearanceSettings,
    content: @Composable () -> Unit
) {
    val isDark = when (appearance.darkMode) {
        DarkModePreference.SYSTEM -> isSystemInDarkTheme()
        DarkModePreference.LIGHT -> false
        DarkModePreference.DARK -> true
    }

    val theme = appearance.themeId
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = theme.darkPrimary,
            onPrimary = theme.darkOnPrimary,
            secondary = theme.darkSecondary,
            background = theme.darkBackgroundTop,
            surface = theme.darkSurface,
            surfaceVariant = theme.darkSurfaceVariant,
            onBackground = theme.darkOnSurface,
            onSurface = theme.darkOnSurface,
            onSurfaceVariant = theme.darkOnSurface.copy(alpha = 0.72f)
        )
    } else {
        lightColorScheme(
            primary = theme.lightPrimary,
            onPrimary = theme.lightOnPrimary,
            secondary = theme.lightSecondary,
            background = theme.lightBackgroundTop,
            surface = theme.lightSurface,
            surfaceVariant = theme.lightSurfaceVariant,
            onBackground = theme.lightOnSurface,
            onSurface = theme.lightOnSurface,
            onSurfaceVariant = theme.lightOnSurface.copy(alpha = 0.68f)
        )
    }

    val extended = if (isDark) {
        LuminaExtendedColors(
            backgroundTop = theme.darkBackgroundTop,
            backgroundBottom = theme.darkBackgroundBottom,
            glassSurface = theme.darkSurface.copy(alpha = 0.72f),
            glassBorder = Color.White.copy(alpha = 0.14f),
            subtleText = theme.darkOnSurface.copy(alpha = 0.62f),
            isDark = true
        )
    } else {
        LuminaExtendedColors(
            backgroundTop = theme.lightBackgroundTop,
            backgroundBottom = theme.lightBackgroundBottom,
            glassSurface = Color.White.copy(alpha = 0.74f),
            glassBorder = Color.White.copy(alpha = 0.85f),
            subtleText = theme.lightOnSurface.copy(alpha = 0.60f),
            isDark = false
        )
    }

    CompositionLocalProvider(
        LocalLuminaColors provides extended,
        LocalAppearanceSettings provides appearance
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LuminaTypography,
            content = content
        )
    }
}
