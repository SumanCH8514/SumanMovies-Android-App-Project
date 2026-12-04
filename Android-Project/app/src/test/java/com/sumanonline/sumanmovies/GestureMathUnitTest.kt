package com.sumanonline.sumanmovies

import com.sumanonline.sumanmovies.ui.screens.player.gesture.GestureConfiguration
import com.sumanonline.sumanmovies.ui.screens.player.gesture.GestureMath
import com.sumanonline.sumanmovies.ui.screens.player.gesture.GestureZone
import org.junit.Assert.assertEquals
import org.junit.Test

class GestureMathUnitTest {

    @Test
    fun upwardSwipeIncreasesValueAndClampsToMax() {
        val result = GestureMath.computeTargetFraction(
            initialValue = 0.50f,
            initialTouchY = 600f,
            currentTouchY = 300f,
            viewportHeightPx = 1000f,
            minValue = GestureConfiguration.MIN_BRIGHTNESS_FRACTION,
            maxValue = GestureConfiguration.MAX_BRIGHTNESS_FRACTION
        )
        assertEquals(0.9615f, result, 0.005f)

        val clampedMax = GestureMath.computeTargetFraction(
            initialValue = 0.80f,
            initialTouchY = 800f,
            currentTouchY = 100f,
            viewportHeightPx = 1000f,
            minValue = 0f,
            maxValue = 1f
        )
        assertEquals(1.0f, clampedMax, 0.0001f)
    }

    @Test
    fun downwardSwipeDecreasesBrightnessAndRespectsSafeMinimum() {
        val clampedMin = GestureMath.computeTargetFraction(
            initialValue = 0.30f,
            initialTouchY = 200f,
            currentTouchY = 900f,
            viewportHeightPx = 1000f,
            minValue = GestureConfiguration.MIN_BRIGHTNESS_FRACTION,
            maxValue = GestureConfiguration.MAX_BRIGHTNESS_FRACTION
        )
        assertEquals(GestureConfiguration.MIN_BRIGHTNESS_FRACTION, clampedMin, 0.0001f)
    }

    @Test
    fun downwardVolumeSwipeCanReachZero() {
        val zeroVolume = GestureMath.computeTargetFraction(
            initialValue = 0.40f,
            initialTouchY = 100f,
            currentTouchY = 800f,
            viewportHeightPx = 1000f,
            minValue = 0f,
            maxValue = 1f
        )
        assertEquals(0.0f, zeroVolume, 0.0001f)
        assertEquals(0, GestureMath.fractionToPercent(zeroVolume))
    }

    @Test
    fun resolvesLeftAndRightGestureZonesFromViewportWidth() {
        assertEquals(GestureZone.LEFT, GestureMath.resolveGestureZone(100f, 1080f))
        assertEquals(GestureZone.LEFT, GestureMath.resolveGestureZone(539f, 1080f))
        assertEquals(GestureZone.RIGHT, GestureMath.resolveGestureZone(540f, 1080f))
        assertEquals(GestureZone.RIGHT, GestureMath.resolveGestureZone(980f, 1080f))
    }

    @Test
    fun zeroViewportHeightReturnsClampedInitialValue() {
        val safe = GestureMath.computeTargetFraction(
            initialValue = 0.45f,
            initialTouchY = 100f,
            currentTouchY = 50f,
            viewportHeightPx = 0f,
            minValue = 0.05f,
            maxValue = 1f
        )
        assertEquals(0.45f, safe, 0.0001f)
    }
}
