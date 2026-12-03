package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val id: String, val label: String) {
    DARK("dark", "Dark"),
    LIGHT("light", "Light"),
    SYSTEM("system", "System");

    companion object {
        fun fromId(id: String): ThemeMode = entries.firstOrNull { it.id == id } ?: DARK
    }
}

@Immutable
data class AuroxExtendedColors(
    val isDark: Boolean,
    val bgPrimary: Color,
    val bgSecondary: Color,
    val cardSurface: Color,
    val cardElevated: Color,
    val glassBorder: Color,
    val glassSheen: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val highlight: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val success: Color,
    val warning: Color,
    val error: Color,
    val glassStyle: GlassStyle = GlassStyle.FROSTED,
    val animationsEnabled: Boolean = true
) {
    val surface: Color get() = bgSecondary
    val surface2: Color get() = cardSurface
    val line: Color get() = glassBorder
    val accentA: Color get() = accentPrimary
    val accentB: Color get() = accentSecondary
    val textMuted: Color get() = textSecondary
}

val LocalAuroxColors = staticCompositionLocalOf {
    AuroxExtendedColors(
        isDark = true,
        bgPrimary = AuroxDarkBg,
        bgSecondary = AuroxDarkSurface,
        cardSurface = AuroxDarkSurface2,
        cardElevated = AuroxDarkSurface2,
        glassBorder = AuroxDarkLine,
        glassSheen = AuroxDarkText.copy(alpha = 0.10f),
        accentPrimary = AccentPreset.MINT_VIOLET.accentA,
        accentSecondary = AccentPreset.MINT_VIOLET.accentB,
        highlight = AccentPreset.MINT_VIOLET.accentA,
        textPrimary = AuroxDarkText,
        textSecondary = AuroxDarkMuted,
        success = AuroxSuccess,
        warning = AuroxWarning,
        error = AuroxError,
        glassStyle = GlassStyle.FROSTED,
        animationsEnabled = true
    )
}

val AuroxShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(18.dp),
    medium = RoundedCornerShape(26.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun AuroxTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentPreset: AccentPreset = AccentPreset.MINT_VIOLET,
    glassStyle: GlassStyle = GlassStyle.FROSTED,
    animationsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
    }

    val colorScheme = if (useDark) {
        darkColorScheme(
            primary = accentPreset.accentA,
            onPrimary = Color(0xFF070A12),
            primaryContainer = accentPreset.accentA.copy(alpha = 0.22f),
            onPrimaryContainer = accentPreset.accentA,
            secondary = accentPreset.accentB,
            onSecondary = Color.White,
            secondaryContainer = accentPreset.accentB.copy(alpha = 0.22f),
            onSecondaryContainer = accentPreset.accentB,
            tertiary = accentPreset.accentA,
            onTertiary = Color(0xFF070A12),
            background = AuroxDarkBg,
            onBackground = AuroxDarkText,
            surface = AuroxDarkSurface,
            onSurface = AuroxDarkText,
            surfaceVariant = AuroxDarkSurface2,
            onSurfaceVariant = AuroxDarkMuted,
            outline = AuroxDarkLine,
            outlineVariant = AuroxDarkLine.copy(alpha = 0.5f),
            error = AuroxError,
            onError = Color(0xFF070A12)
        )
    } else {
        lightColorScheme(
            primary = accentPreset.accentA,
            onPrimary = Color(0xFF10152A),
            primaryContainer = accentPreset.accentA.copy(alpha = 0.18f),
            onPrimaryContainer = Color(0xFF10152A),
            secondary = accentPreset.accentB,
            onSecondary = Color.White,
            secondaryContainer = accentPreset.accentB.copy(alpha = 0.16f),
            onSecondaryContainer = accentPreset.accentB,
            tertiary = accentPreset.accentA,
            onTertiary = Color(0xFF10152A),
            background = AuroxLightBg,
            onBackground = AuroxLightText,
            surface = AuroxLightSurface,
            onSurface = AuroxLightText,
            surfaceVariant = AuroxLightSurface2,
            onSurfaceVariant = AuroxLightMuted,
            outline = AuroxLightLine,
            outlineVariant = AuroxLightLine.copy(alpha = 0.6f),
            error = AuroxError,
            onError = Color.White
        )
    }

    val extendedColors = if (useDark) {
        AuroxExtendedColors(
            isDark = true,
            bgPrimary = AuroxDarkBg,
            bgSecondary = AuroxDarkSurface,
            cardSurface = AuroxDarkSurface2,
            cardElevated = AuroxDarkSurface2,
            glassBorder = AuroxDarkLine,
            glassSheen = AuroxDarkText.copy(alpha = 0.10f),
            accentPrimary = accentPreset.accentA,
            accentSecondary = accentPreset.accentB,
            highlight = accentPreset.accentA,
            textPrimary = AuroxDarkText,
            textSecondary = AuroxDarkMuted,
            success = AuroxSuccess,
            warning = AuroxWarning,
            error = AuroxError,
            glassStyle = glassStyle,
            animationsEnabled = animationsEnabled
        )
    } else {
        AuroxExtendedColors(
            isDark = false,
            bgPrimary = AuroxLightBg,
            bgSecondary = AuroxLightSurface2,
            cardSurface = AuroxLightSurface,
            cardElevated = AuroxLightSurface,
            glassBorder = AuroxLightLine,
            glassSheen = AuroxLightText.copy(alpha = 0.08f),
            accentPrimary = accentPreset.accentA,
            accentSecondary = accentPreset.accentB,
            highlight = accentPreset.accentB,
            textPrimary = AuroxLightText,
            textSecondary = AuroxLightMuted,
            success = AuroxSuccess,
            warning = AuroxWarning,
            error = AuroxError,
            glassStyle = glassStyle,
            animationsEnabled = animationsEnabled
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !useDark
                    isAppearanceLightNavigationBars = !useDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalAuroxColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AuroxTypography,
            shapes = AuroxShapes,
            content = content
        )
    }
}
