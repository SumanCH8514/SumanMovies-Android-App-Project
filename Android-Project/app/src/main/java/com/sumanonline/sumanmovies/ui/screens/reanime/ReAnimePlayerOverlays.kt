@file:kotlin.OptIn(ExperimentalMaterial3Api::class)
@file:androidx.annotation.OptIn(UnstableApi::class)

package com.sumanonline.sumanmovies.ui.screens.reanime

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.models.ReAnimeAnimeDetails
import com.sumanonline.sumanmovies.data.models.ReAnimeEpisode
import com.sumanonline.sumanmovies.data.models.ReAnimeSeasonRelation
import com.sumanonline.sumanmovies.data.models.ReAnimeServerOption
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
internal fun ReAnimePlayerControlsOverlay(
    exoPlayer: ExoPlayer,
    state: ReAnimeDetailsUiState,
    details: ReAnimeAnimeDetails,
    isFullscreen: Boolean,
    isSeriesContent: Boolean,
    isPlaying: Boolean,
    isBuffering: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    isSubtitlesEnabled: Boolean,
    playbackSpeed: Float,
    currentPositionMs: Long,
    durationMs: Long,
    bufferedPositionMs: Long = 0L,
    isDraggingSlider: Boolean,
    sliderDragPosition: Long,
    onSliderDragChange: (Long) -> Unit,
    onSliderDragFinished: () -> Unit,
    epPadded: String,
    currentEpTitle: String?,
    activeAudioSummary: String,
    audioBadgeCode: String,
    subBadgeCode: String,
    qualityBadgeText: String,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenDownload: () -> Unit,
    onOpenQuality: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onOpenExternalPlayer: () -> Unit,
    onEnterPip: () -> Unit,
    isCasting: Boolean = false,
    castDeviceName: String? = null,
    onOpenCast: () -> Unit = {},
    onTogglePlayPause: (() -> Unit)? = null
) {
    val statusBarInset = if (isFullscreen) WindowInsets.statusBars.asPaddingValues().calculateTopPadding() else 0.dp
    val navBarInset = if (isFullscreen) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.78f),
                        Color.Transparent,
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.90f)
                    )
                )
            )
    ) {
        ReAnimePlayerTopBar(
            details = details,
            isFullscreen = isFullscreen,
            isSeriesContent = isSeriesContent,
            epPadded = epPadded,
            currentEpTitle = currentEpTitle,
            activeAudioSummary = activeAudioSummary,
            statusBarInset = statusBarInset,
            onBack = onBack,
            onOpenEpisodes = onOpenEpisodes,
            onOpenDownload = onOpenDownload,
            onOpenQuality = onOpenQuality,
            isCasting = isCasting,
            onOpenCast = onOpenCast
        )

        if (isCasting) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = if (isFullscreen) 60.dp else 44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .border(BorderStroke(1.dp, GoldenAccent.copy(alpha = 0.45f)), RoundedCornerShape(50))
                    .clickable { onOpenCast() }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CastConnected,
                    contentDescription = null,
                    tint = GoldenAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Casting to ${castDeviceName ?: "TV"}",
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        if (!isBuffering && !state.isLoadingPlayback && state.playbackError == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(if (isFullscreen) 68.dp else 52.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable {
                        if (onTogglePlayPause != null) {
                            onTogglePlayPause()
                        } else if (isPlaying) {
                            exoPlayer.pause()
                        } else {
                            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                exoPlayer.seekTo(0L)
                            }
                            exoPlayer.play()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(if (isFullscreen) 52.dp else 36.dp)
                )
            }
        }

        ReAnimePlayerBottomBar(
            exoPlayer = exoPlayer,
            state = state,
            isFullscreen = isFullscreen,
            isSeriesContent = isSeriesContent,
            isPlaying = isPlaying,
            isMuted = isMuted,
            onToggleMute = onToggleMute,
            isSubtitlesEnabled = isSubtitlesEnabled,
            playbackSpeed = playbackSpeed,
            currentPositionMs = currentPositionMs,
            durationMs = durationMs,
            bufferedPositionMs = bufferedPositionMs,
            isCasting = isCasting,
            isDraggingSlider = isDraggingSlider,
            sliderDragPosition = sliderDragPosition,
            onSliderDragChange = onSliderDragChange,
            onSliderDragFinished = onSliderDragFinished,
            audioBadgeCode = audioBadgeCode,
            subBadgeCode = subBadgeCode,
            qualityBadgeText = qualityBadgeText,
            navBarInset = navBarInset,
            onToggleFullscreen = onToggleFullscreen,
            onPreviousEpisode = onPreviousEpisode,
            onNextEpisode = onNextEpisode,
            onOpenEpisodes = onOpenEpisodes,
            onOpenDownload = onOpenDownload,
            onOpenQuality = onOpenQuality,
            onOpenSpeed = onOpenSpeed,
            onOpenAudio = onOpenAudio,
            onOpenSubtitles = onOpenSubtitles,
            onCycleAspectRatio = onCycleAspectRatio,
            onOpenExternalPlayer = onOpenExternalPlayer,
            onEnterPip = onEnterPip,
            onTogglePlayPause = onTogglePlayPause
        )
    }
}

@Composable
private fun BoxScope.ReAnimePlayerTopBar(
    details: ReAnimeAnimeDetails,
    isFullscreen: Boolean,
    isSeriesContent: Boolean,
    epPadded: String,
    currentEpTitle: String?,
    activeAudioSummary: String,
    statusBarInset: androidx.compose.ui.unit.Dp,
    onBack: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenDownload: () -> Unit,
    onOpenQuality: () -> Unit,
    isCasting: Boolean = false,
    onOpenCast: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.TopCenter)
            .padding(
                top = if (isFullscreen) (statusBarInset + 8.dp).coerceAtLeast(16.dp) else 8.dp,
                start = if (isFullscreen) 24.dp else 10.dp,
                end = if (isFullscreen) 24.dp else 10.dp
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = if (isFullscreen) Alignment.Top else Alignment.CenterVertically
    ) {
        if (isFullscreen) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Exit Fullscreen",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    val titleText = if (isSeriesContent) {
                        val epTitleSuffix = if (currentEpTitle != null) " $currentEpTitle" else ""
                        "${details.displayTitle} - EP$epPadded$epTitleSuffix"
                    } else {
                        details.displayTitle
                    }

                    Text(
                        text = titleText,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val prefix = if (isSeriesContent) "EP$epPadded" else (details.year ?: details.format)
                        Text(
                            text = "$prefix · ",
                            color = Color(0xFF9CA3AF),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Normal
                        )
                        Text(
                            text = activeAudioSummary,
                            color = GoldenAccent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(if (isCasting) GoldenAccent.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.5f))
                        .border(
                            BorderStroke(1.dp, if (isCasting) GoldenAccent else Color.White.copy(alpha = 0.22f)),
                            CircleShape
                        )
                        .clickable { onOpenCast() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCasting) Icons.Default.CastConnected else Icons.Default.Cast,
                        contentDescription = "Chromecast",
                        tint = if (isCasting) GoldenAccent else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (isSeriesContent) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.5f))
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)), CircleShape)
                            .clickable { onOpenEpisodes() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = "Episodes",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.5f))
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isSeriesContent) {
                        Text(
                            text = "EP$epPadded · ",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = activeAudioSummary,
                        color = GoldenAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (isCasting) GoldenAccent.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.55f))
                        .border(
                            BorderStroke(1.dp, if (isCasting) GoldenAccent else Color.White.copy(alpha = 0.2f)),
                            CircleShape
                        )
                        .clickable { onOpenCast() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCasting) Icons.Default.CastConnected else Icons.Default.Cast,
                        contentDescription = "Chromecast",
                        tint = if (isCasting) GoldenAccent else Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
                if (isSeriesContent) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)), CircleShape)
                            .clickable { onOpenEpisodes() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = "Episodes",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable { onOpenDownload() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.FileDownload,
                        contentDescription = "Download",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable { onOpenQuality() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Quality & Servers",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.ReAnimePlayerBottomBar(
    exoPlayer: ExoPlayer,
    state: ReAnimeDetailsUiState,
    isFullscreen: Boolean,
    isSeriesContent: Boolean,
    isPlaying: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    isSubtitlesEnabled: Boolean,
    playbackSpeed: Float,
    currentPositionMs: Long,
    durationMs: Long,
    bufferedPositionMs: Long = 0L,
    isCasting: Boolean = false,
    isDraggingSlider: Boolean,
    sliderDragPosition: Long,
    onSliderDragChange: (Long) -> Unit,
    onSliderDragFinished: () -> Unit,
    audioBadgeCode: String,
    subBadgeCode: String,
    qualityBadgeText: String,
    navBarInset: androidx.compose.ui.unit.Dp,
    onToggleFullscreen: () -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenDownload: () -> Unit,
    onOpenQuality: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onOpenExternalPlayer: () -> Unit,
    onEnterPip: () -> Unit,
    onTogglePlayPause: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .align(Alignment.BottomCenter)
            .padding(
                bottom = if (isFullscreen) (navBarInset + 6.dp).coerceAtLeast(10.dp) else 6.dp,
                start = if (isFullscreen) 24.dp else 10.dp,
                end = if (isFullscreen) 24.dp else 10.dp
            )
    ) {
        val activeMs = if (isDraggingSlider) sliderDragPosition else currentPositionMs
        val progressFraction = if (durationMs > 0L) {
            (activeMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
        val hasHours = durationMs >= 3600_000L

        if (isFullscreen && isSeriesContent && (state.hasPreviousEpisode || state.hasNextEpisode)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.hasPreviousEpisode) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xD9121217))
                            .border(BorderStroke(1.dp, Color(0xFF1F1F27)), RoundedCornerShape(8.dp))
                            .clickable { onPreviousEpisode() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipPrevious,
                                contentDescription = state.previousEpisodeLabel ?: "Previous Episode",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Previous",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (state.hasNextEpisode) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xD9121217))
                            .border(BorderStroke(1.dp, Color(0xFF1F1F27)), RoundedCornerShape(8.dp))
                            .clickable { onNextEpisode() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Next Episode",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = state.nextEpisodeLabel ?: "Next Episode",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = formatTime(activeMs, showHours = hasHours),
                color = Color.White,
                fontSize = if (isFullscreen) 11.5.sp else 10.5.sp,
                fontWeight = FontWeight.Medium
            )

            val isSeekable = durationMs > 0L
            val bufferedFraction = if (!isCasting && durationMs > 0L) {
                (bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            val reAnimeActiveColor = if (isSeekable) GoldenAccent else Color.Gray
            com.sumanonline.sumanmovies.ui.components.BufferedSeekBar(
                value = progressFraction,
                bufferedFraction = bufferedFraction,
                showBuffered = !isCasting && durationMs > 0L,
                onValueChange = { frac ->
                    onSliderDragChange((frac * durationMs).toLong())
                },
                onValueChangeFinished = onSliderDragFinished,
                enabled = isSeekable,
                activeColor = reAnimeActiveColor,
                bufferedColor = Color.White.copy(alpha = 0.38f),
                inactiveColor = Color(0xFF374151),
                thumbColor = reAnimeActiveColor,
                modifier = Modifier
                    .weight(1f)
                    .height(20.dp)
                    .padding(horizontal = if (isFullscreen) 10.dp else 6.dp)
            )

            Text(
                text = formatTime(durationMs, showHours = hasHours),
                color = Color.White,
                fontSize = if (isFullscreen) 11.5.sp else 10.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        if (isFullscreen) {
            ReAnimeFullscreenBottomActions(
                exoPlayer = exoPlayer,
                state = state,
                isSeriesContent = isSeriesContent,
                isPlaying = isPlaying,
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                isSubtitlesEnabled = isSubtitlesEnabled,
                playbackSpeed = playbackSpeed,
                audioBadgeCode = audioBadgeCode,
                subBadgeCode = subBadgeCode,
                qualityBadgeText = qualityBadgeText,
                onToggleFullscreen = onToggleFullscreen,
                onOpenEpisodes = onOpenEpisodes,
                onOpenDownload = onOpenDownload,
                onOpenQuality = onOpenQuality,
                onOpenSpeed = onOpenSpeed,
                onOpenAudio = onOpenAudio,
                onOpenSubtitles = onOpenSubtitles,
                onCycleAspectRatio = onCycleAspectRatio,
                onOpenExternalPlayer = onOpenExternalPlayer,
                onEnterPip = onEnterPip,
                onTogglePlayPause = onTogglePlayPause
            )
        } else {
            ReAnimeInlineBottomActions(
                exoPlayer = exoPlayer,
                state = state,
                isPlaying = isPlaying,
                isMuted = isMuted,
                onToggleMute = onToggleMute,
                isSubtitlesEnabled = isSubtitlesEnabled,
                playbackSpeed = playbackSpeed,
                audioBadgeCode = audioBadgeCode,
                subBadgeCode = subBadgeCode,
                onToggleFullscreen = onToggleFullscreen,
                onOpenQuality = onOpenQuality,
                onOpenSpeed = onOpenSpeed,
                onOpenAudio = onOpenAudio,
                onOpenSubtitles = onOpenSubtitles
            )
        }
    }
}

@Composable
private fun ReAnimeFullscreenBottomActions(
    exoPlayer: ExoPlayer,
    state: ReAnimeDetailsUiState,
    isSeriesContent: Boolean,
    isPlaying: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    isSubtitlesEnabled: Boolean,
    playbackSpeed: Float,
    audioBadgeCode: String,
    subBadgeCode: String,
    qualityBadgeText: String,
    onToggleFullscreen: () -> Unit,
    onOpenEpisodes: () -> Unit,
    onOpenDownload: () -> Unit,
    onOpenQuality: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onCycleAspectRatio: () -> Unit,
    onOpenExternalPlayer: () -> Unit,
    onEnterPip: () -> Unit,
    onTogglePlayPause: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = {
                    if (onTogglePlayPause != null) {
                        onTogglePlayPause()
                    } else if (isPlaying) {
                        exoPlayer.pause()
                    } else {
                        if (exoPlayer.playbackState == Player.STATE_ENDED) {
                            exoPlayer.seekTo(0L)
                        }
                        exoPlayer.play()
                    }
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Volume",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            val serverDisplay = state.selectedServer?.serverName?.takeIf { it.isNotBlank() } ?: "ReAnime"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)), RoundedCornerShape(6.dp))
                    .clickable { onOpenQuality() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981))
                )
                Text(
                    text = serverDisplay,
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.3.sp
                )
            }
        }

        Row(
            modifier = Modifier
                .weight(1f, fill = false)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onOpenDownload,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = "Download",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }

            IconButton(
                onClick = onEnterPip,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PictureInPictureAlt,
                    contentDescription = "Picture in Picture",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }

            IconButton(
                onClick = onCycleAspectRatio,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AspectRatio,
                    contentDescription = "Aspect Ratio",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }

            val speedText = if (playbackSpeed == 1.0f) "1x" else "${playbackSpeed}x"
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onOpenSpeed() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Text(
                    text = speedText,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (isSeriesContent) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onOpenEpisodes() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = "Episodes",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "EPISODES",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onOpenAudio() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Audio Track",
                    tint = GoldenAccent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = audioBadgeCode,
                    color = GoldenAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val subColor = if (isSubtitlesEnabled) GoldenAccent else Color.White
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onOpenSubtitles() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ClosedCaption,
                    contentDescription = "Subtitles",
                    tint = subColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = subBadgeCode,
                    color = subColor,
                    fontSize = 11.5.sp,
                    fontWeight = if (isSubtitlesEnabled) FontWeight.Bold else FontWeight.Medium
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onOpenQuality() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ExpandLess,
                    contentDescription = "Quality",
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = qualityBadgeText,
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            IconButton(
                onClick = onOpenExternalPlayer,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                    contentDescription = "Open in External Player",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }

            IconButton(
                onClick = onToggleFullscreen,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.FullscreenExit,
                    contentDescription = "Exit Fullscreen",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun ReAnimeInlineBottomActions(
    exoPlayer: ExoPlayer,
    state: ReAnimeDetailsUiState,
    isPlaying: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    isSubtitlesEnabled: Boolean,
    playbackSpeed: Float,
    audioBadgeCode: String,
    subBadgeCode: String,
    onToggleFullscreen: () -> Unit,
    onOpenQuality: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenAudio: () -> Unit,
    onOpenSubtitles: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = {
                    if (isPlaying) {
                        exoPlayer.pause()
                    } else {
                        if (exoPlayer.playbackState == Player.STATE_ENDED) {
                            exoPlayer.seekTo(0L)
                        }
                        exoPlayer.play()
                    }
                },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Volume",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            val serverDisplay = state.selectedServer?.serverName?.takeIf { it.isNotBlank() } ?: "ReAnime"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), RoundedCornerShape(6.dp))
                    .clickable { onOpenQuality() }
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981))
                )
                Text(
                    text = serverDisplay,
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val speedText = if (playbackSpeed == 1.0f) "1x" else "${playbackSpeed}x"
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .clickable { onOpenSpeed() }
                    .padding(horizontal = 5.dp, vertical = 3.dp)
            ) {
                Text(
                    text = speedText,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .clickable { onOpenAudio() }
                    .padding(horizontal = 4.dp, vertical = 3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Audio Track",
                    tint = GoldenAccent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = audioBadgeCode,
                    color = GoldenAccent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val subColor = if (isSubtitlesEnabled) GoldenAccent else Color.White
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .clickable { onOpenSubtitles() }
                    .padding(horizontal = 4.dp, vertical = 3.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ClosedCaption,
                    contentDescription = "Subtitles",
                    tint = subColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = subBadgeCode,
                    color = subColor,
                    fontSize = 10.5.sp,
                    fontWeight = if (isSubtitlesEnabled) FontWeight.Bold else FontWeight.Medium
                )
            }

            IconButton(
                onClick = onToggleFullscreen,
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Fullscreen,
                    contentDescription = "Fullscreen",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun ReAnimeFullscreenEpisodesDrawer(
    state: ReAnimeDetailsUiState,
    details: ReAnimeAnimeDetails,
    episodesDrawerTab: String,
    onSelectTab: (String) -> Unit,
    drawerChunkIndex: Int,
    onSelectChunkIndex: (Int) -> Unit,
    drawerSearchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    drawerEpisodeFilter: ReAnimeEpisodeFilter,
    onSelectEpisodeFilter: (ReAnimeEpisodeFilter) -> Unit,
    onSelectEpisode: (ReAnimeEpisode) -> Unit,
    onSelectSeason: (ReAnimeSeasonRelation) -> Unit,
    onDismiss: () -> Unit
) {
    val drawerListState = rememberLazyListState()
    val orderedAll = state.orderedEpisodes
    val drawerFilteredEpisodes = remember(orderedAll, drawerChunkIndex, drawerSearchQuery, drawerEpisodeFilter) {
        if (drawerSearchQuery.isNotBlank()) {
            val q = drawerSearchQuery.trim().lowercase()
            orderedAll.filter { ep ->
                ep.episodeNumber.toString() == q ||
                    ep.title.lowercase().contains(q) ||
                    "episode ${ep.episodeNumber}".contains(q) ||
                    "ep ${ep.episodeNumber}".contains(q)
            }
        } else {
            val byAudio = when (drawerEpisodeFilter) {
                ReAnimeEpisodeFilter.ALL -> orderedAll
                ReAnimeEpisodeFilter.SUB -> orderedAll.filter { it.isSubbed }
                ReAnimeEpisodeFilter.DUB -> orderedAll.filter { it.isDubbed }
            }
            if (orderedAll.size <= 100) byAudio
            else {
                val startNum = drawerChunkIndex * 100 + 1
                val endNum = startNum + 99
                byAudio.filter { it.episodeNumber in startNum..endNum }
            }
        }
    }
    val targetIdx = remember(drawerFilteredEpisodes, state.currentlyPlayingEpisode) {
        drawerFilteredEpisodes.indexOfFirst { it.episodeNumber == state.currentlyPlayingEpisode }
    }
    LaunchedEffect(episodesDrawerTab, drawerChunkIndex, targetIdx) {
        if (episodesDrawerTab == "EPISODES" && targetIdx >= 0) {
            if (targetIdx > 0) {
                delay(100L)
                drawerListState.animateScrollToItem(targetIdx)
            } else {
                drawerListState.scrollToItem(0)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable { onDismiss() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(390.dp)
                .align(Alignment.CenterEnd)
                .background(PlayerDrawerBg)
                .border(BorderStroke(1.dp, Color(0xFF1F1F27)), RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        val isEpisodesTab = episodesDrawerTab == "EPISODES"
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onSelectTab("EPISODES") }
                        ) {
                            Text(
                                text = "EPISODES",
                                color = if (isEpisodesTab) Color.White else Color(0xFF9CA3AF),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .height(2.5.dp)
                                    .width(52.dp)
                                    .background(if (isEpisodesTab) GoldenAccent else Color.Transparent)
                            )
                        }

                        if (details.seasons.isNotEmpty()) {
                            val isSeasonsTab = episodesDrawerTab == "SEASONS"
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { onSelectTab("SEASONS") }
                            ) {
                                Text(
                                    text = "SEASONS",
                                    color = if (isSeasonsTab) Color.White else Color(0xFF9CA3AF),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .height(2.5.dp)
                                        .width(52.dp)
                                        .background(if (isSeasonsTab) GoldenAccent else Color.Transparent)
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (episodesDrawerTab == "EPISODES") {
                    if (orderedAll.size > 100) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            state.chunkOptions.forEach { (idx, label) ->
                                val isSelected = idx == drawerChunkIndex && drawerSearchQuery.isBlank()
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isSelected) Color.White else Color(0xFF1F1F27))
                                        .clickable {
                                            onSearchQueryChange("")
                                            onSelectChunkIndex(idx)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isSelected) Color.Black else Color(0xFF9CA3AF),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    if (orderedAll.size > 12) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF16161D))
                                .border(BorderStroke(1.dp, Color(0xFF1F1F27)), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search episodes",
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            BasicTextField(
                                value = drawerSearchQuery,
                                onValueChange = onSearchQueryChange,
                                singleLine = true,
                                textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                                cursorBrush = SolidColor(GoldenAccent),
                                decorationBox = { inner ->
                                    if (drawerSearchQuery.isEmpty()) {
                                        Text(
                                            text = "Search ep # or title...",
                                            color = Color(0xFF6B7280),
                                            fontSize = 12.sp
                                        )
                                    }
                                    inner()
                                },
                                modifier = Modifier.weight(1f)
                            )
                            if (drawerSearchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = Color(0xFF9CA3AF),
                                    modifier = Modifier
                                        .size(15.dp)
                                        .clickable { onSearchQueryChange("") }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${details.displayTitle} · ${orderedAll.size} eps",
                            color = Color(0xFF9CA3AF),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            ReAnimeEpisodeFilter.entries.forEach { f ->
                                val sel = drawerEpisodeFilter == f
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (sel) GoldenAccent.copy(alpha = 0.2f) else Color(0xFF1F1F27))
                                        .border(
                                            BorderStroke(1.dp, if (sel) GoldenAccent else Color.Transparent),
                                            RoundedCornerShape(5.dp)
                                        )
                                        .clickable { onSelectEpisodeFilter(f) }
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = f.label,
                                        color = if (sel) GoldenAccent else Color(0xFF9CA3AF),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (drawerFilteredEpisodes.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No episodes match",
                                color = Color(0xFF9CA3AF),
                                fontSize = 12.5.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            state = drawerListState,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(drawerFilteredEpisodes, key = { it.episodeNumber }) { ep ->
                                val isCurrentEp = ep.episodeNumber == state.currentlyPlayingEpisode
                                val epNumText = String.format(java.util.Locale.US, "%02d", ep.episodeNumber)
                                val thumb = ep.thumbnailUrl ?: details.bannerUrl ?: details.posterUrl
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isCurrentEp) GoldenAccent.copy(alpha = 0.14f) else Color(0xFF16161D))
                                        .border(
                                            BorderStroke(
                                                1.dp,
                                                if (isCurrentEp) GoldenAccent else Color.White.copy(alpha = 0.06f)
                                            ),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            onSelectEpisode(ep)
                                            onDismiss()
                                        }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(104.dp)
                                            .height(60.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color(0xFF181820))
                                    ) {
                                        if (!thumb.isNullOrBlank()) {
                                            AsyncImage(
                                                model = thumb,
                                                contentDescription = ep.title,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(
                                                        Brush.verticalGradient(
                                                            listOf(Color(0xFF1F1F27), Color(0xFF121217))
                                                        )
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    tint = Color.White.copy(alpha = 0.5f),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(4.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(if (isCurrentEp) GoldenAccent else Color.Black.copy(alpha = 0.78f))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "EP $epNumText",
                                                color = if (isCurrentEp) Color.Black else Color.White,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$epNumText ${ep.title}",
                                            color = if (isCurrentEp) GoldenAccent else Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (ep.isSubbed) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(Color(0xFF1F1F27))
                                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                                ) {
                                                    Text("SUB", color = Color(0xFF9CA3AF), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            if (ep.isDubbed) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(GoldenAccent.copy(alpha = 0.16f))
                                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                                ) {
                                                    Text("DUB", color = GoldenAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            if (ep.isFiller) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(AmberFiller.copy(alpha = 0.16f))
                                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                                ) {
                                                    Text("FILLER", color = AmberFiller, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(details.seasons, key = { it.id }) { rel ->
                            val isSelected = (state.selectedSeasonId ?: details.id) == rel.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) GoldenAccent.copy(alpha = 0.12f) else Color(0xFF16161D))
                                    .border(
                                        BorderStroke(
                                            if (isSelected) 1.5.dp else 1.dp,
                                            if (isSelected) GoldenAccent else Color.White.copy(alpha = 0.06f)
                                        ),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        onSelectSeason(rel)
                                        onDismiss()
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(64.dp)
                                        .height(90.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF1F1F27))
                                ) {
                                    val cov = rel.coverUrl ?: details.posterUrl
                                    if (!cov.isNullOrBlank()) {
                                        AsyncImage(
                                            model = cov,
                                            contentDescription = rel.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = rel.relationType.replace("_", " "),
                                        color = GoldenAccent,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = rel.title,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val metaParts = buildList {
                                        rel.format?.let { add(it) }
                                        rel.episodesCount?.let { add("$it eps") }
                                        rel.year?.let { add(it) }
                                    }
                                    if (metaParts.isNotEmpty()) {
                                        Text(
                                            text = metaParts.joinToString(" · "),
                                            color = Color(0xFF9CA3AF),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReAnimeFullscreenAudioDrawer(
    exoPlayer: ExoPlayer,
    state: ReAnimeDetailsUiState,
    audioTrackOptions: List<ReAnimeAudioTrackItem>,
    activeAudioTrackInfo: ReAnimeAudioTrackItem?,
    isDualAudioStream: Boolean,
    onSelectAudioTrack: (ReAnimeAudioTrackItem) -> Unit,
    onSwitchServer: (ReAnimeServerOption) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable { onDismiss() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(340.dp)
                .align(Alignment.CenterEnd)
                .background(PlayerDrawerBg)
                .border(BorderStroke(1.dp, Color(0xFF1F1F27)), RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "AUDIO",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = if (audioTrackOptions.size > 1) {
                                "Tap a language to switch instantly"
                            } else {
                                "Choose audio language or server"
                            },
                            color = Color(0xFF9CA3AF),
                            fontSize = 11.sp
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (audioTrackOptions.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "AUDIO LANGUAGE",
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                if (audioTrackOptions.size > 1) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF10B981).copy(alpha = 0.16f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "INSTANT",
                                            color = Color(0xFF34D399),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        items(audioTrackOptions, key = { it.id }) { item ->
                            val isSel = activeAudioTrackInfo?.id == item.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSel) GoldenAccent.copy(alpha = 0.14f) else Color(0xFF16161D))
                                    .border(
                                        BorderStroke(1.dp, if (isSel) GoldenAccent else Color.White.copy(alpha = 0.06f)),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        onSelectAudioTrack(item)
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                                            .addOverride(TrackSelectionOverride(item.group.mediaTrackGroup, item.trackIndex))
                                            .build()
                                        onDismiss()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.languageName,
                                        color = if (isSel) GoldenAccent else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                    )
                                    if (item.detailTag != null) {
                                        Text(
                                            text = item.detailTag,
                                            color = Color(0xFF9CA3AF),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                }
                                if (isSel) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Selected",
                                        tint = GoldenAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    val servers = state.playbackInfo?.servers.orEmpty()
                    if (servers.isNotEmpty()) {
                        item {
                            if (audioTrackOptions.isNotEmpty()) Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (audioTrackOptions.isNotEmpty()) "STREAM SERVERS (RELOADS VIDEO)" else "SUB & DUB SERVERS",
                                color = Color(0xFF9CA3AF),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        items(servers) { srv ->
                            val currentServer = state.selectedServer
                            val isCurrentServer = currentServer != null &&
                                srv.serverName == currentServer.serverName &&
                                srv.dataType.equals(currentServer.dataType, ignoreCase = true)
                            val serverAudioTitle = when {
                                isCurrentServer && isDualAudioStream -> "Dual Audio (Sub + Dub)"
                                srv.dataType.equals("dub", ignoreCase = true) -> "English Dub"
                                else -> "Japanese Sub"
                            }
                            val isHighlighted = isCurrentServer && audioTrackOptions.isEmpty()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        when {
                                            isHighlighted -> GoldenAccent.copy(alpha = 0.14f)
                                            isCurrentServer -> Color(0xFF1A1E24)
                                            else -> Color(0xFF16161D)
                                        }
                                    )
                                    .border(
                                        BorderStroke(
                                            1.dp,
                                            when {
                                                isHighlighted -> GoldenAccent
                                                isCurrentServer -> Color(0xFF10B981).copy(alpha = 0.45f)
                                                else -> Color.White.copy(alpha = 0.06f)
                                            }
                                        ),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        if (!isCurrentServer) {
                                            onSwitchServer(srv)
                                        }
                                        onDismiss()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = serverAudioTitle,
                                        color = if (isHighlighted) GoldenAccent else Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (isCurrentServer) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        text = if (isCurrentServer) "${srv.serverName} · Active source" else "${srv.serverName} · Reloads stream",
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 10.5.sp
                                    )
                                }
                                if (isCurrentServer) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF10B981).copy(alpha = 0.16f))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "ACTIVE",
                                            color = Color(0xFF34D399),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(Color(0xFF1F1F27))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "SWITCH",
                                            color = GoldenAccent,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReAnimeFullscreenSubtitleDrawer(
    exoPlayer: ExoPlayer,
    textTrackOptions: List<ReAnimeSubtitleTrackItem>,
    isSubtitlesEnabled: Boolean,
    activeSubTrackInfo: ReAnimeSubtitleTrackItem?,
    onDisableSubtitles: () -> Unit,
    onSelectSubtitleTrack: (ReAnimeSubtitleTrackItem) -> Unit,
    onEnableDefaultSubtitle: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable { onDismiss() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(320.dp)
                .align(Alignment.CenterEnd)
                .background(PlayerDrawerBg)
                .border(BorderStroke(1.dp, Color(0xFF1F1F27)), RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "SUBTITLES",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = if (textTrackOptions.size > 1) "${textTrackOptions.size} tracks available" else "Subtitle track",
                            color = Color(0xFF9CA3AF),
                            fontSize = 11.sp
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (!isSubtitlesEnabled) GoldenAccent.copy(alpha = 0.15f) else Color(0xFF16161D))
                        .border(
                            BorderStroke(1.dp, if (!isSubtitlesEnabled) GoldenAccent else Color.White.copy(alpha = 0.08f)),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            onDisableSubtitles()
                            exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                .buildUpon()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                                .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                .build()
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Off",
                        color = if (!isSubtitlesEnabled) GoldenAccent else Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = if (!isSubtitlesEnabled) FontWeight.Bold else FontWeight.Medium
                    )
                    if (!isSubtitlesEnabled) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = GoldenAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (textTrackOptions.isNotEmpty()) {
                        items(textTrackOptions, key = { it.id }) { item ->
                            val isTrackActive = isSubtitlesEnabled && activeSubTrackInfo?.id == item.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isTrackActive) GoldenAccent.copy(alpha = 0.15f) else Color(0xFF16161D))
                                    .border(
                                        BorderStroke(1.dp, if (isTrackActive) GoldenAccent else Color.White.copy(alpha = 0.08f)),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        onSelectSubtitleTrack(item)
                                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                            .buildUpon()
                                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                            .addOverride(TrackSelectionOverride(item.group.mediaTrackGroup, item.trackIndex))
                                            .build()
                                        onDismiss()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = item.languageName,
                                            color = if (isTrackActive) GoldenAccent else Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isTrackActive) FontWeight.Bold else FontWeight.Medium
                                        )
                                        if (item.badgeText != null) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(
                                                        if (isTrackActive) GoldenAccent.copy(alpha = 0.22f) else Color(0xFF1F1F27)
                                                    )
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = item.badgeText,
                                                    color = if (isTrackActive) GoldenAccent else Color(0xFF9CA3AF),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    if (item.subtitleNote != null) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = item.subtitleNote,
                                            color = Color(0xFF9CA3AF),
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (isTrackActive) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = GoldenAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSubtitlesEnabled) GoldenAccent.copy(alpha = 0.15f) else Color(0xFF16161D))
                                    .border(
                                        BorderStroke(1.dp, if (isSubtitlesEnabled) GoldenAccent else Color.White.copy(alpha = 0.08f)),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        onEnableDefaultSubtitle()
                                        onDismiss()
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "English (Embedded Subtitle)",
                                    color = if (isSubtitlesEnabled) GoldenAccent else Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSubtitlesEnabled) FontWeight.Bold else FontWeight.Medium
                                )
                                if (isSubtitlesEnabled) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = GoldenAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReAnimeFullscreenQualityDrawer(
    state: ReAnimeDetailsUiState,
    onSwitchServer: (ReAnimeServerOption) -> Unit,
    onSelectStream: (StreamSource) -> Unit,
    onTogglePlayerMode: () -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable { onDismiss() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(440.dp)
                .align(Alignment.CenterEnd)
                .background(PlayerDrawerBg)
                .border(BorderStroke(1.dp, Color(0xFF1F1F27)), RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(18.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Streaming Servers",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Select streaming server & audio language",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF181820))
                            .border(BorderStroke(1.dp, Color(0xFF22222B)), CircleShape)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        ReAnimeServerSectionsContent(
                            state = state,
                            onSwitchServer = onSwitchServer,
                            onDismiss = onDismiss
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReAnimeServerSectionsContent(
    state: ReAnimeDetailsUiState,
    onSwitchServer: (ReAnimeServerOption) -> Unit,
    onDismiss: () -> Unit
) {
    val currentServer = state.selectedServer
    val srvList = state.playbackInfo?.servers.orEmpty()

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (currentServer != null) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "CURRENTLY PLAYING",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(GoldenAccent.copy(alpha = 0.16f))
                        .border(BorderStroke(1.dp, GoldenAccent), RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF22C55E))
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = currentServer.serverName,
                            color = GoldenAccent,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("•", color = GoldenAccent.copy(alpha = 0.7f), fontSize = 11.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (currentServer.dataType.equals("dub", ignoreCase = true)) "English Dub" else "Japanese Sub",
                            color = GoldenAccent.copy(alpha = 0.92f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = "ACTIVE",
                        color = Color(0xFF22C55E),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }

        if (srvList.isNotEmpty()) {
            val priorityOrder = listOf("HD-1", "HD-2", "Anikoto")
            val grouped = srvList.groupBy { it.serverName.trim().ifBlank { "Server" } }
            val orderedNames = buildList {
                for (name in priorityOrder) {
                    grouped.keys.firstOrNull { it.equals(name, ignoreCase = true) }?.let { add(it) }
                }
                for (name in grouped.keys) {
                    if (none { it.equals(name, ignoreCase = true) }) {
                        add(name)
                    }
                }
            }

            orderedNames.forEach { groupName ->
                val options = grouped[groupName].orEmpty()
                    .distinctBy { it.dataType.lowercase() }
                    .sortedBy { if (it.dataType.equals("dub", ignoreCase = true)) 0 else 1 }

                if (options.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = groupName.uppercase(),
                            color = Color(0xFF94A3B8),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            options.forEach { srv ->
                                val isSel = currentServer != null &&
                                    srv.serverName.equals(currentServer.serverName, ignoreCase = true) &&
                                    srv.dataType.equals(currentServer.dataType, ignoreCase = true)
                                val isDub = srv.dataType.equals("dub", ignoreCase = true)
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) GoldenAccent.copy(alpha = 0.16f) else Color(0xFF16161D))
                                        .border(
                                            BorderStroke(1.dp, if (isSel) GoldenAccent else Color(0xFF1F1F27)),
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            onSwitchServer(srv)
                                            onDismiss()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = if (isDub) "Dub" else "Sub",
                                            color = if (isSel) GoldenAccent else Color.White,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (isDub) "English Dub" else "Japanese Sub",
                                            color = if (isSel) GoldenAccent.copy(alpha = 0.85f) else Color(0xFF94A3B8),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                    if (isSel) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = GoldenAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReAnimeEpisodesBottomSheet(
    state: ReAnimeDetailsUiState,
    details: ReAnimeAnimeDetails,
    episodesDrawerTab: String,
    onSelectTab: (String) -> Unit,
    drawerChunkIndex: Int,
    onSelectChunkIndex: (Int) -> Unit,
    drawerSearchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    drawerEpisodeFilter: ReAnimeEpisodeFilter,
    onSelectEpisodeFilter: (ReAnimeEpisodeFilter) -> Unit,
    onSelectEpisode: (ReAnimeEpisode) -> Unit,
    onSelectSeason: (ReAnimeSeasonRelation) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val drawerListState = rememberLazyListState()
    val orderedAll = state.orderedEpisodes
    val drawerFilteredEpisodes = remember(orderedAll, drawerChunkIndex, drawerSearchQuery, drawerEpisodeFilter) {
        if (drawerSearchQuery.isNotBlank()) {
            val q = drawerSearchQuery.trim().lowercase()
            orderedAll.filter { ep ->
                ep.episodeNumber.toString() == q ||
                    ep.title.lowercase().contains(q) ||
                    "episode ${ep.episodeNumber}".contains(q) ||
                    "ep ${ep.episodeNumber}".contains(q)
            }
        } else {
            val byAudio = when (drawerEpisodeFilter) {
                ReAnimeEpisodeFilter.ALL -> orderedAll
                ReAnimeEpisodeFilter.SUB -> orderedAll.filter { it.isSubbed }
                ReAnimeEpisodeFilter.DUB -> orderedAll.filter { it.isDubbed }
            }
            if (orderedAll.size <= 100) byAudio
            else {
                val startNum = drawerChunkIndex * 100 + 1
                val endNum = startNum + 99
                byAudio.filter { it.episodeNumber in startNum..endNum }
            }
        }
    }
    val targetIdx = remember(drawerFilteredEpisodes, state.currentlyPlayingEpisode) {
        drawerFilteredEpisodes.indexOfFirst { it.episodeNumber == state.currentlyPlayingEpisode }
    }
    LaunchedEffect(episodesDrawerTab, drawerChunkIndex, targetIdx) {
        if (episodesDrawerTab == "EPISODES" && targetIdx >= 0) {
            if (targetIdx > 0) {
                delay(100L)
                drawerListState.animateScrollToItem(targetIdx)
            } else {
                drawerListState.scrollToItem(0)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PlayerDrawerBg,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF3F3F46))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 540.dp)
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    val isEpTab = episodesDrawerTab == "EPISODES"
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable { onSelectTab("EPISODES") }
                    ) {
                        Text(
                            text = "EPISODES",
                            color = if (isEpTab) Color.White else Color(0xFF9CA3AF),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .height(2.5.dp)
                                .width(52.dp)
                                .background(if (isEpTab) GoldenAccent else Color.Transparent)
                        )
                    }
                    if (details.seasons.isNotEmpty()) {
                        val isSeasonsTab = episodesDrawerTab == "SEASONS"
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onSelectTab("SEASONS") }
                        ) {
                            Text(
                                text = "SEASONS",
                                color = if (isSeasonsTab) Color.White else Color(0xFF9CA3AF),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Box(
                                modifier = Modifier
                                    .height(2.5.dp)
                                    .width(52.dp)
                                    .background(if (isSeasonsTab) GoldenAccent else Color.Transparent)
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (episodesDrawerTab == "EPISODES") {
                if (orderedAll.size > 100) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.chunkOptions.forEach { (idx, label) ->
                            val isSel = idx == drawerChunkIndex && drawerSearchQuery.isBlank()
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isSel) Color.White else Color(0xFF1F1F27))
                                    .clickable {
                                        onSearchQueryChange("")
                                        onSelectChunkIndex(idx)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSel) Color.Black else Color(0xFF9CA3AF),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (orderedAll.size > 12) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF16161D))
                            .border(BorderStroke(1.dp, Color(0xFF1F1F27)), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search episodes",
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = drawerSearchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                            cursorBrush = SolidColor(GoldenAccent),
                            decorationBox = { inner ->
                                if (drawerSearchQuery.isEmpty()) {
                                    Text("Search ep # or title...", color = Color(0xFF6B7280), fontSize = 12.sp)
                                }
                                inner()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (drawerSearchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable { onSearchQueryChange("") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${details.displayTitle} · ${orderedAll.size} eps",
                        color = Color(0xFF9CA3AF),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ReAnimeEpisodeFilter.entries.forEach { f ->
                            val sel = drawerEpisodeFilter == f
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (sel) GoldenAccent.copy(alpha = 0.2f) else Color(0xFF1F1F27))
                                    .border(
                                        BorderStroke(1.dp, if (sel) GoldenAccent else Color.Transparent),
                                        RoundedCornerShape(5.dp)
                                    )
                                    .clickable { onSelectEpisodeFilter(f) }
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = f.label,
                                    color = if (sel) GoldenAccent else Color(0xFF9CA3AF),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (drawerFilteredEpisodes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No episodes match",
                            color = Color(0xFF9CA3AF),
                            fontSize = 12.5.sp
                        )
                    }
                } else {
                    LazyColumn(
                        state = drawerListState,
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(drawerFilteredEpisodes, key = { it.episodeNumber }) { ep ->
                            val isCurrentEp = ep.episodeNumber == state.currentlyPlayingEpisode
                            val epNumText = String.format(java.util.Locale.US, "%02d", ep.episodeNumber)
                            val thumb = ep.thumbnailUrl ?: details.bannerUrl ?: details.posterUrl
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isCurrentEp) GoldenAccent.copy(alpha = 0.14f) else Color(0xFF16161D))
                                    .border(
                                        BorderStroke(1.dp, if (isCurrentEp) GoldenAccent else Color.White.copy(alpha = 0.06f)),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        onSelectEpisode(ep)
                                        onDismiss()
                                    }
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(96.dp)
                                        .height(56.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Color(0xFF181820))
                                ) {
                                    if (!thumb.isNullOrBlank()) {
                                        AsyncImage(
                                            model = thumb,
                                            contentDescription = ep.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(if (isCurrentEp) GoldenAccent else Color.Black.copy(alpha = 0.78f))
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = "EP $epNumText",
                                            color = if (isCurrentEp) Color.Black else Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "$epNumText ${ep.title}",
                                        color = if (isCurrentEp) GoldenAccent else Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        if (ep.isSubbed) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(0xFF1F1F27))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text("SUB", color = Color(0xFF9CA3AF), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        if (ep.isDubbed) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(GoldenAccent.copy(alpha = 0.16f))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text("DUB", color = GoldenAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        if (ep.isFiller) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(AmberFiller.copy(alpha = 0.16f))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text("FILLER", color = AmberFiller, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(details.seasons, key = { it.id }) { rel ->
                        val isSelected = (state.selectedSeasonId ?: details.id) == rel.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) GoldenAccent.copy(alpha = 0.12f) else Color(0xFF16161D))
                                .border(
                                    BorderStroke(1.dp, if (isSelected) GoldenAccent else Color.White.copy(alpha = 0.06f)),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onSelectSeason(rel)
                                    onDismiss()
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(58.dp)
                                    .height(82.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF1F1F27))
                            ) {
                                val cov = rel.coverUrl ?: details.posterUrl
                                if (!cov.isNullOrBlank()) {
                                    AsyncImage(
                                        model = cov,
                                        contentDescription = rel.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = rel.relationType.replace("_", " "),
                                    color = GoldenAccent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = rel.title,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val meta = listOfNotNull(rel.format, rel.episodesCount?.let { "$it eps" }, rel.year).joinToString(" · ")
                                if (meta.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(meta, color = Color(0xFF9CA3AF), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReAnimeAudioBottomSheet(
    exoPlayer: ExoPlayer,
    state: ReAnimeDetailsUiState,
    audioTrackOptions: List<ReAnimeAudioTrackItem>,
    activeAudioTrackInfo: ReAnimeAudioTrackItem?,
    isDualAudioStream: Boolean,
    onSelectAudioTrack: (ReAnimeAudioTrackItem) -> Unit,
    onSwitchServer: (ReAnimeServerOption) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PlayerDrawerBg,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF3F3F46))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Audio", color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (audioTrackOptions.size > 1) "Tap a language to switch instantly" else "Choose audio language or server",
                        color = TextMuted,
                        fontSize = 11.5.sp
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = TextSecondary, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            if (audioTrackOptions.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("AUDIO LANGUAGE", color = TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    if (audioTrackOptions.size > 1) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xFF10B981).copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("INSTANT", color = Color(0xFF34D399), fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                audioTrackOptions.forEach { item ->
                    val isSel = activeAudioTrackInfo?.id == item.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) GoldenAccent.copy(alpha = 0.14f) else Color(0xFF1E1E24))
                            .border(BorderStroke(1.dp, if (isSel) GoldenAccent else Color(0xFF2A2A32)), RoundedCornerShape(10.dp))
                            .clickable {
                                onSelectAudioTrack(item)
                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                    .buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                                    .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                                    .addOverride(TrackSelectionOverride(item.group.mediaTrackGroup, item.trackIndex))
                                    .build()
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.languageName, color = if (isSel) GoldenAccent else Color.White, fontSize = 13.5.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium)
                            if (item.detailTag != null) {
                                Text(item.detailTag, color = TextMuted, fontSize = 11.sp)
                            }
                        }
                        if (isSel) Icon(Icons.Default.Check, contentDescription = "Selected", tint = GoldenAccent, modifier = Modifier.size(16.dp))
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
            val servers = state.playbackInfo?.servers.orEmpty()
            if (servers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (audioTrackOptions.isNotEmpty()) "STREAM SERVERS (RELOADS VIDEO)" else "SUB & DUB SERVERS",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                servers.forEach { srv ->
                    val currentServer = state.selectedServer
                    val isCurrentServer = currentServer != null &&
                        srv.serverName == currentServer.serverName &&
                        srv.dataType.equals(currentServer.dataType, ignoreCase = true)
                    val serverAudioTitle = when {
                        isCurrentServer && isDualAudioStream -> "Dual Audio (Sub + Dub)"
                        srv.dataType.equals("dub", ignoreCase = true) -> "English Dub"
                        else -> "Japanese Sub"
                    }
                    val isHighlighted = isCurrentServer && audioTrackOptions.isEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                when {
                                    isHighlighted -> GoldenAccent.copy(alpha = 0.14f)
                                    isCurrentServer -> Color(0xFF1A1E24)
                                    else -> Color(0xFF1E1E24)
                                }
                            )
                            .border(
                                BorderStroke(
                                    1.dp,
                                    when {
                                        isHighlighted -> GoldenAccent
                                        isCurrentServer -> Color(0xFF10B981).copy(alpha = 0.45f)
                                        else -> Color(0xFF2A2A32)
                                    }
                                ),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                if (!isCurrentServer) {
                                    onSwitchServer(srv)
                                }
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = serverAudioTitle,
                                color = if (isHighlighted) GoldenAccent else Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = if (isCurrentServer) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = if (isCurrentServer) "${srv.serverName} · Active source" else "${srv.serverName} · Reloads stream",
                                color = TextSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                        if (isCurrentServer) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF10B981).copy(alpha = 0.16f))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text("ACTIVE", color = Color(0xFF34D399), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF27272A))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text("SWITCH", color = GoldenAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
internal fun ReAnimeSubtitleBottomSheet(
    exoPlayer: ExoPlayer,
    textTrackOptions: List<ReAnimeSubtitleTrackItem>,
    isSubtitlesEnabled: Boolean,
    activeSubTrackInfo: ReAnimeSubtitleTrackItem?,
    onDisableSubtitles: () -> Unit,
    onSelectSubtitleTrack: (ReAnimeSubtitleTrackItem) -> Unit,
    onEnableDefaultSubtitle: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PlayerDrawerBg,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF3F3F46))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Subtitles",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (textTrackOptions.size > 1) "${textTrackOptions.size} tracks available" else "Subtitle track",
                        color = TextMuted,
                        fontSize = 11.5.sp
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (!isSubtitlesEnabled) GoldenAccent.copy(alpha = 0.14f) else Color(0xFF1E1E24))
                    .border(
                        BorderStroke(1.dp, if (!isSubtitlesEnabled) GoldenAccent else Color(0xFF2A2A32)),
                        RoundedCornerShape(10.dp)
                    )
                    .clickable {
                        onDisableSubtitles()
                        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                            .build()
                        onDismiss()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Off",
                    color = if (!isSubtitlesEnabled) GoldenAccent else Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = if (!isSubtitlesEnabled) FontWeight.Bold else FontWeight.Medium
                )
                if (!isSubtitlesEnabled) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = GoldenAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (textTrackOptions.isNotEmpty()) {
                textTrackOptions.forEach { item ->
                    val isTrackActive = isSubtitlesEnabled && activeSubTrackInfo?.id == item.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isTrackActive) GoldenAccent.copy(alpha = 0.14f) else Color(0xFF1E1E24))
                            .border(
                                BorderStroke(1.dp, if (isTrackActive) GoldenAccent else Color(0xFF2A2A32)),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                onSelectSubtitleTrack(item)
                                exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
                                    .buildUpon()
                                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                    .clearOverridesOfType(C.TRACK_TYPE_TEXT)
                                    .addOverride(
                                        TrackSelectionOverride(item.group.mediaTrackGroup, item.trackIndex)
                                    )
                                    .build()
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = item.languageName,
                                    color = if (isTrackActive) GoldenAccent else Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isTrackActive) FontWeight.Bold else FontWeight.Medium
                                )
                                if (item.badgeText != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (isTrackActive) GoldenAccent.copy(alpha = 0.22f) else Color(0xFF27272A)
                                            )
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = item.badgeText,
                                            color = if (isTrackActive) GoldenAccent else Color(0xFF9CA3AF),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (item.subtitleNote != null) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = item.subtitleNote,
                                    color = TextMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (isTrackActive) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = GoldenAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSubtitlesEnabled) GoldenAccent.copy(alpha = 0.14f) else Color(0xFF1E1E24))
                        .border(
                            BorderStroke(1.dp, if (isSubtitlesEnabled) GoldenAccent else Color(0xFF2A2A32)),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            onEnableDefaultSubtitle()
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "English (Embedded Subtitle)",
                        color = if (isSubtitlesEnabled) GoldenAccent else Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = if (isSubtitlesEnabled) FontWeight.Bold else FontWeight.Medium
                    )
                    if (isSubtitlesEnabled) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = GoldenAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReAnimeQualityBottomSheet(
    state: ReAnimeDetailsUiState,
    onSwitchServer: (ReAnimeServerOption) -> Unit,
    onSelectStream: (StreamSource) -> Unit,
    onTogglePlayerMode: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PlayerDrawerBg,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF3F3F46))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Streaming Servers",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ReAnimeServerSectionsContent(
                state = state,
                onSwitchServer = onSwitchServer,
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
internal fun ReAnimeSpeedDialog(
    playbackSpeed: Float,
    onSelectSpeed: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PlayerDrawerBg,
        title = {
            Text(text = "Playback Speed", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                speeds.forEach { spd ->
                    val isSelected = playbackSpeed == spd
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSelected) GoldenAccent.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable {
                                onSelectSpeed(spd)
                                onDismiss()
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (spd == 1.0f) "Normal (1x)" else "${spd}x",
                            color = if (isSelected) GoldenAccent else Color.White,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = GoldenAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "Close", color = GoldenAccent)
            }
        }
    )
}

@Composable
internal fun ReAnimeDownloadBottomSheet(
    state: ReAnimeDetailsUiState,
    details: ReAnimeAnimeDetails,
    isSeriesContent: Boolean,
    onDownloadEpisode: (ReAnimeEpisode, StreamSource) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = PlayerDrawerBg,
        contentColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF3F3F46))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp)
                .padding(bottom = 32.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isSeriesContent) "Download Episode ${state.currentlyPlayingEpisode}" else "Download ${details.displayTitle}",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = details.displayTitle,
                color = TextMuted,
                fontSize = 12.5.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            val currentEp = state.currentPlayingEpisodeObj ?: ReAnimeEpisode(
                episodeNumber = state.currentlyPlayingEpisode,
                title = "Episode ${state.currentlyPlayingEpisode}"
            )

            val availableStreams = state.downloadOptions
                .ifEmpty { state.playbackInfo?.directStreams ?: emptyList() }
                .sortedByDescending { it.directFile }

            if (state.isLoadingDownloadOptions && state.downloadOptions.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(
                        color = GoldenAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Fetching ReAnime download servers & file sizes...",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            if (availableStreams.isNotEmpty()) {
                Text(
                    text = "REANIME DOWNLOAD SERVERS",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                availableStreams.forEach { st ->
                    val formatTag = st.format.ifBlank { if (st.directFile) "MKV" else "HLS" }.uppercase()
                    val qualityTag = st.quality.ifBlank { "1080p" }
                    val sizeTag = st.sizeFormatted?.takeIf { it.isNotBlank() }
                    val serverTag = st.mirrorName?.takeIf { it.isNotBlank() } ?: if (st.directFile) "FlixCloud" else "ReAnime"
                    val langTag = st.audioLangs?.takeIf { it.isNotBlank() } ?: "Multi Audio"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1E1E24))
                            .border(BorderStroke(1.dp, Color(0xFF2A2A32)), RoundedCornerShape(10.dp))
                            .clickable {
                                onDownloadEpisode(currentEp, st)
                                Toast.makeText(context, "Added EP ${currentEp.episodeNumber} to Library Downloads", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (st.directFile) Color(0xFF16A34A).copy(alpha = 0.22f) else Color(0xFF2563EB).copy(alpha = 0.22f))
                                        .border(
                                            BorderStroke(
                                                1.dp,
                                                if (st.directFile) Color(0xFF4ADE80).copy(alpha = 0.45f) else Color(0xFF60A5FA).copy(alpha = 0.45f)
                                            ),
                                            RoundedCornerShape(4.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = formatTag,
                                        color = if (st.directFile) Color(0xFF4ADE80) else Color(0xFF93C5FD),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF27272A))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = qualityTag,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                if (sizeTag != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(GoldenAccent.copy(alpha = 0.18f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = sizeTag,
                                            color = GoldenAccent,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            Text(
                                text = st.title?.takeIf { it.isNotBlank() } ?: st.label.ifBlank { "$qualityTag ($formatTag)" },
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$serverTag • $langTag",
                                color = TextMuted,
                                fontSize = 11.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = "Download",
                            tint = GoldenAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            } else if (state.selectedStream != null) {
                val st = state.selectedStream
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1E1E24))
                        .border(BorderStroke(1.dp, Color(0xFF2A2A32)), RoundedCornerShape(10.dp))
                        .clickable {
                            onDownloadEpisode(currentEp, st)
                            Toast.makeText(context, "Added EP ${currentEp.episodeNumber} to Library Downloads", Toast.LENGTH_SHORT).show()
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${st.quality} (${st.format})",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Lossless direct stream",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Download",
                        tint = GoldenAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Direct download stream not available for this episode.",
                        color = TextMuted,
                        fontSize = 12.5.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Downloads can be tracked, paused, and played offline in Library > Downloads.",
                color = TextMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}
