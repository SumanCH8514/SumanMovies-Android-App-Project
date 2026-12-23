package com.sumanonline.sumanmovies.ui.components

import com.sumanonline.sumanmovies.ui.theme.amoledSurface

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import kotlinx.coroutines.launch

fun WatchHistoryEntity.toResumeMediaItem(): MediaItem {
    val parsedType = when (mediaType.uppercase()) {
        "SERIES" -> MediaType.SERIES
        "ANIME" -> MediaType.ANIME
        "DRAMA" -> MediaType.DRAMA
        "TV_CHANNEL" -> MediaType.TV_CHANNEL
        else -> MediaType.MOVIE
    }
    return MediaItem(
        id = mediaId,
        title = title,
        mediaType = parsedType,
        posterUrl = posterUrl,
        backdropUrl = backdropUrl,
        provider = providerName?.lowercase() ?: mediaId.substringBefore(":")
    )
}

@Composable
fun ProviderContinueWatchingSection(
    providerKey: String,
    mediaIdPrefix: String = providerKey.lowercase(),
    onResume: (WatchHistoryEntity) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Continue Watching",
    onRemove: ((WatchHistoryEntity) -> Unit)? = null
) {
    val repository = remember { SumanMoviesApp.get().mediaRepository }
    val scope = rememberCoroutineScope()
    val itemsFlow = remember(providerKey, mediaIdPrefix) {
        repository.getContinueWatchingByProviderFlow(providerKey, mediaIdPrefix)
    }
    val items by itemsFlow.collectAsState(initial = emptyList())

    AnimatedVisibility(
        visible = items.isNotEmpty(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items, key = { it.id }) { entity ->
                    ProviderContinueWatchingCard(
                        item = entity,
                        onResumeClick = { onResume(entity) },
                        onRemoveClick = {
                            if (onRemove != null) {
                                onRemove(entity)
                            } else {
                                scope.launch {
                                    repository.removeContinueWatchingItem(entity.id, entity.mediaId)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderContinueWatchingCard(
    item: WatchHistoryEntity,
    onResumeClick: () -> Unit,
    onRemoveClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(18.dp)
    val imageUrl = item.stillUrl?.takeIf { it.isNotBlank() }
        ?: item.backdropUrl?.takeIf { it.isNotBlank() }
        ?: item.posterUrl
    val timeLeftText = remember(item.positionMs, item.durationMs, item.isCompleted) {
        formatRemainingTime(item.positionMs, item.durationMs, item.isCompleted)
    }
    val subtitleText = remember(item.mediaType, item.seasonNumber, item.episodeNumber) {
        formatContinueWatchingSubtitle(item.mediaType, item.seasonNumber, item.episodeNumber)
    }
    val targetProgress = remember(item.positionMs, item.durationMs, item.isCompleted) {
        when {
            item.isCompleted -> 1f
            item.durationMs > 0L -> (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 320),
        label = "cw_progress"
    )

    Box(
        modifier = modifier
            .width(246.dp)
            .height(148.dp)
            .clip(cardShape)
            .background(amoledSurface(Color(0xFF141416)))
            .border(1.dp, Color.White.copy(alpha = 0.14f), cardShape)
            .clickable(onClick = onResumeClick)
    ) {
        if (!imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.48f),
                        0.38f to Color.Transparent,
                        0.55f to Color.Black.copy(alpha = 0.42f),
                        1.0f to Color.Black.copy(alpha = 0.90f)
                    )
                )
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.52f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Schedule,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = timeLeftText,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
                .size(32.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.52f))
                .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                .clickable(onClick = onRemoveClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Remove from Continue Watching",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Text(
                text = subtitleText,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.title.ifBlank { "Untitled" },
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            ) {
                val trackHeight = 5.dp.toPx()
                val trackTop = (size.height - trackHeight) / 2f
                val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                val fillWidth = (size.width * animatedProgress).coerceIn(0f, size.width)
                val thumbRadius = 4.2.dp.toPx()

                drawRoundRect(
                    color = Color.White.copy(alpha = 0.24f),
                    topLeft = Offset(0f, trackTop),
                    size = Size(size.width, trackHeight),
                    cornerRadius = corner
                )
                if (fillWidth > 0f) {
                    drawRoundRect(
                        color = Color(0xFFEAEAEA),
                        topLeft = Offset(0f, trackTop),
                        size = Size(fillWidth, trackHeight),
                        cornerRadius = corner
                    )
                    val thumbCenterX = fillWidth.coerceIn(thumbRadius, size.width - thumbRadius)
                    drawCircle(
                        color = Color.White,
                        radius = thumbRadius,
                        center = Offset(thumbCenterX, size.height / 2f)
                    )
                }
            }
        }
    }
}

private fun formatRemainingTime(positionMs: Long, durationMs: Long, isCompleted: Boolean): String {
    if (isCompleted) return "Watched"
    if (durationMs <= 0L || positionMs >= durationMs) return "Resume"
    val remainingMinutes = ((durationMs - positionMs) / 60_000L).coerceAtLeast(1L)
    return if (remainingMinutes >= 60L) {
        val hours = remainingMinutes / 60L
        val mins = remainingMinutes % 60L
        if (mins == 0L) "${hours}h left" else "${hours}h ${mins}m left"
    } else {
        "${remainingMinutes}m left"
    }
}

private fun formatContinueWatchingSubtitle(
    mediaType: String,
    seasonNumber: Int,
    episodeNumber: Int
): String {
    return when (mediaType.uppercase()) {
        "MOVIE" -> "Movie"
        "TV_CHANNEL" -> "Live TV"
        else -> {
            val s = seasonNumber.coerceAtLeast(1)
            val e = episodeNumber.coerceAtLeast(1)
            "S$s E$e"
        }
    }
}
