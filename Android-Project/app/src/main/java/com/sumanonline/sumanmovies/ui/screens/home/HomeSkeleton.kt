package com.sumanonline.sumanmovies.ui.screens.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated

@Composable
fun rememberHomeShimmerBrush(): Brush {
    val speed = com.sumanonline.sumanmovies.ui.theme.LocalAnimationSpeedScale.current
    if (speed <= 0f) return Brush.linearGradient(listOf(CardDark, CardElevated))
    val transition = rememberInfiniteTransition(label = "home_skeleton_shimmer")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = (1200 * speed).toInt().coerceAtLeast(1), easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "home_shimmer_offset"
    )
    val startOffset = (progress.value * 1400f) - 450f
    val shimmerColors = listOf(
        CardDark,
        CardElevated,
        BorderDark.copy(alpha = 0.65f),
        CardElevated,
        CardDark
    )
    return Brush.linearGradient(
        colors = shimmerColors,
        start = Offset(startOffset, startOffset * 0.35f),
        end = Offset(startOffset + 460f, (startOffset + 460f) * 0.35f)
    )
}

@Composable
internal fun HomeShelfSkeleton() {
    val brush = rememberHomeShimmerBrush()
    Column(Modifier.padding(vertical = 8.dp)) {
        Spacer(Modifier.padding(horizontal = 12.dp).width(178.dp).height(16.dp)
            .clip(RoundedCornerShape(5.dp)).background(brush))
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            repeat(3) {
                Spacer(Modifier.weight(1f).aspectRatio(0.93f).clip(RoundedCornerShape(7.dp)).background(brush))
            }
        }
    }
}
