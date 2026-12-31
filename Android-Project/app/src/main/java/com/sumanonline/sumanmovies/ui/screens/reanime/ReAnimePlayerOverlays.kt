@file:kotlin.OptIn(ExperimentalMaterial3Api::class)
@file:androidx.annotation.OptIn(UnstableApi::class)

package com.sumanonline.sumanmovies.ui.screens.reanime

import com.sumanonline.sumanmovies.ui.theme.inactivePlayerText
import com.sumanonline.sumanmovies.ui.theme.contrastInk
import com.sumanonline.sumanmovies.ui.theme.LocalPlayerAccent
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.ui.theme.amoledSurface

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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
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
import androidx.compose.material.icons.filled.GridView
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.sumanonline.sumanmovies.ui.screens.player.PlayerResizeModeIcon
import com.sumanonline.sumanmovies.ui.screens.player.PlayerResizeOption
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
    resizeOption: PlayerResizeOption = PlayerResizeOption.FIT_TO_SCREEN,
    onOpenExternalPlayer: () -> Unit,
    onEnterPip: () -> Unit,
    onOpenSettings: () -> Unit = {},
    isCasting: Boolean = false,
    castDeviceName: String? = null,
    onOpenCast: () -> Unit = {},
    onTogglePlayPause: (() -> Unit)? = null
) {
    val playerAccent = LocalPlayerAccent.current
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
            onOpenExternalPlayer = onOpenExternalPlayer,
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
                    .border(BorderStroke(1.dp, playerAccent.copy(alpha = 0.45f)), RoundedCornerShape(50))
                    .clickable { onOpenCast() }
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CastConnected,
                    contentDescription = null,
                    tint = playerAccent,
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
                    .size(if (isFullscreen) 76.dp else 52.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.42f))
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
            resizeOption = resizeOption,
            onOpenExternalPlayer = onOpenExternalPlayer,
            onEnterPip = onEnterPip,
            onOpenSettings = onOpenSettings,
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
    onOpenExternalPlayer: () -> Unit = {},
    isCasting: Boolean = false,
    onOpenCast: () -> Unit = {}
) {
    val playerAccent = LocalPlayerAccent.current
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
                            color = playerAccent,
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
                        .background(if (isCasting) playerAccent else Color.Black.copy(alpha = 0.65f))
                        .border(
                            BorderStroke(1.dp, if (isCasting) playerAccent else Color.White.copy(alpha = 0.22f)),
                            CircleShape
                        )
                        .clickable { onOpenCast() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCasting) Icons.Default.CastConnected else Icons.Default.Cast,
                        contentDescription = "Chromecast",
                        tint = if (isCasting) playerAccent.contrastInk else Color.White,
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
                            contentDescription = "Episodes & Seasons",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)), CircleShape)
                        .clickable { onOpenExternalPlayer() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open in External Player",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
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
                        color = playerAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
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
    resizeOption: PlayerResizeOption = PlayerResizeOption.FIT_TO_SCREEN,
    onOpenExternalPlayer: () -> Unit,
    onEnterPip: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onTogglePlayPause: (() -> Unit)? = null
) {
    val playerAccent = LocalPlayerAccent.current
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
                            .background(amoledSurface(Color(0xD9121217)))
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
                                text = appText(R.string.action_previous),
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
                            .background(amoledSurface(Color(0xD9121217)))
                            .border(BorderStroke(1.dp, Color(0xFF1F1F27)), RoundedCornerShape(8.dp))
                            .clickable { onNextEpisode() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = appText(R.string.action_next_episode),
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
            val reAnimeActiveColor = if (isSeekable) playerAccent else Color.Gray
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
                resizeOption = resizeOption,
                onOpenExternalPlayer = onOpenExternalPlayer,
                onEnterPip = onEnterPip,
                onOpenSettings = onOpenSettings,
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
    resizeOption: PlayerResizeOption = PlayerResizeOption.FIT_TO_SCREEN,
    onOpenExternalPlayer: () -> Unit,
    onEnterPip: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onTogglePlayPause: (() -> Unit)? = null
) {
    val playerAccent = LocalPlayerAccent.current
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

            val rawSrvName = state.selectedServer?.serverName?.trim().orEmpty()
            val serverDisplay = when {
                rawSrvName.equals("HD-1", ignoreCase = true) -> "SumanAnime[HD-1]"
                rawSrvName.equals("HD-2", ignoreCase = true) -> "SumanAnime[HD-2]"
                rawSrvName.contains("anikoto", ignoreCase = true) -> "SumanAnime[Anikoto]"
                rawSrvName.contains("xanime", ignoreCase = true) -> "SumanAnime[Xanime]"
                else -> "SumanAnime"
            }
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
            horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                PlayerResizeModeIcon(
                    option = resizeOption,
                    modifier = Modifier.size(20.dp)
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
                        text = appText(R.string.action_episodes),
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
                    tint = playerAccent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = audioBadgeCode,
                    color = playerAccent,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val subColor = if (isSubtitlesEnabled) playerAccent else Color.White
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
                onClick = onOpenSettings,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Player Settings",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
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
                    modifier = Modifier.size(21.dp)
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
    val playerAccent = LocalPlayerAccent.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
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

            val rawSrvName = state.selectedServer?.serverName?.trim().orEmpty()
            val serverDisplay = when {
                rawSrvName.equals("HD-1", ignoreCase = true) -> "HD-1"
                rawSrvName.equals("HD-2", ignoreCase = true) -> "HD-2"
                rawSrvName.contains("anikoto", ignoreCase = true) -> "Anikoto"
                rawSrvName.contains("xanime", ignoreCase = true) -> "Xanime"
                rawSrvName.isNotBlank() -> rawSrvName
                else -> "SumanAnime"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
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
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.width(6.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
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
                    tint = playerAccent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = audioBadgeCode,
                    color = playerAccent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val subColor = if (isSubtitlesEnabled) playerAccent else Color.White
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
    val playerAccent = LocalPlayerAccent.current
    val drawerListState = rememberLazyListState()
    var isGridView by remember { mutableStateOf(false) }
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
                                text = appText(R.string.action_episodes),
                                color = if (isEpisodesTab) Color.White else Color(0xFF9CA3AF),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .height(2.5.dp)
                                    .width(52.dp)
                                    .background(if (isEpisodesTab) playerAccent else Color.Transparent)
                            )
                        }

                        val mainSeasons = remember(details.seasons) {
                            details.seasons.filter { rel ->
                                val rType = rel.relationType.uppercase()
                                val fmt = rel.format?.uppercase().orEmpty()
                                val isRelatedOnly = rType in setOf("SIDE_STORY", "SPIN_OFF", "ALTERNATIVE", "SUMMARY", "CHARACTER", "COMPILATION", "OTHER") ||
                                    fmt in setOf("MOVIE", "OVA", "ONA", "SPECIAL", "MUSIC")
                                !isRelatedOnly
                            }
                        }
                        val relatedItems = remember(details.seasons) {
                            details.seasons.filter { rel ->
                                val rType = rel.relationType.uppercase()
                                val fmt = rel.format?.uppercase().orEmpty()
                                rType in setOf("SIDE_STORY", "SPIN_OFF", "ALTERNATIVE", "SUMMARY", "CHARACTER", "COMPILATION", "OTHER") ||
                                    fmt in setOf("MOVIE", "OVA", "ONA", "SPECIAL", "MUSIC")
                            }
                        }

                        if (mainSeasons.isNotEmpty()) {
                            val isSeasonsTab = episodesDrawerTab == "SEASONS"
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { onSelectTab("SEASONS") }
                            ) {
                                Text(
                                    text = appText(R.string.action_seasons),
                                    color = if (isSeasonsTab) Color.White else Color(0xFF9CA3AF),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .height(2.5.dp)
                                        .width(52.dp)
                                        .background(if (isSeasonsTab) playerAccent else Color.Transparent)
                                )
                            }
                        }

                        if (relatedItems.isNotEmpty()) {
                            val isRelatedTab = episodesDrawerTab == "RELATED"
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { onSelectTab("RELATED") }
                            ) {
                                Text(
                                    text = "RELATED",
                                    color = if (isRelatedTab) Color.White else Color(0xFF9CA3AF),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Box(
                                    modifier = Modifier
                                        .height(2.5.dp)
                                        .width(52.dp)
                                        .background(if (isRelatedTab) playerAccent else Color.Transparent)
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
                                .background(amoledSurface(Color(0xFF16161D)))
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
                                cursorBrush = SolidColor(playerAccent),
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
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(if (isGridView) playerAccent.copy(alpha = 0.2f) else Color(0xFF1F1F27))
                                    .border(
                                        BorderStroke(1.dp, if (isGridView) playerAccent else Color.White.copy(alpha = 0.08f)),
                                        RoundedCornerShape(5.dp)
                                    )
                                    .clickable { isGridView = !isGridView },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isGridView) Icons.AutoMirrored.Filled.FormatListBulleted else Icons.Default.GridView,
                                    contentDescription = if (isGridView) "Switch to List View" else "Switch to Grid View",
                                    tint = if (isGridView) playerAccent else Color(0xFFCBD5E1),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(2.dp))
                            ReAnimeEpisodeFilter.entries.forEach { f ->
                                val sel = drawerEpisodeFilter == f
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(if (sel) playerAccent.copy(alpha = 0.2f) else Color(0xFF1F1F27))
                                        .border(
                                            BorderStroke(1.dp, if (sel) playerAccent else Color.Transparent),
                                            RoundedCornerShape(5.dp)
                                        )
                                        .clickable { onSelectEpisodeFilter(f) }
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = f.label,
                                        color = if (sel) playerAccent else Color(0xFF9CA3AF),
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
                    } else if (isGridView) {
                        val columns = 7
                        val chunkedRows = remember(drawerFilteredEpisodes) {
                            drawerFilteredEpisodes.chunked(columns)
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(chunkedRows.size, key = { rIdx -> "ep_grid_row_$rIdx" }) { rIdx ->
                                val rowItems = chunkedRows[rIdx]
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowItems.forEach { ep ->
                                        val isCurrentEp = ep.episodeNumber == state.currentlyPlayingEpisode
                                        val tileShape = if (isCurrentEp) {
                                            CutCornerShape(topStart = 7.dp, topEnd = 2.dp, bottomEnd = 2.dp, bottomStart = 2.dp)
                                        } else {
                                            CutCornerShape(topStart = 5.dp, topEnd = 2.dp, bottomEnd = 2.dp, bottomStart = 2.dp)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(tileShape)
                                                .background(if (isCurrentEp) Color(0xFFB5FF2E) else amoledSurface(Color(0xFF14161A)))
                                                .border(
                                                    BorderStroke(1.dp, if (isCurrentEp) Color(0xFFB5FF2E) else Color(0xFF262B33)),
                                                    tileShape
                                                )
                                                .clickable {
                                                    onSelectEpisode(ep)
                                                    onDismiss()
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = ep.episodeNumber.toString(),
                                                color = if (isCurrentEp) Color.Black else Color.White,
                                                fontSize = if (ep.episodeNumber >= 1000) 11.5.sp else 13.sp,
                                                fontWeight = if (isCurrentEp) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    repeat(columns - rowItems.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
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
                                        .background(if (isCurrentEp) playerAccent.copy(alpha = 0.14f) else amoledSurface(Color(0xFF16161D)))
                                        .border(
                                            BorderStroke(
                                                1.dp,
                                                if (isCurrentEp) playerAccent else Color.White.copy(alpha = 0.06f)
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
                                            .background(amoledSurface(Color(0xFF181820)))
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
                                                .background(if (isCurrentEp) playerAccent else Color.Black.copy(alpha = 0.78f))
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
                                            color = if (isCurrentEp) playerAccent else playerAccent.inactivePlayerText,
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
                                                        .background(playerAccent.copy(alpha = 0.16f))
                                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                                ) {
                                                    Text("DUB", color = playerAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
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
                    val isRelatedMode = episodesDrawerTab == "RELATED"
                    val displayedRelations = remember(details.seasons, isRelatedMode) {
                        details.seasons.filter { rel ->
                            val rType = rel.relationType.uppercase()
                            val fmt = rel.format?.uppercase().orEmpty()
                            val isRelatedOnly = rType in setOf("SIDE_STORY", "SPIN_OFF", "ALTERNATIVE", "SUMMARY", "CHARACTER", "COMPILATION", "OTHER") ||
                                fmt in setOf("MOVIE", "OVA", "ONA", "SPECIAL", "MUSIC")
                            if (isRelatedMode) isRelatedOnly else !isRelatedOnly
                        }
                    }
                    if (displayedRelations.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isRelatedMode) "No related movies or side stories" else "No additional main seasons listed",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.5.sp
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(displayedRelations, key = { it.id }) { rel ->
                            val isSelected = (state.selectedSeasonId ?: details.id) == rel.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) playerAccent.copy(alpha = 0.12f) else amoledSurface(Color(0xFF16161D)))
                                    .border(
                                        BorderStroke(
                                            if (isSelected) 1.5.dp else 1.dp,
                                            if (isSelected) playerAccent else Color.White.copy(alpha = 0.06f)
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
                                        color = playerAccent,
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
    val playerAccent = LocalPlayerAccent.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable { onDismiss() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(360.dp)
                .align(Alignment.CenterEnd)
                .background(amoledSurface(Color(0xFF121217)))
                .border(BorderStroke(1.dp, Color(0xFF1F1F27)), RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(18.dp)
        ) {
            val resolvedActiveAudioId = activeAudioTrackInfo?.id
                ?: audioTrackOptions.firstOrNull { it.isSelectedInPlayer }?.id
                ?: audioTrackOptions.firstOrNull()?.id

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(playerAccent.copy(alpha = 0.14f))
                                .border(BorderStroke(1.dp, playerAccent.copy(alpha = 0.28f)), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = null,
                                tint = playerAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = appText(R.string.action_audio),
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.15.sp
                            )
                            Text(
                                text = when {
                                    audioTrackOptions.size > 1 -> "${audioTrackOptions.size} embedded tracks"
                                    audioTrackOptions.size == 1 -> audioTrackOptions.first().languageName
                                    else -> "Select audio language"
                                },
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(amoledSurface(Color(0xFF181820)))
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

                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (audioTrackOptions.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "AUDIO TRACKS",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.6.sp
                                )
                                if (audioTrackOptions.size > 1) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFF10B981).copy(alpha = 0.16f))
                                            .border(BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f)), RoundedCornerShape(5.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "INSTANT SWITCH",
                                            color = Color(0xFF34D399),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.4.sp
                                        )
                                    }
                                }
                            }
                        }
                        items(audioTrackOptions, key = { it.id }) { item ->
                            val isSel = resolvedActiveAudioId == item.id
                            val flagBadge = audioLanguageFlag(item.languageName)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSel) playerAccent.copy(alpha = 0.13f) else amoledSurface(Color(0xFF181820)))
                                    .border(
                                        BorderStroke(1.dp, if (isSel) playerAccent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.06f)),
                                        RoundedCornerShape(12.dp)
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
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.spacedBy(11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (isSel) playerAccent.copy(alpha = 0.22f) else Color(0xFF23232E))
                                        .border(
                                            BorderStroke(1.dp, if (isSel) playerAccent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.06f)),
                                            RoundedCornerShape(9.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = flagBadge,
                                        fontSize = 18.sp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.languageName,
                                        color = if (isSel) playerAccent else playerAccent.inactivePlayerText,
                                        fontSize = 13.5.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!item.detailTag.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(1.dp))
                                        Text(
                                            text = item.detailTag,
                                            color = Color(0xFF94A3B8),
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isSel) playerAccent else Color.Transparent)
                                        .border(
                                            BorderStroke(1.5.dp, if (isSel) playerAccent else Color(0xFF475569)),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSel) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color.Black,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    val servers = state.playbackInfo?.servers.orEmpty()
                    if (servers.isNotEmpty()) {
                        item {
                            if (audioTrackOptions.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(Color.White.copy(alpha = 0.06f))
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            Text(
                                text = if (audioTrackOptions.isNotEmpty()) "OTHER AUDIO SERVERS (RELOADS)" else "SUB & DUB SERVERS",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        items(servers) { srv ->
                            val currentServer = state.selectedServer
                            val isCurrentServer = currentServer != null &&
                                srv.serverName == currentServer.serverName &&
                                srv.dataType.equals(currentServer.dataType, ignoreCase = true)
                            val isDub = srv.dataType.equals("dub", ignoreCase = true)
                            val serverAudioTitle = when {
                                isCurrentServer && isDualAudioStream -> "Dual Audio (Sub + Dub)"
                                isDub -> "English Dub"
                                else -> "Japanese Sub"
                            }
                            val isHighlighted = isCurrentServer && audioTrackOptions.isEmpty()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        when {
                                            isHighlighted -> playerAccent.copy(alpha = 0.13f)
                                            isCurrentServer -> Color(0xFF1A1F26)
                                            else -> amoledSurface(Color(0xFF181820))
                                        }
                                    )
                                    .border(
                                        BorderStroke(
                                            1.dp,
                                            when {
                                                isHighlighted -> playerAccent.copy(alpha = 0.85f)
                                                isCurrentServer -> Color(0xFF10B981).copy(alpha = 0.45f)
                                                else -> Color.White.copy(alpha = 0.06f)
                                            }
                                        ),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        if (!isCurrentServer) {
                                            onSwitchServer(srv)
                                        }
                                        onDismiss()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.spacedBy(11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(
                                            when {
                                                isHighlighted -> playerAccent.copy(alpha = 0.22f)
                                                isDub -> Color(0xFF3B82F6).copy(alpha = 0.16f)
                                                else -> Color(0xFFA855F7).copy(alpha = 0.16f)
                                            }
                                        )
                                        .border(
                                            BorderStroke(
                                                1.dp,
                                                when {
                                                    isHighlighted -> playerAccent.copy(alpha = 0.55f)
                                                    isDub -> Color(0xFF3B82F6).copy(alpha = 0.32f)
                                                    else -> Color(0xFFA855F7).copy(alpha = 0.32f)
                                                }
                                            ),
                                            RoundedCornerShape(9.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = when {
                                            isCurrentServer && isDualAudioStream -> "🌐"
                                            isDub -> "🇺🇸"
                                            else -> "🇯🇵"
                                        },
                                        fontSize = 18.sp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = serverAudioTitle,
                                        color = if (isHighlighted) playerAccent else playerAccent.inactivePlayerText,
                                        fontSize = 13.sp,
                                        fontWeight = if (isCurrentServer) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = if (isCurrentServer) "${srv.serverName} · Active source" else "${srv.serverName} · Reloads stream",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isCurrentServer) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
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
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(Color(0xFF23232E))
                                            .padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "SWITCH",
                                            color = playerAccent,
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

private fun audioLanguageFlag(languageName: String): String {
    val normalized = languageName.trim().lowercase()
    return when {
        normalized.contains("japanese") || normalized == "jpn" || normalized == "ja" || normalized == "jp" -> "🇯🇵"
        normalized.contains("english") || normalized == "eng" || normalized == "en" || normalized.contains("dub") -> "🇺🇸"
        normalized.contains("hindi") || normalized == "hin" || normalized == "hi" -> "🇮🇳"
        normalized.contains("tamil") || normalized == "tam" || normalized == "ta" -> "🇮🇳"
        normalized.contains("telugu") || normalized == "tel" || normalized == "te" -> "🇮🇳"
        normalized.contains("malayalam") || normalized == "mal" || normalized == "ml" -> "🇮🇳"
        normalized.contains("kannada") || normalized == "kan" || normalized == "kn" -> "🇮🇳"
        normalized.contains("bengali") || normalized == "ben" || normalized == "bn" -> "🇮🇳"
        normalized.contains("marathi") || normalized == "mar" || normalized == "mr" -> "🇮🇳"
        normalized.contains("punjabi") || normalized == "pan" || normalized == "pa" -> "🇮🇳"
        normalized.contains("gujarati") || normalized == "guj" || normalized == "gu" -> "🇮🇳"
        normalized.contains("urdu") || normalized == "urd" || normalized == "ur" -> "🇵🇰"
        normalized.contains("korean") || normalized == "kor" || normalized == "ko" -> "🇰🇷"
        normalized.contains("cantonese") || normalized == "yue" -> "🇭🇰"
        normalized.contains("chinese") || normalized.contains("mandarin") || normalized == "chi" || normalized == "zho" || normalized == "zh" -> "🇨🇳"
        normalized.contains("mexican") || normalized.contains("latin") -> "🇲🇽"
        normalized.contains("spanish") || normalized == "spa" || normalized == "es" -> "🇪🇸"
        normalized.contains("french") || normalized == "fre" || normalized == "fra" || normalized == "fr" -> "🇫🇷"
        normalized.contains("german") || normalized == "ger" || normalized == "deu" || normalized == "de" -> "🇩🇪"
        normalized.contains("italian") || normalized == "ita" || normalized == "it" -> "🇮🇹"
        normalized.contains("brazil") || normalized.contains("pt-br") -> "🇧🇷"
        normalized.contains("portuguese") || normalized == "por" || normalized == "pt" -> "🇵🇹"
        normalized.contains("russian") || normalized == "rus" || normalized == "ru" -> "🇷🇺"
        normalized.contains("arabic") || normalized == "ara" || normalized == "ar" -> "🇸🇦"
        normalized.contains("turkish") || normalized == "tur" || normalized == "tr" -> "🇹🇷"
        normalized.contains("thai") || normalized == "tha" || normalized == "th" -> "🇹🇭"
        normalized.contains("vietnamese") || normalized == "vie" || normalized == "vi" -> "🇻🇳"
        normalized.contains("indonesian") || normalized == "ind" || normalized == "id" -> "🇮🇩"
        normalized.contains("malay") || normalized == "msa" || normalized == "ms" -> "🇲🇾"
        normalized.contains("filipino") || normalized.contains("tagalog") || normalized == "tl" -> "🇵🇭"
        normalized.contains("polish") || normalized == "pol" || normalized == "pl" -> "🇵🇱"
        normalized.contains("dutch") || normalized == "nld" || normalized == "dut" || normalized == "nl" -> "🇳🇱"
        normalized.contains("swedish") || normalized == "swe" || normalized == "sv" -> "🇸🇪"
        normalized.contains("greek") || normalized == "ell" || normalized == "gre" || normalized == "el" -> "🇬🇷"
        normalized.contains("hebrew") || normalized == "heb" || normalized == "he" -> "🇮🇱"
        normalized.contains("ukrainian") || normalized == "ukr" || normalized == "uk" -> "🇺🇦"
        else -> "🌐"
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
    val playerAccent = LocalPlayerAccent.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable { onDismiss() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(360.dp)
                .align(Alignment.CenterEnd)
                .background(amoledSurface(Color(0xFF121217)))
                .border(BorderStroke(1.dp, Color(0xFF1F1F27)), RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(18.dp)
        ) {
            var searchQuery by remember { mutableStateOf("") }
            val resolvedActiveSubId = activeSubTrackInfo?.id
                ?: textTrackOptions.firstOrNull { it.isSelectedInPlayer }?.id
            val filteredTracks = remember(textTrackOptions, searchQuery) {
                val q = searchQuery.trim().lowercase()
                if (q.isBlank()) textTrackOptions
                else textTrackOptions.filter {
                    it.languageName.lowercase().contains(q) ||
                        it.badgeText?.lowercase()?.contains(q) == true ||
                        it.subtitleNote?.lowercase()?.contains(q) == true
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(playerAccent.copy(alpha = 0.14f))
                                .border(BorderStroke(1.dp, playerAccent.copy(alpha = 0.28f)), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ClosedCaption,
                                contentDescription = null,
                                tint = playerAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = appText(R.string.action_subtitles),
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.15.sp
                            )
                            Text(
                                text = when {
                                    !isSubtitlesEnabled -> "Subtitles turned off"
                                    textTrackOptions.size > 1 -> "${textTrackOptions.size} tracks available"
                                    textTrackOptions.size == 1 -> textTrackOptions.first().languageName
                                    else -> "Caption track"
                                },
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(amoledSurface(Color(0xFF181820)))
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

                if (textTrackOptions.size >= 5) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(amoledSurface(Color(0xFF181820)))
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(16.dp)
                        )
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = Color.White, fontSize = 12.5.sp),
                            cursorBrush = SolidColor(playerAccent),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search language...",
                                        color = Color(0xFF64748B),
                                        fontSize = 12.5.sp
                                    )
                                }
                                inner()
                            }
                        )
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = Color(0xFF94A3B8),
                                modifier = Modifier
                                    .size(15.dp)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (!isSubtitlesEnabled) playerAccent.copy(alpha = 0.13f) else amoledSurface(Color(0xFF181820)))
                        .border(
                            BorderStroke(1.dp, if (!isSubtitlesEnabled) playerAccent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.06f)),
                            RoundedCornerShape(12.dp)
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
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.spacedBy(11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (!isSubtitlesEnabled) playerAccent else Color(0xFF23232E))
                            .padding(vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "OFF",
                            color = if (!isSubtitlesEnabled) Color.Black else Color(0xFFCBD5E1),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Off",
                            color = if (!isSubtitlesEnabled) playerAccent else playerAccent.inactivePlayerText,
                            fontSize = 13.5.sp,
                            fontWeight = if (!isSubtitlesEnabled) FontWeight.Bold else FontWeight.SemiBold
                        )
                        Text(
                            text = "Hide captions during playback",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.5.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (!isSubtitlesEnabled) playerAccent else Color.Transparent)
                            .border(
                                BorderStroke(1.5.dp, if (!isSubtitlesEnabled) playerAccent else Color(0xFF475569)),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!isSubtitlesEnabled) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "Selected",
                                tint = Color.Black,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "AVAILABLE TRACKS",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )

                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (filteredTracks.isNotEmpty()) {
                        items(filteredTracks, key = { it.id }) { item ->
                            val isTrackActive = isSubtitlesEnabled && resolvedActiveSubId == item.id
                            val codeBadge = item.languageName
                                .takeIf { it.isNotBlank() && !it.startsWith("Track ", ignoreCase = true) }
                                ?.take(3)?.uppercase() ?: "SUB"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isTrackActive) playerAccent.copy(alpha = 0.13f) else amoledSurface(Color(0xFF181820)))
                                    .border(
                                        BorderStroke(1.dp, if (isTrackActive) playerAccent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.06f)),
                                        RoundedCornerShape(12.dp)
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
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.spacedBy(11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(42.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (isTrackActive) playerAccent else Color(0xFF23232E))
                                        .padding(vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = codeBadge,
                                        color = if (isTrackActive) Color.Black else Color(0xFFCBD5E1),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = item.languageName,
                                            color = if (isTrackActive) playerAccent else playerAccent.inactivePlayerText,
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isTrackActive) FontWeight.Bold else FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (!item.badgeText.isNullOrBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(
                                                        if (isTrackActive) playerAccent.copy(alpha = 0.22f) else Color(0xFF23232E)
                                                    )
                                                    .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                            ) {
                                                Text(
                                                    text = item.badgeText,
                                                    color = if (isTrackActive) playerAccent else Color(0xFFCBD5E1),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    if (!item.subtitleNote.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(1.dp))
                                        Text(
                                            text = item.subtitleNote,
                                            color = Color(0xFF94A3B8),
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isTrackActive) playerAccent else Color.Transparent)
                                        .border(
                                            BorderStroke(1.5.dp, if (isTrackActive) playerAccent else Color(0xFF475569)),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isTrackActive) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color.Black,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else if (textTrackOptions.isNotEmpty() && searchQuery.isNotBlank()) {
                        item {
                            Text(
                                text = "No subtitle tracks match \"$searchQuery\"",
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                            )
                        }
                    } else {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSubtitlesEnabled) playerAccent.copy(alpha = 0.13f) else amoledSurface(Color(0xFF181820)))
                                    .border(
                                        BorderStroke(1.dp, if (isSubtitlesEnabled) playerAccent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.06f)),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        onEnableDefaultSubtitle()
                                        onDismiss()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.spacedBy(11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(42.dp)
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(if (isSubtitlesEnabled) playerAccent else Color(0xFF23232E))
                                        .padding(vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "ENG",
                                        color = if (isSubtitlesEnabled) Color.Black else Color(0xFFCBD5E1),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "English",
                                        color = if (isSubtitlesEnabled) playerAccent else playerAccent.inactivePlayerText,
                                        fontSize = 13.5.sp,
                                        fontWeight = if (isSubtitlesEnabled) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Embedded default subtitle",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.5.sp
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(if (isSubtitlesEnabled) playerAccent else Color.Transparent)
                                        .border(
                                            BorderStroke(1.5.dp, if (isSubtitlesEnabled) playerAccent else Color(0xFF475569)),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSubtitlesEnabled) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = Color.Black,
                                            modifier = Modifier.size(13.dp)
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
internal fun ReAnimeFullscreenQualityDrawer(
    state: ReAnimeDetailsUiState,
    onSwitchServer: (ReAnimeServerOption) -> Unit,
    onSelectStream: (StreamSource) -> Unit,
    onTogglePlayerMode: () -> Unit,
    onDismiss: () -> Unit
) {
    val playerAccent = LocalPlayerAccent.current
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable { onDismiss() }
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .width(500.dp)
                .align(Alignment.CenterEnd)
                .background(amoledSurface(Color(0xFF121217)))
                .border(BorderStroke(1.dp, Color(0xFF1F1F27)), RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = appText(R.string.action_quality_servers),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.15.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Select streaming server, resolution & source",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(amoledSurface(Color(0xFF181820)))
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

                Text(
                    text = "STREAMING SERVER",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                val allServers = state.playbackInfo?.servers.orEmpty()
                val activeServer = state.selectedServer
                val isCurrentAnikoto = activeServer?.serverName?.contains("anikoto", ignoreCase = true) == true
                val isCurrentDub = activeServer?.dataType.equals("dub", ignoreCase = true)

                val sumanAnimeServers = remember(allServers) {
                    allServers.filter { !it.serverName.contains("anikoto", ignoreCase = true) }
                }
                val anikotoServers = remember(allServers) {
                    allServers.filter { it.serverName.contains("anikoto", ignoreCase = true) }
                }

                val providerTabs = remember(sumanAnimeServers, anikotoServers) {
                    buildList {
                        if (anikotoServers.isNotEmpty()) {
                            add("ANIKOTO" to "Anikoto")
                        }
                        add("XANIME" to "Xanime")
                        add("SUMANANIME" to "SumanAnime")
                        add("MOVIEBOX" to "MovieBox")
                        add("HISTREAM" to "HiStream")
                        add("ANIMEXIN" to "AnimeXin")
                        add("VEGAMOVIES9" to "VegaMovies9")
                    }
                }

                var selectedProviderTab by remember(isCurrentAnikoto) {
                    mutableStateOf(
                        when {
                            isCurrentAnikoto && anikotoServers.isNotEmpty() -> "ANIKOTO"
                            anikotoServers.isNotEmpty() && sumanAnimeServers.isEmpty() -> "ANIKOTO"
                            else -> "SUMANANIME"
                        }
                    )
                }
                var selectedAudioType by remember(isCurrentDub, selectedProviderTab) {
                    mutableStateOf(if (isCurrentDub) "dub" else "sub")
                }

                val externalResolver = remember {
                    com.sumanonline.sumanmovies.SumanMoviesApp.get().playbackResolver
                }
                val externalStreamsCache = remember(state.details?.id, state.currentlyPlayingEpisode) {
                    mutableStateMapOf<String, List<StreamSource>>()
                }
                val externalLoadingMap = remember(state.details?.id, state.currentlyPlayingEpisode) {
                    mutableStateMapOf<String, Boolean>()
                }

                LaunchedEffect(selectedProviderTab, state.details?.id, state.currentlyPlayingEpisode) {
                    val targetServerEnum = when (selectedProviderTab) {
                        "XANIME" -> com.sumanonline.sumanmovies.data.models.StreamingServer.XANIME
                        "MOVIEBOX" -> com.sumanonline.sumanmovies.data.models.StreamingServer.MOVIEBOX
                        "HISTREAM" -> com.sumanonline.sumanmovies.data.models.StreamingServer.HISTREAM
                        "ANIMEXIN" -> com.sumanonline.sumanmovies.data.models.StreamingServer.ANIMEXIN
                        "VEGAMOVIES9" -> com.sumanonline.sumanmovies.data.models.StreamingServer.VEGAMOVIES9
                        else -> null
                    } ?: return@LaunchedEffect
                    if (externalStreamsCache.containsKey(selectedProviderTab) || externalLoadingMap[selectedProviderTab] == true) {
                        return@LaunchedEffect
                    }
                    val title = state.details?.displayTitle?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
                    externalLoadingMap[selectedProviderTab] = true
                    try {
                        val resolved = externalResolver.resolveServer(
                            server = targetServerEnum,
                            title = title,
                            season = 1,
                            episode = state.currentlyPlayingEpisode,
                            releaseYear = state.details?.year
                        )
                        externalStreamsCache[selectedProviderTab] = resolved.streams.filter { it.url.isNotBlank() }
                    } catch (_: Exception) {
                        externalStreamsCache[selectedProviderTab] = emptyList()
                    } finally {
                        externalLoadingMap[selectedProviderTab] = false
                    }
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(providerTabs, key = { it.first }) { (tabKey, tabLabel) ->
                        val isViewed = selectedProviderTab == tabKey
                        val isPlayingExternal = state.selectedStream?.provider?.let {
                            !it.equals("reanime", ignoreCase = true) && !it.equals("anikoto", ignoreCase = true)
                        } == true
                        val isPlayingProvider = when (tabKey) {
                            "SUMANANIME" -> !isPlayingExternal && activeServer != null && !isCurrentAnikoto
                            "ANIKOTO" -> !isPlayingExternal && activeServer != null && isCurrentAnikoto
                            else -> state.selectedStream?.provider.equals(tabKey, ignoreCase = true)
                        }
                        val isLoadingTab = externalLoadingMap[tabKey] == true
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isViewed) playerAccent.copy(alpha = 0.16f) else amoledSurface(Color(0xFF16161D)))
                                .border(
                                    BorderStroke(1.dp, if (isViewed) playerAccent else Color(0xFF1F1F27)),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedProviderTab = tabKey }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isPlayingProvider || isViewed) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isPlayingProvider) 6.dp else 5.dp)
                                            .clip(CircleShape)
                                            .background(if (isPlayingProvider) Color(0xFF22C55E) else playerAccent)
                                    )
                                }
                                Text(
                                    text = tabLabel,
                                    color = if (isViewed) Color.White else Color(0xFF94A3B8),
                                    fontSize = 12.sp,
                                    fontWeight = if (isViewed) FontWeight.SemiBold else FontWeight.Medium
                                )
                                if (isLoadingTab) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(11.dp),
                                        color = playerAccent,
                                        strokeWidth = 1.5.dp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF1F1F27)))
                Spacer(modifier = Modifier.height(12.dp))

                val isInternalTab = selectedProviderTab == "SUMANANIME" || selectedProviderTab == "ANIKOTO"

                if (isInternalTab) {
                    val tabServers = if (selectedProviderTab == "ANIKOTO") anikotoServers else sumanAnimeServers
                    val subServers = remember(tabServers) {
                        tabServers.filter { !it.dataType.equals("dub", ignoreCase = true) }
                    }
                    val dubServers = remember(tabServers) {
                        tabServers.filter { it.dataType.equals("dub", ignoreCase = true) }
                    }
                    val audioBuckets = remember(subServers, dubServers) {
                        buildList {
                            if (subServers.isNotEmpty()) add("sub" to "Sub")
                            if (dubServers.isNotEmpty()) add("dub" to "Dub")
                        }
                    }
                    val effectiveAudioType = if (audioBuckets.any { it.first == selectedAudioType }) {
                        selectedAudioType
                    } else {
                        audioBuckets.firstOrNull()?.first ?: "sub"
                    }
                    val matchingServers = if (effectiveAudioType == "dub") dubServers else subServers

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(126.dp)
                                .fillMaxHeight()
                        ) {
                            Text(
                                text = appText(R.string.action_audio),
                                color = Color(0xFF94A3B8),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            if (audioBuckets.isEmpty()) {
                                Text(
                                    text = "No tracks",
                                    color = Color(0xFF64748B),
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(top = 12.dp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    audioBuckets.forEach { (typeKey, typeLabel) ->
                                        val isSelected = effectiveAudioType == typeKey
                                        val count = if (typeKey == "dub") dubServers.size else subServers.size
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSelected) playerAccent.copy(alpha = 0.14f) else amoledSurface(Color(0xFF16161D)))
                                                .border(
                                                    BorderStroke(1.dp, if (isSelected) playerAccent else Color(0xFF1F1F27)),
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable { selectedAudioType = typeKey }
                                                .padding(horizontal = 12.dp, vertical = 11.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = typeLabel,
                                                color = if (isSelected) playerAccent else playerAccent.inactivePlayerText,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                            Text(
                                                text = "$count",
                                                color = if (isSelected) playerAccent else Color(0xFF64748B),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color(0xFF1F1F27)))
                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Text(
                                text = "AVAILABLE SOURCES",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            if (matchingServers.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (state.isLoadingPlayback) "Loading sources..." else "No sources available",
                                        color = Color(0xFF64748B),
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(matchingServers, key = { "${it.serverName}_${it.dataType}_${it.accessId}" }) { srv ->
                                        val isActive = activeServer != null &&
                                            srv.serverName == activeServer.serverName &&
                                            srv.dataType.equals(activeServer.dataType, ignoreCase = true)
                                        val audioLabel = if (srv.dataType.equals("dub", ignoreCase = true)) "English Dub" else "Japanese Sub"
                                        val activeQuality = if (isActive) state.selectedStream?.quality?.takeIf { it.isNotBlank() } else null
                                        val activeFormat = if (isActive) {
                                            state.selectedStream?.format?.ifBlank {
                                                if (state.selectedStream?.url?.contains(".m3u8", true) == true) "HLS" else "MP4"
                                            }?.uppercase()
                                        } else null
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isActive) playerAccent.copy(alpha = 0.13f) else amoledSurface(Color(0xFF181820)))
                                                .border(
                                                    BorderStroke(1.dp, if (isActive) playerAccent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.06f)),
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    if (!isActive) {
                                                        onSwitchServer(srv)
                                                    }
                                                    onDismiss()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(if (isActive) playerAccent else Color(0xFF23232E))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = activeQuality ?: if (srv.dataType.equals("dub", true)) "DUB" else "SUB",
                                                            color = if (isActive) Color.Black else Color.White,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    if (!activeFormat.isNullOrBlank()) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(Color(0xFF23232E))
                                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                text = activeFormat,
                                                                color = Color(0xFFCBD5E1),
                                                                fontSize = 10.sp,
                                                                fontWeight = FontWeight.SemiBold
                                                            )
                                                        }
                                                    }
                                                }
                                                if (isActive) {
                                                    Text(
                                                        text = "ACTIVE",
                                                        color = Color(0xFF34D399),
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "${srv.serverName} · $audioLabel",
                                                color = if (isActive) playerAccent else playerAccent.inactivePlayerText,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val extStreams = externalStreamsCache[selectedProviderTab].orEmpty()
                    val isExtLoading = externalLoadingMap[selectedProviderTab] == true
                    val normalizedResolutions = remember(extStreams) {
                        val order = listOf("2160p", "4K", "1440p", "1080p", "720p", "480p", "360p", "Auto", "HD")
                        extStreams.map { st ->
                            val q = st.quality.lowercase()
                            when {
                                q.contains("2160") || q.contains("4k") -> "4K"
                                q.contains("1440") -> "1440p"
                                q.contains("1080") -> "1080p"
                                q.contains("720") -> "720p"
                                q.contains("480") -> "480p"
                                q.contains("360") -> "360p"
                                q.contains("auto") -> "Auto"
                                else -> st.quality.ifBlank { "Auto" }
                            }
                        }.distinct().sortedBy { bucket ->
                            val idx = order.indexOfFirst { it.equals(bucket, ignoreCase = true) }
                            if (idx >= 0) idx else order.size
                        }
                    }
                    var selectedResolution by remember(normalizedResolutions, selectedProviderTab) {
                        mutableStateOf(normalizedResolutions.firstOrNull() ?: "1080p")
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(126.dp)
                                .fillMaxHeight()
                        ) {
                            Text(
                                text = "RESOLUTIONS",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            if (isExtLoading && normalizedResolutions.isEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    repeat(3) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(amoledSurface(Color(0xFF1A1A23)))
                                        )
                                    }
                                }
                            } else if (normalizedResolutions.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No qualities",
                                        color = Color(0xFF64748B),
                                        fontSize = 11.5.sp
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(normalizedResolutions, key = { it }) { res ->
                                        val isSelected = selectedResolution == res
                                        val count = extStreams.count { st ->
                                            val q = st.quality.lowercase()
                                            val b = when {
                                                q.contains("2160") || q.contains("4k") -> "4K"
                                                q.contains("1440") -> "1440p"
                                                q.contains("1080") -> "1080p"
                                                q.contains("720") -> "720p"
                                                q.contains("480") -> "480p"
                                                q.contains("360") -> "360p"
                                                q.contains("auto") -> "Auto"
                                                else -> st.quality.ifBlank { "Auto" }
                                            }
                                            b.equals(res, ignoreCase = true)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSelected) playerAccent.copy(alpha = 0.14f) else amoledSurface(Color(0xFF16161D)))
                                                .border(
                                                    BorderStroke(1.dp, if (isSelected) playerAccent else Color(0xFF1F1F27)),
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable { selectedResolution = res }
                                                .padding(horizontal = 12.dp, vertical = 11.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = res,
                                                color = if (isSelected) playerAccent else playerAccent.inactivePlayerText,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                            Text(
                                                text = "$count",
                                                color = if (isSelected) playerAccent else Color(0xFF64748B),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(Color(0xFF1F1F27)))
                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Text(
                                text = "AVAILABLE SOURCES",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            val sourcesForRes = remember(extStreams, selectedResolution) {
                                extStreams.filter { st ->
                                    val q = st.quality.lowercase()
                                    val b = when {
                                        q.contains("2160") || q.contains("4k") -> "4K"
                                        q.contains("1440") -> "1440p"
                                        q.contains("1080") -> "1080p"
                                        q.contains("720") -> "720p"
                                        q.contains("480") -> "480p"
                                        q.contains("360") -> "360p"
                                        q.contains("auto") -> "Auto"
                                        else -> st.quality.ifBlank { "Auto" }
                                    }
                                    b.equals(selectedResolution, ignoreCase = true)
                                }.ifEmpty { extStreams }
                            }

                            if (isExtLoading && sourcesForRes.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(22.dp),
                                            color = playerAccent,
                                            strokeWidth = 2.dp
                                        )
                                        Text(
                                            text = "Searching ${providerTabs.firstOrNull { it.first == selectedProviderTab }?.second ?: selectedProviderTab}...",
                                            color = Color(0xFF94A3B8),
                                            fontSize = 11.5.sp
                                        )
                                    }
                                }
                            } else if (sourcesForRes.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No sources found for Ep ${state.currentlyPlayingEpisode}",
                                        color = Color(0xFF64748B),
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(sourcesForRes, key = { "${it.url}_${it.quality}" }) { st ->
                                        val isActive = state.selectedStream?.url == st.url && state.selectedStream?.quality == st.quality
                                        val formatBadge = st.format.ifBlank { if (st.url.contains(".m3u8", true)) "HLS" else "MP4" }.uppercase()
                                        val sourceTitle = st.mirrorName?.takeIf { it.isNotBlank() }
                                            ?: st.label?.takeIf { it.isNotBlank() }
                                            ?: st.provider.ifBlank { selectedProviderTab }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isActive) playerAccent.copy(alpha = 0.13f) else amoledSurface(Color(0xFF181820)))
                                                .border(
                                                    BorderStroke(1.dp, if (isActive) playerAccent.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.06f)),
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable {
                                                    onSelectStream(st)
                                                    onDismiss()
                                                }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(if (isActive) playerAccent else Color(0xFF23232E))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = st.quality.ifBlank { "Auto" },
                                                            color = if (isActive) Color.Black else Color.White,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(Color(0xFF23232E))
                                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(
                                                            text = formatBadge,
                                                            color = Color(0xFFCBD5E1),
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                    if (!st.sizeFormatted.isNullOrBlank()) {
                                                        Text(
                                                            text = st.sizeFormatted,
                                                            color = Color(0xFF94A3B8),
                                                            fontSize = 10.sp
                                                        )
                                                    }
                                                }
                                                if (isActive) {
                                                    Text(
                                                        text = "ACTIVE",
                                                        color = Color(0xFF34D399),
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Text(
                                                text = sourceTitle,
                                                color = if (isActive) playerAccent else playerAccent.inactivePlayerText,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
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
}

@Composable
private fun ReAnimeServerSectionsContent(
    state: ReAnimeDetailsUiState,
    onSwitchServer: (ReAnimeServerOption) -> Unit,
    onDismiss: () -> Unit
) {
    val playerAccent = LocalPlayerAccent.current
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
                        .background(playerAccent.copy(alpha = 0.16f))
                        .border(BorderStroke(1.dp, playerAccent), RoundedCornerShape(10.dp))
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
                            color = playerAccent,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("•", color = playerAccent.copy(alpha = 0.7f), fontSize = 11.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (currentServer.dataType.equals("dub", ignoreCase = true)) "English Dub" else "Japanese Sub",
                            color = playerAccent.copy(alpha = 0.92f),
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
                                        .background(if (isSel) playerAccent.copy(alpha = 0.16f) else amoledSurface(Color(0xFF16161D)))
                                        .border(
                                            BorderStroke(1.dp, if (isSel) playerAccent else Color(0xFF1F1F27)),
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
                                            color = if (isSel) playerAccent else playerAccent.inactivePlayerText,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold
                                        )
                                        Text(
                                            text = if (isDub) "English Dub" else "Japanese Sub",
                                            color = if (isSel) playerAccent.copy(alpha = 0.85f) else Color(0xFF94A3B8),
                                            fontSize = 10.5.sp
                                        )
                                    }
                                    if (isSel) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = playerAccent,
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
    val playerAccent = LocalPlayerAccent.current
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
                            text = appText(R.string.action_episodes),
                            color = if (isEpTab) Color.White else Color(0xFF9CA3AF),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .height(2.5.dp)
                                .width(52.dp)
                                .background(if (isEpTab) playerAccent else Color.Transparent)
                        )
                    }
                    if (details.seasons.isNotEmpty()) {
                        val isSeasonsTab = episodesDrawerTab == "SEASONS"
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onSelectTab("SEASONS") }
                        ) {
                            Text(
                                text = appText(R.string.action_seasons),
                                color = if (isSeasonsTab) Color.White else Color(0xFF9CA3AF),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(5.dp))
                            Box(
                                modifier = Modifier
                                    .height(2.5.dp)
                                    .width(52.dp)
                                    .background(if (isSeasonsTab) playerAccent else Color.Transparent)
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
                            .background(amoledSurface(Color(0xFF16161D)))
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
                            cursorBrush = SolidColor(playerAccent),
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
                                    .background(if (sel) playerAccent.copy(alpha = 0.2f) else Color(0xFF1F1F27))
                                    .border(
                                        BorderStroke(1.dp, if (sel) playerAccent else Color.Transparent),
                                        RoundedCornerShape(5.dp)
                                    )
                                    .clickable { onSelectEpisodeFilter(f) }
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = f.label,
                                    color = if (sel) playerAccent else Color(0xFF9CA3AF),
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
                                    .background(if (isCurrentEp) playerAccent.copy(alpha = 0.14f) else amoledSurface(Color(0xFF16161D)))
                                    .border(
                                        BorderStroke(1.dp, if (isCurrentEp) playerAccent else Color.White.copy(alpha = 0.06f)),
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
                                        .background(amoledSurface(Color(0xFF181820)))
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
                                            .background(if (isCurrentEp) playerAccent else Color.Black.copy(alpha = 0.78f))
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
                                        color = if (isCurrentEp) playerAccent else playerAccent.inactivePlayerText,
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
                                                    .background(playerAccent.copy(alpha = 0.16f))
                                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                                            ) {
                                                Text("DUB", color = playerAccent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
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
                                .background(if (isSelected) playerAccent.copy(alpha = 0.12f) else amoledSurface(Color(0xFF16161D)))
                                .border(
                                    BorderStroke(1.dp, if (isSelected) playerAccent else Color.White.copy(alpha = 0.06f)),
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
                                    color = playerAccent,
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
    val playerAccent = LocalPlayerAccent.current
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
                    Text(appText(R.string.action_audio), color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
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
                            .background(if (isSel) playerAccent.copy(alpha = 0.14f) else amoledSurface(Color(0xFF1E1E24)))
                            .border(BorderStroke(1.dp, if (isSel) playerAccent else Color(0xFF2A2A32)), RoundedCornerShape(10.dp))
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
                            Text(item.languageName, color = if (isSel) playerAccent else playerAccent.inactivePlayerText, fontSize = 13.5.sp, fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium)
                            if (item.detailTag != null) {
                                Text(item.detailTag, color = TextMuted, fontSize = 11.sp)
                            }
                        }
                        if (isSel) Icon(Icons.Default.Check, contentDescription = "Selected", tint = playerAccent, modifier = Modifier.size(16.dp))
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
                                    isHighlighted -> playerAccent.copy(alpha = 0.14f)
                                    isCurrentServer -> Color(0xFF1A1E24)
                                    else -> amoledSurface(Color(0xFF1E1E24))
                                }
                            )
                            .border(
                                BorderStroke(
                                    1.dp,
                                    when {
                                        isHighlighted -> playerAccent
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
                                color = if (isHighlighted) playerAccent else playerAccent.inactivePlayerText,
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
                                Text("SWITCH", color = playerAccent, fontSize = 10.sp, fontWeight = FontWeight.Bold)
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
    val playerAccent = LocalPlayerAccent.current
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
                        text = appText(R.string.action_subtitles),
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
                    .background(if (!isSubtitlesEnabled) playerAccent.copy(alpha = 0.14f) else amoledSurface(Color(0xFF1E1E24)))
                    .border(
                        BorderStroke(1.dp, if (!isSubtitlesEnabled) playerAccent else Color(0xFF2A2A32)),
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
                    color = if (!isSubtitlesEnabled) playerAccent else playerAccent.inactivePlayerText,
                    fontSize = 13.5.sp,
                    fontWeight = if (!isSubtitlesEnabled) FontWeight.Bold else FontWeight.Medium
                )
                if (!isSubtitlesEnabled) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = playerAccent,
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
                            .background(if (isTrackActive) playerAccent.copy(alpha = 0.14f) else amoledSurface(Color(0xFF1E1E24)))
                            .border(
                                BorderStroke(1.dp, if (isTrackActive) playerAccent else Color(0xFF2A2A32)),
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
                                    color = if (isTrackActive) playerAccent else playerAccent.inactivePlayerText,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isTrackActive) FontWeight.Bold else FontWeight.Medium
                                )
                                if (item.badgeText != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (isTrackActive) playerAccent.copy(alpha = 0.22f) else Color(0xFF27272A)
                                            )
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = item.badgeText,
                                            color = if (isTrackActive) playerAccent else Color(0xFF9CA3AF),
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
                                tint = playerAccent,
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
                        .background(if (isSubtitlesEnabled) playerAccent.copy(alpha = 0.14f) else amoledSurface(Color(0xFF1E1E24)))
                        .border(
                            BorderStroke(1.dp, if (isSubtitlesEnabled) playerAccent else Color(0xFF2A2A32)),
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
                        color = if (isSubtitlesEnabled) playerAccent else playerAccent.inactivePlayerText,
                        fontSize = 13.5.sp,
                        fontWeight = if (isSubtitlesEnabled) FontWeight.Bold else FontWeight.Medium
                    )
                    if (isSubtitlesEnabled) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = playerAccent,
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
    val playerAccent = LocalPlayerAccent.current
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
                            .background(if (isSelected) playerAccent.copy(alpha = 0.18f) else Color.Transparent)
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
                            color = if (isSelected) playerAccent else playerAccent.inactivePlayerText,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontSize = 13.sp
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = playerAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = appText(R.string.ap_close), color = playerAccent)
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
    val playerAccent = LocalPlayerAccent.current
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
                        color = playerAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Fetching SumanAnime download servers & file sizes...",
                        color = TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }

            if (availableStreams.isNotEmpty()) {
                Text(
                    text = "SUMANANIME DOWNLOAD SERVERS",
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))

                availableStreams.forEach { st ->
                    val formatTag = st.format.ifBlank { if (st.directFile) "MKV" else "HLS" }.uppercase()
                    val qualityTag = st.quality.ifBlank { "1080p" }
                    val sizeTag = st.sizeFormatted?.takeIf { it.isNotBlank() }
                    val serverTag = st.mirrorName?.takeIf { it.isNotBlank() } ?: if (st.directFile) "FlixCloud" else "SumanAnime"
                    val langTag = st.audioLangs?.takeIf { it.isNotBlank() } ?: "Multi Audio"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(amoledSurface(Color(0xFF1E1E24)))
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
                                            .background(playerAccent.copy(alpha = 0.18f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = sizeTag,
                                            color = playerAccent,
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
                            tint = playerAccent,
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
                        .background(amoledSurface(Color(0xFF1E1E24)))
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
                        tint = playerAccent,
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
