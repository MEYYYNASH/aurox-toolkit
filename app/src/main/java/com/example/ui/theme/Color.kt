package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// AUROX Dark Liquid Glass Palette
val AuroxDarkBgPrimary = Color(0xFF080B14)
val AuroxDarkBgSecondary = Color(0xFF101827)
val AuroxDarkCard = Color(0xFF151F30)
val AuroxDarkCardElevated = Color(0xFF1B273C)
val AuroxDarkGlassBorder = Color(0xFF26354D)

val AuroxPrimaryAccent = Color(0xFF6366F1)
val AuroxSecondaryAccent = Color(0xFF06B6D4)
val AuroxHighlight = Color(0xFF38BDF8)

val AuroxDarkTextPrimary = Color(0xFFF8FAFC)
val AuroxDarkTextSecondary = Color(0xFF94A3B8)

// AUROX Light Frosted Glass Palette
val AuroxLightBgPrimary = Color(0xFFF1F5F9)
val AuroxLightBgSecondary = Color(0xFFE2E8F0)
val AuroxLightCard = Color(0xFFFFFFFF)
val AuroxLightCardElevated = Color(0xFFF8FAFC)
val AuroxLightGlassBorder = Color(0xFFCBD5E1)
val AuroxLightTextPrimary = Color(0xFF0F172A)
val AuroxLightTextSecondary = Color(0xFF475569)

// Semantic Status Colors
val AuroxSuccess = Color(0xFF22C55E)
val AuroxWarning = Color(0xFFF59E0B)
val AuroxError = Color(0xFFEF4444)

enum class AccentPreset(
    val id: String,
    val label: String,
    val primary: Color,
    val secondary: Color,
    val highlight: Color
) {
    INDIGO(
        id = "indigo",
        label = "Electric Indigo",
        primary = Color(0xFF6366F1),
        secondary = Color(0xFF06B6D4),
        highlight = Color(0xFF38BDF8)
    ),
    CYAN(
        id = "cyan",
        label = "Liquid Cyan",
        primary = Color(0xFF06B6D4),
        secondary = Color(0xFF38BDF8),
        highlight = Color(0xFF67E8F9)
    ),
    SKY(
        id = "sky",
        label = "Arctic Blue",
        primary = Color(0xFF0EA5E9),
        secondary = Color(0xFF6366F1),
        highlight = Color(0xFF7DD3FC)
    ),
    EMERALD(
        id = "emerald",
        label = "Prism Emerald",
        primary = Color(0xFF10B981),
        secondary = Color(0xFF06B6D4),
        highlight = Color(0xFF34D399)
    ),
    VIOLET(
        id = "violet",
        label = "Nebula Violet",
        primary = Color(0xFF8B5CF6),
        secondary = Color(0xFFEC4899),
        highlight = Color(0xFFA78BFA)
    );

    companion object {
        fun fromId(id: String): AccentPreset = entries.firstOrNull { it.id == id } ?: INDIGO
    }
}
