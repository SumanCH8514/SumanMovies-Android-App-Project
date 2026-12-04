package com.sumanonline.sumanmovies.ui.screens.player.gesture

import android.app.Activity
import android.provider.Settings
import android.view.WindowManager
import kotlin.math.abs

class PlayerBrightnessController(private val activity: Activity?) {
    private var originalWindowBrightness: Float = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    private var hasCapturedOriginal: Boolean = false
    private var sessionBrightnessFraction: Float? = null
    private var lastAppliedWindowBrightness: Float = -2f

    fun captureOriginalIfNeeded() {
        if (hasCapturedOriginal) return
        val window = activity?.window ?: return
        originalWindowBrightness = window.attributes.screenBrightness
        hasCapturedOriginal = true
    }

    fun getCurrentBrightnessFraction(): Float {
        sessionBrightnessFraction?.let { return it }
        val window = activity?.window
        val currentAttr = window?.attributes?.screenBrightness
            ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE

        if (currentAttr in 0f..1f) {
            return currentAttr.coerceIn(
                GestureConfiguration.MIN_BRIGHTNESS_FRACTION,
                GestureConfiguration.MAX_BRIGHTNESS_FRACTION
            )
        }

        val contentResolver = activity?.contentResolver
        val systemRaw = try {
            if (contentResolver != null) {
                Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            } else {
                128
            }
        } catch (_: Exception) {
            128
        }

        val normalized = if (systemRaw > 255) {
            (systemRaw.toFloat() / 4095f)
        } else {
            (systemRaw.toFloat() / 255f)
        }

        return normalized.coerceIn(
            GestureConfiguration.MIN_BRIGHTNESS_FRACTION,
            GestureConfiguration.MAX_BRIGHTNESS_FRACTION
        )
    }

    fun setBrightnessFraction(fraction: Float): Float {
        captureOriginalIfNeeded()
        val clamped = fraction.coerceIn(
            GestureConfiguration.MIN_BRIGHTNESS_FRACTION,
            GestureConfiguration.MAX_BRIGHTNESS_FRACTION
        )
        sessionBrightnessFraction = clamped

        val window = activity?.window ?: return clamped
        if (abs(clamped - lastAppliedWindowBrightness) >= 0.005f) {
            val lp = window.attributes
            lp.screenBrightness = clamped
            window.attributes = lp
            lastAppliedWindowBrightness = clamped
        }
        return clamped
    }

    fun restoreOriginalBrightness() {
        val window = activity?.window ?: return
        if (!hasCapturedOriginal) return
        val lp = window.attributes
        lp.screenBrightness = originalWindowBrightness
        window.attributes = lp
        lastAppliedWindowBrightness = -2f
    }
}
