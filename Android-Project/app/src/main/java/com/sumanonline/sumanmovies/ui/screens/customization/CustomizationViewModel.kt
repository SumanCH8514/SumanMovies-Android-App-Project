package com.sumanonline.sumanmovies.ui.screens.customization

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.local.AppPreferencesManager
import com.sumanonline.sumanmovies.ui.theme.AppAccent
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

enum class AppearanceMode {
    DEVICE,
    DARK,
    LIGHT
}

enum class HomeTabsStyle {
    SEGMENTED,
    TOP_GLASS
}

enum class PlayerUiStyle {
    MODERN,
    CLASSIC
}

enum class BottomBarStyle(val title: String, val subtitle: String, val isFloating: Boolean, val hasGlow: Boolean) {
    CLASSIC_GLOW_OFF("Classic · Glow off", "Docked bottom bar", false, false),
    CLASSIC_GLOW_ON("Classic · Glow on", "Docked bar with accent glow", false, true),
    FLOATING_GLOW_OFF("Floating · Glow off", "Floating pill bar", true, false),
    FLOATING_GLOW_ON("Floating · Glow on", "Floating pill with accent glow", true, true)
}

enum class AnimationSpeed(val label: String, val scale: Float) {
    OFF("Off", 0f),
    FAST("Fast", 0.5f),
    NORMAL("Normal", 1.0f),
    SMOOTH("Smooth", 1.6f)
}

data class CustomizationUiState(
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
    val homeTabsStyle: HomeTabsStyle = HomeTabsStyle.SEGMENTED,
    val selectedAccent: AppAccent = AppAccent.SUNSET_GOLD,
    val applyPaletteToPlayer: Boolean = true,
    val selectedLanguage: String = "en-US",
    val playerUiStyle: PlayerUiStyle = PlayerUiStyle.MODERN,
    val amoledBlack: Boolean = false,
    val bottomBarStyle: BottomBarStyle = BottomBarStyle.CLASSIC_GLOW_OFF,
    val blurAndGlassEffect: Boolean = false,
    val card3DDepth: Boolean = false,
    val auroraBackground: Boolean = false,
    val showLabels: Boolean = true,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL
)

class CustomizationViewModel(
    private val preferencesManager: AppPreferencesManager
) : ViewModel() {

    private data class DisplayOptions(
        val amoled: Boolean,
        val barStyle: BottomBarStyle,
        val glass: Boolean,
        val depth: Boolean
    )

    val previewProvider = preferencesManager.directPlayerProvider

    val uiState: StateFlow<CustomizationUiState> = combine(
        combine(
            preferencesManager.appearanceMode,
            preferencesManager.homeTabsStyle,
            preferencesManager.selectedAccent
        ) { mode, style, accent -> Triple(mode, style, accent) },
        combine(
            preferencesManager.applyPaletteToPlayer,
            preferencesManager.selectedLanguage,
            preferencesManager.playerUiStyle
        ) { playerPalette, lang, playerStyle -> Triple(playerPalette, lang, playerStyle) },
        combine(
            preferencesManager.amoledBlack,
            preferencesManager.bottomBarStyle,
            preferencesManager.blurAndGlassEffect,
            preferencesManager.card3DDepth
        ) { amoled, barStyle, blurGlass, depth3d ->
            DisplayOptions(amoled, barStyle, blurGlass, depth3d)
        },
        combine(
            preferencesManager.auroraBackground,
            preferencesManager.showLabels,
            preferencesManager.animationSpeed
        ) { aurora, labels, animSpeed ->
            Triple(aurora, labels, animSpeed)
        }
    ) { (mode, style, accent), (playerPalette, lang, playerStyle), display, (aurora, labels, animSpeed) ->
        CustomizationUiState(
            appearanceMode = mode,
            homeTabsStyle = style,
            selectedAccent = accent,
            applyPaletteToPlayer = playerPalette,
            selectedLanguage = lang,
            playerUiStyle = playerStyle,
            amoledBlack = display.amoled,
            bottomBarStyle = display.barStyle,
            blurAndGlassEffect = display.glass,
            card3DDepth = display.depth,
            auroraBackground = aurora,
            showLabels = labels,
            animationSpeed = animSpeed
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = CustomizationUiState(
            appearanceMode = preferencesManager.appearanceMode.value,
            homeTabsStyle = preferencesManager.homeTabsStyle.value,
            selectedAccent = preferencesManager.selectedAccent.value,
            applyPaletteToPlayer = preferencesManager.applyPaletteToPlayer.value,
            selectedLanguage = preferencesManager.selectedLanguage.value,
            playerUiStyle = preferencesManager.playerUiStyle.value,
            amoledBlack = preferencesManager.amoledBlack.value,
            bottomBarStyle = preferencesManager.bottomBarStyle.value,
            blurAndGlassEffect = preferencesManager.blurAndGlassEffect.value,
            card3DDepth = preferencesManager.card3DDepth.value,
            auroraBackground = preferencesManager.auroraBackground.value,
            showLabels = preferencesManager.showLabels.value,
            animationSpeed = preferencesManager.animationSpeed.value
        )
    )

    fun setAppearanceMode(mode: AppearanceMode) {
        preferencesManager.setAppearanceMode(mode)
    }

    fun setHomeTabsStyle(style: HomeTabsStyle) {
        preferencesManager.setHomeTabsStyle(style)
    }

    fun setPlayerUiStyle(style: PlayerUiStyle) {
        preferencesManager.setPlayerUiStyle(style)
    }

    fun setAccent(accent: AppAccent) {
        preferencesManager.setSelectedAccent(accent)
    }

    fun toggleApplyPaletteToPlayer() {
        preferencesManager.setApplyPaletteToPlayer(!preferencesManager.applyPaletteToPlayer.value)
    }

    fun setLanguage(lang: String) {
        preferencesManager.setSelectedLanguage(lang)
    }

    fun setAmoledBlack(enabled: Boolean) {
        preferencesManager.setAmoledBlack(enabled)
    }

    fun setBottomBarStyle(style: BottomBarStyle) {
        preferencesManager.setBottomBarStyle(style)
    }

    fun setBlurAndGlassEffect(enabled: Boolean) {
        preferencesManager.setBlurAndGlassEffect(enabled)
    }

    fun setCard3DDepth(enabled: Boolean) {
        preferencesManager.setCard3DDepth(enabled)
    }

    fun setAuroraBackground(enabled: Boolean) {
        preferencesManager.setAuroraBackground(enabled)
    }

    fun setShowLabels(enabled: Boolean) {
        preferencesManager.setShowLabels(enabled)
    }

    fun setAnimationSpeed(speed: AnimationSpeed) {
        preferencesManager.setAnimationSpeed(speed)
    }
}
