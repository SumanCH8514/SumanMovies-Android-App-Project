package com.sumanonline.sumanmovies.ui.screens.player.gesture

import kotlin.math.roundToInt

enum class PlayerGesturePhase {
    IDLE,
    TOUCH_PENDING,
    BRIGHTNESS_ADJUSTING,
    VOLUME_ADJUSTING,
    HORIZONTAL_GESTURE,
    CANCELLED
}

enum class GestureZone {
    LEFT,
    RIGHT
}

enum class ActiveGestureFeedback {
    NONE,
    BRIGHTNESS,
    VOLUME
}

data class PlayerGestureUiState(
    val phase: PlayerGesturePhase = PlayerGesturePhase.IDLE,
    val activeFeedback: ActiveGestureFeedback = ActiveGestureFeedback.NONE,
    val brightnessFraction: Float = 0.5f,
    val brightnessPercent: Int = 50,
    val volumeFraction: Float = 0.5f,
    val volumePercent: Int = 50,
    val isVolumeMuted: Boolean = false,
    val isFixedVolumeDevice: Boolean = false,
    val isIndicatorVisible: Boolean = false
)

object GestureMath {
    fun computeTargetFraction(
        initialValue: Float,
        initialTouchY: Float,
        currentTouchY: Float,
        viewportHeightPx: Float,
        minValue: Float = 0f,
        maxValue: Float = 1f,
        sensitivity: Float = GestureConfiguration.GESTURE_SENSITIVITY
    ): Float {
        if (viewportHeightPx <= 0f) return initialValue.coerceIn(minValue, maxValue)
        val swipeDelta = initialTouchY - currentTouchY
        val normalizedDelta = swipeDelta / viewportHeightPx
        return (initialValue + normalizedDelta * sensitivity).coerceIn(minValue, maxValue)
    }

    fun resolveGestureZone(touchX: Float, viewportWidthPx: Float): GestureZone {
        return if (touchX < viewportWidthPx * 0.5f) GestureZone.LEFT else GestureZone.RIGHT
    }

    fun fractionToPercent(fraction: Float): Int {
        return (fraction.coerceIn(0f, 1f) * 100f).roundToInt().coerceIn(0, 100)
    }
}
