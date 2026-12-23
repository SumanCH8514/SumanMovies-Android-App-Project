package com.sumanonline.sumanmovies.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

import com.sumanonline.sumanmovies.ui.screens.customization.BottomBarStyle

val LocalAppAccent = staticCompositionLocalOf { AppAccent.SUNSET_GOLD }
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
    content: @Composable () -> Unit
) {
    val onPrimaryColor = if (accent == AppAccent.MONO) Color.Black else Color.White
    val dark = isDark || amoledBlack
    val colorScheme = if (dark) {
        darkColorScheme(
            primary = accent.color,
            onPrimary = onPrimaryColor,
            primaryContainer = accent.color.copy(alpha = 0.2f),
            onPrimaryContainer = Color.White,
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
            primary = accent.color,
            onPrimary = onPrimaryColor,
            primaryContainer = accent.color.copy(alpha = 0.15f),
            onPrimaryContainer = accent.color,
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
        LocalThemeIsDark provides dark,
        LocalAmoledBlack provides amoledBlack,
        LocalBottomBarStyle provides bottomBarStyle,
        LocalBlurGlassEnabled provides (blurGlassEnabled && !amoledBlack),
        LocalCard3DDepth provides (card3DDepth && !amoledBlack),
        LocalAuroraBackground provides (auroraBackground && !amoledBlack),
        LocalShowLabels provides showLabels,
        LocalAnimationSpeedScale provides animationSpeedScale
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
