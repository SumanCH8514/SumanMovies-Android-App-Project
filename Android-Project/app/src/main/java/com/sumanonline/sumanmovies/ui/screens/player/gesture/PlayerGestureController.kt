package com.sumanonline.sumanmovies.ui.screens.player.gesture

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.hypot

private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}

@Stable
class PlayerGestureStateHolder(
    private val volumeController: PlayerVolumeController,
    private val brightnessController: PlayerBrightnessController,
    private val scope: CoroutineScope,
    val isTouchSupported: Boolean
) {
    var uiState by mutableStateOf(
        PlayerGestureUiState(
            brightnessFraction = brightnessController.getCurrentBrightnessFraction(),
            brightnessPercent = GestureMath.fractionToPercent(
                brightnessController.getCurrentBrightnessFraction()
            ),
            volumeFraction = volumeController.getCurrentVolumeFraction(),
            volumePercent = GestureMath.fractionToPercent(
                volumeController.getCurrentVolumeFraction()
            ),
            isVolumeMuted = volumeController.isMuted(),
            isFixedVolumeDevice = volumeController.isVolumeFixed()
        )
    )
        private set

    private var dismissJob: Job? = null
    private var singleTapJob: Job? = null
    private var initialGestureValue: Float = 0.5f

    @Volatile
    private var suppressExternalBroadcastSyncUntilMs: Long = 0L

    var onVolumeGestureFractionChanged: ((Float) -> Unit)? = null
    var onHardwareVolumeFractionChanged: ((Float) -> Unit)? = null

    fun startPendingTouch(zone: GestureZone) {
        if (zone == GestureZone.LEFT) {
            brightnessController.captureOriginalIfNeeded()
            initialGestureValue = brightnessController.getCurrentBrightnessFraction()
        } else {
            volumeController.syncBaseline()
            initialGestureValue = volumeController.getCurrentVolumeFraction()
        }
        uiState = uiState.copy(phase = PlayerGesturePhase.TOUCH_PENDING)
    }

    fun lockVerticalPhase(zone: GestureZone) {
        dismissJob?.cancel()
        val phase = if (zone == GestureZone.LEFT) {
            PlayerGesturePhase.BRIGHTNESS_ADJUSTING
        } else {
            PlayerGesturePhase.VOLUME_ADJUSTING
        }
        val feedback = if (zone == GestureZone.LEFT) {
            ActiveGestureFeedback.BRIGHTNESS
        } else {
            ActiveGestureFeedback.VOLUME
        }
        uiState = uiState.copy(
            phase = phase,
            activeFeedback = feedback,
            isIndicatorVisible = true
        )
    }

    fun markHorizontalPhase() {
        uiState = uiState.copy(phase = PlayerGesturePhase.HORIZONTAL_GESTURE)
    }

    fun updateVerticalDrag(
        initialTouchY: Float,
        currentTouchY: Float,
        viewportHeightPx: Float
    ) {
        when (uiState.phase) {
            PlayerGesturePhase.BRIGHTNESS_ADJUSTING -> {
                val target = GestureMath.computeTargetFraction(
                    initialValue = initialGestureValue,
                    initialTouchY = initialTouchY,
                    currentTouchY = currentTouchY,
                    viewportHeightPx = viewportHeightPx,
                    minValue = GestureConfiguration.MIN_BRIGHTNESS_FRACTION,
                    maxValue = GestureConfiguration.MAX_BRIGHTNESS_FRACTION
                )
                val applied = brightnessController.setBrightnessFraction(target)
                uiState = uiState.copy(
                    activeFeedback = ActiveGestureFeedback.BRIGHTNESS,
                    brightnessFraction = applied,
                    brightnessPercent = GestureMath.fractionToPercent(applied),
                    isIndicatorVisible = true
                )
            }
            PlayerGesturePhase.VOLUME_ADJUSTING -> {
                val target = GestureMath.computeTargetFraction(
                    initialValue = initialGestureValue,
                    initialTouchY = initialTouchY,
                    currentTouchY = currentTouchY,
                    viewportHeightPx = viewportHeightPx,
                    minValue = 0f,
                    maxValue = 1f
                )
                val (trackedFraction, appliedPercent) = volumeController.setVolumeFromFraction(target)
                val muted = appliedPercent == 0 || volumeController.isMuted()
                uiState = uiState.copy(
                    activeFeedback = ActiveGestureFeedback.VOLUME,
                    volumeFraction = trackedFraction,
                    volumePercent = appliedPercent,
                    isVolumeMuted = muted,
                    isFixedVolumeDevice = volumeController.isVolumeFixed(),
                    isIndicatorVisible = true
                )
                onVolumeGestureFractionChanged?.invoke(trackedFraction)
            }
            else -> Unit
        }
    }

    fun endGesture() {
        val wasAdjusting = uiState.phase == PlayerGesturePhase.BRIGHTNESS_ADJUSTING ||
            uiState.phase == PlayerGesturePhase.VOLUME_ADJUSTING
        uiState = uiState.copy(phase = PlayerGesturePhase.IDLE)
        if (wasAdjusting || uiState.isIndicatorVisible) {
            scheduleIndicatorDismiss()
        }
    }

    fun hideIndicator() {
        dismissJob?.cancel()
        if (uiState.isIndicatorVisible) {
            uiState = uiState.copy(isIndicatorVisible = false)
        }
    }

    fun cancelActiveGesture() {
        dismissJob?.cancel()
        uiState = uiState.copy(
            phase = PlayerGesturePhase.CANCELLED,
            isIndicatorVisible = false
        )
    }

    fun onExternalVolumeChanged(fraction: Float, percent: Int, muted: Boolean) {
        uiState = uiState.copy(
            volumeFraction = fraction,
            volumePercent = percent,
            isVolumeMuted = muted,
            isFixedVolumeDevice = volumeController.isVolumeFixed()
        )
        if (System.currentTimeMillis() > suppressExternalBroadcastSyncUntilMs &&
            uiState.phase != PlayerGesturePhase.VOLUME_ADJUSTING
        ) {
            onHardwareVolumeFractionChanged?.invoke(fraction)
        }
    }

    fun applyRemoteVolumeSync(fraction: Float) {
        val clamped = fraction.coerceIn(0f, 1f)
        suppressExternalBroadcastSyncUntilMs = System.currentTimeMillis() + 600L
        volumeController.syncToFractionSilently(clamped)
        uiState = uiState.copy(
            volumeFraction = clamped,
            volumePercent = GestureMath.fractionToPercent(clamped),
            isVolumeMuted = clamped <= 0.01f
        )
    }

    fun cancelPendingDismiss() {
        dismissJob?.cancel()
        singleTapJob?.cancel()
    }

    fun scheduleSingleTap(action: () -> Unit) {
        singleTapJob?.cancel()
        singleTapJob = scope.launch {
            delay(GestureConfiguration.DOUBLE_TAP_TIMEOUT_MS)
            action()
        }
    }

    fun cancelPendingSingleTap() {
        singleTapJob?.cancel()
    }

    private fun scheduleIndicatorDismiss() {
        dismissJob?.cancel()
        dismissJob = scope.launch {
            delay(GestureConfiguration.INDICATOR_DISMISS_DELAY_MS)
            uiState = uiState.copy(isIndicatorVisible = false)
        }
    }
}

@Composable
fun rememberPlayerGestureStateHolder(
    isLocked: Boolean = false,
    isInPipMode: Boolean = false,
    restoreBrightnessOnDispose: Boolean = true
): PlayerGestureStateHolder {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivityOrNull() }
    val coroutineScope = rememberCoroutineScope()

    val isTouchSupported = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
    }

    val volumeController = remember(context) { PlayerVolumeController(context) }
    val brightnessController = remember(activity) { PlayerBrightnessController(activity) }

    val holder = remember(volumeController, brightnessController, isTouchSupported) {
        PlayerGestureStateHolder(
            volumeController = volumeController,
            brightnessController = brightnessController,
            scope = coroutineScope,
            isTouchSupported = isTouchSupported
        )
    }

    LaunchedEffect(isLocked, isInPipMode) {
        if (isLocked || isInPipMode) {
            holder.cancelActiveGesture()
        }
    }

    LaunchedEffect(
        holder.uiState.isIndicatorVisible,
        holder.uiState.phase,
        holder.uiState.brightnessPercent,
        holder.uiState.volumePercent
    ) {
        val current = holder.uiState
        val isActivelyDragging = current.phase == PlayerGesturePhase.BRIGHTNESS_ADJUSTING ||
            current.phase == PlayerGesturePhase.VOLUME_ADJUSTING
        if (current.isIndicatorVisible && !isActivelyDragging) {
            delay(GestureConfiguration.INDICATOR_DISMISS_DELAY_MS)
            holder.hideIndicator()
        }
    }

    DisposableEffect(volumeController, brightnessController, restoreBrightnessOnDispose) {
        volumeController.registerExternalVolumeObserver { fraction, percent, muted ->
            holder.onExternalVolumeChanged(fraction, percent, muted)
        }
        onDispose {
            holder.cancelPendingDismiss()
            volumeController.unregisterExternalVolumeObserver()
            if (restoreBrightnessOnDispose && activity?.isChangingConfigurations != true) {
                brightnessController.restoreOriginalBrightness()
            }
        }
    }

    return holder
}

@Composable
fun Modifier.playerSurfaceGestures(
    gestureHolder: PlayerGestureStateHolder,
    enabled: Boolean = true,
    verticalGesturesEnabled: Boolean = true,
    isLocked: Boolean = false,
    isInPipMode: Boolean = false,
    onSingleTap: () -> Unit,
    onDoubleTap: (offset: Offset, viewportSize: IntSize) -> Unit
): Modifier {
    val currentOnSingleTap by rememberUpdatedState(onSingleTap)
    val currentOnDoubleTap by rememberUpdatedState(onDoubleTap)

    return this.then(
        Modifier.pointerInput(gestureHolder, enabled, verticalGesturesEnabled, isLocked, isInPipMode) {
            val edgeGuardPx = GestureConfiguration.EDGE_INSET_GUARD_DP * density
            var lastTapTimeMs = 0L

            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = true)
                if (!enabled || isInPipMode) return@awaitEachGesture

                val viewportSize = size
                val startX = down.position.x
                val startY = down.position.y
                val nearEdge = startY < edgeGuardPx || startY > (viewportSize.height - edgeGuardPx)
                val canVerticalSwipe = verticalGesturesEnabled && gestureHolder.isTouchSupported && !isLocked && !nearEdge

                val lockedZone = GestureMath.resolveGestureZone(
                    touchX = startX,
                    viewportWidthPx = viewportSize.width.toFloat()
                )
                if (canVerticalSwipe) {
                    gestureHolder.startPendingTouch(lockedZone)
                }

                val touchSlop = viewConfiguration.touchSlop
                var movedBeyondSlop = false
                var cancelled = false
                var upPosition = down.position

                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val activePointers = event.changes.count { it.pressed }
                        if (activePointers > 1) {
                            if (canVerticalSwipe) {
                                gestureHolder.cancelActiveGesture()
                            }
                            cancelled = true
                            break
                        }

                        val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                        if (change == null) {
                            cancelled = true
                            break
                        }

                        if (!change.pressed) {
                            upPosition = change.position
                            if (gestureHolder.uiState.phase == PlayerGesturePhase.BRIGHTNESS_ADJUSTING ||
                                gestureHolder.uiState.phase == PlayerGesturePhase.VOLUME_ADJUSTING
                            ) {
                                change.consume()
                            } else if (change.isConsumed) {
                                cancelled = true
                            }
                            break
                        }

                        if (change.isConsumed &&
                            gestureHolder.uiState.phase == PlayerGesturePhase.TOUCH_PENDING
                        ) {
                            cancelled = true
                            break
                        }

                        val dx = change.position.x - startX
                        val dy = change.position.y - startY
                        val distance = hypot(dx, dy)

                        if (!movedBeyondSlop && distance > touchSlop) {
                            movedBeyondSlop = true
                            gestureHolder.cancelPendingSingleTap()
                            if (canVerticalSwipe &&
                                abs(dy) > abs(dx) * GestureConfiguration.VERTICAL_AXIS_DOMINANCE_RATIO
                            ) {
                                gestureHolder.lockVerticalPhase(lockedZone)
                                change.consume()
                            } else {
                                if (canVerticalSwipe) {
                                    gestureHolder.markHorizontalPhase()
                                }
                            }
                        }

                        if (canVerticalSwipe &&
                            (gestureHolder.uiState.phase == PlayerGesturePhase.BRIGHTNESS_ADJUSTING ||
                                gestureHolder.uiState.phase == PlayerGesturePhase.VOLUME_ADJUSTING)
                        ) {
                            gestureHolder.updateVerticalDrag(
                                initialTouchY = startY,
                                currentTouchY = change.position.y,
                                viewportHeightPx = viewportSize.height.toFloat()
                            )
                            change.consume()
                        }
                    }
                } finally {
                    if (canVerticalSwipe) {
                        if (cancelled) {
                            gestureHolder.cancelActiveGesture()
                        } else {
                            gestureHolder.endGesture()
                        }
                    }
                }

                if (!movedBeyondSlop && !cancelled && !isLocked) {
                    val now = System.currentTimeMillis()
                    if (now - lastTapTimeMs <= GestureConfiguration.DOUBLE_TAP_TIMEOUT_MS) {
                        gestureHolder.cancelPendingSingleTap()
                        lastTapTimeMs = 0L
                        currentOnDoubleTap(upPosition, viewportSize)
                    } else {
                        lastTapTimeMs = now
                        gestureHolder.scheduleSingleTap { currentOnSingleTap() }
                    }
                }
            }
        }
    )
}
