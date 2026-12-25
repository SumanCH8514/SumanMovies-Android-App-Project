package com.sumanonline.sumanmovies.ui.screens.downloader

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import kotlinx.coroutines.delay

@Composable
internal fun MusicMiniPlayer(music: MusicSession, open: () -> Unit) {
    val player = music.controller ?: return
    if (!music.hasTrack) return
    var metadata by remember(player) { mutableStateOf(player.mediaMetadata) }
    var playing by remember(player) { mutableStateOf(player.isPlaying) }
    var hasNext by remember(player) { mutableStateOf(player.hasNextMediaItem()) }
    var progress by remember(player) { mutableFloatStateOf(0f) }
    fun updateProgress() {
        progress = if (player.duration > 0) {
            (player.currentPosition.toFloat() / player.duration).coerceIn(0f, 1f)
        } else 0f
    }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                metadata = player.mediaMetadata
                playing = player.isPlaying
                hasNext = player.hasNextMediaItem()
                updateProgress()
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player, playing) {
        updateProgress()
        while (playing) {
            delay(500)
            updateProgress()
        }
    }
    val accent = LocalAppAccent.current.adaptive
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceVariant
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = "Open music player", onClick = open)
                        .padding(vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)).background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.MusicNote, null, tint = accent)
                        AsyncImage(
                            model = metadata.artworkData ?: metadata.artworkUri,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Column(Modifier.padding(horizontal = 10.dp)) {
                        Text(metadata.title?.toString().orEmpty().ifBlank { "Offline audio" },
                            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(metadata.artist?.toString().orEmpty().ifBlank { if (playing) "Playing" else "Paused" },
                            style = MaterialTheme.typography.bodySmall, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, color = colors.onSurfaceVariant)
                    }
                }
                IconButton(onClick = { player.toggleMusicPlayback() }) {
                    Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                        if (playing) "Pause" else "Play", tint = accent, modifier = Modifier.size(30.dp))
                }
                IconButton(onClick = { player.seekToNextMediaItem() }, enabled = hasNext) {
                    Icon(Icons.Default.SkipNext, "Next track")
                }
                IconButton(onClick = music::stop) {
                    Icon(Icons.Default.Close, "Stop playback", modifier = Modifier.size(20.dp))
                }
            }
            Box(Modifier.fillMaxWidth().height(3.dp).background(accent.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(accent))
            }
        }
    }
}

internal fun Player.toggleMusicPlayback() {
    if (playWhenReady && playbackState != Player.STATE_ENDED && playbackState != Player.STATE_IDLE) {
        pause()
    } else {
        if (playbackState == Player.STATE_ENDED) seekToDefaultPosition()
        if (playbackState == Player.STATE_IDLE) prepare()
        play()
    }
}
