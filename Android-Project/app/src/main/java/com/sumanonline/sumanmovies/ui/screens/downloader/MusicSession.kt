package com.sumanonline.sumanmovies.ui.screens.downloader

import android.content.ComponentName
import android.os.Bundle
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class MusicRequest(val path: String, val title: String, val poster: String?)

internal class MusicSession {
    var controller by mutableStateOf<MediaController?>(null)
    var pending by mutableStateOf<MusicRequest?>(null)
    var failed by mutableStateOf(false)
    var attempt by mutableIntStateOf(0)
    var sleepMinutes by mutableIntStateOf(0)
    var hasTrack by mutableStateOf(false)

    fun select(request: MusicRequest) {
        pending = request
        if (failed) retry()
    }

    fun retry() {
        failed = false
        attempt++
    }

    fun stop() {
        pending = null
        controller?.pause()
        controller?.clearMediaItems()
        hasTrack = false
    }
}

// Keep the controller and any in-flight queue request alive across navigation transitions.
@Composable
internal fun rememberMusicSession(playerVisible: Boolean): MusicSession {
    val context = LocalContext.current.applicationContext
    val music = remember { MusicSession() }
    val active by MusicPlaybackService.hasQueue.collectAsState()
    val request = music.pending
    if (!active && !playerVisible && request == null && !music.hasTrack) return music

    DisposableEffect(context, music.attempt) {
        var disposed = false
        var connected: MediaController? = null
        val listener = object : Player.Listener {
            override fun onEvents(player: Player, events: Player.Events) {
                music.hasTrack = player.currentMediaItem != null
            }

            override fun onPlayerError(error: PlaybackException) {
                Toast.makeText(context, "Unable to play audio file", Toast.LENGTH_SHORT).show()
            }
        }
        val token = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
        val future = MediaController.Builder(context, token)
            .setListener(object : MediaController.Listener {
                override fun onExtrasChanged(controller: MediaController, extras: Bundle) {
                    music.sleepMinutes = extras.getInt(MusicPlaybackService.SLEEP_MINUTES)
                }

                override fun onDisconnected(controller: MediaController) {
                    if (!disposed && music.controller === controller) {
                        music.controller = null
                        music.failed = true
                    }
                }
            }).buildAsync()
        future.addListener({
            if (!disposed) {
                runCatching { future.get() }.onSuccess { player ->
                    connected = player
                    music.controller = player
                    music.failed = false
                    player.addListener(listener)
                    music.hasTrack = player.currentMediaItem != null
                    music.sleepMinutes = player.sessionExtras.getInt(MusicPlaybackService.SLEEP_MINUTES)
                }.onFailure { music.failed = true }
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            connected?.removeListener(listener)
            music.controller = null
            MediaController.releaseFuture(future)
        }
    }

    val player = music.controller
    LaunchedEffect(player, request) {
        if (player == null || request == null) return@LaunchedEffect
        if (player.currentMediaItem?.mediaId != request.path) {
            val items = withContext(Dispatchers.IO) {
                loadAudioQueue(request.path, request.title, request.poster)
            }
            if (music.pending != request || player !== music.controller) return@LaunchedEffect
            val index = items.indexOfFirst { it.mediaId == request.path }
            if (index < 0) {
                Toast.makeText(context, "Unable to open audio file", Toast.LENGTH_SHORT).show()
                music.pending = null
                return@LaunchedEffect
            }
            player.setMediaItems(items, index, 0L)
            player.prepare()
        } else {
            if (player.playbackState == Player.STATE_ENDED) player.seekToDefaultPosition()
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
        }
        player.play()
        music.hasTrack = true
        music.pending = null
    }
    return music
}
