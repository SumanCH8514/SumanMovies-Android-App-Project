package com.sumanonline.sumanmovies.ui.screens.player.gesture

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import kotlin.math.roundToInt

class PlayerVolumeController(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private var lastAppliedStreamVolume: Int = Int.MIN_VALUE
    private var receiverRegistered: Boolean = false
    private var externalListener: ((Float, Int, Boolean) -> Unit)? = null

    private val volumeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            if (action == "android.media.VOLUME_CHANGED_ACTION" ||
                action == AudioManager.ACTION_AUDIO_BECOMING_NOISY
            ) {
                val fraction = getCurrentVolumeFraction()
                val percent = GestureMath.fractionToPercent(fraction)
                val muted = isMuted()
                lastAppliedStreamVolume = getCurrentStreamVolume()
                externalListener?.invoke(fraction, percent, muted)
            }
        }
    }

    fun isVolumeFixed(): Boolean {
        return audioManager?.isVolumeFixed ?: true
    }

    fun getMinStreamVolume(): Int {
        val am = audioManager ?: return 0
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            am.getStreamMinVolume(AudioManager.STREAM_MUSIC)
        } else {
            0
        }
    }

    fun getMaxStreamVolume(): Int {
        return (audioManager?.getStreamMaxVolume(AudioManager.STREAM_MUSIC) ?: 15).coerceAtLeast(1)
    }

    fun getCurrentStreamVolume(): Int {
        return audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: 0
    }

    fun getCurrentVolumeFraction(): Float {
        val minVol = getMinStreamVolume()
        val maxVol = getMaxStreamVolume()
        val span = (maxVol - minVol).coerceAtLeast(1)
        val cur = getCurrentStreamVolume().coerceIn(minVol, maxVol)
        return ((cur - minVol).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    fun isMuted(): Boolean {
        val am = audioManager ?: return false
        return getCurrentStreamVolume() <= getMinStreamVolume() || am.isStreamMute(AudioManager.STREAM_MUSIC)
    }

    fun syncBaseline() {
        lastAppliedStreamVolume = getCurrentStreamVolume()
    }

    fun setVolumeFromFraction(fraction: Float): Pair<Float, Int> {
        val am = audioManager ?: return 0f to 0
        val clamped = fraction.coerceIn(0f, 1f)
        if (isVolumeFixed()) {
            val current = getCurrentVolumeFraction()
            return current to GestureMath.fractionToPercent(current)
        }

        val minVol = getMinStreamVolume()
        val maxVol = getMaxStreamVolume()
        val span = (maxVol - minVol).coerceAtLeast(1)
        val targetIndex = (minVol + clamped * span).roundToInt().coerceIn(minVol, maxVol)

        if (targetIndex != lastAppliedStreamVolume) {
            try {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
                lastAppliedStreamVolume = targetIndex
            } catch (_: SecurityException) {
            } catch (_: Exception) {
            }
        }

        val appliedFraction = ((getCurrentStreamVolume() - minVol).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        return clamped to GestureMath.fractionToPercent(appliedFraction)
    }

    fun syncToFractionSilently(fraction: Float) {
        val am = audioManager ?: return
        if (isVolumeFixed()) return
        val clamped = fraction.coerceIn(0f, 1f)
        val minVol = getMinStreamVolume()
        val maxVol = getMaxStreamVolume()
        val span = (maxVol - minVol).coerceAtLeast(1)
        val targetIndex = (minVol + clamped * span).roundToInt().coerceIn(minVol, maxVol)
        if (targetIndex != getCurrentStreamVolume()) {
            try {
                am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0)
                lastAppliedStreamVolume = targetIndex
            } catch (_: Exception) {
            }
        }
    }

    fun registerExternalVolumeObserver(onChanged: (Float, Int, Boolean) -> Unit) {
        externalListener = onChanged
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(volumeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                appContext.registerReceiver(volumeReceiver, filter)
            }
            receiverRegistered = true
        } catch (_: Exception) {
            receiverRegistered = false
        }
    }

    fun unregisterExternalVolumeObserver() {
        externalListener = null
        if (!receiverRegistered) return
        try {
            appContext.unregisterReceiver(volumeReceiver)
        } catch (_: Exception) {
        } finally {
            receiverRegistered = false
        }
    }
}
