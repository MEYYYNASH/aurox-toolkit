package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// AUROX Dark Tokens
val AuroxDarkBg = Color(0xFF070A12)
val AuroxDarkSurface = Color(0xFF0F1422)
val AuroxDarkSurface2 = Color(0xFF161C2F)
val AuroxDarkLine = Color(0xFF232B45)
val AuroxDarkText = Color(0xFFEEF2FF)
val AuroxDarkMuted = Color(0xFF8590B3)

// AUROX Light Tokens
val AuroxLightBg = Color(0xFFF1F4FB)
val AuroxLightSurface = Color(0xFFFFFFFF)
val AuroxLightSurface2 = Color(0xFFE8ECF7)
val AuroxLightLine = Color(0xFFD6DCEE)
val AuroxLightText = Color(0xFF10152A)
val AuroxLightMuted = Color(0xFF5D678A)

// Legacy compatibility aliases
val AuroxDarkBgPrimary = AuroxDarkBg
val AuroxDarkBgSecondary = AuroxDarkSurface
val AuroxDarkCard = AuroxDarkSurface2
val AuroxDarkCardElevated = AuroxDarkSurface2
val AuroxDarkGlassBorder = AuroxDarkLine
val AuroxPrimaryAccent = Color(0xFF3EF0C8)
val AuroxSecondaryAccent = Color(0xFF8B7CFF)
val AuroxHighlight = Color(0xFF3EF0C8)
val AuroxDarkTextPrimary = AuroxDarkText
val AuroxDarkTextSecondary = AuroxDarkMuted

val AuroxLightBgPrimary = AuroxLightBg
val AuroxLightBgSecondary = AuroxLightSurface2
val AuroxLightCard = AuroxLightSurface
val AuroxLightCardElevated = AuroxLightSurface
val AuroxLightGlassBorder = AuroxLightLine
val AuroxLightTextPrimary = AuroxLightText
val AuroxLightTextSecondary = AuroxLightMuted

// Semantic Status & Tool Tints
val AuroxSuccess = Color(0xFF5EE08A)
val AuroxWarning = Color(0xFFFFC857)
val AuroxError = Color(0xFFFF7A7A)

// Living Background Sphere Colors
val SphereCoral = Color(0xFFFF7A6B)
val SphereBlue = Color(0xFF5AA9FF)
val SphereAmber = Color(0xFFFFC24D)
val SphereLime = Color(0xFF8EE36B)

// Five Switchable Accent Pairs
enum class AccentPreset(
    val id: String,
    val label: String,
    val accentA: Color,
    val accentB: Color
) {
    MINT_VIOLET(
        id = "mint_violet",
        label = "Mint & Violet",
        accentA = Color(0xFF3EF0C8),
        accentB = Color(0xFF8B7CFF)
    ),
    SKY_VIOLET(
        id = "sky_violet",
        label = "Sky & Violet",
        accentA = Color(0xFF4FD1FF),
        accentB = Color(0xFF8B7CFF)
    ),
    AMBER_CORAL(
        id = "amber_coral",
        label = "Amber & Coral",
        accentA = Color(0xFFFFC857),
        accentB = Color(0xFFFF7A7A)
    ),
    EMERALD_SKY(
        id = "emerald_sky",
        label = "Emerald & Sky",
        accentA = Color(0xFF5EE08A),
        accentB = Color(0xFF4FD1FF)
    ),
    PINK_VIOLET(
        id = "pink_violet",
        label = "Rose & Violet",
        accentA = Color(0xFFFF7AD9),
        accentB = Color(0xFF8B7CFF)
    );

    val primary: Color get() = accentA
    val secondary: Color get() = accentB
    val highlight: Color get() = accentA

    companion object {
        val INDIGO get() = MINT_VIOLET
        fun fromId(id: String): AccentPreset = entries.firstOrNull { it.id == id } ?: MINT_VIOLET
    }
}

enum class GlassStyle(val id: String, val label: String) {
    CLEAR("clear", "Clear"),
    FROSTED("frosted", "Frosted"),
    BLUR("blur", "Blur");

    companion object {
        fun fromId(id: String): GlassStyle = entries.firstOrNull { it.id == id } ?: FROSTED
    }
}
