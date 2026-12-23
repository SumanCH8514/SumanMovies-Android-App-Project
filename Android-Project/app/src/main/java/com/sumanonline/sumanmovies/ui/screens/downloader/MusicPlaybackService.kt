package com.sumanonline.sumanmovies.ui.screens.downloader

import android.app.PendingIntent
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.core.os.bundleOf
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.sumanonline.sumanmovies.MainActivity
import com.sumanonline.sumanmovies.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

@OptIn(UnstableApi::class)
class MusicPlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private val handler = Handler(Looper.getMainLooper())
    private val sleepTimer = Runnable {
        session?.let {
            it.player.pause()
            it.setSessionExtras(bundleOf(SLEEP_MINUTES to 0))
        }
    }

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                queueActive.value = mediaItem != null
                if (mediaItem == null) {
                    handler.removeCallbacks(sleepTimer)
                    session?.setSessionExtras(bundleOf(SLEEP_MINUTES to 0))
                }
            }
        })

        val notification = DefaultMediaNotificationProvider.Builder(this)
            .setNotificationId(4110)
            .setChannelId("music_playback")
            .setChannelName(R.string.music_playback_channel)
            .build()
        notification.setSmallIcon(R.drawable.ic_stat_sumanmovies)
        setMediaNotificationProvider(notification)

        val openPlayer = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).setAction(ACTION_OPEN_PLAYER),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        session = MediaSession.Builder(this, player)
            .setSessionActivity(openPlayer)
            .setCallback(SessionCallback())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        queueActive.value = false
        handler.removeCallbacks(sleepTimer)
        session?.let {
            val player = it.player
            it.release()
            player.release()
        }
        session = null
        super.onDestroy()
    }

    private inner class SessionCallback : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo
        ): MediaSession.ConnectionResult {
            val result = MediaSession.ConnectionResult.AcceptedResultBuilder(session)
            if (controller.packageName == packageName) {
                result.setAvailableSessionCommands(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                        .add(SET_SLEEP_TIMER)
                        .build()
                )
            } else {
                // System controls can operate the existing queue without replacing its items.
                result.setAvailablePlayerCommands(
                    MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                        .remove(Player.COMMAND_SET_MEDIA_ITEM)
                        .remove(Player.COMMAND_CHANGE_MEDIA_ITEMS)
                        .build()
                )
            }
            return result.build()
        }

        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: List<MediaItem>
        ): ListenableFuture<List<MediaItem>> {
            val playableItems = if (controller.packageName == packageName) {
                mediaItems.filter { it.localConfiguration?.uri?.scheme in setOf("file", "content") }
            } else emptyList()
            return Futures.immediateFuture(playableItems)
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            if (controller.packageName != packageName || customCommand != SET_SLEEP_TIMER) {
                return super.onCustomCommand(session, controller, customCommand, args)
            }
            val minutes = args.getInt(SLEEP_MINUTES).coerceIn(0, 60)
            handler.removeCallbacks(sleepTimer)
            if (minutes > 0) handler.postDelayed(sleepTimer, minutes * 60_000L)
            session.setSessionExtras(bundleOf(SLEEP_MINUTES to minutes))
            return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
        }
    }

    companion object {
        private val queueActive = MutableStateFlow(false)
        internal val hasQueue = queueActive.asStateFlow()
        const val ACTION_OPEN_PLAYER = "com.sumanonline.sumanmovies.action.OPEN_MUSIC_PLAYER"
        internal const val SLEEP_MINUTES = "sleep_minutes"
        internal val SET_SLEEP_TIMER = SessionCommand("set_sleep_timer", Bundle.EMPTY)
    }
}
