package com.sumanonline.sumanmovies.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

import com.sumanonline.sumanmovies.ui.screens.customization.BottomBarStyle

val LocalAppAccent = staticCompositionLocalOf { AppAccent.SUNSET_GOLD }
val LocalPlayerAccent = staticCompositionLocalOf { AppAccent.SUNSET_GOLD.onDark }
val LocalThemeIsDark = staticCompositionLocalOf { true }
val LocalAmoledBlack = staticCompositionLocalOf { false }
val LocalBottomBarStyle = staticCompositionLocalOf { BottomBarStyle.CLASSIC_GLOW_OFF }
val LocalBlurGlassEnabled = staticCompositionLocalOf { false }
val LocalCard3DDepth = staticCompositionLocalOf { false }
val LocalAuroraBackground = staticCompositionLocalOf { false }
val LocalShowLabels = staticCompositionLocalOf { true }
val LocalAnimationSpeedScale = staticCompositionLocalOf { 1.0f }

@Composable
fun SumanMoviesTheme(
    accent: AppAccent = AppAccent.SUNSET_GOLD,
    isDark: Boolean = true,
    amoledBlack: Boolean = false,
    bottomBarStyle: BottomBarStyle = BottomBarStyle.CLASSIC_GLOW_OFF,
    blurGlassEnabled: Boolean = false,
    card3DDepth: Boolean = false,
    auroraBackground: Boolean = false,
    showLabels: Boolean = true,
    animationSpeedScale: Float = 1.0f,
    applyPaletteToPlayer: Boolean = true,
    content: @Composable () -> Unit
) {
    val dark = isDark || amoledBlack
    val primary = if (dark) accent.onDark else accent.onLight
    val base = if (!dark) RawSurfaceLight else if (amoledBlack) Color.Black else RawSurfaceDark
    val container = lerp(base, primary, .12f)
    val colorScheme = if (dark) {
        darkColorScheme(
            primary = primary,
            onPrimary = primary.contrastInk,
            primaryContainer = container,
            onPrimaryContainer = primary,
            secondary = primary,
            onSecondary = primary.contrastInk,
            secondaryContainer = container,
            onSecondaryContainer = primary,
            inversePrimary = if (dark) accent.onLight else accent.onDark,
            surfaceTint = primary,
            background = RawBgDark,
            onBackground = RawTextPrimary,
            surface = RawSurfaceDark,
            onSurface = RawTextPrimary,
            surfaceVariant = RawCardDark,
            onSurfaceVariant = RawTextSecondary,
            outline = RawBorderDark
        ).let { scheme ->
            // Material uses different surface roles for sheets, menus and elevated cards.
            if (!amoledBlack) scheme else scheme.copy(
                background = Color.Black,
                surface = Color.Black,
                surfaceVariant = Color.Black,
                surfaceTint = Color.Transparent,
                surfaceBright = Color.Black,
                surfaceDim = Color.Black,
                surfaceContainerLowest = Color.Black,
                surfaceContainerLow = Color.Black,
                surfaceContainer = Color.Black,
                surfaceContainerHigh = Color.Black,
                surfaceContainerHighest = Color.Black
            )
        }
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = primary.contrastInk,
            primaryContainer = container,
            onPrimaryContainer = primary,
            secondary = primary,
            onSecondary = primary.contrastInk,
            secondaryContainer = container,
            onSecondaryContainer = primary,
            inversePrimary = if (dark) accent.onLight else accent.onDark,
            surfaceTint = primary,
            background = RawBgLight,
            onBackground = RawTextPrimaryLight,
            surface = RawSurfaceLight,
            onSurface = RawTextPrimaryLight,
            surfaceVariant = RawCardElevatedLight,
            onSurfaceVariant = RawTextSecondaryLight,
            outline = RawBorderLight
        )
    }

    CompositionLocalProvider(
        LocalAppAccent provides accent,
        LocalPlayerAccent provides (if (applyPaletteToPlayer) accent.onDark else AppAccent.SUNSET_GOLD.onDark),
        LocalThemeIsDark provides dark,
        LocalAmoledBlack provides amoledBlack,
        LocalBottomBarStyle provides bottomBarStyle,
        LocalBlurGlassEnabled provides blurGlassEnabled,
        LocalCard3DDepth provides card3DDepth,
        LocalAuroraBackground provides auroraBackground,
        LocalShowLabels provides showLabels,
        // The window already scales Compose animations. Gate optional loops without scaling twice.
        LocalAnimationSpeedScale provides (if (animationSpeedScale > 0f && LocalSystemMotionEnabled.current) 1f else 0f)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
