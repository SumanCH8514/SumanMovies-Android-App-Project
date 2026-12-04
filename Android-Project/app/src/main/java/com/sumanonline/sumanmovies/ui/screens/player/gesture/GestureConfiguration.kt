package com.sumanonline.sumanmovies.ui.screens.player.gesture

object GestureConfiguration {
    const val MIN_BRIGHTNESS_FRACTION = 0.05f
    const val MAX_BRIGHTNESS_FRACTION = 1.0f
    const val SWIPE_RANGE_VIEWPORT_FRACTION = 0.65f
    const val GESTURE_SENSITIVITY = 1.0f / SWIPE_RANGE_VIEWPORT_FRACTION
    const val VERTICAL_AXIS_DOMINANCE_RATIO = 1.15f
    const val INDICATOR_DISMISS_DELAY_MS = 850L
    const val FADE_IN_DURATION_MS = 150
    const val FADE_OUT_DURATION_MS = 220
    const val EDGE_INSET_GUARD_DP = 24f
    const val DOUBLE_TAP_TIMEOUT_MS = 240L
}
