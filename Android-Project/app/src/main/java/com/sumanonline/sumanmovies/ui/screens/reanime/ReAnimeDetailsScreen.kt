@file:kotlin.OptIn(ExperimentalMaterial3Api::class)
@file:androidx.annotation.OptIn(UnstableApi::class)

package com.sumanonline.sumanmovies.ui.screens.reanime

import com.sumanonline.sumanmovies.ui.theme.LocalPlayerAccent
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.ui.theme.amoledSurface

import android.app.Activity
import android.app.PictureInPictureParams
import com.sumanonline.sumanmovies.ui.screens.player.gesture.GestureFeedbackOverlay
import com.sumanonline.sumanmovies.ui.screens.player.gesture.playerSurfaceGestures
import com.sumanonline.sumanmovies.ui.screens.player.gesture.rememberPlayerGestureStateHolder
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.Typeface
import android.os.Handler
import android.util.Rational
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.launch
import com.sumanonline.sumanmovies.data.models.MediaSegment
import com.sumanonline.sumanmovies.data.models.MediaSegmentType
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Check
import com.sumanonline.sumanmovies.cast.CastDevicePickerDialog
import com.sumanonline.sumanmovies.cast.CastManager
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.decoder.ffmpeg.ExperimentalFfmpegVideoRenderer
import androidx.media3.decoder.ffmpeg.FfmpegLibrary
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.video.VideoRendererEventListener
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sumanonline.sumanmovies.data.cache.PlayerCacheManager
import com.sumanonline.sumanmovies.data.models.ReAnimeAnimeDetails
import com.sumanonline.sumanmovies.data.models.ReAnimeEpisode
import com.sumanonline.sumanmovies.data.models.ReAnimeSeasonRelation
import com.sumanonline.sumanmovies.data.models.ReAnimeServerOption
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.ui.screens.player.ModernPlayerSettingsModal
import com.sumanonline.sumanmovies.ui.screens.player.PlaybackNetworkConfig
import com.sumanonline.sumanmovies.ui.screens.player.PlayerResizeOption
import com.sumanonline.sumanmovies.ui.screens.player.ResizeModeFeedbackOverlay
import com.sumanonline.sumanmovies.ui.screens.player.SeekEdgeArcOverlay
import com.sumanonline.sumanmovies.ui.screens.player.applyPlayerSubtitleStyle
import com.sumanonline.sumanmovies.SumanMoviesApp
import androidx.compose.ui.graphics.graphicsLayer
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.statusBarsPadding
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import kotlinx.coroutines.delay

class ChamferedCornerShape(private val cornerSize: Float = 14f) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cut = minOf(cornerSize, size.width * 0.45f, size.height * 0.45f)
        val path = Path().apply {
            moveTo(cut, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            lineTo(0f, cut)
            close()
        }
        return Outline.Generic(path)
    }
}

private val TileChamferShape = ChamferedCornerShape(12f)
private val LimeActive = Color(0xFFA3E635)
internal val PlayerDrawerBg: Color @Composable get() = amoledSurface(Color(0xFF121217))
internal val AmberFiller = Color(0xFFF59E0B)
private val DarkTileBg: Color @Composable get() = amoledSurface(Color(0xFF161618))
private val DarkTileBorder = Color(0xFF27272A)

internal fun formatTime(ms: Long, showHours: Boolean = false): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0L)
    val seconds = totalSeconds % 60
    val minutes = (totalSeconds / 60) % 60
    val hours = totalSeconds / 3600
    return if (showHours || hours > 0) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%d:%02d", minutes, seconds)
    }
}

private val REANIME_LANGUAGE_MAP = mapOf(
    "jpn" to "Japanese", "ja" to "Japanese", "japanese" to "Japanese",
    "eng" to "English", "en" to "English", "english" to "English",
    "hin" to "Hindi", "hi" to "Hindi", "hindi" to "Hindi",
    "kor" to "Korean", "ko" to "Korean", "korean" to "Korean",
    "zho" to "Chinese", "chi" to "Chinese", "zh" to "Chinese", "chinese" to "Chinese",
    "spa" to "Spanish", "es" to "Spanish", "spanish" to "Spanish",
    "fra" to "French", "fr" to "French", "french" to "French",
    "deu" to "German", "de" to "German", "german" to "German",
    "por" to "Portuguese", "pt" to "Portuguese", "portuguese" to "Portuguese",
    "ara" to "Arabic", "ar" to "Arabic", "arabic" to "Arabic",
    "ita" to "Italian", "it" to "Italian", "italian" to "Italian",
    "rus" to "Russian", "ru" to "Russian", "russian" to "Russian",
    "ind" to "Indonesian", "id" to "Indonesian", "indonesian" to "Indonesian"
)

internal data class ReAnimeAudioTrackItem(
    val id: String,
    val group: Tracks.Group,
    val trackIndex: Int,
    val languageName: String,
    val detailTag: String?,
    val isSelectedInPlayer: Boolean
)

internal data class ReAnimeSubtitleTrackItem(
    val id: String,
    val group: Tracks.Group,
    val trackIndex: Int,
    val languageName: String,
    val subtitleNote: String?,
    val badgeText: String?,
    val isSelectedInPlayer: Boolean
)

private data class ReAnimeRawAudio(
    val id: String,
    val group: Tracks.Group,
    val idx: Int,
    val lang: String,
    val qualifier: String?,
    val channelTag: String?,
    val selected: Boolean
)

private data class ReAnimeRawSub(
    val id: String,
    val group: Tracks.Group,
    val idx: Int,
    val lang: String,
    val qualifier: String?,
    val isForced: Boolean,
    val isDefault: Boolean,
    val isSdh: Boolean,
    val isCommentary: Boolean,
    val selected: Boolean
)

private val REANIME_TRACK_JUNK_KEYWORDS = listOf(
    "http", "www.", ".com", ".net", ".org", ".cc", ".site", ".xyz", ".plus",
    "reanime", "telegram", "t.me", "discord"
)

private fun resolveTrackDisplayLanguage(language: String?, label: String?, fallbackIndex: Int): String {
    val code = language?.trim()?.lowercase()
    if (!code.isNullOrBlank() && code != "und" && code != "zxx" && code != "root") {
        REANIME_LANGUAGE_MAP[code]?.let { return it }
        val locName = try {
            java.util.Locale.forLanguageTag(code).getDisplayLanguage(java.util.Locale.ENGLISH)
        } catch (_: Exception) {
            null
        }
        if (!locName.isNullOrBlank() && !locName.equals(code, ignoreCase = true) && !locName.equals("und", ignoreCase = true)) {
            return locName.replaceFirstChar { it.uppercase() }
        }
    }
    val cleanLabel = label?.trim()?.takeIf { it.isNotBlank() }
    if (cleanLabel != null && REANIME_TRACK_JUNK_KEYWORDS.none { cleanLabel.contains(it, ignoreCase = true) }) {
        for ((_, name) in REANIME_LANGUAGE_MAP) {
            if (cleanLabel.contains(name, ignoreCase = true)) return name
        }
        return cleanLabel
    }
    return "Track $fallbackIndex"
}

private fun extractTrackQualifier(label: String?, languageName: String): String? {
    val raw = label?.trim()?.takeIf { it.isNotBlank() } ?: return null
    if (raw.equals(languageName, ignoreCase = true)) return null
    if (REANIME_TRACK_JUNK_KEYWORDS.any { raw.contains(it, ignoreCase = true) }) return null
    val redundantTokens = buildSet {
        add(languageName.lowercase())
        add("track")
        add("subtitle")
        for ((code, name) in REANIME_LANGUAGE_MAP) {
            if (name.equals(languageName, ignoreCase = true) && code.length >= 2) {
                add(code.lowercase())
            }
        }
    }
    val separatorChars = charArrayOf('-', '–', '—', ':', '|', '/', '•', '·', ',')
    val normalized = buildString(raw.length) {
        for (ch in raw) {
            append(if (ch == '(' || ch == ')' || ch == '[' || ch == ']' || ch == '{' || ch == '}') ' ' else ch)
        }
    }
    val cleaned = normalized
        .split(' ', '\t', '\n', '\r')
        .map { it.trim(*separatorChars) }
        .filter { token -> token.isNotBlank() && token.lowercase() !in redundantTokens }
        .joinToString(" ")
        .trim(*separatorChars, ' ')
    if (cleaned.isBlank()) {
        return null
    }
    return cleaned.take(28)
}

private fun openReAnimeExternalPlayer(
    context: Context,
    exoPlayer: ExoPlayer,
    state: ReAnimeDetailsUiState,
    details: ReAnimeAnimeDetails
) {
    val stream = state.selectedStream
    if (stream == null || stream.url.isBlank()) {
        Toast.makeText(context, "No direct stream URL available to play externally", Toast.LENGTH_SHORT).show()
        return
    }
    exoPlayer.pause()
    try {
        val uri = stream.url.toUri()
        val mime = when {
            stream.format.equals("MKV", ignoreCase = true) || stream.url.contains(".mkv", ignoreCase = true) -> "video/x-matroska"
            stream.format.equals("HLS", ignoreCase = true) || stream.url.contains(".m3u8", ignoreCase = true) -> "application/x-mpegURL"
            stream.format.equals("DASH", ignoreCase = true) || stream.url.contains(".mpd", ignoreCase = true) -> "application/dash+xml"
            stream.format.equals("MP4", ignoreCase = true) || stream.url.contains(".mp4", ignoreCase = true) -> "video/mp4"
            stream.format.equals("WEBM", ignoreCase = true) || stream.url.contains(".webm", ignoreCase = true) -> "video/webm"
            else -> "video/*"
        }
        val epLabel = if (state.orderedEpisodes.size > 1) " - EP ${state.currentlyPlayingEpisode}" else ""
        val title = "${details.displayTitle}$epLabel"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            putExtra(Intent.EXTRA_TITLE, title)
            putExtra("title", title)
            putExtra("display_name", title)
            if (stream.headers.isNotEmpty()) {
                val headersList = mutableListOf<String>()
                stream.headers.forEach { (k, v) ->
                    headersList.add(k)
                    headersList.add(v)
                }
                putExtra("headers", headersList.toTypedArray())
                stream.headers["User-Agent"]?.let { putExtra("http-user-agent", it) }
                stream.headers["Referer"]?.let { putExtra("http-referer", it) }
                stream.headers["Cookie"]?.let { putExtra("http-cookie", it) }
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Play with external player").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    } catch (_: Exception) {
        try {
            val browserIntent = Intent(Intent.ACTION_VIEW, stream.url.toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(browserIntent)
        } catch (_: Exception) {
            Toast.makeText(context, "No external video player or browser found", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun formatReAnimePlaybackError(error: PlaybackException): String {
    val rawMsg = error.localizedMessage ?: ""
    val causeMsg = error.cause?.localizedMessage ?: ""
    val combined = "$rawMsg $causeMsg ${error.message ?: ""}"

    return when {
        combined.contains("MediaCodecAudioRenderer", ignoreCase = true) ||
            combined.contains("audio/eac3", ignoreCase = true) ||
            combined.contains("audio/ac3", ignoreCase = true) ||
            combined.contains("audio/vnd.dts", ignoreCase = true) ||
            (combined.contains("NO_UNSUPPORTED_TYPE", ignoreCase = true) && combined.contains("audio", ignoreCase = true)) -> {
            "Audio codec not supported on this device. Switching source or retry."
        }
        combined.contains("NO_EXCEEDS_CAPABILITIES", ignoreCase = true) ||
            combined.contains("DecoderInitializationException", ignoreCase = true) ||
            combined.contains("MediaCodecVideoRenderer", ignoreCase = true) -> {
            "Video format exceeds device decoder capabilities."
        }
        combined.contains("HttpDataSource", ignoreCase = true) ||
            combined.contains("403", ignoreCase = true) ||
            combined.contains("404", ignoreCase = true) ||
            combined.contains("429", ignoreCase = true) ||
            combined.contains("SocketTimeoutException", ignoreCase = true) ||
            combined.contains("UnknownHostException", ignoreCase = true) -> {
            "Stream connection failed or timed out."
        }
        rawMsg.isNotBlank() -> rawMsg
        else -> "Playback error occurred."
    }
}

private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
fun ReAnimeDetailsScreen(
    viewModel: ReAnimeDetailsViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val configuration = LocalConfiguration.current
    var videoDisplayAspectRatio by remember { mutableStateOf<Float?>(null) }

    LaunchedEffect(state.isFullscreen, videoDisplayAspectRatio, state.isWebEmbedMode) {
        val window = activity?.window
        if (state.isFullscreen) {
            val hint = com.sumanonline.sumanmovies.ui.screens.player.VideoOrientationHelper.classifyVideoOrientation(videoDisplayAspectRatio)
            val targetOrientation = com.sumanonline.sumanmovies.ui.screens.player.VideoOrientationHelper.targetActivityOrientation(hint)
                ?: ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            if (activity?.requestedOrientation != targetOrientation) {
                activity?.requestedOrientation = targetOrientation
            }
            if (window != null) {
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.hide(WindowInsetsCompat.Type.systemBars())
                insetsController.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            if (activity?.requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_PORTRAIT) {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val window = activity?.window
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            if (window != null) {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    LaunchedEffect(configuration.orientation, state.isLoadingPlayback) {
        val hint = com.sumanonline.sumanmovies.ui.screens.player.VideoOrientationHelper.classifyVideoOrientation(videoDisplayAspectRatio)
        if (configuration.orientation == Configuration.ORIENTATION_LANDSCAPE && !state.isFullscreen) {
            viewModel.setFullscreen(true)
        } else if (
            configuration.orientation == Configuration.ORIENTATION_PORTRAIT &&
            state.isFullscreen &&
            !state.isLoadingPlayback &&
            videoDisplayAspectRatio != null &&
            hint != com.sumanonline.sumanmovies.ui.screens.player.VideoOrientationHint.PORTRAIT
        ) {
            viewModel.setFullscreen(false)
        }
    }

    BackHandler(enabled = state.isFullscreen) {
        viewModel.setFullscreen(false)
    }

    val exoPlayer = remember {
        val renderersFactory = object : DefaultRenderersFactory(context) {
            override fun buildVideoRenderers(
                context: Context,
                extensionRendererMode: Int,
                mediaCodecSelector: MediaCodecSelector,
                enableDecoderFallback: Boolean,
                eventHandler: Handler,
                eventListener: VideoRendererEventListener,
                allowedVideoJoiningTimeMs: Long,
                out: java.util.ArrayList<Renderer>
            ) {
                super.buildVideoRenderers(
                    context,
                    extensionRendererMode,
                    mediaCodecSelector,
                    enableDecoderFallback,
                    eventHandler,
                    eventListener,
                    allowedVideoJoiningTimeMs,
                    out
                )
                try {
                    if (FfmpegLibrary.isAvailable()) {
                        out.add(
                            ExperimentalFfmpegVideoRenderer(
                                allowedVideoJoiningTimeMs,
                                eventHandler,
                                eventListener,
                                50
                            )
                        )
                    }
                } catch (_: Throwable) {}
            }
        }.apply {
            setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_PREFER)
            setEnableDecoderFallback(true)
        }

        val trackSelector = DefaultTrackSelector(context).apply {
            setParameters(
                buildUponParameters()
                    .setExceedRendererCapabilitiesIfNecessary(true)
                    .setExceedVideoConstraintsIfNecessary(true)
                    .setExceedAudioConstraintsIfNecessary(true)
                    .setPreferredAudioMimeTypes(
                        MimeTypes.AUDIO_AAC,
                        MimeTypes.AUDIO_MPEG,
                        MimeTypes.AUDIO_OPUS,
                        MimeTypes.AUDIO_VORBIS,
                        MimeTypes.AUDIO_FLAC,
                        MimeTypes.AUDIO_E_AC3,
                        MimeTypes.AUDIO_AC3
                    )
                    .setViewportSizeToPhysicalDisplaySize(context, true)
            )
        }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                30000,
                60000,
                1500,
                3000
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .setBackBuffer(30000, true)
            .build()

        ExoPlayer.Builder(context, renderersFactory)
            .setAudioAttributes(AudioAttributes.DEFAULT, /* handleAudioFocus = */ true)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControl)
            .setSeekForwardIncrementMs(10000)
            .setSeekBackIncrementMs(10000)
            .build()
            .apply {
                playWhenReady = true
            }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            viewModel.saveCurrentProgress()
            exoPlayer.release()
        }
    }

    val activeStream = state.selectedStream
    val streamUrl = activeStream?.url
    val castManager = remember(context) { CastManager.getInstance(context) }
    val castState by castManager.castState.collectAsState()
    val playbackKey = Triple(state.selectedSeasonId ?: state.details?.id, state.currentlyPlayingEpisode, streamUrl)
    LaunchedEffect(playbackKey) {
        if (!state.isFullscreen) {
            videoDisplayAspectRatio = null
        }
    }

    LaunchedEffect(playbackKey, state.isWebEmbedMode, state.isLoadingPlayback, state.playbackError != null, castState.isCasting) {
        if (state.isWebEmbedMode) {
            exoPlayer.pause()
        } else if (state.isLoadingPlayback || state.playbackError != null || activeStream == null || streamUrl.isNullOrBlank()) {
            exoPlayer.stop()
            exoPlayer.clearMediaItems()
        } else if (castState.isCasting) {
            exoPlayer.pause()
            castManager.loadMedia(
                stream = activeStream,
                subtitles = state.playbackInfo?.subtitles.orEmpty(),
                title = state.details?.displayTitle ?: "Anime",
                subtitleText = "Ep ${state.currentlyPlayingEpisode}",
                posterUrl = state.details?.posterUrl,
                backdropUrl = state.details?.bannerUrl ?: state.details?.posterUrl,
                startPositionMs = state.resumePositionMs.coerceAtLeast(0L)
            )
        } else {
            val currentUri = exoPlayer.currentMediaItem?.localConfiguration?.uri?.toString()
            if (currentUri == streamUrl &&
                exoPlayer.playbackState != Player.STATE_IDLE &&
                exoPlayer.playbackState != Player.STATE_ENDED
            ) {
                exoPlayer.play()
            } else {
                val httpFactory = PlaybackNetworkConfig.buildHttpDataSourceFactory(activeStream)
                val flixAccessId = viewModel.resolveFlixDirectAccessId(activeStream)
                val upstreamHttpFactory = if (flixAccessId != null) {
                    ReAnimeFlixResolvingDataSourceFactory(
                        upstreamFactory = httpFactory,
                        accessId = flixAccessId,
                        initialUrl = streamUrl,
                        refreshUrl = { id -> viewModel.refreshFlixDirectUrlBlocking(id) }
                    )
                } else {
                    httpFactory
                }
                val cacheFactory = PlayerCacheManager.buildCacheDataSourceFactory(context, upstreamHttpFactory)
                val dataSourceFactory = DefaultDataSource.Factory(context, cacheFactory)
                val extractorsFactory = DefaultExtractorsFactory()
                    .setConstantBitrateSeekingEnabled(true)

                val mimeType = when {
                    activeStream.format.equals("DASH", ignoreCase = true) || streamUrl.contains(".mpd") -> MimeTypes.APPLICATION_MPD
                    activeStream.format.equals("HLS", ignoreCase = true) || streamUrl.contains(".m3u8") || streamUrl.contains("/range/") -> MimeTypes.APPLICATION_M3U8
                    else -> null
                }

                val appPrefs = try {
                    com.sumanonline.sumanmovies.SumanMoviesApp.get().preferencesManager
                } catch (_: Exception) {
                    null
                }
                val preferredAudio = appPrefs?.preferredAudioLanguage?.value
                val audioLangCode = mapReAnimeLangToIso(preferredAudio)
                val preferredSub = appPrefs?.preferredSubtitleLanguage?.value
                val subLangCode = mapReAnimeLangToIso(preferredSub)
                val subtitlesByDefault = appPrefs?.subtitlesByDefault?.value ?: true
                val defaultSpeed = appPrefs?.defaultPlaybackSpeed?.value ?: 1.0f

                val trackParamsBuilder = exoPlayer.trackSelectionParameters
                    .buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subtitlesByDefault)
                if (!audioLangCode.isNullOrBlank() && audioLangCode != "none") {
                    trackParamsBuilder.setPreferredAudioLanguage(audioLangCode)
                }
                if (subtitlesByDefault && !subLangCode.isNullOrBlank() && subLangCode != "none") {
                    trackParamsBuilder.setPreferredTextLanguage(subLangCode)
                }
                exoPlayer.trackSelectionParameters = trackParamsBuilder.build()
                if (defaultSpeed > 0f) {
                    exoPlayer.setPlaybackSpeed(defaultSpeed)
                }

                val defaultSubCode = subLangCode?.takeIf { it.isNotBlank() && it != "none" } ?: "en"
                val uri = streamUrl.toUri()
                val customCacheKey = PlayerCacheManager.generateCacheKey(uri)
                val subtitleConfigs = state.playbackInfo?.subtitles.orEmpty().map { sub ->
                    val subMime = when {
                        sub.format.equals("ass", ignoreCase = true) || sub.url.contains(".ass", ignoreCase = true) -> MimeTypes.TEXT_SSA
                        sub.format.equals("srt", ignoreCase = true) || sub.url.contains(".srt", ignoreCase = true) -> MimeTypes.APPLICATION_SUBRIP
                        else -> MimeTypes.TEXT_VTT
                    }
                    val isDefaultPref = (sub.language.equals(defaultSubCode, ignoreCase = true) ||
                        (!preferredSub.isNullOrBlank() && sub.label.contains(preferredSub, ignoreCase = true))) &&
                        !sub.label.contains("Forced", ignoreCase = true)
                    MediaItem.SubtitleConfiguration.Builder(sub.url.toUri())
                        .setMimeType(subMime)
                        .setLanguage(sub.language)
                        .setLabel(sub.label)
                        .setSelectionFlags(if (isDefaultPref) C.SELECTION_FLAG_DEFAULT else 0)
                        .build()
                }
                val mediaItem = MediaItem.Builder()
                    .setUri(uri)
                    .setCustomCacheKey(customCacheKey)
                    .apply {
                        if (mimeType != null) setMimeType(mimeType)
                        if (subtitleConfigs.isNotEmpty()) setSubtitleConfigurations(subtitleConfigs)
                    }
                    .build()

                val mediaSource = DefaultMediaSourceFactory(dataSourceFactory, extractorsFactory)
                    .createMediaSource(mediaItem)

                exoPlayer.setMediaSource(mediaSource, state.resumePositionMs.coerceAtLeast(0L))
                exoPlayer.prepare()
                exoPlayer.play()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        if (state.isLoading && state.details == null) {
            ReAnimeDetailsSkeleton(
                onBack = onBack,
                modifier = Modifier.fillMaxSize()
            )
        } else if (state.errorMessage != null && state.details == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = state.errorMessage ?: "Unknown error",
                        color = TextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    TextButton(onClick = { viewModel.refresh() }) {
                        Text(appText(R.string.action_retry), color = LimeActive, fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            val details = state.details ?: return@Box
            val tracking = rememberAnimeTracking(details)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (state.isFullscreen) Color.Black else BgDark)
            ) {
                if (!state.isFullscreen) {
                    Spacer(modifier = Modifier.height(topInset))
                    BreadcrumbNavHeader(
                        animeTitle = details.displayTitle,
                        episodeNumber = state.currentlyPlayingEpisode,
                        hasPrevious = state.hasPreviousEpisode,
                        hasNext = state.hasNextEpisode,
                        previousLabel = state.previousEpisodeLabel,
                        nextLabel = state.nextEpisodeLabel,
                        onBack = onBack,
                        onPreviousEpisode = { viewModel.playPreviousEpisode() },
                        onNextEpisode = { viewModel.playNextEpisode() }
                    )
                }

                val playerModifier = if (state.isFullscreen) {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(BorderStroke(1.dp, Color(0xFF27272A)), RoundedCornerShape(14.dp))
                        .aspectRatio(16f / 9f)
                }

                EmbeddedAnimePlayer(
                    exoPlayer = exoPlayer,
                    state = state,
                    details = details,
                    isFullscreen = state.isFullscreen,
                    onBack = {
                        if (state.isFullscreen) {
                            viewModel.setFullscreen(false)
                        } else {
                            onBack()
                        }
                    },
                    onToggleFullscreen = { viewModel.setFullscreen(!state.isFullscreen) },
                    onSwitchServer = { viewModel.switchServer(it) },
                    onSelectStream = { viewModel.selectStream(it) },
                    onTogglePlayerMode = { viewModel.togglePlayerMode() },
                    onSelectEpisode = { viewModel.playEpisode(it) },
                    onSelectSeason = { viewModel.selectSeason(it) },
                    onRetryPlayback = { viewModel.playEpisodeNumber(state.currentlyPlayingEpisode, forceReload = true) },
                    onPlaybackError = { viewModel.handlePlaybackError(it) },
                    onWebEmbedError = { viewModel.handleWebEmbedError(it) },
                    onPreviousEpisode = { viewModel.playPreviousEpisode() },
                    onNextEpisode = { viewModel.playNextEpisode() },
                    onDownloadEpisode = { ep, st ->
                        viewModel.startDownload(details, ep, st)
                    },
                    onPrepareDownloadOptions = {
                        viewModel.loadDownloadOptionsForCurrentEpisode()
                    },
                    onUpdateProgress = { pos, dur, playing ->
                        viewModel.updatePlaybackProgress(pos, dur, playing)
                    },
                    onDismissSkipSegment = {
                        viewModel.dismissSkipSegment()
                    },
                    onShowAutoSkipNotice = { msg ->
                        viewModel.showAutoSkipNotice(msg)
                    },
                    onDismissAutoSkipNotice = {
                        viewModel.dismissAutoSkipNotice()
                    },
                    onClearResumeNotice = {
                        viewModel.clearSavedPositionNotice()
                    },
                    onVideoAspectRatioChanged = { ratio ->
                        videoDisplayAspectRatio = ratio
                    },
                    modifier = playerModifier
                )

                if (!state.isFullscreen) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(bottom = 60.dp)
                    ) {
                        item {
                            AnimeDetailsHeader(details = details, tracking = tracking)
                        }

                        if (details.seasons.isNotEmpty()) {
                            item {
                                AnimeSeasonsRow(
                                    seasons = details.seasons,
                                    currentId = state.selectedSeasonId ?: details.id,
                                    accent = LimeActive,
                                    onSeasonSelect = { rel ->
                                        viewModel.selectSeason(rel)
                                    }
                                )
                            }
                        }

                        item {
                            EpisodesHeaderAndControls(
                                state = state,
                                accent = LimeActive,
                                onChunkSelect = { viewModel.selectChunk(it) },
                                onFilterChange = { viewModel.setFilter(it) },
                                onToggleView = { viewModel.toggleViewMode() },
                                onToggleFiller = { viewModel.toggleFillerOnly() }
                            )
                        }

                        item {
                            EpisodeSearchBar(
                                query = state.searchQuery,
                                accent = LimeActive,
                                onQueryChange = { viewModel.setSearchQuery(it) }
                            )
                        }

                        val eps = state.displayedEpisodes
                        if (eps.isEmpty()) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 40.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (state.searchQuery.isNotBlank()) "No episodes match \"${state.searchQuery}\"" else "No episodes found for this filter",
                                        color = TextMuted,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        } else if (state.isGridView) {
                            item {
                                EpisodesGridSection(
                                    episodes = eps,
                                    watched = tracking.watched,
                                    currentPlayingEp = state.currentlyPlayingEpisode,
                                    onEpisodeClick = { ep ->
                                        viewModel.playEpisode(ep)
                                    }
                                )
                            }
                        } else {
                            items(eps, key = { it.episodeNumber }) { ep ->
                                EpisodeListItem(
                                    episode = ep,
                                    watched = ep.episodeNumber in tracking.watched,
                                    isPlaying = state.currentlyPlayingEpisode == ep.episodeNumber,
                                    accent = LimeActive,
                                    onClick = {
                                        viewModel.playEpisode(ep)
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

@Composable
private fun BreadcrumbNavHeader(
    animeTitle: String,
    episodeNumber: Int,
    hasPrevious: Boolean,
    hasNext: Boolean,
    previousLabel: String?,
    nextLabel: String?,
    onBack: () -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.size(26.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = "Home",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.clickable { onBack() }
        )
        Text(
            text = "  ›  ",
            color = TextMuted,
            fontSize = 13.sp,
            fontWeight = FontWeight.Light
        )
        Text(
            text = animeTitle.uppercase(),
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onPreviousEpisode,
                enabled = hasPrevious,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SkipPrevious,
                    contentDescription = previousLabel ?: "Previous Episode",
                    tint = if (hasPrevious) Color.White else Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = "Ep $episodeNumber",
                color = LimeActive,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            IconButton(
                onClick = onNextEpisode,
                enabled = hasNext,
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SkipNext,
                    contentDescription = nextLabel ?: "Next Episode",
                    tint = if (hasNext) Color.White else Color.White.copy(alpha = 0.25f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// Keep the episode reset effect small. Capturing each delegate separately in the
// player previously produced invalid DEX register assignments on debug builds.
private class EpisodePlaybackState(exoPlayer: ExoPlayer) {
    var currentPositionMs by mutableStateOf(maxOf(0L, exoPlayer.currentPosition))
    var durationMs by mutableStateOf(maxOf(0L, exoPlayer.duration))
    var bufferedPositionMs by mutableStateOf(maxOf(0L, exoPlayer.bufferedPosition))
    var isDraggingSlider by mutableStateOf(false)
    var sliderDragPosition by mutableStateOf(0L)
    var selectedAudioTrackId by mutableStateOf<String?>(null)
    var selectedSubtitleTrackId by mutableStateOf<String?>(null)

    fun reset() {
        currentPositionMs = 0L
        durationMs = 0L
        bufferedPositionMs = 0L
        isDraggingSlider = false
        sliderDragPosition = 0L
        selectedAudioTrackId = null
        selectedSubtitleTrackId = null
    }
}

@Composable
private fun EpisodeLoadEffect(
    state: ReAnimeDetailsUiState,
    playback: EpisodePlaybackState,
    endHandled: androidx.compose.runtime.MutableState<Boolean>
) {
    LaunchedEffect(playback, state.selectedSeasonId, state.currentlyPlayingEpisode, state.isLoadingPlayback) {
        if (state.isLoadingPlayback) {
            playback.reset()
            endHandled.value = false
        } else if (state.resumePositionMs > 0L && playback.currentPositionMs == 0L) {
            playback.currentPositionMs = state.resumePositionMs
        }
    }
}

private fun buildReAnimeAudioTracks(
    currentTracks: Tracks,
    state: ReAnimeDetailsUiState
): List<ReAnimeAudioTrackItem> {
    val raw = mutableListOf<ReAnimeRawAudio>()
    for ((gIdx, g) in currentTracks.groups.withIndex()) {
        if (g.type == C.TRACK_TYPE_AUDIO) {
            for (i in 0 until g.length) {
                val fmt = g.getTrackFormat(i)
                val resolvedLang = resolveTrackDisplayLanguage(fmt.language, fmt.label, raw.size + 1)
                val isGeneric = resolvedLang.isBlank() ||
                    resolvedLang.startsWith("Track ", ignoreCase = true) ||
                    resolvedLang.equals("und", ignoreCase = true) ||
                    resolvedLang.equals("unknown", ignoreCase = true)
                val isDubServer = state.selectedServer?.dataType.equals("dub", ignoreCase = true)
                val isSubServer = state.selectedServer?.dataType.equals("sub", ignoreCase = true)
                val streamAudioHint = state.selectedStream?.audioLangs?.trim()?.takeIf { it.isNotBlank() }
                val lang = if (isGeneric) {
                    when {
                        streamAudioHint != null -> streamAudioHint
                        isDubServer -> "English"
                        isSubServer -> "Japanese"
                        else -> "Japanese"
                    }
                } else {
                    resolvedLang
                }
                val qualifier = extractTrackQualifier(fmt.label, lang) ?: if (isGeneric) {
                    when {
                        isDubServer -> "Dub"
                        isSubServer -> "Sub"
                        else -> null
                    }
                } else {
                    null
                }
                val channels = when (fmt.channelCount) {
                    1 -> "Mono"
                    2 -> "Stereo"
                    6 -> "5.1"
                    8 -> "7.1"
                    else -> null
                }
                raw.add(
                    ReAnimeRawAudio(
                        id = "aud_${gIdx}_$i",
                        group = g,
                        idx = i,
                        lang = lang,
                        qualifier = qualifier,
                        channelTag = channels,
                        selected = g.isTrackSelected(i)
                    )
                )
            }
        }
    }
    val countsByLang = raw.groupingBy { it.lang }.eachCount()
    val seenByLang = mutableMapOf<String, Int>()
    return raw.map { entry ->
        val ord = (seenByLang[entry.lang] ?: 0) + 1
        seenByLang[entry.lang] = ord
        val multiSameLang = (countsByLang[entry.lang] ?: 0) > 1
        val detail = listOfNotNull(
            entry.qualifier,
            if (multiSameLang && entry.qualifier == null) "Track $ord" else null,
            entry.channelTag
        ).joinToString(" · ").ifBlank { null }
        ReAnimeAudioTrackItem(
            id = entry.id,
            group = entry.group,
            trackIndex = entry.idx,
            languageName = entry.lang,
            detailTag = detail,
            isSelectedInPlayer = entry.selected
        )
    }
}

private fun buildReAnimeSubtitleTracks(currentTracks: Tracks): List<ReAnimeSubtitleTrackItem> {
    val raw = mutableListOf<ReAnimeRawSub>()
    for ((gIdx, g) in currentTracks.groups.withIndex()) {
        if (g.type == C.TRACK_TYPE_TEXT) {
            for (i in 0 until g.length) {
                val fmt = g.getTrackFormat(i)
                val lang = resolveTrackDisplayLanguage(fmt.language, fmt.label, raw.size + 1)
                val qualifier = extractTrackQualifier(fmt.label, lang)
                raw.add(
                    ReAnimeRawSub(
                        id = "sub_${gIdx}_$i",
                        group = g,
                        idx = i,
                        lang = lang,
                        qualifier = qualifier,
                        isForced = (fmt.selectionFlags and C.SELECTION_FLAG_FORCED) != 0,
                        isDefault = (fmt.selectionFlags and C.SELECTION_FLAG_DEFAULT) != 0,
                        isSdh = (fmt.roleFlags and C.ROLE_FLAG_DESCRIBES_MUSIC_AND_SOUND) != 0 ||
                            (fmt.roleFlags and C.ROLE_FLAG_CAPTION) != 0,
                        isCommentary = (fmt.roleFlags and C.ROLE_FLAG_COMMENTARY) != 0,
                        selected = g.isTrackSelected(i)
                    )
                )
            }
        }
    }
    val countsByLang = raw.groupingBy { it.lang }.eachCount()
    val seenByLang = mutableMapOf<String, Int>()
    return raw.map { entry ->
        val ord = (seenByLang[entry.lang] ?: 0) + 1
        seenByLang[entry.lang] = ord
        val multiSameLang = (countsByLang[entry.lang] ?: 0) > 1
        val roleTag = when {
            entry.isForced -> "Forced"
            entry.isSdh -> "CC"
            entry.isCommentary -> "Commentary"
            else -> null
        }
        val badge = when {
            roleTag != null -> roleTag
            entry.isDefault -> "Default"
            else -> null
        }
        val note = when {
            entry.qualifier != null && multiSameLang -> "${entry.qualifier} · Option $ord"
            entry.qualifier != null -> entry.qualifier
            multiSameLang && entry.isDefault -> "Option $ord · Main subtitles"
            multiSameLang -> "Option $ord"
            else -> null
        }
        ReAnimeSubtitleTrackItem(
            id = entry.id,
            group = entry.group,
            trackIndex = entry.idx,
            languageName = entry.lang,
            subtitleNote = note,
            badgeText = badge,
            isSelectedInPlayer = entry.selected
        )
    }
}

@Composable
private fun EmbeddedAnimePlayer(
    exoPlayer: ExoPlayer,
    state: ReAnimeDetailsUiState,
    details: ReAnimeAnimeDetails,
    isFullscreen: Boolean,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onSwitchServer: (ReAnimeServerOption) -> Unit,
    onSelectStream: (StreamSource) -> Unit,
    onTogglePlayerMode: () -> Unit,
    onSelectEpisode: (ReAnimeEpisode) -> Unit,
    onSelectSeason: (ReAnimeSeasonRelation) -> Unit,
    onRetryPlayback: () -> Unit,
    onPlaybackError: (String) -> Unit,
    onWebEmbedError: (String) -> Unit,
    onPreviousEpisode: () -> Unit,
    onNextEpisode: () -> Unit,
    onDownloadEpisode: (ReAnimeEpisode, StreamSource) -> Unit,
    onPrepareDownloadOptions: () -> Unit,
    onUpdateProgress: (positionMs: Long, durationMs: Long, playing: Boolean) -> Unit,
    onDismissSkipSegment: () -> Unit,
    onShowAutoSkipNotice: (String) -> Unit,
    onDismissAutoSkipNotice: () -> Unit,
    onClearResumeNotice: () -> Unit,
    onVideoAspectRatioChanged: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val playerAccent = LocalPlayerAccent.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val coroutineScope = rememberCoroutineScope()
    val mobileUserAgent = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

    val playback = remember(exoPlayer) { EpisodePlaybackState(exoPlayer) }
    var isPlaying by remember(exoPlayer) { mutableStateOf(exoPlayer.isPlaying) }
    var isBuffering by remember(exoPlayer) { mutableStateOf(exoPlayer.playbackState == Player.STATE_BUFFERING) }
    var currentTracks by remember(exoPlayer) { mutableStateOf(exoPlayer.currentTracks) }

    var showControls by remember { mutableStateOf(true) }
    var isMuted by remember(exoPlayer) { mutableStateOf(exoPlayer.volume == 0f) }
    var isSubtitlesEnabled by remember { mutableStateOf(true) }
    var playbackSpeed by remember(exoPlayer) { mutableFloatStateOf(exoPlayer.playbackParameters.speed) }

    val appPrefs = remember(context) { SumanMoviesApp.get().preferencesManager }
    val showPlayerBackdrop by appPrefs.showPlayerBackdrop.collectAsState()
    val subFontSizeSp by appPrefs.subtitleFontSizeSp.collectAsState()
    val subTextColor by appPrefs.subtitleTextColor.collectAsState()
    val subEdgeType by appPrefs.subtitleEdgeType.collectAsState()
    val subEdgeColor by appPrefs.subtitleEdgeColor.collectAsState()
    val subBgOpacity by appPrefs.subtitleBackgroundOpacity.collectAsState()
    val subBoldText by appPrefs.subtitleBoldText.collectAsState()

    var resizeModeIndex by remember { mutableIntStateOf(0) }
    val resizeOptions = remember { PlayerResizeOption.entries }
    var resizeHudTrigger by remember { mutableIntStateOf(0) }
    var showResizeHud by remember { mutableStateOf(false) }
    LaunchedEffect(resizeHudTrigger) {
        if (resizeHudTrigger > 0) {
            showResizeHud = true
            delay(1200L)
            showResizeHud = false
        }
    }

    var showEpisodesDrawer by remember { mutableStateOf(false) }
    var episodesDrawerTab by remember { mutableStateOf("EPISODES") }
    var drawerChunkIndex by remember { mutableIntStateOf(state.selectedChunkIndex) }
    var drawerSearchQuery by remember { mutableStateOf("") }
    var drawerEpisodeFilter by remember { mutableStateOf(ReAnimeEpisodeFilter.ALL) }

    var showQualityDrawer by remember { mutableStateOf(false) }
    var showAudioDrawer by remember { mutableStateOf(false) }
    var showSubtitleDrawer by remember { mutableStateOf(false) }
    var showDownloadDrawer by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showPlayerSettings by remember { mutableStateOf(false) }

    var showForwardIndicator by remember { mutableStateOf(false) }
    var forwardSeekSeconds by remember { mutableIntStateOf(0) }
    var showRewindIndicator by remember { mutableStateOf(false) }
    var rewindSeekSeconds by remember { mutableIntStateOf(0) }
    var lastForwardTime by remember { mutableStateOf(0L) }
    var lastRewindTime by remember { mutableStateOf(0L) }
    val endHandled = remember(state.currentlyPlayingEpisode, state.selectedStream?.url) { mutableStateOf(false) }
    var hasHandledPlaybackEnd by endHandled
    var hasStartedPlaying by remember(state.currentlyPlayingEpisode, state.selectedStream?.url) { mutableStateOf(false) }
    LaunchedEffect(state.selectedStream?.url, isBuffering, isPlaying, playback.durationMs, playback.currentPositionMs) {
        if (state.selectedStream != null && !isBuffering && (isPlaying || playback.durationMs > 0L || playback.currentPositionMs > 0L)) {
            hasStartedPlaying = true
        }
    }

    val latestState by rememberUpdatedState(state)
    val latestOnNextEpisode by rememberUpdatedState(onNextEpisode)
    val latestOnUpdateProgress by rememberUpdatedState(onUpdateProgress)
    val latestOnShowAutoSkipNotice by rememberUpdatedState(onShowAutoSkipNotice)
    val latestOnPlaybackError by rememberUpdatedState(onPlaybackError)
    val latestOnWebEmbedError by rememberUpdatedState(onWebEmbedError)

    val castManager = remember(context) { CastManager.getInstance(context) }
    val castState by castManager.castState.collectAsState()
    var isCastPickerOpen by remember { mutableStateOf(false) }

    DisposableEffect(castManager, exoPlayer) {
        castManager.setSessionCallbacks(
            onConnected = {
                val localPos = exoPlayer.currentPosition.coerceAtLeast(0L)
                exoPlayer.pause()
                val st = latestState
                val curStream = st.selectedStream
                if (curStream != null && !st.isWebEmbedMode) {
                    castManager.loadMedia(
                        stream = curStream,
                        subtitles = st.playbackInfo?.subtitles.orEmpty(),
                        title = details.displayTitle,
                        subtitleText = "Ep ${st.currentlyPlayingEpisode}",
                        posterUrl = details.posterUrl,
                        backdropUrl = details.bannerUrl ?: details.posterUrl,
                        startPositionMs = localPos
                    )
                }
            },
            onDisconnected = { lastCastPosMs ->
                val st = latestState
                if (!st.isWebEmbedMode && st.selectedStream != null) {
                    exoPlayer.seekTo(lastCastPosMs.coerceAtLeast(0L))
                    exoPlayer.play()
                }
            }
        )
        onDispose {}
    }

    LaunchedEffect(castState.isCasting, castState.remoteIsEnded, castState.remotePositionMs, castState.remoteDurationMs) {
        if (!castState.isCasting) return@LaunchedEffect
        val st = latestState
        if (castState.remotePositionMs > 0L && castState.remoteDurationMs > 0L) {
            latestOnUpdateProgress(castState.remotePositionMs, castState.remoteDurationMs, castState.remoteIsPlaying)
        }
        if (castState.remoteIsEnded && !hasHandledPlaybackEnd && !st.isLoadingPlayback && !st.isWebEmbedMode && st.selectedStream != null) {
            hasHandledPlaybackEnd = true
            castManager.clearEndedFlag()
            val finalDur = if (castState.remoteDurationMs > 0L) castState.remoteDurationMs else castState.remotePositionMs
            if (finalDur > 0L) {
                latestOnUpdateProgress(finalDur, finalDur, false)
            }
            if (st.autoPlayNextEpisode && st.hasNextEpisode) {
                val nextLabel = st.nextEpisodeLabel ?: "Next Episode"
                latestOnShowAutoSkipNotice("Playing $nextLabel")
                latestOnNextEpisode()
            }
        }
    }

    val anyOverlayOpen = showEpisodesDrawer || showQualityDrawer || showAudioDrawer || showSubtitleDrawer || showDownloadDrawer || showSpeedDialog || showPlayerSettings

    fun closeAllOverlays() {
        showEpisodesDrawer = false
        showQualityDrawer = false
        showAudioDrawer = false
        showSubtitleDrawer = false
        showDownloadDrawer = false
        showSpeedDialog = false
        showPlayerSettings = false
    }

    BackHandler(enabled = anyOverlayOpen) {
        closeAllOverlays()
    }

    val isSeriesContent = remember(details.format, details.seasons, state.orderedEpisodes.size) {
        state.orderedEpisodes.size > 1 ||
            details.seasons.isNotEmpty() ||
            !details.format.equals("MOVIE", ignoreCase = true)
    }

    EpisodeLoadEffect(state, playback, endHandled)

    LaunchedEffect(showEpisodesDrawer, state.currentlyPlayingEpisode) {
        if (showEpisodesDrawer) {
            drawerChunkIndex = ((state.currentlyPlayingEpisode - 1).coerceAtLeast(0)) / 100
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
            override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
                val ratio = com.sumanonline.sumanmovies.ui.screens.player.VideoOrientationHelper.computeDisplayAspectRatio(videoSize)
                if (ratio != null) {
                    onVideoAspectRatioChanged(ratio)
                }
            }
            override fun onTracksChanged(tracks: Tracks) {
                currentTracks = tracks
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = (playbackState == Player.STATE_BUFFERING)
                val liveDuration = maxOf(0L, exoPlayer.duration)
                playback.durationMs = liveDuration
                if (playbackState == Player.STATE_ENDED && !hasHandledPlaybackEnd) {
                    val st = latestState
                    if (!st.isLoadingPlayback && !st.isWebEmbedMode && st.selectedStream != null && (liveDuration > 0L || playback.currentPositionMs > 0L)) {
                        hasHandledPlaybackEnd = true
                        val finalDur = if (liveDuration > 0L) liveDuration else playback.currentPositionMs
                        latestOnUpdateProgress(finalDur, finalDur, false)
                        if (st.autoPlayNextEpisode && st.hasNextEpisode) {
                            val nextLabel = st.nextEpisodeLabel ?: "Next Episode"
                            latestOnShowAutoSkipNotice("Playing $nextLabel")
                            latestOnNextEpisode()
                        }
                    }
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                isPlaying = false
                val st = latestState
                if (!st.isLoadingPlayback && !st.isWebEmbedMode && st.playbackError == null) {
                    latestOnPlaybackError(formatReAnimePlaybackError(error))
                }
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
        }
    }

    LaunchedEffect(isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(isSubtitlesEnabled) {
        exoPlayer.trackSelectionParameters = exoPlayer.trackSelectionParameters
            .buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !isSubtitlesEnabled)
            .build()
    }

    LaunchedEffect(playbackSpeed) {
        exoPlayer.setPlaybackSpeed(playbackSpeed)
    }

    LaunchedEffect(isPlaying, playback.isDraggingSlider) {
        if (!isPlaying && !castState.isCasting && playback.durationMs > 0L) {
            latestOnUpdateProgress(playback.currentPositionMs, playback.durationMs, false)
        }
        while (isPlaying && !playback.isDraggingSlider) {
            val pos = maxOf(0L, exoPlayer.currentPosition)
            val dur = maxOf(0L, exoPlayer.duration)
            playback.currentPositionMs = pos
            playback.durationMs = dur
            playback.bufferedPositionMs = maxOf(0L, exoPlayer.bufferedPosition)
            latestOnUpdateProgress(pos, dur, exoPlayer.isPlaying)
            delay(250L)
        }
    }

    LaunchedEffect(
        state.currentSkipSegment,
        state.autoSkipIntro,
        state.autoSkipCredits,
        state.autoPlayNextEpisode,
        playback.durationMs > 0L
    ) {
        val seg = state.currentSkipSegment ?: return@LaunchedEffect
        if (seg.isEstimated) return@LaunchedEffect
        val liveDuration = maxOf(0L, exoPlayer.duration).takeIf { it > 0L } ?: playback.durationMs
        val livePosition = maxOf(0L, exoPlayer.currentPosition)
        if (liveDuration <= 0L) return@LaunchedEffect

        val shouldAutoSkip = when (seg.type) {
            MediaSegmentType.INTRO, MediaSegmentType.RECAP -> state.autoSkipIntro
            MediaSegmentType.CREDITS -> state.autoSkipCredits
            MediaSegmentType.PREVIEW -> false
        }
        if (!shouldAutoSkip) return@LaunchedEffect

        if (seg.type == MediaSegmentType.CREDITS && state.hasNextEpisode && seg.endMs == null) {
            if (state.autoPlayNextEpisode) {
                hasHandledPlaybackEnd = true
                onUpdateProgress(liveDuration, liveDuration, false)
                onDismissSkipSegment()
                onShowAutoSkipNotice("Playing ${state.nextEpisodeLabel ?: "Next Episode"}")
                onNextEpisode()
            } else {
                val endTarget = (liveDuration - 1000L).coerceAtLeast(livePosition)
                if (endTarget > livePosition && exoPlayer.isCurrentMediaItemSeekable) {
                    exoPlayer.seekTo(endTarget)
                    playback.currentPositionMs = endTarget
                    onShowAutoSkipNotice("Auto-skipped Outro")
                }
                onDismissSkipSegment()
            }
            return@LaunchedEffect
        }

        val target = seg.targetPosition(liveDuration)
        if (target > livePosition && exoPlayer.isCurrentMediaItemSeekable) {
            exoPlayer.seekTo(target)
            playback.currentPositionMs = target
            val msg = when (seg.type) {
                MediaSegmentType.INTRO -> "Auto-skipped Intro"
                MediaSegmentType.RECAP -> "Auto-skipped Recap"
                else -> "Auto-skipped Outro"
            }
            onShowAutoSkipNotice(msg)
        }
        onDismissSkipSegment()
    }

    var showWebControls by remember { mutableStateOf(true) }
    var webControlsInteractionToken by remember { mutableIntStateOf(0) }

    LaunchedEffect(state.isWebEmbedMode, state.currentlyPlayingEpisode, state.selectedServer?.accessId, isFullscreen) {
        if (state.isWebEmbedMode) {
            showWebControls = true
            webControlsInteractionToken++
        }
    }

    LaunchedEffect(state.isWebEmbedMode, showWebControls, webControlsInteractionToken, anyOverlayOpen) {
        if (state.isWebEmbedMode && showWebControls && !anyOverlayOpen) {
            delay(4500L)
            showWebControls = false
        }
    }

    LaunchedEffect(showControls, isPlaying, anyOverlayOpen) {
        if (showControls && isPlaying && !anyOverlayOpen) {
            delay(4500L)
            showControls = false
        }
    }

    val audioTrackOptions = remember(currentTracks, state.selectedServer, state.selectedStream) {
        buildReAnimeAudioTracks(currentTracks, state)
    }
    val textTrackOptions = remember(currentTracks) {
        buildReAnimeSubtitleTracks(currentTracks)
    }

    val activeAudioTrackInfo = remember(audioTrackOptions, playback.selectedAudioTrackId) {
        audioTrackOptions.firstOrNull { playback.selectedAudioTrackId != null && it.id == playback.selectedAudioTrackId }
            ?: audioTrackOptions.firstOrNull { it.isSelectedInPlayer }
            ?: audioTrackOptions.firstOrNull()
    }

    val isDualAudioStream = remember(audioTrackOptions) {
        audioTrackOptions.map { it.languageName }.distinct().size > 1
    }

    val activeAudioSummary = remember(activeAudioTrackInfo, isDualAudioStream, state.selectedServer, state.selectedStream) {
        val activeName = activeAudioTrackInfo?.languageName
        val streamAudio = state.selectedStream?.audioLangs?.takeIf { it.isNotBlank() }
        when {
            !activeName.isNullOrBlank() && isDualAudioStream -> "$activeName · Dual Audio"
            !activeName.isNullOrBlank() -> activeName
            state.selectedServer?.dataType.equals("dub", ignoreCase = true) -> "English Dub"
            state.selectedServer?.dataType.equals("sub", ignoreCase = true) -> "Japanese Sub"
            streamAudio != null -> streamAudio
            else -> "Japanese Sub"
        }
    }

    val audioBadgeCode = remember(activeAudioTrackInfo, state.selectedServer, state.selectedStream) {
        val trackLang = activeAudioTrackInfo?.languageName
        val streamAudio = state.selectedStream?.audioLangs?.trim()?.takeIf { it.isNotEmpty() }
        when {
            !trackLang.isNullOrBlank() && !trackLang.startsWith("Track ", ignoreCase = true) ->
                trackLang.take(3).uppercase()
            state.selectedServer?.dataType.equals("dub", ignoreCase = true) -> "DUB"
            state.selectedServer?.dataType.equals("sub", ignoreCase = true) -> "SUB"
            streamAudio != null -> streamAudio.take(3).uppercase()
            else -> "JPN"
        }
    }

    val activeSubTrackInfo = remember(textTrackOptions, playback.selectedSubtitleTrackId, isSubtitlesEnabled) {
        if (!isSubtitlesEnabled) null
        else {
            textTrackOptions.firstOrNull { playback.selectedSubtitleTrackId != null && it.id == playback.selectedSubtitleTrackId }
                ?: textTrackOptions.firstOrNull { it.isSelectedInPlayer }
                ?: textTrackOptions.firstOrNull()
        }
    }

    val subBadgeCode = remember(isSubtitlesEnabled, activeSubTrackInfo) {
        if (!isSubtitlesEnabled) "OFF"
        else activeSubTrackInfo?.languageName?.take(3)?.uppercase() ?: "ENG"
    }

    val qualityBadgeText = remember(state.selectedStream, state.isWebEmbedMode) {
        val streamQuality = state.selectedStream?.quality?.takeIf { it.isNotBlank() }
        when {
            state.isWebEmbedMode -> "Web"
            streamQuality != null -> "Auto · $streamQuality"
            else -> "Auto · 1080p"
        }
    }

    val epPadded = String.format(java.util.Locale.US, "%02d", state.currentlyPlayingEpisode)
    val currentEpTitle = state.currentPlayingEpisodeObj?.title
        ?.takeIf { it.isNotBlank() && !it.equals("Episode ${state.currentlyPlayingEpisode}", ignoreCase = true) }
    val gestureHolder = rememberPlayerGestureStateHolder(restoreBrightnessOnDispose = isFullscreen)

    LaunchedEffect(castState.isCasting, castState.remoteVolume) {
        if (castState.isCasting) {
            gestureHolder.applyRemoteVolumeSync(castState.remoteVolume)
        }
    }

    LaunchedEffect(castState.isCasting) {
        gestureHolder.onVolumeGestureFractionChanged = if (castState.isCasting) {
            { fraction -> castManager.setVolume(fraction) }
        } else {
            null
        }
        gestureHolder.onHardwareVolumeFractionChanged = if (castState.isCasting) {
            { fraction -> castManager.setVolume(fraction) }
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .background(Color.Black)
            .playerSurfaceGestures(
                gestureHolder = gestureHolder,
                enabled = !state.isWebEmbedMode && !anyOverlayOpen,
                verticalGesturesEnabled = isFullscreen,
                onSingleTap = { showControls = !showControls },
                onDoubleTap = { offset, viewportSize ->
                    val width = viewportSize.width
                    val now = System.currentTimeMillis()
                    val step = 10
                    if (offset.x > width * 0.55f) {
                        val accumulated = if (now - lastForwardTime < 850L) forwardSeekSeconds + step else step
                        forwardSeekSeconds = accumulated
                        lastForwardTime = now
                        showForwardIndicator = true
                        showRewindIndicator = false
                        val maxDur = maxOf(0L, exoPlayer.duration)
                        val target = if (maxDur > 0L) minOf(maxDur, exoPlayer.currentPosition + step * 1000L) else exoPlayer.currentPosition + step * 1000L
                        exoPlayer.seekTo(target)
                        playback.currentPositionMs = target
                        coroutineScope.launch {
                            delay(750L)
                            if (System.currentTimeMillis() - lastForwardTime >= 700L) {
                                showForwardIndicator = false
                                forwardSeekSeconds = 0
                            }
                        }
                    } else if (offset.x < width * 0.45f) {
                        val accumulated = if (now - lastRewindTime < 850L) rewindSeekSeconds + step else step
                        rewindSeekSeconds = accumulated
                        lastRewindTime = now
                        showRewindIndicator = true
                        showForwardIndicator = false
                        val target = maxOf(0L, exoPlayer.currentPosition - step * 1000L)
                        exoPlayer.seekTo(target)
                        playback.currentPositionMs = target
                        coroutineScope.launch {
                            delay(750L)
                            if (System.currentTimeMillis() - lastRewindTime >= 700L) {
                                showRewindIndicator = false
                                rewindSeekSeconds = 0
                            }
                        }
                    } else {
                        if (isPlaying) {
                            exoPlayer.pause()
                        } else {
                            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                                exoPlayer.seekTo(0L)
                            }
                            exoPlayer.play()
                        }
                    }
                }
            )
    ) {
        if (state.isWebEmbedMode) {
            val embedUrl = state.selectedServer?.embedUrl?.takeIf { it.isNotBlank() }
                ?: state.playbackInfo?.embedUrl
            if (!embedUrl.isNullOrBlank()) {
                var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
                var reportedEmbedErrorUrl by remember(embedUrl) { mutableStateOf<String?>(null) }
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = FrameLayout.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            settings.javaScriptCanOpenWindowsAutomatically = false
                            settings.setSupportMultipleWindows(false)
                            settings.allowFileAccess = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            settings.userAgentString = mobileUserAgent
                            setOnTouchListener { _, event ->
                                if (event.actionMasked == android.view.MotionEvent.ACTION_DOWN) {
                                    showWebControls = true
                                    webControlsInteractionToken++
                                }
                                false
                            }
                            android.webkit.CookieManager.getInstance().let { cm ->
                                cm.setAcceptCookie(true)
                                cm.setAcceptThirdPartyCookies(this, true)
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onShowCustomView(view: android.view.View?, callback: CustomViewCallback?) {
                                    customViewCallback = callback
                                    if (!isFullscreen) {
                                        onToggleFullscreen()
                                    }
                                    callback?.onCustomViewHidden()
                                }

                                override fun onHideCustomView() {
                                    customViewCallback = null
                                    if (isFullscreen) {
                                        onToggleFullscreen()
                                    }
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                    val u = request?.url?.toString() ?: ""
                                    val reanimeBase = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("ReAnime")
                                    if (u.startsWith("https://flixcloud.cc") || (reanimeBase.isNotBlank() && u.startsWith(reanimeBase)) || u.startsWith("https://megaplay.buzz")) {
                                        return false
                                    }
                                    return true
                                }

                                override fun onReceivedHttpError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    errorResponse: android.webkit.WebResourceResponse?
                                ) {
                                    val code = errorResponse?.statusCode ?: return
                                    val reqUrl = request?.url?.toString().orEmpty()
                                    val isAnikotoReq = reqUrl.contains("megaplay", ignoreCase = true) ||
                                        embedUrl.contains("megaplay", ignoreCase = true)
                                    if (isAnikotoReq && (code == 404 || code >= 500) && reportedEmbedErrorUrl != embedUrl) {
                                        reportedEmbedErrorUrl = embedUrl
                                        view?.post {
                                            latestOnWebEmbedError("Anikoto returned HTTP $code")
                                        }
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    if (!embedUrl.contains("megaplay", ignoreCase = true) || reportedEmbedErrorUrl == embedUrl) {
                                        return
                                    }
                                    view?.postDelayed({
                                        if (reportedEmbedErrorUrl == embedUrl) return@postDelayed
                                        view.evaluateJavascript(
                                            "(function(){try{var t=(document.body&&document.body.innerText||'').toLowerCase();var f=document.querySelector('iframe');if(t.indexOf('oops! something went wrong')>=0||t.indexOf('content not available')>=0||t.indexOf('video not found')>=0){return 'ERR';}if(f&&f.contentDocument&&f.contentDocument.body){var ft=(f.contentDocument.body.innerText||'').toLowerCase();if(ft.indexOf('oops! something went wrong')>=0||ft.indexOf('content not available')>=0||ft.indexOf('video not found')>=0){return 'ERR';}}return 'OK';}catch(e){return 'OK';}})()"
                                        ) { result ->
                                            if (result?.contains("ERR") == true && reportedEmbedErrorUrl != embedUrl) {
                                                reportedEmbedErrorUrl = embedUrl
                                                latestOnWebEmbedError("Anikoto unavailable (404)")
                                            }
                                        }
                                    }, 1800L)
                                }
                            }
                            tag = embedUrl
                            val reanimeReferer = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("ReAnime", keepTrailingSlash = true)
                            val baseReferer = if (embedUrl.contains("megaplay.buzz", ignoreCase = true)) "https://megaplay.buzz/" else reanimeReferer
                            val framedHtml = """
                                <!DOCTYPE html>
                                <html>
                                <head><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"></head>
                                <body style="margin:0;padding:0;background:#000;overflow:hidden;">
                                <iframe src="$embedUrl" allow="autoplay; fullscreen; encrypted-media; picture-in-picture" allowfullscreen webkitallowfullscreen mozallowfullscreen style="width:100vw;height:100vh;border:0;"></iframe>
                                </body>
                                </html>
                            """.trimIndent()
                            loadDataWithBaseURL(baseReferer, framedHtml, "text/html", "utf-8", null)
                        }
                    },
                    update = { wv ->
                        if (wv.tag != embedUrl) {
                            wv.tag = embedUrl
                            val reanimeReferer = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("ReAnime", keepTrailingSlash = true)
                            val baseReferer = if (embedUrl.contains("megaplay.buzz", ignoreCase = true)) "https://megaplay.buzz/" else reanimeReferer
                            val framedHtml = """
                                <!DOCTYPE html>
                                <html>
                                <head><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"></head>
                                <body style="margin:0;padding:0;background:#000;overflow:hidden;">
                                <iframe src="$embedUrl" allow="autoplay; fullscreen; encrypted-media; picture-in-picture" allowfullscreen webkitallowfullscreen mozallowfullscreen style="width:100vw;height:100vh;border:0;"></iframe>
                                </body>
                                </html>
                            """.trimIndent()
                            wv.loadDataWithBaseURL(baseReferer, framedHtml, "text/html", "utf-8", null)
                        }
                    },
                    onRelease = { wv ->
                        try {
                            customViewCallback?.onCustomViewHidden()
                            customViewCallback = null
                            wv.stopLoading()
                            wv.loadUrl("about:blank")
                            wv.destroy()
                        } catch (_: Throwable) {}
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No embed source available", color = TextSecondary, fontSize = 13.sp)
                }
            }
        } else {
            val activeResizeOption = resizeOptions[resizeModeIndex % resizeOptions.size]
            val targetResizeMode = activeResizeOption.exoResizeMode
            val targetScaleFactor = activeResizeOption.scaleFactor
            val targetSubtitlePad = if (showControls && !anyOverlayOpen) 0.16f else 0.08f
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = exoPlayer
                        useController = false
                        resizeMode = targetResizeMode
                        tag = targetSubtitlePad
                        applyPlayerSubtitleStyle(
                            playerView = this,
                            fontSizeSp = subFontSizeSp,
                            textColorKey = subTextColor,
                            edgeTypeKey = subEdgeType,
                            edgeColorKey = subEdgeColor,
                            bgOpacity = subBgOpacity,
                            isBold = subBoldText
                        )
                        subtitleView?.setBottomPaddingFraction(targetSubtitlePad)
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { pv ->
                    if (pv.resizeMode != targetResizeMode) {
                        pv.resizeMode = targetResizeMode
                    }
                    applyPlayerSubtitleStyle(
                        playerView = pv,
                        fontSizeSp = subFontSizeSp,
                        textColorKey = subTextColor,
                        edgeTypeKey = subEdgeType,
                        edgeColorKey = subEdgeColor,
                        bgOpacity = subBgOpacity,
                        isBold = subBoldText
                    )
                    val lastPad = pv.tag as? Float
                    if (lastPad != targetSubtitlePad) {
                        pv.tag = targetSubtitlePad
                        pv.subtitleView?.setBottomPaddingFraction(targetSubtitlePad)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = targetScaleFactor
                        scaleY = targetScaleFactor
                    }
            )
        }

        if (showPlayerBackdrop && !isPlaying && !isBuffering && playback.currentPositionMs == 0L && !state.isLoadingPlayback && state.playbackError == null && !state.isWebEmbedMode) {
            val previewPoster = state.currentPlayingEpisodeObj?.thumbnailUrl ?: details.bannerUrl ?: details.posterUrl
            if (!previewPoster.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(previewPoster)
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.35f))
                )
            }
        }

        if ((state.isLoadingPlayback || (isBuffering && !state.isWebEmbedMode)) && state.playbackError == null) {
            val isRebufferingOverVideo = hasStartedPlaying && !state.isLoadingPlayback && state.selectedStream != null
            if (isRebufferingOverVideo) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = playerAccent,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            } else {
            val serverLabel = state.selectedServer?.serverName ?: "SumanAnime"
            val primaryStatus = if (state.isLoadingPlayback) {
                if (isSeriesContent) "Loading new Episode..." else "Connecting to Server..."
            } else {
                "Buffering..."
            }
            val secondaryStatus = if (state.isLoadingPlayback) {
                if (isSeriesContent) "Loading Episode ${state.currentlyPlayingEpisode} • $serverLabel" else "Connecting to $serverLabel"
            } else {
                val q = state.selectedStream?.quality ?: "High-Speed Stream"
                "Buffering $q • $serverLabel"
            }

            val infiniteTransition = rememberInfiniteTransition(label = "reAnimeLoaderPulse")
            val borderProgress by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "reAnimeBorderProgress"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(amoledSurface(Color(0xE610131A)))
                        .drawWithCache {
                            val cornerPx = 18.dp.toPx()
                            val inset = 1.dp.toPx()
                            val roundRectPath = Path().apply {
                                addRoundRect(
                                    RoundRect(
                                        left = inset,
                                        top = inset,
                                        right = size.width - inset,
                                        bottom = size.height - inset,
                                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                                    ),
                                    Path.Direction.Clockwise
                                )
                            }
                            val pathMeasure = PathMeasure().apply {
                                setPath(roundRectPath, false)
                            }
                            val totalLength = pathMeasure.length
                            val segmentLength = totalLength * 0.34f
                            val segmentPath = Path()
                            val neonColors = listOf(
                                playerAccent,
                                Color(0xFF22D3EE),
                                Color(0xFFFBBF24),
                                playerAccent
                            )
                            val neonBrush = Brush.sweepGradient(
                                colors = neonColors,
                                center = Offset(size.width / 2f, size.height / 2f)
                            )
                            val haloStroke = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                            val bloomStroke = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                            val coreStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                            val baseStroke = Stroke(width = 1.dp.toPx())

                            onDrawWithContent {
                                drawContent()
                                drawPath(
                                    path = roundRectPath,
                                    color = Color.White.copy(alpha = 0.09f),
                                    style = baseStroke
                                )
                                if (totalLength > 0f) {
                                    val startDist = borderProgress * totalLength
                                    val endDist = startDist + segmentLength
                                    segmentPath.reset()
                                    if (endDist <= totalLength) {
                                        pathMeasure.getSegment(startDist, endDist, segmentPath, true)
                                    } else {
                                        pathMeasure.getSegment(startDist, totalLength, segmentPath, true)
                                        pathMeasure.getSegment(0f, endDist - totalLength, segmentPath, true)
                                    }
                                    drawPath(
                                        path = segmentPath,
                                        brush = neonBrush,
                                        alpha = 0.24f,
                                        style = haloStroke
                                    )
                                    drawPath(
                                        path = segmentPath,
                                        brush = neonBrush,
                                        alpha = 0.52f,
                                        style = bloomStroke
                                    )
                                    drawPath(
                                        path = segmentPath,
                                        brush = neonBrush,
                                        alpha = 1f,
                                        style = coreStroke
                                    )
                                    val headDist = endDist % totalLength
                                    val headPos = pathMeasure.getPosition(headDist)
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.85f),
                                        radius = 2.5.dp.toPx(),
                                        center = headPos
                                    )
                                }
                            }
                        }
                        .padding(
                            horizontal = if (isFullscreen) 26.dp else 18.dp,
                            vertical = if (isFullscreen) 20.dp else 14.dp
                        )
                ) {
                    Text(
                        text = details.displayTitle,
                        color = Color.White,
                        fontSize = if (isFullscreen) 18.sp else 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = if (isFullscreen) 210.dp else 160.dp)
                    )
                    Spacer(modifier = Modifier.height(if (isFullscreen) 10.dp else 8.dp))
                    CircularProgressIndicator(
                        modifier = Modifier.size(if (isFullscreen) 30.dp else 24.dp),
                        color = playerAccent,
                        strokeWidth = 2.5.dp
                    )

                    Spacer(modifier = Modifier.height(if (isFullscreen) 14.dp else 10.dp))

                    Text(
                        text = primaryStatus,
                        color = Color.White,
                        fontSize = if (isFullscreen) 14.5.sp else 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.3.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = secondaryStatus,
                        color = Color(0xFF9CA3AF),
                        fontSize = if (isFullscreen) 11.5.sp else 10.5.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            }
        }

        if (state.playbackError != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Error",
                        tint = playerAccent,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.playbackError,
                        color = Color.White,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TextButton(
                            onClick = onRetryPlayback,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1F1F27))
                        ) {
                            Text(appText(R.string.action_retry), color = playerAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        if (!state.playbackInfo?.servers.isNullOrEmpty()) {
                            TextButton(
                                onClick = {
                                    closeAllOverlays()
                                    showQualityDrawer = true
                                },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF1F1F27))
                            ) {
                                Text("Servers", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showControls && !state.isWebEmbedMode && !anyOverlayOpen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            ReAnimePlayerControlsOverlay(
                exoPlayer = exoPlayer,
                state = state,
                details = details,
                isFullscreen = isFullscreen,
                isSeriesContent = isSeriesContent,
                isPlaying = if (castState.isCasting) castState.remoteIsPlaying else isPlaying,
                isBuffering = if (castState.isCasting) castState.remoteIsBuffering else isBuffering,
                isMuted = isMuted,
                onToggleMute = { isMuted = !isMuted },
                isSubtitlesEnabled = isSubtitlesEnabled,
                playbackSpeed = playbackSpeed,
                currentPositionMs = if (castState.isCasting) castState.remotePositionMs else playback.currentPositionMs,
                durationMs = if (castState.isCasting) castState.remoteDurationMs else playback.durationMs,
                bufferedPositionMs = if (castState.isCasting) 0L else playback.bufferedPositionMs,
                isDraggingSlider = playback.isDraggingSlider,
                sliderDragPosition = playback.sliderDragPosition,
                onSliderDragChange = { pos ->
                    playback.isDraggingSlider = true
                    playback.sliderDragPosition = pos
                },
                onSliderDragFinished = {
                    if (castState.isCasting) {
                        castManager.seekTo(playback.sliderDragPosition)
                    } else {
                        exoPlayer.seekTo(playback.sliderDragPosition)
                        playback.currentPositionMs = playback.sliderDragPosition
                    }
                    playback.isDraggingSlider = false
                    onUpdateProgress(playback.sliderDragPosition, if (castState.isCasting) castState.remoteDurationMs else playback.durationMs, false)
                },
                epPadded = epPadded,
                currentEpTitle = currentEpTitle,
                activeAudioSummary = activeAudioSummary,
                audioBadgeCode = audioBadgeCode,
                subBadgeCode = subBadgeCode,
                qualityBadgeText = qualityBadgeText,
                onBack = onBack,
                onToggleFullscreen = onToggleFullscreen,
                onPreviousEpisode = onPreviousEpisode,
                onNextEpisode = onNextEpisode,
                onOpenEpisodes = {
                    closeAllOverlays()
                    episodesDrawerTab = "EPISODES"
                    showEpisodesDrawer = true
                },
                onOpenDownload = {
                    closeAllOverlays()
                    onPrepareDownloadOptions()
                    showDownloadDrawer = true
                },
                onOpenQuality = {
                    closeAllOverlays()
                    showQualityDrawer = true
                },
                onOpenSpeed = {
                    closeAllOverlays()
                    showSpeedDialog = true
                },
                onOpenAudio = {
                    closeAllOverlays()
                    showAudioDrawer = true
                },
                onOpenSubtitles = {
                    closeAllOverlays()
                    showSubtitleDrawer = true
                },
                onCycleAspectRatio = {
                    resizeModeIndex = (resizeModeIndex + 1) % resizeOptions.size
                    resizeHudTrigger++
                },
                resizeOption = resizeOptions[resizeModeIndex % resizeOptions.size],
                onOpenExternalPlayer = { openReAnimeExternalPlayer(context, exoPlayer, state, details) },
                onOpenSettings = {
                    closeAllOverlays()
                    showPlayerSettings = true
                },
                onEnterPip = {
                    if (activity != null) {
                        try {
                            val params = PictureInPictureParams.Builder()
                                .setAspectRatio(Rational(16, 9))
                                .build()
                            activity.enterPictureInPictureMode(params)
                        } catch (_: Exception) {}
                    }
                },
                isCasting = castState.isCasting,
                castDeviceName = castState.connectedDeviceName,
                onOpenCast = {
                    isCastPickerOpen = true
                    castManager.startDiscovery()
                },
                onTogglePlayPause = {
                    if (castState.isCasting) {
                        castManager.togglePlayPause()
                    } else if (isPlaying) {
                        exoPlayer.pause()
                    } else {
                        if (exoPlayer.playbackState == Player.STATE_ENDED) {
                            exoPlayer.seekTo(0L)
                        }
                        exoPlayer.play()
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = state.isWebEmbedMode && showWebControls && !anyOverlayOpen,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(280)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = if (isFullscreen) 14.dp else 8.dp, end = if (isFullscreen) 18.dp else 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(amoledSurface(Color(0xD9121217)))
                    .border(BorderStroke(1.dp, Color(0xFF27272A)), RoundedCornerShape(10.dp))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = {
                        isCastPickerOpen = true
                        castManager.startDiscovery()
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (castState.isCasting) Icons.Default.CastConnected else Icons.Default.Cast,
                        contentDescription = "Chromecast",
                        tint = if (castState.isCasting) LimeActive else Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
                if (isSeriesContent) {
                    IconButton(
                        onClick = {
                            closeAllOverlays()
                            episodesDrawerTab = "EPISODES"
                            showEpisodesDrawer = true
                        },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = "Episodes",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                if (state.hasPreviousEpisode) {
                    IconButton(
                        onClick = onPreviousEpisode,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = state.previousEpisodeLabel ?: "Previous Episode",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (state.hasNextEpisode) {
                    IconButton(
                        onClick = onNextEpisode,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = state.nextEpisodeLabel ?: "Next Episode",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        closeAllOverlays()
                        showQualityDrawer = true
                    },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Servers & Quality",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        DoubleTapSeekOverlay(
            showForward = showForwardIndicator,
            forwardSeconds = forwardSeekSeconds,
            showRewind = showRewindIndicator,
            rewindSeconds = rewindSeekSeconds
        )

        GestureFeedbackOverlay(state = gestureHolder.uiState)

        ResizeModeFeedbackOverlay(
            visible = showResizeHud,
            option = resizeOptions[resizeModeIndex % resizeOptions.size]
        )

        val livePosForNext = if (playback.isDraggingSlider) playback.sliderDragPosition else playback.currentPositionMs
        val isNearEpisodeEnd = playback.durationMs > 0L && (
            (playback.durationMs - livePosForNext) <= 45_000L ||
            (playback.durationMs > 60_000L && livePosForNext >= (playback.durationMs * 0.95f).toLong())
        )
        val showUpNextPill = !state.isWebEmbedMode &&
            !state.isLoadingPlayback &&
            !anyOverlayOpen &&
            !showControls &&
            state.hasNextEpisode &&
            state.currentSkipSegment == null &&
            isNearEpisodeEnd

        AnimatedVisibility(
            visible = showUpNextPill,
            enter = fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 2 },
            exit = fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = if (isFullscreen) 24.dp else 12.dp,
                    bottom = if (isFullscreen) 24.dp else 12.dp
                )
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(amoledSurface(Color(0xE6141824)))
                    .border(
                        BorderStroke(1.dp, playerAccent.copy(alpha = 0.75f)),
                        RoundedCornerShape(8.dp)
                    )
                    .clickable(onClick = onNextEpisode)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Up Next · ${state.nextEpisodeLabel ?: "Next"}",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = "Next Episode",
                        tint = playerAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = state.currentSkipSegment != null && !anyOverlayOpen,
            enter = fadeIn(tween(200)) + slideInHorizontally(tween(200)) { it / 2 },
            exit = fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = if (isFullscreen) 24.dp else 12.dp,
                    bottom = if (showControls) (if (isFullscreen) 88.dp else 68.dp) else (if (isFullscreen) 24.dp else 12.dp)
                )
        ) {
            val seg = state.currentSkipSegment
            if (seg != null) {
                PlayerSkipButton(
                    segment = seg,
                    hasNextEpisode = state.hasNextEpisode,
                    onSkip = {
                        if (seg.type == MediaSegmentType.CREDITS && state.hasNextEpisode && seg.endMs == null) {
                            hasHandledPlaybackEnd = true
                            val finalDur = maxOf(0L, exoPlayer.duration).takeIf { it > 0L } ?: playback.durationMs
                            if (finalDur > 0L) onUpdateProgress(finalDur, finalDur, false)
                            onDismissSkipSegment()
                            onNextEpisode()
                        } else {
                            val liveDuration = maxOf(0L, exoPlayer.duration).takeIf { it > 0L } ?: playback.durationMs
                            val target = seg.targetPosition(liveDuration)
                            exoPlayer.seekTo(target)
                            playback.currentPositionMs = target
                            onUpdateProgress(target, liveDuration, false)
                            onDismissSkipSegment()
                        }
                    },
                    onDismiss = onDismissSkipSegment
                )
            }
        }

        AnimatedVisibility(
            visible = state.savedPositionNotice != null && !anyOverlayOpen,
            enter = fadeIn(tween(250)) + slideInVertically(tween(250)) { -it },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (isFullscreen) 16.dp else 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(amoledSurface(Color(0xE6141824)))
                    .border(BorderStroke(1.dp, Color(0xFF27272A)), RoundedCornerShape(8.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = state.savedPositionNotice ?: "",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "•",
                        color = Color.White.copy(alpha = 0.4f),
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Start Over",
                        color = playerAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable {
                            exoPlayer.seekTo(0L)
                            playback.currentPositionMs = 0L
                            onClearResumeNotice()
                        }
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .clickable { onClearResumeNotice() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = state.autoSkipNotice != null && !anyOverlayOpen,
            enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { -it },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(
                    top = if (state.savedPositionNotice != null) {
                        if (isFullscreen) 56.dp else 48.dp
                    } else {
                        if (isFullscreen) 16.dp else 8.dp
                    }
                )
        ) {
            val notice = state.autoSkipNotice
            if (notice != null) {
                ReAnimeAutoSkipNoticePill(
                    message = notice,
                    onDismiss = onDismissAutoSkipNotice
                )
            }
        }

        if (showPlayerSettings) {
            ModernPlayerSettingsModal(
                prefs = appPrefs,
                onDismiss = { showPlayerSettings = false },
                onSubtitlesByDefaultChanged = { enabled ->
                    appPrefs.setSubtitlesByDefault(enabled)
                    isSubtitlesEnabled = enabled
                },
                onDefaultSpeedChanged = { speed ->
                    appPrefs.setDefaultPlaybackSpeed(speed)
                    exoPlayer.setPlaybackSpeed(speed)
                    playbackSpeed = speed
                },
                onPreferredSubtitleChanged = { lang ->
                    appPrefs.setPreferredSubtitleLanguage(lang)
                    if (lang.equals("None", ignoreCase = true)) {
                        isSubtitlesEnabled = false
                        playback.selectedSubtitleTrackId = null
                    }
                }
            )
        }

        if (isCastPickerOpen) {
            CastDevicePickerDialog(
                castState = castState,
                accent = playerAccent,
                onSelectDevice = { routeId -> castManager.selectDevice(routeId) },
                onDisconnect = { castManager.disconnect() },
                onVolumeChange = { vol -> castManager.setVolume(vol) },
                onDismiss = {
                    isCastPickerOpen = false
                    castManager.stopDiscovery()
                }
            )
        }

        if (isFullscreen && showEpisodesDrawer) {
            ReAnimeFullscreenEpisodesDrawer(
                state = state,
                details = details,
                episodesDrawerTab = episodesDrawerTab,
                onSelectTab = { episodesDrawerTab = it },
                drawerChunkIndex = drawerChunkIndex,
                onSelectChunkIndex = { drawerChunkIndex = it },
                drawerSearchQuery = drawerSearchQuery,
                onSearchQueryChange = { drawerSearchQuery = it },
                drawerEpisodeFilter = drawerEpisodeFilter,
                onSelectEpisodeFilter = { drawerEpisodeFilter = it },
                onSelectEpisode = onSelectEpisode,
                onSelectSeason = onSelectSeason,
                onDismiss = { showEpisodesDrawer = false }
            )
        }

        if (isFullscreen && showAudioDrawer) {
            ReAnimeFullscreenAudioDrawer(
                exoPlayer = exoPlayer,
                state = state,
                audioTrackOptions = audioTrackOptions,
                activeAudioTrackInfo = activeAudioTrackInfo,
                isDualAudioStream = isDualAudioStream,
                onSelectAudioTrack = { playback.selectedAudioTrackId = it.id },
                onSwitchServer = onSwitchServer,
                onDismiss = { showAudioDrawer = false }
            )
        }

        if (isFullscreen && showSubtitleDrawer) {
            ReAnimeFullscreenSubtitleDrawer(
                exoPlayer = exoPlayer,
                textTrackOptions = textTrackOptions,
                isSubtitlesEnabled = isSubtitlesEnabled,
                activeSubTrackInfo = activeSubTrackInfo,
                onDisableSubtitles = {
                    isSubtitlesEnabled = false
                    playback.selectedSubtitleTrackId = "off"
                },
                onSelectSubtitleTrack = { item ->
                    isSubtitlesEnabled = true
                    playback.selectedSubtitleTrackId = item.id
                },
                onEnableDefaultSubtitle = { isSubtitlesEnabled = true },
                onDismiss = { showSubtitleDrawer = false }
            )
        }

        if (isFullscreen && showQualityDrawer) {
            ReAnimeFullscreenQualityDrawer(
                state = state,
                onSwitchServer = onSwitchServer,
                onSelectStream = onSelectStream,
                onTogglePlayerMode = onTogglePlayerMode,
                onDismiss = { showQualityDrawer = false }
            )
        }
    }

    if (!isFullscreen && showEpisodesDrawer) {
        ReAnimeEpisodesBottomSheet(
            state = state,
            details = details,
            episodesDrawerTab = episodesDrawerTab,
            onSelectTab = { episodesDrawerTab = it },
            drawerChunkIndex = drawerChunkIndex,
            onSelectChunkIndex = { drawerChunkIndex = it },
            drawerSearchQuery = drawerSearchQuery,
            onSearchQueryChange = { drawerSearchQuery = it },
            drawerEpisodeFilter = drawerEpisodeFilter,
            onSelectEpisodeFilter = { drawerEpisodeFilter = it },
            onSelectEpisode = onSelectEpisode,
            onSelectSeason = onSelectSeason,
            onDismiss = { showEpisodesDrawer = false }
        )
    }

    if (!isFullscreen && showAudioDrawer) {
        ReAnimeAudioBottomSheet(
            exoPlayer = exoPlayer,
            state = state,
            audioTrackOptions = audioTrackOptions,
            activeAudioTrackInfo = activeAudioTrackInfo,
            isDualAudioStream = isDualAudioStream,
            onSelectAudioTrack = { playback.selectedAudioTrackId = it.id },
            onSwitchServer = onSwitchServer,
            onDismiss = { showAudioDrawer = false }
        )
    }

    if (!isFullscreen && showSubtitleDrawer) {
        ReAnimeSubtitleBottomSheet(
            exoPlayer = exoPlayer,
            textTrackOptions = textTrackOptions,
            isSubtitlesEnabled = isSubtitlesEnabled,
            activeSubTrackInfo = activeSubTrackInfo,
            onDisableSubtitles = {
                isSubtitlesEnabled = false
                playback.selectedSubtitleTrackId = "off"
            },
            onSelectSubtitleTrack = { item ->
                isSubtitlesEnabled = true
                playback.selectedSubtitleTrackId = item.id
            },
            onEnableDefaultSubtitle = { isSubtitlesEnabled = true },
            onDismiss = { showSubtitleDrawer = false }
        )
    }

    if (!isFullscreen && showQualityDrawer) {
        ReAnimeQualityBottomSheet(
            state = state,
            onSwitchServer = onSwitchServer,
            onSelectStream = onSelectStream,
            onTogglePlayerMode = onTogglePlayerMode,
            onDismiss = { showQualityDrawer = false }
        )
    }

    if (showSpeedDialog) {
        ReAnimeSpeedDialog(
            playbackSpeed = playbackSpeed,
            onSelectSpeed = { playbackSpeed = it },
            onDismiss = { showSpeedDialog = false }
        )
    }

    if (showDownloadDrawer) {
        ReAnimeDownloadBottomSheet(
            state = state,
            details = details,
            isSeriesContent = isSeriesContent,
            onDownloadEpisode = onDownloadEpisode,
            onDismiss = { showDownloadDrawer = false }
        )
    }
}

@Composable
private fun PlayerSkipButton(
    segment: MediaSegment,
    hasNextEpisode: Boolean,
    onSkip: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val label = when (segment.type) {
        MediaSegmentType.INTRO -> "Skip Intro"
        MediaSegmentType.RECAP -> "Skip Recap"
        MediaSegmentType.CREDITS -> if (hasNextEpisode && segment.endMs == null) "Next Episode" else "Skip Outro"
        MediaSegmentType.PREVIEW -> "Skip Preview"
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(amoledSurface(Color(0xE6141824)))
            .border(
                BorderStroke(1.dp, Color(0xFFE5A00D).copy(alpha = 0.75f)),
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onSkip)
            .padding(start = 14.dp, top = 8.dp, end = 8.dp, bottom = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FastForward,
                contentDescription = label,
                tint = Color(0xFFFFC043),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.3.sp
            )
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss",
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

@Composable
private fun ReAnimeAutoSkipNoticePill(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(amoledSurface(Color(0xE6141824)))
            .border(
                BorderStroke(1.dp, Color(0xFFE5A00D).copy(alpha = 0.65f)),
                RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onDismiss)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = Icons.Default.FastForward,
                contentDescription = message,
                tint = Color(0xFFFFC043),
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = message,
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            )
        }
    }
}

@Composable
private fun DoubleTapSeekOverlay(
    showForward: Boolean,
    forwardSeconds: Int,
    showRewind: Boolean,
    rewindSeconds: Int,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = showRewind,
            enter = fadeIn(tween(150)) + slideInHorizontally(tween(180)) { -it / 4 },
            exit = fadeOut(tween(240)) + slideOutHorizontally(tween(220)) { -it / 5 },
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .fillMaxWidth(0.34f)
        ) {
            SeekEdgeArcOverlay(
                isForward = false,
                seconds = rewindSeconds
            )
        }

        AnimatedVisibility(
            visible = showForward,
            enter = fadeIn(tween(150)) + slideInHorizontally(tween(180)) { it / 4 },
            exit = fadeOut(tween(240)) + slideOutHorizontally(tween(220)) { it / 5 },
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .fillMaxWidth(0.34f)
        ) {
            SeekEdgeArcOverlay(
                isForward = true,
                seconds = forwardSeconds
            )
        }
    }
}

@Composable
private fun ReAnimeDetailsSkeleton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "reanime_details_shimmer")
    val progress = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "reanime_details_shimmer_offset"
    )
    val startOffset = (progress.value * 1200f) - 400f
    val brush = Brush.linearGradient(
        colors = listOf(
            CardDark,
            CardElevated,
            BorderDark.copy(alpha = 0.7f),
            CardElevated,
            CardDark
        ),
        start = Offset(startOffset, startOffset * 0.4f),
        end = Offset(startOffset + 420f, (startOffset + 420f) * 0.4f)
    )

    Column(
        modifier = modifier
            .background(BgDark)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState(), enabled = false)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(brush)
                )
            }
            Box(
                modifier = Modifier
                    .width(74.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(brush)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(brush)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .width(78.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(8.dp))
                        .border(BorderStroke(1.dp, CardElevated), RoundedCornerShape(8.dp))
                        .background(brush)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.62f)
                            .height(20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.40f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(46.dp)
                                .height(20.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(34.dp)
                                .height(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(24.dp)
                                .height(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(12.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(brush)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(44.dp, 62.dp, 52.dp, 46.dp).forEach { chipWidth ->
                            Box(
                                modifier = Modifier
                                    .width(chipWidth)
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(brush)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(brush)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .height(12.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(brush)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .width(142.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(brush)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(228.dp)
                        .height(62.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(62.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(brush)
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(78.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(brush)
                    )
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(22.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(brush)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(78.dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(brush)
                    )
                    Box(
                        modifier = Modifier
                            .width(68.dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(brush)
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(brush)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(brush)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(brush)
            )

            Spacer(modifier = Modifier.height(12.dp))

            repeat(3) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(9) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AnimeDetailsHeader(
    details: ReAnimeAnimeDetails,
    tracking: AnimeTracking
) {
    var expandedOverview by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            if (!details.posterUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .width(78.dp)
                        .aspectRatio(2f / 3f)
                        .clip(RoundedCornerShape(8.dp))
                        .border(BorderStroke(1.dp, CardElevated), RoundedCornerShape(8.dp))
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(LocalContext.current)
                            .data(details.posterUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = details.displayTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = details.displayTitle,
                    color = Color.White,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (details.displaySubtitle.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = details.displaySubtitle,
                        color = TextMuted,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (details.score != null && details.score > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterVertically)
                                .clip(RoundedCornerShape(4.dp))
                                .background(LimeActive.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "★ ${String.format(java.util.Locale.US, "%.1f", details.score)}",
                                color = LimeActive,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Text(
                        text = listOfNotNull(
                            details.year?.takeIf { it.isNotBlank() },
                            details.format.takeIf { it.isNotBlank() },
                            "${details.episodesTotal} Eps"
                        ).joinToString("  ·  "),
                        modifier = Modifier.align(Alignment.CenterVertically),
                        color = TextSecondary,
                        fontSize = 11.sp
                    )
                    AnimeTrackerBadge(tracking, LimeActive)
                }

                if (details.genres.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        items(details.genres.take(5)) { g ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CardDark)
                                    .border(BorderStroke(1.dp, CardElevated), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = g,
                                    color = TextMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        if (!details.description.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = details.description,
                color = TextSecondary,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                maxLines = if (expandedOverview) 20 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { expandedOverview = !expandedOverview }
            )
        }
    }
}

@Composable
private fun AnimeSeasonsRow(
    seasons: List<ReAnimeSeasonRelation>,
    currentId: String,
    accent: Color,
    onSeasonSelect: (ReAnimeSeasonRelation) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Text(
            text = "Seasons & Relations",
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(seasons) { rel ->
                val isSelected = rel.id == currentId || (rel.anilistId != null && currentId.contains(rel.anilistId.toString()))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) accent.copy(alpha = 0.22f) else CardDark)
                        .border(
                            BorderStroke(1.dp, if (isSelected) accent else CardElevated),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onSeasonSelect(rel) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column {
                        Text(
                            text = rel.title,
                            color = if (isSelected) accent else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = rel.relationType.replace("_", " "),
                                color = if (isSelected) accent.copy(alpha = 0.8f) else TextMuted,
                                fontSize = 10.sp
                            )
                            if (!rel.format.isNullOrBlank()) {
                                Text(
                                    text = "• ${rel.format}",
                                    color = TextMuted,
                                    fontSize = 10.sp
                                )
                            }
                            if (rel.episodesCount != null && rel.episodesCount > 0) {
                                Text(
                                    text = "• ${rel.episodesCount} eps",
                                    color = TextMuted,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun EpisodesHeaderAndControls(
    state: ReAnimeDetailsUiState,
    accent: Color,
    onChunkSelect: (Int) -> Unit,
    onFilterChange: (ReAnimeEpisodeFilter) -> Unit,
    onToggleView: () -> Unit,
    onToggleFiller: () -> Unit
) {
    var dropdownExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        androidx.compose.foundation.layout.FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.align(Alignment.CenterVertically),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = appText(R.string.action_episodes),
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(amoledSurface(Color(0xFF1D1D22)))
                        .border(BorderStroke(1.dp, Color(0xFF2D2D36)), RoundedCornerShape(6.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = state.totalEpisodesCount.toString(),
                        color = Color(0xFFD4D4D8),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (state.chunkOptions.size > 1) {
                    Box {
                        Row(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(amoledSurface(Color(0xFF16161A)))
                                .border(BorderStroke(1.dp, Color(0xFF2A2A32)), RoundedCornerShape(8.dp))
                                .clickable { dropdownExpanded = true }
                                .padding(start = 10.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.currentChunkLabel,
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Select episode range",
                                tint = accent,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = dropdownExpanded,
                            onDismissRequest = { dropdownExpanded = false },
                            modifier = Modifier.background(CardDark)
                        ) {
                            state.chunkOptions.forEach { (idx, label) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            color = if (idx == state.selectedChunkIndex) accent else TextPrimary,
                                            fontWeight = if (idx == state.selectedChunkIndex) FontWeight.Bold else FontWeight.Normal,
                                            fontSize = 13.sp
                                        )
                                    },
                                    onClick = {
                                        onChunkSelect(idx)
                                        dropdownExpanded = false
                                    },
                                    colors = MenuDefaults.itemColors()
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (state.showFillerOnly) AmberFiller.copy(alpha = 0.16f) else Color(0xFF16161A)
                        )
                        .border(
                            BorderStroke(
                                1.dp,
                                if (state.showFillerOnly) AmberFiller.copy(alpha = 0.6f) else Color(0xFF2A2A32)
                            ),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onToggleFiller() }
                        .padding(horizontal = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (state.showFillerOnly) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Filler Episodes Only",
                            tint = if (state.showFillerOnly) AmberFiller else TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Filler",
                            color = if (state.showFillerOnly) AmberFiller else TextSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = if (state.showFillerOnly) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(amoledSurface(Color(0xFF16161A)))
                        .border(BorderStroke(1.dp, Color(0xFF2A2A32)), RoundedCornerShape(8.dp))
                        .clickable { onToggleView() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                        contentDescription = if (state.isGridView) "Switch to List View" else "Switch to Grid View",
                        tint = Color(0xFFE4E4E7),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(amoledSurface(Color(0xFF121215)))
                .border(BorderStroke(1.dp, Color(0xFF25252D)), RoundedCornerShape(10.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ReAnimeEpisodeFilter.entries.forEach { filter ->
                val isSelected = state.filterType == filter
                val segBg = if (isSelected) accent.copy(alpha = 0.16f) else Color.Transparent
                val segBorder = if (isSelected) accent.copy(alpha = 0.45f) else Color.Transparent
                val contentColor = if (isSelected) accent else TextSecondary

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(7.dp))
                        .background(segBg)
                        .then(
                            if (isSelected) {
                                Modifier.border(BorderStroke(1.dp, segBorder), RoundedCornerShape(7.dp))
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onFilterChange(filter) },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when (filter) {
                            ReAnimeEpisodeFilter.ALL -> Unit
                            ReAnimeEpisodeFilter.SUB -> Icon(
                                imageVector = Icons.Default.Subtitles,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            ReAnimeEpisodeFilter.DUB -> Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = when (filter) {
                                ReAnimeEpisodeFilter.ALL -> "All"
                                ReAnimeEpisodeFilter.SUB -> "Sub"
                                ReAnimeEpisodeFilter.DUB -> "Dub"
                            },
                            color = contentColor,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeSearchBar(
    query: String,
    accent: Color,
    onQueryChange: (String) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(amoledSurface(Color(0xFF121215)))
            .border(BorderStroke(1.dp, Color(0xFF25252D)), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Search",
                tint = TextMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                maxLines = 1,
                textStyle = TextStyle(
                    color = Color.White,
                    fontSize = 13.sp
                ),
                cursorBrush = SolidColor(accent),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            text = "Search episodes...",
                            color = TextMuted,
                            fontSize = 12.5.sp
                        )
                    }
                    inner()
                }
            )

            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF27272A))
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = TextSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodesGridSection(
    episodes: List<ReAnimeEpisode>,
    watched: Set<Int>,
    currentPlayingEp: Int?,
    onEpisodeClick: (ReAnimeEpisode) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 36.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(((episodes.size / 10 + 2) * 44).coerceAtMost(520).coerceAtLeast(180).dp)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(bottom = 12.dp)
    ) {
        items(episodes, key = { it.episodeNumber }) { ep ->
            val isPlaying = currentPlayingEp == ep.episodeNumber
            val isFiller = ep.isFiller

            val bgColor = when {
                isPlaying -> LimeActive
                isFiller -> DarkTileBg
                else -> DarkTileBg
            }

            val borderColor = when {
                isPlaying -> LimeActive
                isFiller -> AmberFiller
                else -> DarkTileBorder
            }

            val textColor = when {
                isPlaying -> Color.Black
                isFiller -> AmberFiller
                else -> Color(0xFFD4D4D8)
            }

            Box(
                modifier = Modifier
                    .aspectRatio(1f)
                    .clip(TileChamferShape)
                    .background(bgColor)
                    .border(BorderStroke(1.dp, borderColor), TileChamferShape)
                    .clickable { onEpisodeClick(ep) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ep.episodeNumber.toString(),
                    color = textColor,
                    fontSize = 11.5.sp,
                    fontWeight = if (isPlaying || isFiller) FontWeight.Bold else FontWeight.Medium
                )
                if (ep.episodeNumber in watched) {
                    Icon(
                        Icons.Default.Check, "Watched",
                        Modifier.align(Alignment.TopEnd).padding(1.dp).size(11.dp),
                        tint = if (isPlaying) Color.Black else LimeActive
                    )
                }
            }
        }
    }
}

@Composable
private fun EpisodeListItem(
    episode: ReAnimeEpisode,
    watched: Boolean,
    isPlaying: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isPlaying) accent.copy(alpha = 0.12f) else CardDark)
            .border(
                BorderStroke(1.dp, if (isPlaying) accent else CardElevated),
                RoundedCornerShape(10.dp)
            )
            .clickable { onClick() }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(90.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black)
        ) {
            if (!episode.thumbnailUrl.isNullOrBlank()) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(episode.thumbnailUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = episode.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play",
                    tint = if (isPlaying) LimeActive else Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .background(Color.Black.copy(alpha = 0.75f))
                    .padding(horizontal = 4.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "EP ${episode.episodeNumber}",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (watched) {
                Icon(
                    Icons.Default.Check, "Watched",
                    Modifier.align(Alignment.TopEnd).padding(3.dp)
                        .background(Color.Black.copy(alpha = 0.8f), RoundedCornerShape(50))
                        .padding(2.dp).size(14.dp),
                    tint = LimeActive
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "${episode.episodeNumber}. ${episode.title}",
                color = if (isPlaying) accent else TextPrimary,
                fontSize = 12.5.sp,
                fontWeight = if (isPlaying) FontWeight.Bold else FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (episode.isFiller) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(AmberFiller.copy(alpha = 0.2f))
                            .border(BorderStroke(0.5.dp, AmberFiller), RoundedCornerShape(3.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "FILLER",
                            color = AmberFiller,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (episode.isSubbed) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF27272A))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "SUB",
                            color = TextMuted,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (episode.isDubbed) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF27272A))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "DUB",
                            color = TextMuted,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (!episode.airedDate.isNullOrBlank()) {
                    Text(
                        text = episode.airedDate.take(10),
                        color = TextMuted,
                        fontSize = 9.sp
                    )
                }
            }
        }
    }
}

private fun mapReAnimeLangToIso(lang: String?): String? {
    val clean = lang?.trim()?.lowercase()?.takeIf { it.isNotBlank() } ?: return null
    return when (clean) {
        "english" -> "en"
        "hindi" -> "hi"
        "spanish" -> "es"
        "french" -> "fr"
        "arabic" -> "ar"
        "german" -> "de"
        "japanese" -> "ja"
        "korean" -> "ko"
        "chinese" -> "zh"
        "tamil" -> "ta"
        "telugu" -> "te"
        "bengali" -> "bn"
        else -> clean
    }
}
