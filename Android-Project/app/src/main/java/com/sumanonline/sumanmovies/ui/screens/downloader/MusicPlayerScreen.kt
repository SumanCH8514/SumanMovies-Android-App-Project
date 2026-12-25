package com.sumanonline.sumanmovies.ui.screens.downloader

import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.ui.theme.amoledSurface
import com.sumanonline.sumanmovies.ui.theme.LocalAmoledBlack

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShortText
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.FileProvider
import androidx.core.os.bundleOf
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.SumanMoviesApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.nio.charset.Charset
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private data class AudioTrackDetails(
    val path: String,
    val title: String,
    val artist: String,
    val album: String,
    val year: String,
    val formatSpec: String,
    val durationMs: Long,
    val artworkBitmap: Bitmap? = null,
    val posterUrl: String? = null,
    val dominantColor: Color = Color(0xFF2B1114),
    val syncedLines: List<LyricCue> = emptyList(),
    val plainLyrics: String = ""
)

private data class LyricCue(
    val timeMs: Long,
    val text: String
)

private enum class AudioRepeatMode {
    OFF, ALL, ONE
}

@OptIn(UnstableApi::class)
@Composable
internal fun MusicPlayerScreen(
    music: MusicSession,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateTab: ((String) -> Unit)? = null
) {
    val context = LocalContext.current

    val controller = music.controller
    val initialPath = controller?.currentMediaItem?.mediaId ?: music.pending?.path.orEmpty()
    val initialTitle = controller?.mediaMetadata?.title?.toString() ?: music.pending?.title.orEmpty()
    val initialPosterUrl = controller?.mediaMetadata?.artworkUri?.toString() ?: music.pending?.poster
    var queueSize by remember { mutableIntStateOf(0) }
    var currentIndex by remember { mutableIntStateOf(0) }
    var currentPath by remember { mutableStateOf(initialPath) }

    var details by remember {
        mutableStateOf(
            AudioTrackDetails(
                path = initialPath,
                title = initialTitle.ifBlank { File(initialPath).nameWithoutExtension },
                artist = "Offline Audio",
                album = "",
                year = "",
                formatSpec = inferFormatLabel(initialPath),
                durationMs = 0L,
                posterUrl = initialPosterUrl
            )
        )
    }

    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var isSeeking by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    BackHandler {
        if (showLyrics) showLyrics = false else onBack()
    }
    var showOptionsDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableStateOf(AudioRepeatMode.OFF) }
    var shuffleEnabled by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    val sleepTimerMinutes = music.sleepMinutes

    val waveformHeights = remember(currentPath) {
        val rng = Random(currentPath.hashCode())
        List(58) { i ->
            val edgeFade = when {
                i < 4 -> 0.4f + i * 0.15f
                i > 53 -> 0.4f + (57 - i) * 0.15f
                else -> 1f
            }
            val wave = (0.3f + 0.65f * abs(sin(i * 0.42f + rng.nextFloat() * 0.9f))) * edgeFade
            wave.coerceIn(0.16f, 0.98f)
        }
    }

    val playerBackground = if (LocalAmoledBlack.current) {
        Modifier.background(Color.Black)
    } else {
        val animatedTint by animateColorAsState(
            targetValue = details.dominantColor,
            animationSpec = tween(550),
            label = "audioPlayerTint"
        )
        Modifier.background(
            Brush.verticalGradient(
                listOf(animatedTint.copy(alpha = 0.92f), animatedTint.copy(alpha = 0.55f), Color(0xFF0A0808))
            )
        )
    }

    fun seekTo(targetMs: Long) {
        val player = controller ?: return
        val target = targetMs.coerceIn(0L, durationMs.coerceAtLeast(0L))
        player.seekTo(target)
        positionMs = target
    }

    fun syncPlayback(player: Player) {
        queueSize = player.mediaItemCount
        currentIndex = player.currentMediaItemIndex
        currentPath = player.currentMediaItem?.mediaId.orEmpty()
        durationMs = player.duration.takeIf { it != C.TIME_UNSET }?.coerceAtLeast(0L) ?: 0L
        isPlaying = player.playWhenReady && player.playbackState != Player.STATE_ENDED &&
            player.playbackState != Player.STATE_IDLE
        if (!isSeeking) positionMs = player.currentPosition.coerceAtLeast(0L)
        repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_ALL -> AudioRepeatMode.ALL
            Player.REPEAT_MODE_ONE -> AudioRepeatMode.ONE
            else -> AudioRepeatMode.OFF
        }
        shuffleEnabled = player.shuffleModeEnabled
        playbackSpeed = player.playbackParameters.speed
    }

    DisposableEffect(controller) {
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) = syncPlayback(player)
        }
        controller?.let {
            it.addListener(listener)
            syncPlayback(it)
        }
        onDispose { controller?.removeListener(listener) }
    }

    LaunchedEffect(currentPath, initialTitle, initialPosterUrl) {
        val activePath = currentPath.takeIf(String::isNotBlank) ?: return@LaunchedEffect
        details = withContext(Dispatchers.IO) {
            readAudioDetails(
                activePath,
                if (activePath == initialPath) initialTitle else "",
                if (activePath == initialPath) initialPosterUrl else null
            )
        }
    }

    LaunchedEffect(controller, isSeeking) {
        val player = controller ?: return@LaunchedEffect
        while (!isSeeking) {
            if (player.isPlaying) positionMs = player.currentPosition.coerceAtLeast(0L)
            delay(180L)
        }
    }

    if (music.failed || (music.pending == null && controller != null && queueSize == 0)) {
        Column(
            modifier = modifier.fillMaxSize().background(Color.Black),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(if (music.failed) "Could not connect to the music player" else "No audio is playing", color = Color.White)
            if (music.failed) {
                androidx.compose.material3.TextButton(onClick = music::retry) { Text(appText(R.string.action_retry)) }
            }
            androidx.compose.material3.TextButton(onClick = onBack) { Text(appText(R.string.ap_back)) }
        }
        return
    }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val progress = (positionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val subtitleText = buildString {
        if (details.artist.isNotBlank()) append(details.artist)
        if (details.album.isNotBlank()) {
            if (isNotEmpty()) append(" - ")
            append(details.album)
        }
        if (isEmpty()) append("Offline Audio")
    }

    val activeLyricIndex = remember(details.syncedLines, positionMs) {
        if (details.syncedLines.isEmpty()) -1
        else {
            var idx = -1
            for (i in details.syncedLines.indices) {
                if (positionMs >= details.syncedLines[i].timeMs) idx = i else break
            }
            idx
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(playerBackground)
    ) {
        if (showLyrics) {
            FullScreenLyricsPage(
                details = details,
                subtitleText = subtitleText,
                activeIndex = activeLyricIndex,
                isPlaying = isPlaying,
                positionMs = positionMs,
                durationMs = durationMs,
                onSeekStart = { isSeeking = true },
                onSeekChange = { target -> positionMs = target },
                onSeekCommit = { target ->
                    seekTo(target)
                    isSeeking = false
                },
                onTogglePlayPause = { controller?.toggleMusicPlayback() },
                onOpenOptions = { showOptionsDialog = true },
                onCloseLyrics = { showLyrics = false },
                onNavigateTab = { route ->
                    if (onNavigateTab != null) onNavigateTab(route) else onBack()
                }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(top = 6.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(amoledSurface(Color(0xFF140D0E)))
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        when {
                            details.artworkBitmap != null -> {
                                Image(
                                    bitmap = details.artworkBitmap!!.asImageBitmap(),
                                    contentDescription = details.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            !details.posterUrl.isNullOrBlank() -> {
                                AsyncImage(
                                    model = details.posterUrl,
                                    contentDescription = details.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Default.MusicNote,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.35f),
                                    modifier = Modifier.size(92.dp)
                                )
                            }
                        }
                    }

                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.42f))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (showLyrics) Color.White else Color.Black.copy(alpha = 0.48f))
                            .clickable { showLyrics = !showLyrics },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShortText,
                            contentDescription = "Lyrics",
                            tint = if (showLyrics) Color.Black else Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f))
                            .clickable { showOptionsDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = details.title,
                        color = Color.White,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.11f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = subtitleText,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            initialDelayMillis = 1200
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlayerActionPill(
                    active = playbackSpeed != 1.0f,
                    onClick = { showSpeedDialog = true },
                    modifier = Modifier.width(66.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GraphicEq,
                        contentDescription = "Audio settings",
                        tint = Color.White.copy(alpha = if (playbackSpeed != 1.0f) 1f else 0.72f),
                        modifier = Modifier.size(21.dp)
                    )
                }

                PlayerActionPill(
                    active = sleepTimerMinutes > 0,
                    onClick = {
                        val next = when (sleepTimerMinutes) {
                            0 -> 15
                            15 -> 30
                            30 -> 45
                            45 -> 60
                            else -> 0
                        }
                        val player = controller ?: return@PlayerActionPill
                        player.sendCustomCommand(
                            MusicPlaybackService.SET_SLEEP_TIMER,
                            bundleOf(MusicPlaybackService.SLEEP_MINUTES to next)
                        )
                        val msg = if (next > 0) "Sleep timer set: ${next}m" else "Sleep timer off"
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.width(66.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = "Sleep timer",
                        tint = Color.White.copy(alpha = if (sleepTimerMinutes > 0) 1f else 0.72f),
                        modifier = Modifier.size(21.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable { showInfoDialog = true }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (queueSize > 1) "${currentIndex + 1}/$queueSize" else "-/-",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                PlayerActionPill(
                    active = repeatMode != AudioRepeatMode.OFF,
                    onClick = {
                        val player = controller ?: return@PlayerActionPill
                        val next = when (repeatMode) {
                            AudioRepeatMode.OFF -> AudioRepeatMode.ALL
                            AudioRepeatMode.ALL -> AudioRepeatMode.ONE
                            AudioRepeatMode.ONE -> AudioRepeatMode.OFF
                        }
                        player.repeatMode = when (next) {
                            AudioRepeatMode.OFF -> Player.REPEAT_MODE_OFF
                            AudioRepeatMode.ALL -> Player.REPEAT_MODE_ALL
                            AudioRepeatMode.ONE -> Player.REPEAT_MODE_ONE
                        }
                        val label = when (next) {
                            AudioRepeatMode.OFF -> "Repeat Off"
                            AudioRepeatMode.ALL -> "Repeat All"
                            AudioRepeatMode.ONE -> "Repeat One"
                        }
                        Toast.makeText(context, label, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.width(66.dp)
                ) {
                    Icon(
                        imageVector = if (repeatMode == AudioRepeatMode.ONE) Icons.Default.RepeatOne else Icons.Default.Repeat,
                        contentDescription = "Repeat",
                        tint = Color.White.copy(alpha = if (repeatMode != AudioRepeatMode.OFF) 1f else 0.72f),
                        modifier = Modifier.size(21.dp)
                    )
                }

                PlayerActionPill(
                    active = shuffleEnabled,
                    onClick = {
                        val player = controller ?: return@PlayerActionPill
                        val enabled = !player.shuffleModeEnabled
                        player.shuffleModeEnabled = enabled
                        Toast.makeText(
                            context,
                            if (enabled) "Shuffle On" else "Shuffle Off",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    modifier = Modifier.width(66.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = "Shuffle",
                        tint = Color.White.copy(alpha = if (shuffleEnabled) 1f else 0.72f),
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 8.dp)
                        .pointerInput(safeDuration) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val target = (frac * safeDuration).toLong()
                                seekTo(target)
                            }
                        }
                        .pointerInput(safeDuration) {
                            detectHorizontalDragGestures(
                                onDragStart = { isSeeking = true },
                                onDragEnd = {
                                    seekTo(positionMs)
                                    isSeeking = false
                                },
                                onDragCancel = { isSeeking = false },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    positionMs = (frac * safeDuration).toLong()
                                }
                            )
                        }
                ) {
                    val count = waveformHeights.size
                    val step = size.width / count.toFloat()
                    val barWidth = (step * 0.56f).coerceAtLeast(3f)
                    val centerY = size.height / 2f
                    val activeBars = (progress * count).toInt()
                    for (i in 0 until count) {
                        val barH = size.height * waveformHeights[i]
                        val x = i * step + (step - barWidth) / 2f
                        val isPlayed = i <= activeBars
                        drawRoundRect(
                            color = if (isPlayed) Color.White.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.24f),
                            topLeft = Offset(x, centerY - barH / 2f),
                            size = Size(barWidth, barH),
                            cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f))
                            .clickable { controller?.seekToPrevious() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = "Previous",
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .clickable { seekTo(positionMs - 10_000L) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastRewind,
                            contentDescription = "Rewind 10s",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(92.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .clickable { controller?.toggleMusicPlayback() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .clickable { seekTo(positionMs + 10_000L) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = "Forward 10s",
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f))
                            .clickable { controller?.seekToNextMediaItem() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Next",
                            tint = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = formatTrackTime(positionMs),
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = formatTrackTime(durationMs),
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(amoledSurface(Color(0xFF141518).copy(alpha = 0.94f)))
                    .border(BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(22.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                MusicPlayerNavRow(
                    onNavigateTab = { route ->
                        if (onNavigateTab != null) onNavigateTab(route) else onBack()
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
        }
    }

    if (showOptionsDialog) {
        Dialog(onDismissRequest = { showOptionsDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(amoledSurface(Color(0xFF17171D)))
                    .border(BorderStroke(0.5.dp, Color.White.copy(alpha = 0.1f)), RoundedCornerShape(20.dp))
                    .padding(vertical = 10.dp)
            ) {
                OptionRow(Icons.Default.Share, "Share Audio") {
                    showOptionsDialog = false
                    shareLocalAudio(context, currentPath)
                }
                OptionRow(Icons.AutoMirrored.Filled.OpenInNew, "Open in External Player") {
                    showOptionsDialog = false
                    openLocalAudioExternal(context, currentPath)
                }
                OptionRow(Icons.Default.Info, "Audio Details") {
                    showOptionsDialog = false
                    showInfoDialog = true
                }
                OptionRow(Icons.Default.Close, "Stop playback") {
                    showOptionsDialog = false
                    music.stop()
                    onBack()
                }
            }
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        Dialog(onDismissRequest = { showSpeedDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(amoledSurface(Color(0xFF17171D)))
                    .border(BorderStroke(0.5.dp, Color.White.copy(alpha = 0.1f)), RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Playback Speed",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    speeds.forEach { spd ->
                        val active = playbackSpeed == spd
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color.White else Color(0xFF23232C))
                                .clickable {
                                    controller?.setPlaybackSpeed(spd)
                                    showSpeedDialog = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${spd}x",
                                color = if (active) Color.Black else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showInfoDialog) {
        Dialog(onDismissRequest = { showInfoDialog = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(amoledSurface(Color(0xFF17171D)))
                    .border(BorderStroke(0.5.dp, Color.White.copy(alpha = 0.1f)), RoundedCornerShape(20.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Track Info",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                InfoPairRow("Title", details.title)
                InfoPairRow("Artist", details.artist.ifBlank { "Unknown" })
                InfoPairRow("Album", details.album.ifBlank { "Single" })
                if (details.year.isNotBlank()) InfoPairRow("Year", details.year)
                InfoPairRow("Format", details.formatSpec)
                InfoPairRow(
                    "Lyrics",
                    when {
                        details.syncedLines.isNotEmpty() -> "Synced (${details.syncedLines.size} lines)"
                        details.plainLyrics.isNotBlank() -> "Available (plain)"
                        else -> "Not found"
                    }
                )
            }
        }
    }
}

@Composable
private fun PlayerActionPill(
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(50))
            .background(if (active) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun FullScreenLyricsPage(
    details: AudioTrackDetails,
    subtitleText: String,
    activeIndex: Int,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    onSeekStart: () -> Unit,
    onSeekChange: (Long) -> Unit,
    onSeekCommit: (Long) -> Unit,
    onTogglePlayPause: () -> Unit,
    onOpenOptions: () -> Unit,
    onCloseLyrics: () -> Unit,
    onNavigateTab: (String) -> Unit
) {
    val listState = rememberLazyListState()
    val safeDur = durationMs.coerceAtLeast(1L)
    val sliderFraction = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    val extLower = File(details.path).extension.lowercase().ifBlank { "mp3" }
    val metaLine = "${formatTrackTime(durationMs)} | $extLower"

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && details.syncedLines.isNotEmpty()) {
            try {
                listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
            } catch (_: Exception) {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(amoledSurface(Color(0xFF1A1618)))
                        .clickable { onCloseLyrics() },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        details.artworkBitmap != null -> {
                            Image(
                                bitmap = details.artworkBitmap.asImageBitmap(),
                                contentDescription = details.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        !details.posterUrl.isNullOrBlank() -> {
                            AsyncImage(
                                model = details.posterUrl,
                                contentDescription = details.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.5f),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = details.title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            initialDelayMillis = 1200
                        )
                    )
                    Text(
                        text = subtitleText,
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            initialDelayMillis = 1200
                        )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShortText,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.68f),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = metaLine,
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)), CircleShape)
                        .background(Color.Black.copy(alpha = 0.25f))
                        .clickable { onOpenOptions() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Options",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    details.syncedLines.isNotEmpty() -> {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 148.dp),
                            verticalArrangement = Arrangement.spacedBy(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            itemsIndexed(details.syncedLines) { index, cue ->
                                val isCurrent = index == activeIndex
                                val lineColor by animateColorAsState(
                                    targetValue = if (isCurrent) Color.White else Color.White.copy(alpha = 0.42f),
                                    animationSpec = tween(220),
                                    label = "lyricLineColor_$index"
                                )
                                Text(
                                    text = cue.text,
                                    color = lineColor,
                                    fontSize = if (isCurrent) 24.sp else 21.sp,
                                    fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.Bold,
                                    lineHeight = if (isCurrent) 31.sp else 28.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSeekCommit(cue.timeMs) }
                                )
                            }
                        }
                    }
                    details.plainLyrics.isNotBlank() -> {
                        val lines = remember(details.plainLyrics) {
                            details.plainLyrics.lines().map { it.trim() }.filter { it.isNotBlank() }
                        }
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 28.dp, bottom = 148.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            itemsIndexed(lines) { _, line ->
                                Text(
                                    text = line,
                                    color = Color.White.copy(alpha = 0.86f),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 28.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                    else -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ShortText,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.35f),
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = "No lyrics found for this track",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.45f), Color.Transparent)
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(72.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                            )
                        )
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(amoledSurface(Color(0xFF141518).copy(alpha = 0.96f)))
                .border(BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(22.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCloseLyrics() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(amoledSurface(Color(0xFF1E1F24))),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        details.artworkBitmap != null -> {
                            Image(
                                bitmap = details.artworkBitmap.asImageBitmap(),
                                contentDescription = details.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        !details.posterUrl.isNullOrBlank() -> {
                            AsyncImage(
                                model = details.posterUrl,
                                contentDescription = details.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        else -> {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.6f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = details.title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee(
                            iterations = Int.MAX_VALUE,
                            initialDelayMillis = 1200
                        )
                    )
                    Text(
                        text = details.artist,
                        color = Color(0xFFB3B7C2),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Slider(
                value = sliderFraction,
                onValueChange = { f ->
                    onSeekStart()
                    onSeekChange((f * safeDur).toLong())
                },
                onValueChangeFinished = {
                    onSeekCommit(positionMs)
                },
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFB0B3B8),
                    activeTrackColor = Color(0xFFB0B3B8),
                    inactiveTrackColor = Color(0xFF2B2E36)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
            )

            MusicPlayerNavRow(
                onNavigateTab = onNavigateTab,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun MusicPlayerNavRow(
    onNavigateTab: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf(
            Triple(Icons.Outlined.Home, "Home", com.sumanonline.sumanmovies.ui.navigation.Screen.Home.route),
            Triple(Icons.Outlined.GridView, "Provider", com.sumanonline.sumanmovies.ui.navigation.Screen.StreamingProviders.route),
            Triple(Icons.Outlined.History, "Activity", com.sumanonline.sumanmovies.ui.navigation.Screen.Activity.route),
            Triple(Icons.Outlined.BookmarkBorder, "Library", com.sumanonline.sumanmovies.ui.navigation.Screen.Library.route),
            Triple(Icons.Outlined.PersonOutline, "Profile", com.sumanonline.sumanmovies.ui.navigation.Screen.Profile.route)
        ).forEach { (icon, desc, route) ->
            IconButton(
                onClick = { onNavigateTab(route) },
                modifier = Modifier.size(38.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = desc,
                    tint = if (desc == "Library") Color.White else Color(0xFF9EA3AE),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun LyricsOverlayPanel(
    syncedLines: List<LyricCue>,
    plainLyrics: String,
    activeIndex: Int,
    onSeekTo: (Long) -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0 && syncedLines.isNotEmpty()) {
            try {
                listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0))
            } catch (_: Exception) {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.86f))
            .padding(horizontal = 20.dp)
    ) {
        when {
            syncedLines.isNotEmpty() -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 56.dp, bottom = 72.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(syncedLines) { index, cue ->
                        val isCurrent = index == activeIndex
                        Text(
                            text = cue.text,
                            color = if (isCurrent) Color.White else Color.White.copy(alpha = 0.4f),
                            fontSize = if (isCurrent) 21.sp else 17.sp,
                            fontWeight = if (isCurrent) FontWeight.ExtraBold else FontWeight.SemiBold,
                            lineHeight = if (isCurrent) 27.sp else 23.sp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSeekTo(cue.timeMs) }
                        )
                    }
                }
            }
            plainLyrics.isNotBlank() -> {
                val lines = remember(plainLyrics) {
                    plainLyrics.lines().map { it.trim() }.filter { it.isNotBlank() }
                }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 56.dp, bottom = 72.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(lines) { _, line ->
                        Text(
                            text = line,
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            lineHeight = 24.sp
                        )
                    }
                }
            }
            else -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ShortText,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = "No lyrics found for this track",
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun OptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun InfoPairRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = Color(0xFF9CA3AF),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

private fun readAudioDetails(
    path: String,
    fallbackTitle: String,
    fallbackPoster: String?
): AudioTrackDetails {
    val file = File(path)
    var title = fallbackTitle.ifBlank { file.nameWithoutExtension }
    var artist = ""
    var album = ""
    var year = ""
    var durationMs = 0L
    var bitrateKbps = 0
    var sampleRateKhz = 0
    var artworkBitmap: Bitmap? = null

    val retriever = MediaMetadataRetriever()
    try {
        if (file.exists()) retriever.setDataSource(file.absolutePath)
        else retriever.setDataSource(path)

        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() }?.let { title = it }
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            ?.takeIf { it.isNotBlank() }?.let { artist = it }
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            ?.takeIf { it.isNotBlank() }?.let { album = it }
        retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
            ?.takeIf { it.isNotBlank() }?.let { year = it }
        durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        val bitrateBps = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0
        if (bitrateBps > 0) bitrateKbps = bitrateBps / 1000
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val sr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
            if (sr > 0) sampleRateKhz = sr / 1000
        }
        val pic = retriever.embeddedPicture
        if (pic != null && pic.isNotEmpty()) {
            artworkBitmap = BitmapFactory.decodeByteArray(pic, 0, pic.size)
        }
    } catch (_: Exception) {
    } finally {
        try { retriever.release() } catch (_: Exception) {}
    }

    if (sampleRateKhz <= 0 && file.exists()) {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(file.absolutePath)
            if (extractor.trackCount > 0) {
                val fmt = extractor.getTrackFormat(0)
                if (fmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                    sampleRateKhz = fmt.getInteger(MediaFormat.KEY_SAMPLE_RATE) / 1000
                }
            }
        } catch (_: Exception) {
        } finally {
            try { extractor.release() } catch (_: Exception) {}
        }
    }

    val ext = inferFormatLabel(path)
    val spec = buildString {
        if (sampleRateKhz > 0) append("$sampleRateKhz KHZ ")
        if (bitrateKbps > 0) append("$bitrateKbps KBPS ")
        append(ext)
    }.trim()

    val dominant = extractDominantDarkColor(artworkBitmap)
    val (synced, plain) = loadLyricsForLocalAudio(file)

    return AudioTrackDetails(
        path = path,
        title = title,
        artist = artist.ifBlank { "Offline Audio" },
        album = album,
        year = year,
        formatSpec = spec,
        durationMs = durationMs,
        artworkBitmap = artworkBitmap,
        posterUrl = fallbackPoster,
        dominantColor = dominant,
        syncedLines = synced,
        plainLyrics = plain
    )
}

private fun extractDominantDarkColor(bitmap: Bitmap?): Color {
    if (bitmap == null) return Color(0xFF281216)
    return try {
        val small = Bitmap.createScaledBitmap(bitmap, 12, 12, true)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0L
        for (y in 0 until small.height) {
            for (x in 0 until small.width) {
                val px = small.getPixel(x, y)
                rSum += (px shr 16) and 0xFF
                gSum += (px shr 8) and 0xFF
                bSum += px and 0xFF
                count++
            }
        }
        small.recycle()
        if (count == 0L) return Color(0xFF281216)
        val r = ((rSum / count) * 0.42f).toInt().coerceIn(22, 95)
        val g = ((gSum / count) * 0.42f).toInt().coerceIn(14, 80)
        val b = ((bSum / count) * 0.42f).toInt().coerceIn(16, 85)
        Color(r, g, b)
    } catch (_: Exception) {
        Color(0xFF281216)
    }
}

private fun loadLyricsForLocalAudio(mp3File: File): Pair<List<LyricCue>, String> {
    if (!mp3File.exists()) return emptyList<LyricCue>() to ""
    val lrcFile = File(mp3File.parentFile, "${mp3File.nameWithoutExtension}.lrc")
    if (lrcFile.exists() && lrcFile.length() > 0L) {
        val lrcText = try { lrcFile.readText(Charsets.UTF_8) } catch (_: Exception) { "" }
        val cues = parseLrcCues(lrcText)
        if (cues.isNotEmpty()) {
            return cues to cues.joinToString("\n") { it.text }
        }
    }
    return readEmbeddedId3Lyrics(mp3File)
}

private fun parseLrcCues(lrc: String): List<LyricCue> {
    val rx = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?\](.*)""")
    val out = mutableListOf<LyricCue>()
    for (raw in lrc.lines()) {
        val m = rx.find(raw.trim()) ?: continue
        val min = m.groupValues[1].toLongOrNull() ?: continue
        val sec = m.groupValues[2].toLongOrNull() ?: continue
        val frac = m.groupValues[3]
        val msPart = when (frac.length) {
            0 -> 0L
            1 -> (frac.toLongOrNull() ?: 0L) * 100L
            2 -> (frac.toLongOrNull() ?: 0L) * 10L
            else -> frac.take(3).toLongOrNull() ?: 0L
        }
        val text = m.groupValues[4].trim()
        if (text.isBlank()) continue
        out.add(LyricCue(min * 60_000L + sec * 1_000L + msPart, text))
    }
    return out.sortedBy { it.timeMs }
}

private fun readEmbeddedId3Lyrics(file: File): Pair<List<LyricCue>, String> {
    return try {
        FileInputStream(file).use { input ->
            val header = ByteArray(10)
            if (input.read(header) < 10) return emptyList<LyricCue>() to ""
            if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) {
                return emptyList<LyricCue>() to ""
            }
            val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
                ((header[7].toInt() and 0x7F) shl 14) or
                ((header[8].toInt() and 0x7F) shl 7) or
                (header[9].toInt() and 0x7F)
            val safeSize = tagSize.coerceAtMost(8 * 1024 * 1024)
            val body = ByteArray(safeSize)
            var readTotal = 0
            while (readTotal < safeSize) {
                val n = input.read(body, readTotal, safeSize - readTotal)
                if (n <= 0) break
                readTotal += n
            }

            val syltCues = mutableListOf<LyricCue>()
            var usltText = ""
            var pos = 0
            while (pos + 10 <= readTotal) {
                val id = String(body, pos, 4, Charsets.ISO_8859_1)
                if (id[0].code == 0) break
                val size = ((body[pos + 4].toInt() and 0xFF) shl 24) or
                    ((body[pos + 5].toInt() and 0xFF) shl 16) or
                    ((body[pos + 6].toInt() and 0xFF) shl 8) or
                    (body[pos + 7].toInt() and 0xFF)
                val dataStart = pos + 10
                val dataEnd = dataStart + size
                if (size <= 0 || dataEnd > readTotal) break

                if (id == "USLT" && usltText.isBlank()) {
                    usltText = decodeUsltPayload(body, dataStart, dataEnd)
                } else if (id == "SYLT" && syltCues.isEmpty()) {
                    syltCues.addAll(decodeSyltPayload(body, dataStart, dataEnd))
                }
                pos = dataEnd
            }

            val sortedCues = syltCues.sortedBy { it.timeMs }
            if (sortedCues.isNotEmpty()) {
                sortedCues to sortedCues.joinToString("\n") { it.text }
            } else {
                emptyList<LyricCue>() to usltText
            }
        }
    } catch (_: Exception) {
        emptyList<LyricCue>() to ""
    }
}

private fun decodeUsltPayload(data: ByteArray, start: Int, end: Int): String {
    if (end - start < 5) return ""
    val encoding = data[start].toInt() and 0xFF
    var idx = start + 4
    if (encoding == 1 || encoding == 2) {
        while (idx + 1 < end && !(data[idx] == 0.toByte() && data[idx + 1] == 0.toByte())) {
            idx += 2
        }
        idx += 2
        if (idx >= end) return ""
        return String(data, idx, end - idx, Charset.forName("UTF-16")).trim('\u0000', ' ', '\uFEFF')
    }
    while (idx < end && data[idx] != 0.toByte()) idx++
    idx++
    if (idx >= end) return ""
    val cs = if (encoding == 3) Charsets.UTF_8 else Charsets.ISO_8859_1
    return String(data, idx, end - idx, cs).trim('\u0000', ' ')
}

private fun decodeSyltPayload(data: ByteArray, start: Int, end: Int): List<LyricCue> {
    if (end - start < 8) return emptyList()
    val encoding = data[start].toInt() and 0xFF
    var idx = start + 6
    val cues = mutableListOf<LyricCue>()
    if (encoding == 1 || encoding == 2) {
        while (idx + 1 < end && !(data[idx] == 0.toByte() && data[idx + 1] == 0.toByte())) idx += 2
        idx += 2
        while (idx + 6 <= end) {
            val textStart = idx
            while (idx + 1 < end && !(data[idx] == 0.toByte() && data[idx + 1] == 0.toByte())) idx += 2
            val textEnd = idx
            idx += 2
            if (idx + 4 > end) break
            val ms = ((data[idx].toLong() and 0xFFL) shl 24) or
                ((data[idx + 1].toLong() and 0xFFL) shl 16) or
                ((data[idx + 2].toLong() and 0xFFL) shl 8) or
                (data[idx + 3].toLong() and 0xFFL)
            idx += 4
            if (textEnd > textStart) {
                val txt = String(data, textStart, textEnd - textStart, Charset.forName("UTF-16"))
                    .trim('\u0000', ' ', '\uFEFF')
                if (txt.isNotBlank()) cues.add(LyricCue(ms, txt))
            }
        }
    }
    return cues
}

private fun formatTrackTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}

private fun inferFormatLabel(path: String): String {
    val ext = File(path).extension.uppercase()
    return if (ext in setOf("MP3", "M4A", "FLAC", "WAV", "OGG", "OPUS", "AAC")) ext else "MP3"
}

internal suspend fun loadAudioQueue(path: String, title: String, poster: String?): List<MediaItem> {
    fun item(path: String, title: String, poster: String?): MediaItem? {
        val rawUri = Uri.parse(path)
        val uri = when (rawUri.scheme) {
            "content" -> rawUri
            "file" -> rawUri.takeIf { rawUri.path?.let { File(it).isFile } == true }
            null -> File(path).takeIf { it.isFile }?.let(Uri::fromFile)
            else -> null
        } ?: return null
        val metadata = MediaMetadata.Builder()
            .setTitle(title.ifBlank { File(uri.path.orEmpty()).nameWithoutExtension })
        poster?.takeIf(String::isNotBlank)?.let { metadata.setArtworkUri(Uri.parse(it)) }
        return MediaItem.Builder()
            .setMediaId(path)
            .setUri(uri)
            .setMediaMetadata(metadata.build())
            .build()
    }

    val selected = item(path, title, poster) ?: return emptyList()
    val downloads = try {
        SumanMoviesApp.get().database.downloadDao().getAllDownloadsList()
    } catch (error: kotlinx.coroutines.CancellationException) {
        throw error
    } catch (_: Exception) {
        return listOf(selected)
    }
    val queue = downloads.asSequence()
        .filter { it.status == "COMPLETED" }
        .mapNotNull { download ->
            val localPath = download.localFilePath ?: return@mapNotNull null
            if (!isAudioFilePath(localPath)) return@mapNotNull null
            if (localPath == path) selected else item(localPath, download.title, download.posterUrl)
        }
        .distinctBy { it.mediaId }
        .toList()
    return if (queue.any { it.mediaId == path }) queue else listOf(selected) + queue
}

private fun isAudioFilePath(path: String): Boolean {
    val l = path.lowercase()
    return l.endsWith(".mp3") || l.endsWith(".m4a") || l.endsWith(".flac") ||
        l.endsWith(".wav") || l.endsWith(".ogg") || l.endsWith(".opus") || l.endsWith(".aac")
}

private fun shareLocalAudio(context: Context, path: String) {
    try {
        val file = File(path)
        if (!file.exists()) {
            Toast.makeText(context, "Audio file not found", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/*"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Audio"))
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to share audio", Toast.LENGTH_SHORT).show()
    }
}

private fun openLocalAudioExternal(context: Context, path: String) {
    try {
        val file = File(path)
        if (!file.exists()) {
            Toast.makeText(context, "Audio file not found", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            val mime = when {
                path.endsWith(".mp3", ignoreCase = true) -> "audio/mpeg"
                path.endsWith(".m4a", ignoreCase = true) -> "audio/mp4"
                path.endsWith(".flac", ignoreCase = true) -> "audio/flac"
                path.endsWith(".wav", ignoreCase = true) -> "audio/wav"
                else -> "audio/*"
            }
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Play with External Player"))
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open external player", Toast.LENGTH_SHORT).show()
    }
}
