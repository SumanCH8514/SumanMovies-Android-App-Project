package com.sumanonline.sumanmovies.tv.ui.theme

import androidx.compose.ui.graphics.Color

val AccentRoyalIndigo = Color(0xFF6366F1)
val AccentCrimsonRed = Color(0xFFE50914)
val AccentSunsetGold = Color(0xFFF5A623)
val AccentNeonPurple = Color(0xFFA855F7)
val AccentElectricCyan = Color(0xFF06B6D4)
val AccentEmeraldMint = Color(0xFF10B981)
val AccentMono = Color(0xFFF8FAFC)

enum class AppAccent(val displayName: String, val color: Color) {
    ROYAL_INDIGO("Royal Indigo", AccentRoyalIndigo),
    CRIMSON_RED("Crimson Red", AccentCrimsonRed),
    SUNSET_GOLD("Sunset Gold", AccentSunsetGold),
    NEON_PURPLE("Neon Purple", AccentNeonPurple),
    ELECTRIC_CYAN("Electric Cyan", AccentElectricCyan),
    EMERALD_MINT("Emerald Mint", AccentEmeraldMint),
    MONO("Mono", AccentMono)
}
