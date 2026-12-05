package com.sumanonline.sumanmovies.tv.ui.screens.player

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.sumanonline.sumanmovies.tv.SumanMoviesTvApp
import com.sumanonline.sumanmovies.tv.data.models.MediaType
import com.sumanonline.sumanmovies.tv.ui.tv.ProvideTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.SumanMoviesTvTheme

class TvPlayerActivity : ComponentActivity() {

    private lateinit var viewModel: TvPlayerViewModel
    private var dpadScrubStartedFromHidden = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val app = SumanMoviesTvApp.get(this)
        viewModel = ViewModelProvider(
            this,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return TvPlayerViewModel(
                        context = app,
                        repository = app.mediaRepository,
                        preferencesManager = app.preferencesManager
                    ) as T
                }
            }
        )[TvPlayerViewModel::class.java]

        val mediaId = intent.getStringExtra(EXTRA_MEDIA_ID) ?: ""
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "SumanMovies TV"
        val mediaType = runCatching {
            MediaType.valueOf(intent.getStringExtra(EXTRA_MEDIA_TYPE) ?: MediaType.MOVIE.name)
        }.getOrDefault(MediaType.MOVIE)
        val posterUrl = intent.getStringExtra(EXTRA_POSTER_URL)
        val backdropUrl = intent.getStringExtra(EXTRA_BACKDROP_URL)
        val serverId = intent.getStringExtra(EXTRA_SERVER_ID)
        val streamUrl = intent.getStringExtra(EXTRA_STREAM_URL)
        val seasonNumber = intent.getIntExtra(EXTRA_SEASON_NUMBER, -1).takeIf { it > 0 }
        val episodeNumber = intent.getIntExtra(EXTRA_EPISODE_NUMBER, -1).takeIf { it > 0 }
        val isLiveTv = intent.getBooleanExtra(EXTRA_IS_LIVE_TV, false)
        val channelId = intent.getStringExtra(EXTRA_CHANNEL_ID)

        viewModel.initializeMedia(
            mediaId = mediaId,
            title = title,
            mediaType = mediaType,
            posterUrl = posterUrl,
            backdropUrl = backdropUrl,
            serverId = serverId,
            directStreamUrl = streamUrl,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            isLiveTv = isLiveTv,
            channelId = channelId
        )

        setContent {
            val selectedAccent by app.preferencesManager.selectedAccent.collectAsState()
            val accentId = when (selectedAccent.name) {
                "CRIMSON_RED" -> "crimson"
                "ELECTRIC_CYAN" -> "cyan"
                "EMERALD_MINT" -> "emerald"
                else -> "gold"
            }
            SumanMoviesTvTheme(accentId = accentId) {
                ProvideTvLayoutTokens {
                    TvPlayerScreen(
                        viewModel = viewModel,
                        onBack = {
                            viewModel.stopAndRelease()
                            finish()
                        }
                    )
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        if (isFinishing) {
            viewModel.stopAndRelease()
        } else {
            viewModel.pausePlayback()
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.pausePlayback()
    }

    override fun onDestroy() {
        if (isFinishing) {
            viewModel.stopAndRelease()
        }
        super.onDestroy()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val state = viewModel.uiState.value
        if (event.action == KeyEvent.ACTION_UP) {
            if (event.keyCode == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD ||
                event.keyCode == KeyEvent.KEYCODE_MEDIA_REWIND ||
                event.keyCode == KeyEvent.KEYCODE_L ||
                event.keyCode == KeyEvent.KEYCODE_J ||
                event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT ||
                event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT
            ) {
                dpadScrubStartedFromHidden = false
                if (viewModel.isHoldSeeking()) {
                    viewModel.stopHoldSeek()
                    return true
                }
            }
        }
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (state.overlayMode == TvPlayerOverlayMode.STANDARD_CONTROLS && !viewModel.isHoldSeeking()) {
                viewModel.scheduleAutoHideOverlay()
            }
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                KeyEvent.KEYCODE_SPACE,
                KeyEvent.KEYCODE_K -> {
                    if (event.repeatCount == 0) {
                        viewModel.playerManager.togglePlayPause()
                        viewModel.setOverlayMode(TvPlayerOverlayMode.STANDARD_CONTROLS)
                    }
                    return true
                }

                KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
                KeyEvent.KEYCODE_L -> {
                    if (!state.isLiveTv) {
                        if (event.repeatCount == 0) {
                            viewModel.stepSeek(10_000L)
                            viewModel.setOverlayMode(TvPlayerOverlayMode.STANDARD_CONTROLS)
                        } else if (event.repeatCount >= 2) {
                            viewModel.startHoldSeek(forward = true)
                        }
                    }
                    return true
                }

                KeyEvent.KEYCODE_MEDIA_REWIND,
                KeyEvent.KEYCODE_J -> {
                    if (!state.isLiveTv) {
                        if (event.repeatCount == 0) {
                            viewModel.stepSeek(-10_000L)
                            viewModel.setOverlayMode(TvPlayerOverlayMode.STANDARD_CONTROLS)
                        } else if (event.repeatCount >= 2) {
                            viewModel.startHoldSeek(forward = false)
                        }
                    }
                    return true
                }

                KeyEvent.KEYCODE_MEDIA_NEXT -> {
                    if (state.isLiveTv) viewModel.zapChannel(1) else viewModel.playNextEpisodeNow()
                    return true
                }

                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                    if (state.isLiveTv) viewModel.zapChannel(-1)
                    return true
                }

                KeyEvent.KEYCODE_CHANNEL_UP -> {
                    if (state.isLiveTv) {
                        viewModel.zapChannel(1)
                        return true
                    }
                }

                KeyEvent.KEYCODE_CHANNEL_DOWN -> {
                    if (state.isLiveTv) {
                        viewModel.zapChannel(-1)
                        return true
                    }
                }

                KeyEvent.KEYCODE_F -> {
                    viewModel.toggleOverlay()
                    return true
                }

                KeyEvent.KEYCODE_M -> {
                    viewModel.toggleMute()
                    return true
                }

                KeyEvent.KEYCODE_DPAD_CENTER,
                KeyEvent.KEYCODE_ENTER -> {
                    val hasError = state.resolveError != null || viewModel.playerManager.playbackState.value.errorMessage != null
                    if (state.overlayMode == TvPlayerOverlayMode.NONE && !hasError && event.repeatCount == 0) {
                        viewModel.setOverlayMode(TvPlayerOverlayMode.STANDARD_CONTROLS)
                        return true
                    }
                }

                KeyEvent.KEYCODE_DPAD_UP -> {
                    if (state.overlayMode == TvPlayerOverlayMode.NONE) {
                        viewModel.setOverlayMode(
                            if (!state.isLiveTv && state.episodes.isNotEmpty()) TvPlayerOverlayMode.UP_INFO_EPISODES
                            else TvPlayerOverlayMode.STANDARD_CONTROLS
                        )
                        return true
                    }
                }

                KeyEvent.KEYCODE_DPAD_DOWN -> {
                    if (state.overlayMode == TvPlayerOverlayMode.NONE) {
                        viewModel.setOverlayMode(
                            if (state.isLiveTv) TvPlayerOverlayMode.LIVE_CHANNELS_DRAWER
                            else TvPlayerOverlayMode.DOWN_SETTINGS_DRAWER
                        )
                        return true
                    }
                }

                KeyEvent.KEYCODE_DPAD_LEFT -> {
                    if (!state.isLiveTv) {
                        if (state.overlayMode == TvPlayerOverlayMode.NONE && event.repeatCount == 0) {
                            dpadScrubStartedFromHidden = true
                            viewModel.stepSeek(-10_000L)
                            viewModel.setOverlayMode(TvPlayerOverlayMode.STANDARD_CONTROLS)
                            return true
                        } else if (dpadScrubStartedFromHidden && event.repeatCount >= 2) {
                            viewModel.startHoldSeek(forward = false)
                            return true
                        }
                    }
                }

                KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    if (!state.isLiveTv) {
                        if (state.overlayMode == TvPlayerOverlayMode.NONE && event.repeatCount == 0) {
                            dpadScrubStartedFromHidden = true
                            viewModel.stepSeek(10_000L)
                            viewModel.setOverlayMode(TvPlayerOverlayMode.STANDARD_CONTROLS)
                            return true
                        } else if (dpadScrubStartedFromHidden && event.repeatCount >= 2) {
                            viewModel.startHoldSeek(forward = true)
                            return true
                        }
                    }
                }

                KeyEvent.KEYCODE_BACK,
                KeyEvent.KEYCODE_ESCAPE -> {
                    if (viewModel.isHoldSeeking()) {
                        viewModel.stopHoldSeek()
                        return true
                    }
                    val hasError = state.resolveError != null || viewModel.playerManager.playbackState.value.errorMessage != null
                    if (hasError) {
                        viewModel.stopAndRelease()
                        finish()
                        return true
                    }
                    when (state.overlayMode) {
                        TvPlayerOverlayMode.UP_INFO_EPISODES,
                        TvPlayerOverlayMode.DOWN_SETTINGS_DRAWER,
                        TvPlayerOverlayMode.LIVE_CHANNELS_DRAWER -> {
                            viewModel.setOverlayMode(TvPlayerOverlayMode.STANDARD_CONTROLS)
                        }
                        TvPlayerOverlayMode.STANDARD_CONTROLS -> {
                            viewModel.setOverlayMode(TvPlayerOverlayMode.NONE)
                        }
                        TvPlayerOverlayMode.NONE -> {
                            viewModel.stopAndRelease()
                            finish()
                        }
                    }
                    return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    companion object {
        private const val EXTRA_MEDIA_ID = "extra_media_id"
        private const val EXTRA_TITLE = "extra_title"
        private const val EXTRA_MEDIA_TYPE = "extra_media_type"
        private const val EXTRA_POSTER_URL = "extra_poster_url"
        private const val EXTRA_BACKDROP_URL = "extra_backdrop_url"
        private const val EXTRA_SERVER_ID = "extra_server_id"
        private const val EXTRA_STREAM_URL = "extra_stream_url"
        private const val EXTRA_SEASON_NUMBER = "extra_season_number"
        private const val EXTRA_EPISODE_NUMBER = "extra_episode_number"
        private const val EXTRA_IS_LIVE_TV = "extra_is_live_tv"
        private const val EXTRA_CHANNEL_ID = "extra_channel_id"

        fun createIntent(
            context: Context,
            mediaId: String,
            title: String,
            mediaType: MediaType,
            posterUrl: String? = null,
            backdropUrl: String? = null,
            serverId: String? = null,
            streamUrl: String? = null,
            seasonNumber: Int? = null,
            episodeNumber: Int? = null,
            isLiveTv: Boolean = false,
            channelId: String? = null
        ): Intent {
            return Intent(context, TvPlayerActivity::class.java).apply {
                putExtra(EXTRA_MEDIA_ID, mediaId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_MEDIA_TYPE, mediaType.name)
                putExtra(EXTRA_POSTER_URL, posterUrl)
                putExtra(EXTRA_BACKDROP_URL, backdropUrl)
                putExtra(EXTRA_SERVER_ID, serverId)
                putExtra(EXTRA_STREAM_URL, streamUrl)
                if (seasonNumber != null) putExtra(EXTRA_SEASON_NUMBER, seasonNumber)
                if (episodeNumber != null) putExtra(EXTRA_EPISODE_NUMBER, episodeNumber)
                putExtra(EXTRA_IS_LIVE_TV, isLiveTv)
                putExtra(EXTRA_CHANNEL_ID, channelId)
            }
        }
    }
}
