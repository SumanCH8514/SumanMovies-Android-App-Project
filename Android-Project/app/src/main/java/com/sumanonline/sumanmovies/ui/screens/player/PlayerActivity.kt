package com.sumanonline.sumanmovies.ui.screens.player

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import androidx.activity.ComponentActivity
import com.sumanonline.sumanmovies.ui.theme.setAppearanceContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.ui.screens.customization.PlayerUiStyle
import com.sumanonline.sumanmovies.ui.theme.AppAccent
import com.sumanonline.sumanmovies.ui.theme.SumanMoviesTheme

class PlayerActivity : ComponentActivity() {
    private val viewModel: PlayerViewModel by viewModels()
    private var previousScreenOrientation: Int = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    private var hasUserOverriddenOrientation: Boolean = false
    private var hasAppliedAutoOrientationForVideo: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        previousScreenOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        val initMediaId = intent.getStringExtra("EXTRA_MEDIA_ID") ?: ""
        val initStreamProvider = intent.getStringExtra("EXTRA_STREAM_PROVIDER")
        val initServerName = intent.getStringExtra("EXTRA_SERVER_NAME")
        val isMicroTvLaunch = initServerName.equals("MICROTV", ignoreCase = true) ||
            initStreamProvider.equals("microtv", ignoreCase = true) ||
            initMediaId.startsWith("microtv:", ignoreCase = true)
        requestedOrientation = if (isMicroTvLaunch) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }

        volumeControlStream = AudioManager.STREAM_MUSIC
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        val mediaId = intent.getStringExtra("EXTRA_MEDIA_ID") ?: ""
        val title = intent.getStringExtra("EXTRA_TITLE") ?: "Video Player"
        val mediaTypeStr = intent.getStringExtra("EXTRA_MEDIA_TYPE") ?: "MOVIE"
        val posterUrl = intent.getStringExtra("EXTRA_POSTER_URL")
        val backdropUrl = intent.getStringExtra("EXTRA_BACKDROP_URL")
        val releaseYear = intent.getStringExtra("EXTRA_RELEASE_YEAR")
        val streamUrl = intent.getStringExtra("EXTRA_STREAM_URL")
        val streamFormat = intent.getStringExtra("EXTRA_STREAM_FORMAT")
        val streamQuality = intent.getStringExtra("EXTRA_STREAM_QUALITY")
        val streamProvider = intent.getStringExtra("EXTRA_STREAM_PROVIDER")
        val streamDirect = intent.getBooleanExtra("EXTRA_STREAM_DIRECT", false)
        val streamIsLocker = intent.getBooleanExtra("EXTRA_STREAM_IS_LOCKER", false)
        val serverName = intent.getStringExtra("EXTRA_SERVER_NAME")
        val serverDisplayName = intent.getStringExtra("EXTRA_SERVER_DISPLAY_NAME")

        val rawHeaders = intent.getSerializableExtra("EXTRA_STREAM_HEADERS") as? HashMap<*, *>
        val streamHeaders = rawHeaders?.mapNotNull { (k, v) ->
            if (k is String && v is String) k to v else null
        }?.toMap() ?: emptyMap()

        val allStreamsJson = intent.getStringExtra("EXTRA_ALL_STREAMS_JSON")
        val allStreams: List<com.sumanonline.sumanmovies.data.models.StreamSource> = if (!allStreamsJson.isNullOrBlank()) {
            try {
                val type = object : com.google.gson.reflect.TypeToken<List<com.sumanonline.sumanmovies.data.models.StreamSource>>() {}.type
                com.google.gson.Gson().fromJson(allStreamsJson, type) ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }

        val allSubtitlesJson = intent.getStringExtra("EXTRA_ALL_SUBTITLES_JSON")
        val allSubtitles: List<com.sumanonline.sumanmovies.data.models.SubtitleTrack> = if (!allSubtitlesJson.isNullOrBlank()) {
            try {
                val type = object : com.google.gson.reflect.TypeToken<List<com.sumanonline.sumanmovies.data.models.SubtitleTrack>>() {}.type
                com.google.gson.Gson().fromJson(allSubtitlesJson, type) ?: emptyList()
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }

        val mediaType = try {
            when (mediaTypeStr.uppercase()) {
                "TV", "SERIES", "SHOW" -> MediaType.SERIES
                "ANIME" -> MediaType.ANIME
                "DRAMA" -> MediaType.DRAMA
                else -> MediaType.valueOf(mediaTypeStr.uppercase())
            }
        } catch (_: Exception) {
            MediaType.MOVIE
        }

        val season = intent.getIntExtra("EXTRA_SEASON", 1)
        val episode = intent.getIntExtra("EXTRA_EPISODE", 1)
        val episodeTitle = intent.getStringExtra("EXTRA_EPISODE_TITLE")
        val tmdbId = intent.getIntExtra("EXTRA_TMDB_ID", -1).takeIf { it > 0 }

        viewModel.initPlayback(
            mediaId = mediaId,
            title = title,
            mediaType = mediaType,
            posterUrl = posterUrl,
            backdropUrl = backdropUrl,
            releaseYear = releaseYear,
            initialStreamUrl = streamUrl,
            initialFormat = streamFormat,
            initialQuality = streamQuality,
            initialProvider = streamProvider,
            initialDirect = streamDirect,
            initialIsLocker = streamIsLocker,
            initialHeaders = streamHeaders,
            serverName = serverName,
            serverDisplayName = serverDisplayName,
            initialStreams = allStreams,
            initialSubtitles = allSubtitles,
            seasonNumber = season,
            episodeNumber = episode,
            initialEpisodeTitle = episodeTitle,
            initialTmdbId = tmdbId,
            playFromStart = savedInstanceState == null && intent.getBooleanExtra("EXTRA_PLAY_FROM_START", false)
        )

        setAppearanceContent {
            val prefs = (application as? SumanMoviesApp)?.preferencesManager
            val applyPalette = prefs?.applyPaletteToPlayer?.collectAsState()?.value ?: false
            val savedAccent = prefs?.selectedAccent?.collectAsState()?.value ?: AppAccent.SUNSET_GOLD
            val accent = if (applyPalette) savedAccent else AppAccent.SUNSET_GOLD
            val playerUiStyle = prefs?.playerUiStyle?.collectAsState()?.value ?: PlayerUiStyle.MODERN
            val playbackState = viewModel.playerManager.playbackState.collectAsState().value
            val uiState = viewModel.uiState.collectAsState().value
            val castState = viewModel.castState.collectAsState().value
            val currentVideoKey = "${uiState.mediaId}_${uiState.seasonNumber}_${uiState.episodeNumber}_${uiState.currentStream?.url ?: ""}"

            androidx.compose.runtime.LaunchedEffect(currentVideoKey) {
                hasUserOverriddenOrientation = false
                hasAppliedAutoOrientationForVideo = false
            }

            androidx.compose.runtime.LaunchedEffect(
                playbackState.videoDisplayAspectRatio,
                currentVideoKey,
                castState.isCasting,
                isMicroTvLaunch
            ) {
                val inPip = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) isInPictureInPictureMode else false
                if (castState.isCasting || inPip || hasUserOverriddenOrientation || hasAppliedAutoOrientationForVideo) {
                    return@LaunchedEffect
                }
                if (isMicroTvLaunch) {
                    hasAppliedAutoOrientationForVideo = true
                    if (requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT) {
                        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    }
                    return@LaunchedEffect
                }
                val hint = VideoOrientationHelper.classifyVideoOrientation(playbackState.videoDisplayAspectRatio)
                val targetOrientation = VideoOrientationHelper.targetActivityOrientation(hint)
                if (targetOrientation != null) {
                    hasAppliedAutoOrientationForVideo = true
                    if (requestedOrientation != targetOrientation) {
                        requestedOrientation = targetOrientation
                    }
                }
            }

            val amoledBlack = prefs?.amoledBlack?.collectAsState()?.value ?: false
            SumanMoviesTheme(
                accent = accent,
                amoledBlack = amoledBlack,
                animationSpeedScale = prefs?.animationSpeed?.collectAsState()?.value?.scale ?: 1f
            ) {
                PlayerScreen(
                    viewModel = viewModel,
                    onBack = {
                        restorePreviousOrientation()
                        finish()
                    },
                    playerUiStyle = playerUiStyle,
                    onEnterPip = { enterPipMode() },
                    onToggleFullscreen = { toggleFullscreen() },
                    onShare = { mediaTitle, id -> shareContent(mediaTitle, id) }
                )
            }
        }
    }

    private fun enterPipMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            try {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
                enterPictureInPictureMode(params)
            } catch (_: Exception) {}
        }
    }

    private fun toggleFullscreen() {
        hasUserOverriddenOrientation = true
        requestedOrientation = if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    private fun restorePreviousOrientation() {
        requestedOrientation = previousScreenOrientation
    }

    override fun onDestroy() {
        if (isFinishing) {
            restorePreviousOrientation()
        }
        super.onDestroy()
    }

    private fun shareContent(title: String, mediaId: String) {
        try {
            val inferredType = when {
                mediaId.startsWith("reanime:", ignoreCase = true) -> com.sumanonline.sumanmovies.data.models.MediaType.ANIME
                else -> com.sumanonline.sumanmovies.data.models.MediaType.MOVIE
            }
            val shareText = com.sumanonline.sumanmovies.util.ShareLinkBuilder.buildShareMessage(
                mediaId = mediaId,
                mediaType = inferredType,
                title = title
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_TEXT, shareText)
            }
            startActivity(Intent.createChooser(shareIntent, "Share $title"))
        } catch (_: Exception) {}
    }

    private var wasPlayingBeforeStop: Boolean = false

    override fun onStart() {
        super.onStart()
        if (!viewModel.castState.value.isCasting && wasPlayingBeforeStop) {
            wasPlayingBeforeStop = false
            viewModel.playerManager.play()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.syncCastOnPhoneUnlock()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.syncCastOnPhoneUnlock()
    }

    override fun onStop() {
        super.onStop()
        val isCasting = viewModel.castState.value.isCasting
        val inPip = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) isInPictureInPictureMode else false
        if (!isCasting && !inPip && !isChangingConfigurations) {
            wasPlayingBeforeStop = if (isFinishing) {
                false
            } else {
                viewModel.playerManager.playbackState.value.isPlaying
            }
            viewModel.playerManager.pause()
            if (isFinishing) {
                viewModel.thumbnailPreviewManager.cancelAll()
                viewModel.thumbnailRepository.releaseSession()
            }
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.setControlsVisibility(!isInPictureInPictureMode)
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!viewModel.castState.value.isCasting && viewModel.playerManager.playbackState.value.isPlaying) {
            enterPipMode()
        }
    }
}
