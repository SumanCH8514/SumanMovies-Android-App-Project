package com.sumanonline.sumanmovies.ui.screens.player.gesture

import com.sumanonline.sumanmovies.ui.theme.amoledSurface

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.BrightnessMedium
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.ui.theme.LocalPlayerAccent

@Composable
fun GestureFeedbackOverlay(
    state: PlayerGestureUiState,
    modifier: Modifier = Modifier
) {
    val accent = LocalPlayerAccent.current

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = state.isIndicatorVisible && state.activeFeedback == ActiveGestureFeedback.BRIGHTNESS,
            enter = fadeIn(animationSpec = tween(GestureConfiguration.FADE_IN_DURATION_MS)),
            exit = fadeOut(animationSpec = tween(GestureConfiguration.FADE_OUT_DURATION_MS)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 24.dp)
        ) {
            val icon = when {
                state.brightnessPercent >= 66 -> Icons.Default.BrightnessHigh
                state.brightnessPercent >= 28 -> Icons.Default.BrightnessMedium
                else -> Icons.Default.BrightnessLow
            }
            VerticalGesturePill(
                icon = icon,
                progress = state.brightnessFraction,
                percent = state.brightnessPercent,
                label = "Brightness",
                accentColor = accent,
                accessibilityDescription = "Brightness ${state.brightnessPercent} percent"
            )
        }

        AnimatedVisibility(
            visible = state.isIndicatorVisible && state.activeFeedback == ActiveGestureFeedback.VOLUME,
            enter = fadeIn(animationSpec = tween(GestureConfiguration.FADE_IN_DURATION_MS)),
            exit = fadeOut(animationSpec = tween(GestureConfiguration.FADE_OUT_DURATION_MS)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 24.dp)
        ) {
            val icon = when {
                state.isVolumeMuted || state.volumePercent == 0 -> Icons.AutoMirrored.Filled.VolumeOff
                state.volumePercent <= 25 -> Icons.AutoMirrored.Filled.VolumeMute
                state.volumePercent <= 65 -> Icons.AutoMirrored.Filled.VolumeDown
                else -> Icons.AutoMirrored.Filled.VolumeUp
            }
            val label = when {
                state.isFixedVolumeDevice -> "Fixed"
                state.isVolumeMuted || state.volumePercent == 0 -> "Muted"
                else -> "Volume"
            }
            VerticalGesturePill(
                icon = icon,
                progress = state.volumeFraction,
                percent = state.volumePercent,
                label = label,
                accentColor = accent,
                accessibilityDescription = "Volume ${state.volumePercent} percent"
            )
        }
    }
}

@Composable
private fun VerticalGesturePill(
    icon: ImageVector,
    progress: Float,
    percent: Int,
    label: String,
    accentColor: Color,
    accessibilityDescription: String
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 70),
        label = "gestureProgressFill"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .width(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(amoledSurface(Color(0xCC111319)))
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), RoundedCornerShape(16.dp))
            .padding(vertical = 12.dp, horizontal = 8.dp)
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = accessibilityDescription
            }
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .width(6.dp)
                .height(110.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(animatedProgress)
                    .clip(RoundedCornerShape(3.dp))
                    .background(accentColor)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "$percent%",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = label,
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
