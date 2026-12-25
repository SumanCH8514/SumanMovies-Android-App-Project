package com.sumanonline.sumanmovies.ui.components

import com.sumanonline.sumanmovies.ui.theme.amoledSurface
import com.sumanonline.sumanmovies.ui.theme.LocalAnimationSpeedScale
import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark
import androidx.compose.ui.graphics.SolidColor

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun rememberProviderShimmerBrush(): Brush {
    // Skeletons need contrast even when AMOLED turns all card surfaces black.
    val dark = LocalThemeIsDark.current
    val base = if (dark) Color(0xFF292A32) else Color(0xFFD1D9E4)
    val highlight = if (dark) Color(0xFF484A56) else Color(0xFFEDF2F8)
    if (LocalAnimationSpeedScale.current <= 0f) return SolidColor(base)

    val transition = rememberInfiniteTransition(label = "provider_skeleton_shimmer")
    val translate by transition.animateFloat(
        initialValue = -350f,
        targetValue = 1250f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "provider_shimmer_offset"
    )
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(translate - 320f, translate - 220f),
        end = Offset(translate + 320f, translate + 220f)
    )
}

@Composable
fun ProviderPosterSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 0.68f
) {
    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspectRatio)
                .clip(RoundedCornerShape(10.dp))
                .background(brush)
        )
        Spacer(modifier = Modifier.height(7.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .height(10.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(brush)
        )
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.52f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(brush)
        )
    }
}

@Composable
fun ProviderPosterSkeletonGrid(
    modifier: Modifier = Modifier,
    columns: Int = 3,
    itemCount: Int = 12,
    aspectRatio: Float = 0.68f,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
) {
    val brush = rememberProviderShimmerBrush()
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier.fillMaxSize(),
        userScrollEnabled = false,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        items(itemCount) {
            ProviderPosterSkeletonCard(
                brush = brush,
                aspectRatio = aspectRatio
            )
        }
    }
}

@Composable
fun ProviderHomeSectionsSkeleton(
    modifier: Modifier = Modifier,
    sectionCount: Int = 3,
    cardWidth: Dp = 128.dp,
    aspectRatio: Float = 0.68f,
    contentPadding: PaddingValues = PaddingValues(vertical = 12.dp)
) {
    val brush = rememberProviderShimmerBrush()
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        userScrollEnabled = false,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        items(sectionCount) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(148.dp)
                            .height(16.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(brush)
                    )
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                LazyRow(
                    userScrollEnabled = false,
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(4) {
                        ProviderPosterSkeletonCard(
                            brush = brush,
                            aspectRatio = aspectRatio,
                            modifier = Modifier.width(cardWidth)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ProviderPaginationSkeletonRow(
    modifier: Modifier = Modifier,
    count: Int = 3,
    aspectRatio: Float = 0.68f
) {
    val brush = rememberProviderShimmerBrush()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        repeat(count) {
            ProviderPosterSkeletonCard(
                brush = brush,
                aspectRatio = aspectRatio,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ProviderChannelSkeletonList(
    modifier: Modifier = Modifier,
    itemCount: Int = 10,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
) {
    val brush = rememberProviderShimmerBrush()
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        userScrollEnabled = false,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(itemCount) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(amoledSurface(Color(0xFF131317)))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(brush)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.36f)
                            .height(9.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(brush)
                )
            }
        }
    }
}
