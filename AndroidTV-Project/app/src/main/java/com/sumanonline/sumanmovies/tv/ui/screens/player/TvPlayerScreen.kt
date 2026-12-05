package com.sumanonline.sumanmovies.tv.ui.screens.player

import android.util.TypedValue
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.tv.data.models.MediaSegment
import com.sumanonline.sumanmovies.tv.data.models.StreamingServer
import com.sumanonline.sumanmovies.tv.ui.components.TvActionButton
import com.sumanonline.sumanmovies.tv.ui.components.TvLandscapeCard
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvAccent
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.ProvideTvBringIntoViewSpec
import com.sumanonline.sumanmovies.tv.ui.tv.TvBgDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvBorderSubtle
import com.sumanonline.sumanmovies.tv.ui.tv.TvError
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceElevated
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextMuted
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextSecondary
import com.sumanonline.sumanmovies.tv.ui.tv.tvFocusableSurface

@OptIn(UnstableApi::class)
@Composable
fun TvPlayerScreen(
    viewModel: TvPlayerViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val playback by viewModel.playerManager.playbackState.collectAsState()
    val audioTracks by viewModel.playerManager.audioTracks.collectAsState()
    val subtitleTracks by viewModel.playerManager.subtitleTracks.collectAsState()
    val subtitlesEnabled by viewModel.playerManager.isSubtitlesEnabled.collectAsState()

    val tokens = LocalTvLayoutTokens.current
    val accent = LocalTvAccent.current.color
    val playPauseFocus = remember { FocusRequester() }
    val seekbarFocus = remember { FocusRequester() }
    val skipFocus = remember { FocusRequester() }
    val nextEpFocus = remember { FocusRequester() }
    val episodesFocus = remember { FocusRequester() }
    val episodesCloseFocus = remember { FocusRequester() }
    val settingsTabFocus = remember { FocusRequester() }
    val liveDrawerFocus = remember { FocusRequester() }
    val retryFocus = remember { FocusRequester() }
    var drawerTab by remember { mutableIntStateOf(0) }

    val errText = state.resolveError ?: playback.errorMessage

    LaunchedEffect(errText) {
        if (errText != null) {
            kotlinx.coroutines.delay(50L)
            runCatching { retryFocus.requestFocus() }
        }
    }

    LaunchedEffect(state.overlayMode) {
        if (errText != null) return@LaunchedEffect
        when (state.overlayMode) {
            TvPlayerOverlayMode.STANDARD_CONTROLS -> {
                kotlinx.coroutines.delay(50L)
                runCatching { playPauseFocus.requestFocus() }
            }

            TvPlayerOverlayMode.UP_INFO_EPISODES -> {
                kotlinx.coroutines.delay(60L)
                val focusedEp = runCatching { episodesFocus.requestFocus() }.isSuccess
                if (!focusedEp) {
                    runCatching { episodesCloseFocus.requestFocus() }
                }
            }

            TvPlayerOverlayMode.DOWN_SETTINGS_DRAWER -> {
                kotlinx.coroutines.delay(60L)
                runCatching { settingsTabFocus.requestFocus() }
            }

            TvPlayerOverlayMode.LIVE_CHANNELS_DRAWER -> {
                kotlinx.coroutines.delay(60L)
                runCatching { liveDrawerFocus.requestFocus() }
            }

            TvPlayerOverlayMode.NONE -> {}
        }
    }

    LaunchedEffect(state.overlayMode, playback.isPlaying) {
        if (state.overlayMode == TvPlayerOverlayMode.STANDARD_CONTROLS && playback.isPlaying && errText == null) {
            viewModel.scheduleAutoHideOverlay()
        }
    }

    LaunchedEffect(state.activeSkipSegment) {
        if (state.activeSkipSegment != null && state.overlayMode == TvPlayerOverlayMode.NONE) {
            runCatching { skipFocus.requestFocus() }
        }
    }

    LaunchedEffect(state.nextEpisodeCountdownSec) {
        if (state.nextEpisodeCountdownSec != null) {
            runCatching { nextEpFocus.requestFocus() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(Unit) {
                detectTapGestures {
                    viewModel.toggleOverlay()
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = viewModel.playerManager.getPlayer()
                    useController = false
                    layoutParams = FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    subtitleView?.apply {
                        setStyle(
                            CaptionStyleCompat(
                                android.graphics.Color.WHITE,
                                android.graphics.Color.argb(150, 0, 0, 0),
                                android.graphics.Color.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                                android.graphics.Color.BLACK,
                                null
                            )
                        )
                    }
                }
            },
            update = { pv ->
                pv.resizeMode = state.videoResizeMode.resizeMode
                pv.subtitleView?.setFixedTextSize(TypedValue.COMPLEX_UNIT_SP, state.subtitleFontSizeSp)
                pv.subtitleView?.setBottomPaddingFraction(
                    if (state.overlayMode == TvPlayerOverlayMode.NONE) 0.08f else 0.24f
                )
            },
            modifier = Modifier.fillMaxSize()
        )

        if (state.isResolving || (playback.isBuffering && state.resolveError == null && playback.errorMessage == null)) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(38.dp))
                    Text(
                        text = if (state.isResolving) "Resolving stream..." else (playback.recoveryMessage ?: "Buffering..."),
                        color = TvTextPrimary,
                        fontSize = 14.sp
                    )
                }
            }
        }

        if (errText != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(18.dp))
                    .background(TvSurfaceDark.copy(alpha = 0.94f))
                    .border(BorderStroke(1.dp, TvError.copy(alpha = 0.5f)), RoundedCornerShape(18.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = errText,
                    color = TvTextPrimary,
                    fontSize = 15.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TvActionButton(
                        label = "Retry Server",
                        icon = Icons.Default.Refresh,
                        isPrimary = true,
                        onClick = { viewModel.retryCurrentPlayback() },
                        modifier = Modifier.focusRequester(retryFocus)
                    )
                    TvActionButton(
                        label = "Exit",
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        onClick = onBack
                    )
                }
            }
        }

        state.zapBannerChannel?.let { ch ->
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = tokens.overscanVertical, end = tokens.overscanHorizontal)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TvSurfaceDark.copy(alpha = 0.92f))
                    .border(BorderStroke(1.5.dp, accent), RoundedCornerShape(14.dp))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(imageVector = Icons.Default.LiveTv, contentDescription = null, tint = accent)
                Column {
                    Text(text = ch.name, color = TvTextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(text = ch.groupTitle ?: "Live TV", color = accent, fontSize = 12.sp)
                }
            }
        }

        state.activeSkipSegment?.let { seg ->
            val skipLabel = seg.actionLabel
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(
                        end = tokens.overscanHorizontal,
                        bottom = if (state.overlayMode == TvPlayerOverlayMode.NONE) 44.dp else 160.dp
                    )
            ) {
                TvActionButton(
                    label = skipLabel,
                    icon = Icons.Default.SkipNext,
                    isPrimary = true,
                    onClick = { viewModel.skipActiveSegment() },
                    modifier = Modifier.focusRequester(skipFocus)
                )
            }
        }

        state.nextEpisodeCountdownSec?.let { sec ->
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = tokens.overscanHorizontal, bottom = 44.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(TvSurfaceDark.copy(alpha = 0.95f))
                    .border(BorderStroke(1.5.dp, accent), RoundedCornerShape(16.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Next episode in ${sec}s",
                    color = accent,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvActionButton(
                        label = "Play Now",
                        icon = Icons.Default.PlayArrow,
                        isPrimary = true,
                        onClick = { viewModel.playNextEpisodeNow() },
                        modifier = Modifier.focusRequester(nextEpFocus)
                    )
                    TvActionButton(
                        label = "Cancel",
                        icon = Icons.Default.Close,
                        onClick = { viewModel.cancelNextEpisodeCountdown() }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = state.overlayMode == TvPlayerOverlayMode.STANDARD_CONTROLS && errText == null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.72f),
                            0.25f to Color.Transparent,
                            0.55f to Color.Black.copy(alpha = 0.25f),
                            0.82f to Color.Black.copy(alpha = 0.80f),
                            1.0f to Color.Black.copy(alpha = 0.96f)
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(
                            start = tokens.overscanHorizontal,
                            end = tokens.overscanHorizontal,
                            top = tokens.overscanVertical + 12.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    var logoLoadFailed by remember(state.mediaId, state.logoUrl) {
                        mutableStateOf(false)
                    }
                    val logoUrl = state.logoUrl
                    if (!logoUrl.isNullOrBlank() && !logoLoadFailed) {
                        AsyncImage(
                            model = logoUrl,
                            contentDescription = state.title,
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.CenterStart,
                            onError = { logoLoadFailed = true },
                            modifier = Modifier
                                .heightIn(max = 68.dp)
                                .widthIn(max = 320.dp)
                        )
                    } else {
                        Text(
                            text = state.title,
                            color = Color.White,
                            style = TextStyle(
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.75f),
                                    offset = Offset(0f, 2f),
                                    blurRadius = 8f
                                )
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val headerSubtitle = if (!state.isLiveTv && state.seasonNumber != null && state.episodeNumber != null) {
                        val epTitlePart = state.episodeTitle?.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""
                        "S${state.seasonNumber} E${state.episodeNumber}$epTitlePart"
                    } else if (state.isLiveTv) {
                        state.subtitle
                    } else {
                        "${state.currentServer.displayName} • ${state.mediaType.name}"
                    }
                    Text(
                        text = headerSubtitle,
                        color = Color.White.copy(alpha = 0.88f),
                        style = TextStyle(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.75f),
                                offset = Offset(0f, 1f),
                                blurRadius = 6f
                            )
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(
                            start = tokens.overscanHorizontal,
                            end = tokens.overscanHorizontal,
                            bottom = if (!state.isLiveTv && state.episodes.isNotEmpty()) 0.dp else tokens.overscanVertical
                        ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.seekPreview.isVisible) {
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(TvSurfaceDark.copy(alpha = 0.94f))
                                .border(BorderStroke(1.5.dp, Color.White), RoundedCornerShape(12.dp))
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box {
                                val bmp = state.seekPreview.thumbnail
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Seek Preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 192.dp, height = 108.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    AsyncImage(
                                        model = state.backdropUrl ?: state.posterUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 192.dp, height = 108.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                if (state.seekPreview.speedMultiplier > 0) {
                                    Row(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(6.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White)
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (state.seekPreview.isForward) {
                                                Icons.Default.FastForward
                                            } else {
                                                Icons.Default.FastRewind
                                            },
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "${state.seekPreview.speedMultiplier}x",
                                            color = Color.Black,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                            Text(
                                text = formatTvTime(state.seekPreview.targetPositionMs),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (!state.isLiveTv && playback.durationMs > 0L) {
                        val displayPosMs = if (state.seekPreview.isVisible) {
                            state.seekPreview.targetPositionMs
                        } else {
                            playback.currentPositionMs
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = formatTvTime(displayPosMs),
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            TvPrimeSeekBar(
                                progress = (displayPosMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f),
                                bufferedProgress = (playback.bufferedPositionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f),
                                durationMs = playback.durationMs,
                                skipSegments = state.skipSegments,
                                onStepSeek = { forward ->
                                    viewModel.stepSeek(if (forward) 10_000L else -10_000L)
                                },
                                onHoldSeekStart = { forward ->
                                    viewModel.startHoldSeek(forward)
                                },
                                onHoldSeekEnd = {
                                    viewModel.stopHoldSeek()
                                },
                                onScrubToFraction = { frac ->
                                    val target = (frac * playback.durationMs).toLong()
                                    viewModel.previewSeekAt(target)
                                    viewModel.playerManager.seekTo(target)
                                },
                                onScrubFinished = {
                                    viewModel.hideSeekPreview()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(seekbarFocus)
                                    .focusProperties { down = playPauseFocus }
                            )
                            Text(
                                text = formatTvTime(playback.durationMs),
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    val actionRowModifier = Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                                if (!state.isLiveTv && state.episodes.isNotEmpty()) {
                                    viewModel.setOverlayMode(TvPlayerOverlayMode.UP_INFO_EPISODES)
                                    true
                                } else {
                                    viewModel.setOverlayMode(
                                        if (state.isLiveTv) TvPlayerOverlayMode.LIVE_CHANNELS_DRAWER
                                        else TvPlayerOverlayMode.DOWN_SETTINGS_DRAWER
                                    )
                                    true
                                }
                            } else {
                                false
                            }
                        }

                    Row(
                        modifier = actionRowModifier,
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val activeSeg = state.activeSkipSegment
                        if (activeSeg != null && !state.isLiveTv) {
                            TvPrimeSkipPillButton(
                                label = activeSeg.actionLabel,
                                onClick = { viewModel.skipActiveSegment() },
                                modifier = Modifier.focusProperties {
                                    if (!state.isLiveTv && playback.durationMs > 0L) up = seekbarFocus
                                }
                            )
                        }

                        TvPrimeIconButton(
                            icon = if (playback.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            label = if (playback.isPlaying) "Pause" else "Play",
                            onClick = {
                                viewModel.playerManager.togglePlayPause()
                                viewModel.scheduleAutoHideOverlay()
                            },
                            modifier = Modifier
                                .focusRequester(playPauseFocus)
                                .focusProperties {
                                    if (!state.isLiveTv && playback.durationMs > 0L) up = seekbarFocus
                                }
                        )

                        if (!state.isLiveTv) {
                            TvPrimeIconButton(
                                icon = Icons.Default.Replay,
                                label = "Start over",
                                onClick = { viewModel.restartPlayback() },
                                modifier = Modifier.focusProperties {
                                    if (playback.durationMs > 0L) up = seekbarFocus
                                }
                            )

                            if (viewModel.hasNextEpisode()) {
                                TvPrimeIconButton(
                                    icon = Icons.Default.SkipNext,
                                    label = "Next episode",
                                    onClick = { viewModel.playNextEpisodeNow() },
                                    modifier = Modifier.focusProperties {
                                        if (playback.durationMs > 0L) up = seekbarFocus
                                    }
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .padding(top = 10.dp, start = 2.dp, end = 2.dp)
                                .width(1.dp)
                                .height(22.dp)
                                .background(Color.White.copy(alpha = 0.28f))
                        )

                        if (!state.isLiveTv) {
                            TvPrimeIconButton(
                                icon = Icons.Default.ClosedCaption,
                                label = "Subtitles",
                                onClick = {
                                    drawerTab = 1
                                    viewModel.setOverlayMode(TvPlayerOverlayMode.DOWN_SETTINGS_DRAWER)
                                },
                                modifier = Modifier.focusProperties {
                                    if (playback.durationMs > 0L) up = seekbarFocus
                                }
                            )
                        }

                        TvPrimeIconButton(
                            icon = Icons.Default.GraphicEq,
                            label = "Audio options",
                            onClick = {
                                drawerTab = 0
                                viewModel.setOverlayMode(TvPlayerOverlayMode.DOWN_SETTINGS_DRAWER)
                            },
                            modifier = Modifier.focusProperties {
                                if (!state.isLiveTv && playback.durationMs > 0L) up = seekbarFocus
                            }
                        )

                        if (!state.isLiveTv) {
                            TvPrimeIconButton(
                                icon = Icons.Default.Tune,
                                label = "Quality & speed",
                                onClick = {
                                    drawerTab = 2
                                    viewModel.setOverlayMode(TvPlayerOverlayMode.DOWN_SETTINGS_DRAWER)
                                },
                                modifier = Modifier.focusProperties {
                                    if (playback.durationMs > 0L) up = seekbarFocus
                                }
                            )

                            TvPrimeIconButton(
                                icon = Icons.Default.Dns,
                                label = "Server",
                                onClick = {
                                    drawerTab = 3
                                    viewModel.setOverlayMode(TvPlayerOverlayMode.DOWN_SETTINGS_DRAWER)
                                },
                                modifier = Modifier.focusProperties {
                                    if (playback.durationMs > 0L) up = seekbarFocus
                                }
                            )
                        } else {
                            TvPrimeIconButton(
                                icon = Icons.Default.LiveTv,
                                label = "Channels",
                                onClick = {
                                    viewModel.setOverlayMode(TvPlayerOverlayMode.LIVE_CHANNELS_DRAWER)
                                }
                            )
                        }

                        TvPrimeIconButton(
                            icon = if (state.isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            label = if (state.isMuted) "Unmute" else "Mute",
                            onClick = { viewModel.toggleMute() },
                            modifier = Modifier.focusProperties {
                                if (!state.isLiveTv && playback.durationMs > 0L) up = seekbarFocus
                            }
                        )

                        TvPrimeIconButton(
                            icon = when (state.videoResizeMode) {
                                TvVideoResizeMode.FIT -> Icons.Default.FitScreen
                                TvVideoResizeMode.ZOOM -> Icons.Default.ZoomOutMap
                                TvVideoResizeMode.FILL -> Icons.Default.AspectRatio
                            },
                            label = "Screen: ${state.videoResizeMode.label}",
                            onClick = { viewModel.cycleVideoResizeMode() },
                            modifier = Modifier.focusProperties {
                                if (!state.isLiveTv && playback.durationMs > 0L) up = seekbarFocus
                            }
                        )

                        if (!state.isLiveTv) {
                            Box(
                                modifier = Modifier.height(42.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color.White.copy(alpha = 0.12f))
                                        .border(
                                            BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                            RoundedCornerShape(20.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Text(
                                        text = state.currentServer.displayName,
                                        color = Color.White.copy(alpha = 0.94f),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    if (!state.isLiveTv && state.episodes.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Episodes",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clipToBounds(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                state.episodes.take(5).forEach { ep ->
                                    Box(
                                        modifier = Modifier
                                            .width(210.dp)
                                            .height(118.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(TvSurfaceElevated)
                                            .border(
                                                BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                                RoundedCornerShape(8.dp)
                                            )
                                    ) {
                                        AsyncImage(
                                            model = ep.stillUrl ?: state.backdropUrl ?: state.posterUrl,
                                            contentDescription = ep.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.overlayMode == TvPlayerOverlayMode.UP_INFO_EPISODES) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.55f),
                            0.25f to Color.Transparent,
                            0.55f to Color.Black.copy(alpha = 0.45f),
                            0.78f to Color.Black.copy(alpha = 0.88f),
                            1.0f to Color.Black.copy(alpha = 0.96f)
                        )
                    )
            ) {
                Text(
                    text = state.title,
                    color = Color.White,
                    style = TextStyle(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.75f),
                            offset = Offset(0f, 2f),
                            blurRadius = 8f
                        )
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(
                            start = tokens.overscanHorizontal,
                            end = tokens.overscanHorizontal,
                            top = tokens.overscanVertical + 12.dp
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(bottom = tokens.overscanVertical + 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Episodes",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = tokens.overscanHorizontal)
                    )

                    if (state.episodes.isNotEmpty()) {
                        ProvideTvBringIntoViewSpec {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = tokens.overscanHorizontal, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                itemsIndexed(state.episodes, key = { _, it -> "${it.seasonNumber}_${it.episodeNumber}" }) { idx, ep ->
                                    val active = ep.episodeNumber == state.episodeNumber
                                    val shouldAttachFocus = active || (idx == 0 && state.episodes.none { it.episodeNumber == state.episodeNumber })
                                    TvPrimeEpisodeCard(
                                        seasonNumber = ep.seasonNumber,
                                        episodeNumber = ep.episodeNumber,
                                        title = ep.title,
                                        imageUrl = ep.stillUrl ?: state.backdropUrl ?: state.posterUrl,
                                        isPlayingNow = active,
                                        onClick = { viewModel.playEpisode(ep) },
                                        modifier = Modifier
                                            .then(if (shouldAttachFocus) Modifier.focusRequester(episodesFocus) else Modifier)
                                            .onPreviewKeyEvent { event ->
                                                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                                                    viewModel.setOverlayMode(TvPlayerOverlayMode.STANDARD_CONTROLS)
                                                    true
                                                } else {
                                                    false
                                                }
                                            }
                                    )
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = tokens.overscanHorizontal)
                                .focusRequester(episodesCloseFocus)
                        ) {
                            TvActionButton(
                                label = "Back to Controls",
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                isPrimary = true,
                                onClick = { viewModel.setOverlayMode(TvPlayerOverlayMode.STANDARD_CONTROLS) }
                            )
                        }
                    }
                }
            }
        }

        if (state.overlayMode == TvPlayerOverlayMode.DOWN_SETTINGS_DRAWER) {
            val sectionTitle = when (drawerTab) {
                0 -> "Audio"
                1 -> "Subtitles"
                2 -> "Video Quality"
                3 -> "Streaming Server"
                else -> "Playback Speed"
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.Black.copy(alpha = 0.20f),
                            0.55f to Color.Black.copy(alpha = 0.62f),
                            1.0f to Color.Black.copy(alpha = 0.90f)
                        )
                    ),
                contentAlignment = Alignment.CenterEnd
            ) {
                Column(
                    modifier = Modifier
                        .width(420.dp)
                        .fillMaxHeight()
                        .background(Color(0xFF0C1018).copy(alpha = 0.95f))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)))
                        .padding(
                            start = 24.dp,
                            end = tokens.overscanHorizontal.coerceAtLeast(24.dp),
                            top = tokens.overscanVertical + 10.dp,
                            bottom = tokens.overscanVertical + 10.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = sectionTitle,
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = state.title,
                                color = Color.White.copy(alpha = 0.58f),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TvPrimeIconButton(
                            icon = Icons.Default.Close,
                            label = "Close",
                            onClick = { viewModel.setOverlayMode(TvPlayerOverlayMode.NONE) }
                        )
                    }

                    val tabLabels = listOf("Audio", "Subtitles", "Quality", "Server", "Speed")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tabLabels.forEachIndexed { idx, title ->
                            TvPrimeSheetPill(
                                label = title,
                                selected = drawerTab == idx,
                                onClick = { drawerTab = idx },
                                modifier = if (drawerTab == idx) Modifier.focusRequester(settingsTabFocus) else Modifier
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color.White.copy(alpha = 0.10f))
                    )

                    ProvideTvBringIntoViewSpec {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            when (drawerTab) {
                                0 -> {
                                    if (audioTracks.isEmpty()) {
                                        item {
                                            Text(
                                                text = "Default audio track active",
                                                color = Color.White.copy(alpha = 0.65f),
                                                fontSize = 13.5.sp,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                    } else {
                                        itemsIndexed(audioTracks, key = { idx, track -> "${track.id}_$idx" }) { _, track ->
                                            TvDrawerOptionRow(
                                                label = track.displayName,
                                                selected = track.isSelected,
                                                onClick = { viewModel.playerManager.selectAudioTrack(track) }
                                            )
                                        }
                                    }
                                }

                                1 -> {
                                    item {
                                        Row(
                                            modifier = Modifier.padding(bottom = 4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            TvPrimeSheetPill(
                                                label = if (subtitlesEnabled) "CC: ON" else "CC: OFF",
                                                selected = subtitlesEnabled,
                                                onClick = { viewModel.playerManager.setSubtitlesEnabled(!subtitlesEnabled) }
                                            )
                                            TvPrimeSheetPill(
                                                label = "A-",
                                                selected = false,
                                                onClick = { viewModel.adjustSubtitleFontSize(-2f) }
                                            )
                                            TvPrimeSheetPill(
                                                label = "A+ (${state.subtitleFontSizeSp.toInt()}sp)",
                                                selected = false,
                                                onClick = { viewModel.adjustSubtitleFontSize(2f) }
                                            )
                                        }
                                    }
                                    if (subtitleTracks.isEmpty()) {
                                        item {
                                            Text(
                                                text = "No subtitle tracks available for this stream",
                                                color = Color.White.copy(alpha = 0.65f),
                                                fontSize = 13.5.sp,
                                                modifier = Modifier.padding(vertical = 8.dp)
                                            )
                                        }
                                    } else {
                                        itemsIndexed(subtitleTracks, key = { idx, sub -> "${sub.id}_$idx" }) { _, sub ->
                                            TvDrawerOptionRow(
                                                label = sub.displayName,
                                                selected = sub.isSelected && subtitlesEnabled,
                                                onClick = { viewModel.playerManager.selectSubtitleTrack(sub) }
                                            )
                                        }
                                    }
                                }

                                2 -> {
                                    itemsIndexed(state.availableStreams, key = { idx, stream -> "${stream.url}_$idx" }) { _, stream ->
                                        TvDrawerOptionRow(
                                            label = "${stream.quality} • ${stream.label ?: stream.format.uppercase()}",
                                            selected = stream.url == state.activeStream?.url,
                                            onClick = {
                                                viewModel.switchStream(stream)
                                                viewModel.setOverlayMode(TvPlayerOverlayMode.NONE)
                                            }
                                        )
                                    }
                                }

                                3 -> {
                                    itemsIndexed(StreamingServer.entries, key = { idx, s -> "${s.id}_$idx" }) { _, server ->
                                        TvDrawerOptionRow(
                                            label = "${server.displayName} • ${server.tag}",
                                            selected = server == state.currentServer,
                                            onClick = {
                                                viewModel.switchServer(server)
                                                viewModel.setOverlayMode(TvPlayerOverlayMode.NONE)
                                            }
                                        )
                                    }
                                }

                                else -> {
                                    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                                    itemsIndexed(speeds, key = { idx, sp -> "${sp}_$idx" }) { _, speed ->
                                        TvDrawerOptionRow(
                                            label = if (speed == 1.0f) "1.0x (Normal)" else "${speed}x",
                                            selected = playback.playbackSpeed == speed,
                                            onClick = {
                                                viewModel.playerManager.setSpeed(speed)
                                                viewModel.setOverlayMode(TvPlayerOverlayMode.NONE)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.overlayMode == TvPlayerOverlayMode.LIVE_CHANNELS_DRAWER) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f)),
                contentAlignment = Alignment.CenterStart
            ) {
                Column(
                    modifier = Modifier
                        .width(380.dp)
                        .fillMaxHeight()
                        .background(Color(0xFF0C1018).copy(alpha = 0.95f))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)))
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Live TV Channels", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                        TvPrimeIconButton(
                            icon = Icons.Default.Close,
                            label = "Close",
                            onClick = { viewModel.setOverlayMode(TvPlayerOverlayMode.NONE) },
                            modifier = Modifier.focusRequester(liveDrawerFocus)
                        )
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(state.liveChannels, key = { idx, ch -> "${ch.id}_$idx" }) { _, ch ->
                            TvDrawerOptionRow(
                                label = "${ch.name} • ${ch.groupTitle ?: "Live"}",
                                selected = ch.id == state.currentChannel?.id,
                                onClick = {
                                    viewModel.switchToChannel(ch)
                                    viewModel.setOverlayMode(TvPlayerOverlayMode.NONE)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TvPrimeSheetPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val active = isFocused || isHovered

    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                when {
                    active -> Color.White
                    selected -> Color.White.copy(alpha = 0.18f)
                    else -> Color.White.copy(alpha = 0.06f)
                }
            )
            .border(
                BorderStroke(
                    1.dp,
                    when {
                        active -> Color.White
                        selected -> Color.White.copy(alpha = 0.35f)
                        else -> Color.White.copy(alpha = 0.12f)
                    }
                ),
                RoundedCornerShape(8.dp)
            )
            .hoverable(interactionSource)
            .focusable(interactionSource = interactionSource)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.Enter || event.key == Key.DirectionCenter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) Color.Black else Color.White.copy(alpha = if (selected) 1f else 0.78f),
            fontSize = 12.sp,
            fontWeight = if (active || selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun TvDrawerOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val active = isFocused || isHovered

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    active -> Color.White
                    selected -> Color.White.copy(alpha = 0.14f)
                    else -> Color.White.copy(alpha = 0.04f)
                }
            )
            .border(
                BorderStroke(
                    1.dp,
                    when {
                        active -> Color.White
                        selected -> Color.White.copy(alpha = 0.28f)
                        else -> Color.White.copy(alpha = 0.08f)
                    }
                ),
                RoundedCornerShape(10.dp)
            )
            .hoverable(interactionSource)
            .focusable(interactionSource = interactionSource)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.Enter || event.key == Key.DirectionCenter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (active) Color.Black else Color.White.copy(alpha = if (selected) 1f else 0.86f),
            fontSize = 14.sp,
            fontWeight = if (active || selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Active",
                tint = if (active) Color.Black else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun TvPrimeSkipPillButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val active = isFocused || isHovered

    Box(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) Color.White else Color.White.copy(alpha = 0.22f))
            .border(
                BorderStroke(1.dp, if (active) Color.White else Color.White.copy(alpha = 0.30f)),
                RoundedCornerShape(8.dp)
            )
            .hoverable(interactionSource)
            .focusable(interactionSource = interactionSource)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.Enter || event.key == Key.DirectionCenter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) Color.Black else Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun TvPrimeIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val active = isFocused || isHovered

    Column(
        modifier = modifier.height(64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(if (active) Color.White else Color.Transparent)
                .hoverable(interactionSource)
                .focusable(interactionSource = interactionSource)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyUp &&
                        (event.key == Key.Enter || event.key == Key.DirectionCenter || event.key == Key.NumPadEnter)
                    ) {
                        onClick()
                        true
                    } else {
                        false
                    }
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) Color.Black else Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
        if (active) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun TvPrimeEpisodeCard(
    seasonNumber: Int,
    episodeNumber: Int,
    title: String,
    imageUrl: String?,
    isPlayingNow: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val active = isFocused || isHovered

    Column(
        modifier = modifier.width(216.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(216.dp)
                .height(122.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(TvSurfaceElevated)
                .border(
                    BorderStroke(
                        width = if (active) 2.5.dp else 1.dp,
                        color = if (active) Color.White else Color.White.copy(alpha = 0.16f)
                    ),
                    RoundedCornerShape(8.dp)
                )
                .hoverable(interactionSource)
                .focusable(interactionSource = interactionSource)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyUp &&
                        (event.key == Key.Enter || event.key == Key.DirectionCenter || event.key == Key.NumPadEnter)
                    ) {
                        onClick()
                        true
                    } else {
                        false
                    }
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.4f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.72f)
                        )
                    )
            )
            if (isPlayingNow) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Now playing",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "S$seasonNumber E$episodeNumber",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = title,
                color = Color.White.copy(alpha = 0.80f),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TvPrimeSeekBar(
    progress: Float,
    bufferedProgress: Float,
    durationMs: Long,
    skipSegments: List<MediaSegment>,
    onStepSeek: (Boolean) -> Unit,
    onHoldSeekStart: (Boolean) -> Unit,
    onHoldSeekEnd: () -> Unit,
    onScrubToFraction: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val active = isFocused || isHovered
    val barHeight by animateDpAsState(
        targetValue = if (active) 4.dp else 3.dp,
        animationSpec = tween(120),
        label = "primeSeekBarHeight"
    )
    var trackWidthPx by remember { mutableIntStateOf(1) }

    Box(
        modifier = modifier
            .height(26.dp)
            .onSizeChanged { trackWidthPx = it.width.coerceAtLeast(1) }
            .hoverable(interactionSource)
            .focusable(interactionSource = interactionSource)
            .onPreviewKeyEvent { event ->
                val isLeft = event.key == Key.DirectionLeft
                val isRight = event.key == Key.DirectionRight
                if (isLeft || isRight) {
                    val forward = isRight
                    if (event.type == KeyEventType.KeyDown) {
                        if (event.nativeKeyEvent.repeatCount == 0) {
                            onStepSeek(forward)
                        } else if (event.nativeKeyEvent.repeatCount >= 2) {
                            onHoldSeekStart(forward)
                        }
                        true
                    } else if (event.type == KeyEventType.KeyUp) {
                        onHoldSeekEnd()
                        true
                    } else {
                        false
                    }
                } else {
                    false
                }
            }
            .pointerInput(trackWidthPx) {
                detectTapGestures { offset ->
                    val frac = (offset.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                    onScrubToFraction(frac)
                    onScrubFinished()
                }
            }
            .pointerInput(trackWidthPx) {
                detectHorizontalDragGestures(
                    onDragEnd = { onScrubFinished() },
                    onDragCancel = { onScrubFinished() }
                ) { change, _ ->
                    change.consume()
                    val frac = (change.position.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                    onScrubToFraction(frac)
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.28f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(bufferedProgress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = 0.42f))
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Color.White)
            )
        }

        if (durationMs > 0L) {
            skipSegments.forEach { seg ->
                val startFrac = (seg.startMs.toFloat() / durationMs.toFloat()).coerceIn(0.01f, 0.99f)
                val endFrac = seg.endMs?.let { (it.toFloat() / durationMs.toFloat()).coerceIn(0.01f, 0.99f) }
                listOfNotNull(startFrac, endFrac).forEach { frac ->
                    val dotOffsetX = ((trackWidthPx * frac).toInt() - 4).coerceIn(0, (trackWidthPx - 8).coerceAtLeast(0))
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(dotOffsetX, 0) }
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.9f))
                    )
                }
            }
        }

        if (active) {
            val tickOffsetX = ((trackWidthPx * progress.coerceIn(0f, 1f)).toInt() - 3).coerceIn(0, (trackWidthPx - 6).coerceAtLeast(0))
            Box(
                modifier = Modifier
                    .offset { IntOffset(tickOffsetX, 0) }
                    .width(4.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White)
            )
        } else {
            val thumbOffsetX = ((trackWidthPx * progress.coerceIn(0f, 1f)).toInt() - 8).coerceIn(0, (trackWidthPx - 16).coerceAtLeast(0))
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffsetX, 0) }
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(Color.White)
            )
        }
    }
}

private fun formatTvTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0L) {
        String.format("%d:%02d:%02d", hrs, mins, secs)
    } else {
        String.format("%02d:%02d", mins, secs)
    }
}
