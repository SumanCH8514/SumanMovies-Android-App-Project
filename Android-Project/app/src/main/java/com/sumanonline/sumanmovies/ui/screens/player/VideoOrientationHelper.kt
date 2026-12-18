package com.sumanonline.sumanmovies.ui.screens.player

import android.content.pm.ActivityInfo
import androidx.media3.common.VideoSize

enum class VideoOrientationHint {
    PORTRAIT,
    LANDSCAPE,
    NEUTRAL
}

object VideoOrientationHelper {

    fun computeDisplayAspectRatio(videoSize: VideoSize): Float? {
        if (videoSize.width <= 0 || videoSize.height <= 0) return null
        val rot = ((videoSize.unappliedRotationDegrees % 360) + 360) % 360
        val effectiveW = if (rot == 90 || rot == 270) videoSize.height else videoSize.width
        val effectiveH = if (rot == 90 || rot == 270) videoSize.width else videoSize.height
        val par = if (videoSize.pixelWidthHeightRatio > 0f && !videoSize.pixelWidthHeightRatio.isNaN()) {
            videoSize.pixelWidthHeightRatio
        } else {
            1f
        }
        val displayW = effectiveW.toFloat() * par
        val displayH = effectiveH.toFloat()
        if (displayW <= 0f || displayH <= 0f) return null
        return displayW / displayH
    }

    fun classifyVideoOrientation(displayAspectRatio: Float?): VideoOrientationHint {
        if (displayAspectRatio == null || displayAspectRatio <= 0f || displayAspectRatio.isNaN()) {
            return VideoOrientationHint.NEUTRAL
        }
        return when {
            displayAspectRatio < 0.95f -> VideoOrientationHint.PORTRAIT
            displayAspectRatio > 1.05f -> VideoOrientationHint.LANDSCAPE
            else -> VideoOrientationHint.NEUTRAL
        }
    }

    fun targetActivityOrientation(hint: VideoOrientationHint): Int? {
        return when (hint) {
            VideoOrientationHint.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
            VideoOrientationHint.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            VideoOrientationHint.NEUTRAL -> null
        }
    }
}
