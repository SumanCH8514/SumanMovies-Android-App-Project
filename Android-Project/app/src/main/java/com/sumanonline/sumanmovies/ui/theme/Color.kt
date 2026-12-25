package com.sumanonline.sumanmovies.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

val RawBgDark = Color(0xFF08080A)
val RawSurfaceDark = Color(0xFF121217)
val RawCardDark = Color(0xFF16161D)
val RawCardElevated = Color(0xFF121217)
val RawTextPrimary = Color(0xFFF3F4F6)
val RawTextSecondary = Color(0xFF9CA3AF)
val RawTextMuted = Color(0xFF969BA8)
val RawBorderDark = Color(0xFF1F1F27)

val RawBgLight = Color(0xFFF1F5F9)
val RawSurfaceLight = Color(0xFFFFFFFF)
val RawCardLight = Color(0xFFFFFFFF)
val RawCardElevatedLight = Color(0xFFE2E8F0)
val RawTextPrimaryLight = Color(0xFF0F172A)
val RawTextSecondaryLight = Color(0xFF475569)
val RawTextMutedLight = Color(0xFF536076)
val RawBorderLight = Color(0xFFCBD5E1)

/** For custom surfaces that have their own palette outside AMOLED mode. */
@Composable
@ReadOnlyComposable
fun amoledSurface(default: Color): Color = if (LocalAmoledBlack.current) Color.Black else default

val BgDark: Color
    @Composable
    @ReadOnlyComposable
    get() = when {
        !LocalThemeIsDark.current -> RawBgLight
        LocalAmoledBlack.current -> Color.Black
        else -> RawBgDark
    }

val SurfaceDark: Color
    @Composable
    @ReadOnlyComposable
    get() = when {
        !LocalThemeIsDark.current -> RawSurfaceLight
        LocalAmoledBlack.current -> Color.Black
        else -> RawSurfaceDark
    }

val CardDark: Color
    @Composable
    @ReadOnlyComposable
    get() = when {
        !LocalThemeIsDark.current -> RawCardLight
        LocalAmoledBlack.current -> Color.Black
        else -> RawCardDark
    }

val CardElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = when {
        !LocalThemeIsDark.current -> RawCardElevatedLight
        LocalAmoledBlack.current -> Color.Black
        else -> RawCardElevated
    }

val TextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalThemeIsDark.current) RawTextPrimary else RawTextPrimaryLight

val TextSecondary: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalThemeIsDark.current) RawTextSecondary else RawTextSecondaryLight

val TextMuted: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalThemeIsDark.current) RawTextMuted else RawTextMutedLight

val BorderDark: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalThemeIsDark.current) RawBorderDark else RawBorderLight

val AccentRoyalIndigo = Color(0xFF4F46E5)
val AccentCrimsonRed = Color(0xFFE11D48)
val AccentSunsetGold = Color(0xFFF59E0B)
val AccentNeonPurple = Color(0xFFA855F7)
val AccentElectricCyan = Color(0xFF06B6D4)
val AccentEmeraldMint = Color(0xFF10B981)
val AccentMono = Color(0xFFFFFFFF)

/** Keep the original swatch for artwork, with distinct tones for UI surfaces. */
enum class AppAccent(
    val displayName: String,
    val color: Color,
    val onLight: Color,
    val onDark: Color
) {
    ROYAL_INDIGO("Royal Indigo", AccentRoyalIndigo, Color(0xFF4338B0), Color(0xFFA6AFFF)),
    CRIMSON_RED("Crimson Red", AccentCrimsonRed, Color(0xFFA60F35), Color(0xFFFF8599)),
    SUNSET_GOLD("Sunset Gold", AccentSunsetGold, Color(0xFF804700), Color(0xFFFFB614)),
    NEON_PURPLE("Neon Purple", AccentNeonPurple, Color(0xFF7320A8), Color(0xFFCE9AFF)),
    ELECTRIC_CYAN("Electric Cyan", AccentElectricCyan, Color(0xFF005E71), Color(0xFF38DDED)),
    EMERALD_MINT("Emerald Mint", AccentEmeraldMint, Color(0xFF005F41), Color(0xFF34D399)),
    MONO("White", AccentMono, Color(0xFF172032), Color(0xFFFFFFFF));

    val adaptive: Color
        @Composable
        @ReadOnlyComposable
        get() = if (LocalThemeIsDark.current) onDark else onLight
}

/** Foreground with the higher contrast ratio on an opaque fill. */
val Color.contrastInk: Color
    get() = if (luminance() >= 0.17913f) Color.Black else Color.White

// Player menus always sit on dark surfaces, even in light mode.
internal val Color.inactivePlayerText: Color
    get() = if (this == Color.White) Color(0xFF9CA3AF) else Color.White
