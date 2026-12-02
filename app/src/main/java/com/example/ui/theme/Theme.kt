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
    val error: Color
)

val LocalAuroxColors = staticCompositionLocalOf {
    AuroxExtendedColors(
        isDark = true,
        bgPrimary = AuroxDarkBgPrimary,
        bgSecondary = AuroxDarkBgSecondary,
        cardSurface = AuroxDarkCard,
        cardElevated = AuroxDarkCardElevated,
        glassBorder = AuroxDarkGlassBorder,
        glassSheen = Color.White.copy(alpha = 0.06f),
        accentPrimary = AuroxPrimaryAccent,
        accentSecondary = AuroxSecondaryAccent,
        highlight = AuroxHighlight,
        textPrimary = AuroxDarkTextPrimary,
        textSecondary = AuroxDarkTextSecondary,
        success = AuroxSuccess,
        warning = AuroxWarning,
        error = AuroxError
    )
}

val AuroxShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun AuroxTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentPreset: AccentPreset = AccentPreset.INDIGO,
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
            primary = accentPreset.primary,
            onPrimary = Color.White,
            primaryContainer = accentPreset.primary.copy(alpha = 0.22f),
            onPrimaryContainer = accentPreset.highlight,
            secondary = accentPreset.secondary,
            onSecondary = Color(0xFF04131B),
            secondaryContainer = accentPreset.secondary.copy(alpha = 0.2f),
            onSecondaryContainer = accentPreset.highlight,
            tertiary = accentPreset.highlight,
            onTertiary = Color(0xFF04131B),
            background = AuroxDarkBgPrimary,
            onBackground = AuroxDarkTextPrimary,
            surface = AuroxDarkBgSecondary,
            onSurface = AuroxDarkTextPrimary,
            surfaceVariant = AuroxDarkCard,
            onSurfaceVariant = AuroxDarkTextSecondary,
            outline = AuroxDarkGlassBorder,
            outlineVariant = AuroxDarkGlassBorder.copy(alpha = 0.5f),
            error = AuroxError,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = accentPreset.primary,
            onPrimary = Color.White,
            primaryContainer = accentPreset.primary.copy(alpha = 0.14f),
            onPrimaryContainer = accentPreset.primary,
            secondary = accentPreset.secondary,
            onSecondary = Color.White,
            secondaryContainer = accentPreset.secondary.copy(alpha = 0.14f),
            onSecondaryContainer = accentPreset.secondary,
            tertiary = accentPreset.highlight,
            onTertiary = Color.White,
            background = AuroxLightBgPrimary,
            onBackground = AuroxLightTextPrimary,
            surface = AuroxLightCard,
            onSurface = AuroxLightTextPrimary,
            surfaceVariant = AuroxLightBgSecondary,
            onSurfaceVariant = AuroxLightTextSecondary,
            outline = AuroxLightGlassBorder,
            outlineVariant = AuroxLightGlassBorder.copy(alpha = 0.6f),
            error = AuroxError,
            onError = Color.White
        )
    }

    val extendedColors = if (useDark) {
        AuroxExtendedColors(
            isDark = true,
            bgPrimary = AuroxDarkBgPrimary,
            bgSecondary = AuroxDarkBgSecondary,
            cardSurface = AuroxDarkCard,
            cardElevated = AuroxDarkCardElevated,
            glassBorder = AuroxDarkGlassBorder,
            glassSheen = Color.White.copy(alpha = 0.06f),
            accentPrimary = accentPreset.primary,
            accentSecondary = accentPreset.secondary,
            highlight = accentPreset.highlight,
            textPrimary = AuroxDarkTextPrimary,
            textSecondary = AuroxDarkTextSecondary,
            success = AuroxSuccess,
            warning = AuroxWarning,
            error = AuroxError
        )
    } else {
        AuroxExtendedColors(
            isDark = false,
            bgPrimary = AuroxLightBgPrimary,
            bgSecondary = AuroxLightBgSecondary,
            cardSurface = AuroxLightCard,
            cardElevated = AuroxLightCardElevated,
            glassBorder = AuroxLightGlassBorder,
            glassSheen = Color.White.copy(alpha = 0.65f),
            accentPrimary = accentPreset.primary,
            accentSecondary = accentPreset.secondary,
            highlight = accentPreset.highlight,
            textPrimary = AuroxLightTextPrimary,
            textSecondary = AuroxLightTextSecondary,
            success = AuroxSuccess,
            warning = AuroxWarning,
            error = AuroxError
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
