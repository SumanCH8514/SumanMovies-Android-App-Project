package com.sumanonline.sumanmovies.ui.screens.player

import com.sumanonline.sumanmovies.ui.theme.inactivePlayerText
import com.sumanonline.sumanmovies.ui.theme.LocalPlayerAccent
import com.sumanonline.sumanmovies.ui.theme.contrastInk
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.data.models.ContentCategory
import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.ui.theme.amoledSurface

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import android.view.ViewGroup
import androidx.compose.ui.platform.LocalConfiguration
import com.sumanonline.sumanmovies.ui.screens.player.gesture.GestureFeedbackOverlay
import com.sumanonline.sumanmovies.ui.screens.player.gesture.playerSurfaceGestures
import com.sumanonline.sumanmovies.ui.screens.player.gesture.rememberPlayerGestureStateHolder
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.CastConnected
import androidx.compose.material.icons.filled.Check
import com.sumanonline.sumanmovies.cast.CastDevicePickerDialog
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import com.sumanonline.sumanmovies.ui.components.BufferedSeekBar
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaSegment
import com.sumanonline.sumanmovies.data.models.MediaSegmentType
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.Season
import com.sumanonline.sumanmovies.data.models.StreamMirror
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.data.models.deduplicateStreams
import com.sumanonline.sumanmovies.data.models.getAvailableSourceFileName
import com.sumanonline.sumanmovies.data.models.getDisplayCategory
import com.sumanonline.sumanmovies.data.models.getDisplayQuality
import com.sumanonline.sumanmovies.data.models.getDisplayTitle
import com.sumanonline.sumanmovies.data.models.isSameSourceAs
import com.sumanonline.sumanmovies.ui.screens.player.thumbnail.SeekPreviewView
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private val darkDrawerBg: Color @Composable get() = amoledSurface(Color(0xFF121217))

private val COMMON_LANGUAGE_MAP = mapOf(
    "hin" to "Hindi", "hi" to "Hindi", "hindi" to "Hindi",
    "eng" to "English", "en" to "English", "english" to "English",
    "tam" to "Tamil", "ta" to "Tamil", "tamil" to "Tamil",
    "tel" to "Telugu", "te" to "Telugu", "telugu" to "Telugu",
    "mal" to "Malayalam", "ml" to "Malayalam", "malayalam" to "Malayalam",
    "kan" to "Kannada", "kn" to "Kannada", "kannada" to "Kannada",
    "ben" to "Bengali", "bn" to "Bengali", "bengali" to "Bengali",
    "mar" to "Marathi", "mr" to "Marathi", "marathi" to "Marathi",
    "guj" to "Gujarati", "gu" to "Gujarati", "gujarati" to "Gujarati",
    "pan" to "Punjabi", "pa" to "Punjabi", "punjabi" to "Punjabi",
    "urd" to "Urdu", "ur" to "Urdu", "urdu" to "Urdu",
    "kor" to "Korean", "ko" to "Korean", "korean" to "Korean",
    "jpn" to "Japanese", "ja" to "Japanese", "japanese" to "Japanese",
    "zho" to "Chinese", "chi" to "Chinese", "zh" to "Chinese", "chinese" to "Chinese",
    "mandarin" to "Mandarin", "cantonese" to "Cantonese",
    "spa" to "Spanish", "es" to "Spanish", "spanish" to "Spanish",
    "fra" to "French", "fre" to "French", "fr" to "French", "french" to "French",
    "deu" to "German", "ger" to "German", "de" to "German", "german" to "German",
    "ita" to "Italian", "it" to "Italian", "italian" to "Italian",
    "por" to "Portuguese", "pt" to "Portuguese", "portuguese" to "Portuguese",
    "rus" to "Russian", "ru" to "Russian", "russian" to "Russian",
    "tur" to "Turkish", "tr" to "Turkish", "turkish" to "Turkish",
    "ara" to "Arabic", "ar" to "Arabic", "arabic" to "Arabic",
    "tha" to "Thai", "th" to "Thai", "thai" to "Thai",
    "vie" to "Vietnamese", "vi" to "Vietnamese", "vietnamese" to "Vietnamese",
    "ind" to "Indonesian", "id" to "Indonesian", "indonesian" to "Indonesian",
    "bho" to "Bhojpuri", "bhojpuri" to "Bhojpuri",
    "nep" to "Nepali", "ne" to "Nepali", "nepali" to "Nepali",
    "sin" to "Sinhala", "si" to "Sinhala", "sinhala" to "Sinhala",
    "pol" to "Polish", "pl" to "Polish", "polish" to "Polish",
    "nld" to "Dutch", "dut" to "Dutch", "nl" to "Dutch", "dutch" to "Dutch",
    "swe" to "Swedish", "sv" to "Swedish", "swedish" to "Swedish"
)

private fun cleanAudioLanguageName(track: PlayerAudioTrack): String? {
    val code = track.language?.trim()?.lowercase()
    if (!code.isNullOrBlank() && code != "und" && code != "zxx" && code != "root" && code != "qaa") {
        COMMON_LANGUAGE_MAP[code]?.let { return it }
        val localeName = try {
            val loc = Locale.forLanguageTag(code)
            val name = loc.getDisplayLanguage(Locale.ENGLISH)
            if (name.isNotBlank()) name else Locale(code).getDisplayLanguage(Locale.ENGLISH)
        } catch (_: Exception) {
            null
        }
        if (!localeName.isNullOrBlank() && !localeName.equals(code, ignoreCase = true) && !localeName.equals("und", ignoreCase = true)) {
            return localeName.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ENGLISH) else it.toString() }
        }
    }

    val junkKeywords = listOf("moviesmod", "vegamovies", "hdhub4u", "kmdl", ".plus", ".org", ".com", ".net", ".cc", ".site", ".xyz")
    val raw = (track.label.takeIf { it.isNotBlank() && junkKeywords.none { j -> it.contains(j, ignoreCase = true) } }
        ?: track.displayName.takeIf { junkKeywords.none { j -> it.contains(j, ignoreCase = true) } }
        ?: "").ifBlank { return null }

    var cleaned = raw
        .replace(Regex("""\([^)]*\)"""), "")
        .replace(Regex("""\[[^\]]*\]"""), "")
        .replace(Regex("""\{[^}]*\}"""), "")

    cleaned = cleaned.replace(
        Regex("""(?i)\b(aac|ac3|eac3|ddp|dd\+|dd|dts|truehd|atmos|flac|mp3|opus|stereo|mono|surround|channels?|audio|track|original|clean|dubbed|dub|sdh|commentary|\d+\.\d+|\d+ch)\b"""),
        ""
    )

    cleaned = cleaned.replace(Regex("""[•·\-_|:,\/]+"""), " ").trim()

    if (cleaned.isNotBlank()) {
        val firstToken = cleaned.split(" ").firstOrNull { it.isNotBlank() }?.trim() ?: ""
        COMMON_LANGUAGE_MAP[firstToken.lowercase()]?.let { return it }
        COMMON_LANGUAGE_MAP[cleaned.lowercase()]?.let { return it }

        for ((_, name) in COMMON_LANGUAGE_MAP) {
            if (cleaned.contains(name, ignoreCase = true)) {
                return name
            }
        }

        if (firstToken.length >= 3 && firstToken.all { it.isLetter() }) {
            return firstToken.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ENGLISH) else it.toString() }
        }
    }

    for ((_, name) in COMMON_LANGUAGE_MAP) {
        if (raw.contains(name, ignoreCase = true)) {
            return name
        }
    }

    return null
}

private fun formatPlayerLanguagesSummary(tracks: List<PlayerAudioTrack>, streamAudioLangs: String?): String {
    val detected = tracks
        .mapNotNull { cleanAudioLanguageName(it) }
        .distinct()

    if (detected.isNotEmpty()) {
        return detected.joinToString(", ")
    }

    if (!streamAudioLangs.isNullOrBlank()) {
        val parsed = streamAudioLangs
            .split(Regex("""[,+/•|&]+"""))
            .mapNotNull { token ->
                val cleaned = token.replace(Regex("""\([^)]*\)"""), "").replace(Regex("""\[[^\]]*\]"""), "").trim().lowercase()
                COMMON_LANGUAGE_MAP[cleaned] ?: token.trim().takeIf { it.isNotBlank() }
            }
            .distinct()
        if (parsed.isNotEmpty()) {
            return parsed.joinToString(", ")
        }
    }

    return ""
}

private fun formatAudioBadgeCode(
    selectedTrack: PlayerAudioTrack?,
    availableTracks: List<PlayerAudioTrack>,
    streamAudioLangs: String?
): String {
    val activeTrack = selectedTrack ?: availableTracks.firstOrNull { it.isSelected }
    if (activeTrack != null) {
        val cleanName = cleanAudioLanguageName(activeTrack)
        if (!cleanName.isNullOrBlank()) {
            return cleanName.take(3).uppercase()
        }
        val langCode = activeTrack.language?.trim()?.takeIf {
            it.isNotBlank() && !it.equals("und", ignoreCase = true)
        }
        if (langCode != null) {
            return (COMMON_LANGUAGE_MAP[langCode.lowercase()] ?: langCode).take(3).uppercase()
        }
        val displayFallback = activeTrack.displayName.trim().takeIf { it.isNotBlank() }
        if (displayFallback != null) {
            return displayFallback.take(3).uppercase()
        }
    }

    if (!streamAudioLangs.isNullOrBlank()) {
        val firstToken = streamAudioLangs
            .split(Regex("""[,+/•|&]+"""))
            .firstOrNull { it.isNotBlank() }
            ?.replace(Regex("""\([^)]*\)"""), "")
            ?.replace(Regex("""\[[^\]]*\]"""), "")
            ?.trim()
        if (!firstToken.isNullOrBlank()) {
            return (COMMON_LANGUAGE_MAP[firstToken.lowercase()] ?: firstToken).take(3).uppercase()
        }
    }

    return "ENG"
}

private fun cleanSeriesBaseTitle(rawTitle: String): String {
    return rawTitle
        .replace(Regex("""(?i)\s*[-–]?\s*s\d+.*$"""), "")
        .replace(Regex("""(?i)\s*[-–]?\s*season\s*\d+.*$"""), "")
        .replace(Regex("""(?i)\s*[-–]?\s*ep\s*\d+.*$"""), "")
        .replace(Regex("""\s*\((?:Season|S)\s*\d+\)""", RegexOption.IGNORE_CASE), "")
        .replace(Regex("""\s*\(\d{4}\)"""), "")
        .trim()
        .ifBlank { rawTitle }
}

private fun resolveStreamDisplaySize(
    stream: StreamSource,
    durationMs: Long,
    mediaType: MediaType?
): String? {
    if (!stream.sizeFormatted.isNullOrBlank()) {
        return stream.sizeFormatted
    }

    val bytes = stream.sizeBytes
    if (bytes != null && bytes > 0L) {
        val gb = bytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
        return if (gb >= 1.0) {
            String.format(Locale.US, "%.1f GB", gb)
        } else {
            val mb = bytes.toDouble() / (1024.0 * 1024.0)
            String.format(Locale.US, "%.0f MB", mb)
        }
    }

    val combined = (stream.title ?: "") + " " + stream.label
    val sizeRegex = Regex("""\b(\d+(?:\.\d+)?\s*(?:GB|MB|GiB|MiB))\b""", RegexOption.IGNORE_CASE)
    val match = sizeRegex.find(combined)
    if (match != null) {
        return match.groupValues[1].uppercase().trim()
    }

    val durMs = if (durationMs > 60_000L) {
        durationMs
    } else {
        val durRegex = Regex("""\b(\d+)\s*(?:min|mins|m)\b""", RegexOption.IGNORE_CASE)
        val m = durRegex.find(combined)
        if (m != null) {
            (m.groupValues[1].toLongOrNull() ?: 45L) * 60_000L
        } else if (mediaType == MediaType.MOVIE) {
            110L * 60_000L
        } else {
            45L * 60_000L
        }
    }

    val q = stream.quality.lowercase()
    val mbPerMin = when {
        q.contains("4k") || q.contains("2160") -> 52.0
        q.contains("1080") -> 22.0
        q.contains("720") -> 11.0
        q.contains("480") || q.contains("360") -> 6.0
        else -> 18.0
    }

    val totalMb = (durMs / 60_000L) * mbPerMin
    return if (totalMb >= 1000.0) {
        String.format(Locale.US, "%.1f GB", totalMb / 1024.0)
    } else {
        String.format(Locale.US, "%.0f MB", totalMb.coerceAtLeast(150.0))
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
internal fun SeekEdgeArcOverlay(
    isForward: Boolean,
    seconds: Int
) {
    Box(modifier = Modifier.fillMaxSize()) {
        androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val path = androidx.compose.ui.graphics.Path().apply {
                if (isForward) {
                    moveTo(w, 0f)
                    lineTo(w * 0.62f, 0f)
                    quadraticBezierTo(-w * 0.18f, h / 2f, w * 0.62f, h)
                    lineTo(w, h)
                    close()
                } else {
                    moveTo(0f, 0f)
                    lineTo(w * 0.38f, 0f)
                    quadraticBezierTo(w * 1.18f, h / 2f, w * 0.38f, h)
                    lineTo(0f, h)
                    close()
                }
            }
            drawPath(
                path = path,
                color = Color.Black.copy(alpha = 0.34f)
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .align(if (isForward) Alignment.CenterEnd else Alignment.CenterStart)
                .padding(horizontal = 42.dp)
        ) {
            Icon(
                imageVector = if (isForward) Icons.Default.FastForward else Icons.Default.FastRewind,
                contentDescription = if (isForward) "Forward" else "Rewind",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            AnimatedContent(
                targetState = "${seconds}s",
                transitionSpec = {
                    (fadeIn(tween(110)) + scaleIn(initialScale = 0.88f, animationSpec = tween(110))) togetherWith
                        (fadeOut(tween(90)) + scaleOut(targetScale = 0.92f, animationSpec = tween(90)))
                },
                label = "seek_seconds_label"
            ) { text ->
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp
                )
            }
        }
    }
}

@Composable
fun PlayerScreenModern(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    onEnterPip: () -> Unit = {},
    onToggleFullscreen: () -> Unit = {},
    onShare: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val isSeries = uiState.mediaType == MediaType.SERIES ||
            uiState.mediaType == MediaType.ANIME ||
            uiState.mediaType == MediaType.DRAMA

    if (isSeries) {
        SeriesPlayerScreen(
            viewModel = viewModel,
            onBack = onBack,
            onEnterPip = onEnterPip,
            onToggleFullscreen = onToggleFullscreen,
            onShare = onShare,
            modifier = modifier
        )
    } else {
        MoviePlayerScreen(
            viewModel = viewModel,
            onBack = onBack,
            onEnterPip = onEnterPip,
            onToggleFullscreen = onToggleFullscreen,
            onShare = onShare,
            modifier = modifier
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun MoviePlayerScreen(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    onEnterPip: () -> Unit = {},
    onToggleFullscreen: () -> Unit = {},
    onShare: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val playerAccent = LocalPlayerAccent.current
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val playbackState by viewModel.playerManager.playbackState.collectAsState()
    val castState by viewModel.castState.collectAsState()
    val previewFrame by viewModel.thumbnailPreviewManager.previewFrame.collectAsState()

    var showForwardIndicator by remember { mutableStateOf(false) }
    var forwardSeekSeconds by remember { mutableIntStateOf(0) }
    var showRewindIndicator by remember { mutableStateOf(false) }
    var rewindSeekSeconds by remember { mutableIntStateOf(0) }
    var lastForwardTime by remember { mutableStateOf(0L) }
    var lastRewindTime by remember { mutableStateOf(0L) }
    val coroutineScope = rememberCoroutineScope()

    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderPosition by remember { mutableFloatStateOf(0f) }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeedDialogOpen by remember { mutableStateOf(false) }
    var isPlayerSettingsOpen by remember { mutableStateOf(false) }
    var resizeModeIndex by remember { mutableIntStateOf(0) }
    var resizeHudVisible by remember { mutableStateOf(false) }
    var resizeHudTrigger by remember { mutableIntStateOf(0) }
    val resizeOptions = remember { PlayerResizeOption.entries }
    LaunchedEffect(resizeHudTrigger) {
        if (resizeHudTrigger > 0) {
            resizeHudVisible = true
            delay(1200L)
            resizeHudVisible = false
        }
    }

    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
    val subFontSizeSp by viewModel.preferencesManager.subtitleFontSizeSp.collectAsState()
    val subTextColor by viewModel.preferencesManager.subtitleTextColor.collectAsState()
    val subEdgeType by viewModel.preferencesManager.subtitleEdgeType.collectAsState()
    val subEdgeColor by viewModel.preferencesManager.subtitleEdgeColor.collectAsState()
    val subBgOpacity by viewModel.preferencesManager.subtitleBackgroundOpacity.collectAsState()
    val subBoldText by viewModel.preferencesManager.subtitleBoldText.collectAsState()
    val showPlayerBackdrop by viewModel.preferencesManager.showPlayerBackdrop.collectAsState()

    LaunchedEffect(playerViewRef, subFontSizeSp, subTextColor, subEdgeType, subEdgeColor, subBgOpacity, subBoldText) {
        applyPlayerSubtitleStyle(
            playerView = playerViewRef,
            fontSizeSp = subFontSizeSp,
            textColorKey = subTextColor,
            edgeTypeKey = subEdgeType,
            edgeColorKey = subEdgeColor,
            bgOpacity = subBgOpacity,
            isBold = subBoldText
        )
    }

    val isInPipMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        (context as? Activity)?.isInPictureInPictureMode == true
    } else {
        false
    }
    val hasOpenOverlay = uiState.isStreamsDrawerOpen ||
        uiState.isAudioTracksModalOpen ||
        uiState.isSubtitlesModalOpen ||
        isSpeedDialogOpen ||
        isPlayerSettingsOpen
    val gestureHolder = rememberPlayerGestureStateHolder(isInPipMode = isInPipMode)

    LaunchedEffect(castState.isCasting, castState.remoteVolume) {
        if (castState.isCasting) {
            gestureHolder.applyRemoteVolumeSync(castState.remoteVolume)
        }
    }

    LaunchedEffect(castState.isCasting) {
        gestureHolder.onVolumeGestureFractionChanged = if (castState.isCasting) {
            { fraction -> viewModel.setCastVolume(fraction) }
        } else {
            null
        }
        gestureHolder.onHardwareVolumeFractionChanged = if (castState.isCasting) {
            { fraction -> viewModel.setCastVolume(fraction) }
        } else {
            null
        }
    }

    LaunchedEffect(resizeModeIndex, playerViewRef) {
        val option = resizeOptions[resizeModeIndex % resizeOptions.size]
        playerViewRef?.let { pv ->
            pv.resizeMode = option.exoResizeMode
            pv.scaleX = option.scaleFactor
            pv.scaleY = option.scaleFactor
        }
    }

    LaunchedEffect(
        uiState.showControls,
        playbackState.isPlaying,
        uiState.isStreamsDrawerOpen,
        uiState.isAudioTracksModalOpen,
        uiState.isSubtitlesModalOpen,
        isSpeedDialogOpen
    ) {
        if (
            uiState.showControls &&
            playbackState.isPlaying &&
            !uiState.isStreamsDrawerOpen &&
            !uiState.isAudioTracksModalOpen &&
            !uiState.isSubtitlesModalOpen &&
            !isSpeedDialogOpen
        ) {
            delay(4500L)
            viewModel.setControlsVisibility(false)
        }
    }

    val activeStream = uiState.currentStream
    val isEmbedStream = activeStream?.format.equals("EMBED", ignoreCase = true) ||
            activeStream?.url?.contains("playdrive.vip") == true

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .playerSurfaceGestures(
                gestureHolder = gestureHolder,
                enabled = !isEmbedStream && !hasOpenOverlay,
                isInPipMode = isInPipMode,
                onSingleTap = { viewModel.toggleControls() },
                onDoubleTap = { offset, viewportSize ->
                    val width = viewportSize.width
                    val now = System.currentTimeMillis()
                    val step = viewModel.seekStepSeconds
                    if (offset.x > width * 0.55f) {
                        val accumulated = if (now - lastForwardTime < 850L) forwardSeekSeconds + step else step
                        forwardSeekSeconds = accumulated
                        lastForwardTime = now
                        showForwardIndicator = true
                        showRewindIndicator = false
                        viewModel.seekRelativeUnified(step * 1000L)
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
                        viewModel.seekRelativeUnified(-step * 1000L)
                        coroutineScope.launch {
                            delay(750L)
                            if (System.currentTimeMillis() - lastRewindTime >= 700L) {
                                showRewindIndicator = false
                                rewindSeekSeconds = 0
                            }
                        }
                    } else {
                        viewModel.togglePlayPauseUnified()
                    }
                }
            )
    ) {

        if (isEmbedStream && activeStream != null) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.userAgentString = "Mozilla/5.0 (Linux; Android 13; SM-S908B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                        webViewClient = WebViewClient()
                        loadUrl(activeStream.url)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = viewModel.playerManager.getPlayer()
                        useController = false
                        resizeMode = resizeOptions[resizeModeIndex % resizeOptions.size].exoResizeMode
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        playerViewRef = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        ModernPlayerLoader(
            uiState = uiState,
            playbackState = playbackState,
            showBackdrop = showPlayerBackdrop
        )

        ModernEmptyStreamsOverlay(
            uiState = uiState,
            onOpenServers = { viewModel.toggleStreamsDrawer() }
        )

        AnimatedVisibility(
            visible = uiState.showControls,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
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
                val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = (statusBarInset + 8.dp).coerceAtLeast(16.dp))
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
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
                                contentDescription = "Back",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            val titleText = uiState.mediaTitle.ifBlank { "Playing Video" }

                            Text(
                                text = titleText,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(3.dp))

                            val languagesText = formatPlayerLanguagesSummary(
                                tracks = uiState.availableAudioTracks,
                                streamAudioLangs = uiState.currentStream?.audioLangs
                            )

                            val yearText = uiState.releaseYear?.takeIf { it.isNotBlank() }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!yearText.isNullOrBlank()) {
                                    Text(
                                        text = if (languagesText.isNotBlank()) "$yearText · " else yearText,
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Normal
                                    )
                                }
                                if (languagesText.isNotBlank()) {
                                    Text(
                                        text = languagesText,
                                        color = playerAccent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (castState.isCasting) playerAccent else Color.Black.copy(alpha = 0.65f))
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (castState.isCasting) playerAccent else Color.White.copy(alpha = 0.22f)
                                    ),
                                    CircleShape
                                )
                                .clickable {
                                    viewModel.openCastPicker()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (castState.isCasting) Icons.Default.CastConnected else Icons.Default.Cast,
                                contentDescription = "Chromecast",
                                tint = if (castState.isCasting) playerAccent.contrastInk else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        val isEpisodicMedia = uiState.mediaType == MediaType.SERIES ||
                            uiState.mediaType == MediaType.ANIME ||
                            uiState.mediaType == MediaType.DRAMA
                        if (isEpisodicMedia) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)), CircleShape)
                                    .clickable {
                                        viewModel.toggleEpisodesDrawer()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FormatListBulleted,
                                    contentDescription = "Episodes",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (uiState.mediaType != MediaType.TV_CHANNEL && !uiState.mediaId.startsWith("tv:", ignoreCase = true)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)), CircleShape)
                                    .clickable {
                                        viewModel.openExternalPlayer(context)
                                    },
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
                    }
                }

                val effectiveIsBuffering = if (castState.isCasting) castState.remoteIsBuffering else playbackState.isBuffering
                val effectiveIsPlaying = if (castState.isCasting) castState.remoteIsPlaying else playbackState.isPlaying

                if (castState.isCasting) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 60.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .border(BorderStroke(1.dp, playerAccent.copy(alpha = 0.45f)), RoundedCornerShape(50))
                            .clickable { viewModel.openCastPicker() }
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
                            text = "Casting to ${castState.connectedDeviceName ?: "TV"}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (!effectiveIsBuffering) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f))
                            .clickable {
                                viewModel.togglePlayPauseUnified()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (effectiveIsPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (effectiveIsPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                }

                val configuration = LocalConfiguration.current
                val isPortraitOrCompact = configuration.orientation == Configuration.ORIENTATION_PORTRAIT ||
                    configuration.screenWidthDp < 600
                val bottomControlsScrollState = rememberScrollState()
                val shouldAutoScrollControls = isPortraitOrCompact ||
                    uiState.selectedServer == StreamingServer.MICROTV ||
                    uiState.selectedServer == StreamingServer.GOODSHORT ||
                    uiState.mediaId.startsWith("microtv:", ignoreCase = true) ||
                    uiState.mediaId.startsWith("goodshort:", ignoreCase = true)
                var hasAutoScrolledMicroTv by remember(uiState.mediaId, uiState.seasonNumber, uiState.episodeNumber, isPortraitOrCompact) {
                    mutableStateOf(false)
                }
                LaunchedEffect(shouldAutoScrollControls, isPortraitOrCompact, bottomControlsScrollState.maxValue) {
                    if (shouldAutoScrollControls && isPortraitOrCompact && !hasAutoScrolledMicroTv && bottomControlsScrollState.maxValue > 0) {
                        hasAutoScrolledMicroTv = true
                        bottomControlsScrollState.animateScrollTo(bottomControlsScrollState.maxValue)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (isPortraitOrCompact) navBarInset.coerceAtLeast(8.dp) else (navBarInset + 6.dp).coerceAtLeast(10.dp))
                        .padding(horizontal = if (isPortraitOrCompact) 14.dp else 24.dp)
                ) {
                    val durationMs = (if (castState.isCasting) castState.remoteDurationMs else playbackState.durationMs).coerceAtLeast(0L)
                    val currentPosMs = if (isDraggingSlider) {
                        (sliderPosition * durationMs).toLong()
                    } else {
                        (if (castState.isCasting) castState.remotePositionMs else playbackState.currentPositionMs).coerceAtLeast(0L)
                    }

                    val progressFraction = if (durationMs > 0L) {
                        (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }

                    val hasHours = durationMs >= 3600_000L

                    SeekPreviewView(
                        previewFrame = previewFrame,
                        progressFraction = progressFraction,
                        durationMs = durationMs
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatModernTime(currentPosMs, showHours = hasHours),
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )

                        val isSeekEnabled = castState.isCasting || playbackState.isSeekable
                        val activeTrackTone = if (playbackState.isSeekable || castState.isCasting) playerAccent else Color.Gray
                        val bufferedFraction = if (!castState.isCasting && durationMs > 0L) {
                            (playbackState.bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        BufferedSeekBar(
                            value = if (isDraggingSlider) sliderPosition else progressFraction,
                            bufferedFraction = bufferedFraction,
                            showBuffered = !castState.isCasting && durationMs > 0L,
                            onValueChange = { newFrac ->
                                isDraggingSlider = true
                                sliderPosition = newFrac
                                val targetMs = (newFrac * durationMs).toLong()
                                viewModel.requestSeekPreview(targetMs)
                            },
                            onValueChangeFinished = {
                                isDraggingSlider = false
                                viewModel.clearSeekPreview(immediate = false)
                                if (castState.isCasting || playbackState.isSeekable) {
                                    val targetMs = (sliderPosition * durationMs).toLong()
                                    viewModel.seekToUnified(targetMs)
                                }
                            },
                            enabled = isSeekEnabled,
                            activeColor = activeTrackTone,
                            bufferedColor = Color.White.copy(alpha = 0.38f),
                            inactiveColor = Color(0xFF374151),
                            thumbColor = activeTrackTone,
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp)
                                .padding(horizontal = 10.dp)
                        )

                        Text(
                            text = formatModernTime(durationMs, showHours = hasHours),
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(modifier = Modifier.height(if (isPortraitOrCompact) 0.dp else 2.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isPortraitOrCompact) {
                                    Modifier.horizontalScroll(bottomControlsScrollState)
                                } else {
                                    Modifier
                                }
                            ),
                        horizontalArrangement = if (isPortraitOrCompact) {
                            Arrangement.spacedBy(10.dp)
                        } else {
                            Arrangement.SpaceBetween
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isPortraitOrCompact) 6.dp else 8.dp)
                        ) {
                            IconButton(
                                onClick = { viewModel.togglePlayPauseUnified() },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (effectiveIsPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    isMuted = viewModel.playerManager.toggleMute()
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                    contentDescription = "Volume",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            val isLiveTvStream = uiState.mediaType == MediaType.TV_CHANNEL || uiState.mediaId.startsWith("tv:", ignoreCase = true)
                            val providerName = if (isLiveTvStream) {
                                "Live TV"
                            } else if (uiState.currentStream?.mirrorName.equals("Anikoto", ignoreCase = true)) {
                                "Anikoto"
                            } else if (uiState.currentStream?.mirrorName.equals("Xanime", ignoreCase = true)) {
                                "Xanime"
                            } else {
                                uiState.serverDisplayName?.takeIf { it.isNotBlank() }
                                    ?: uiState.currentStream?.provider?.let { p ->
                                        StreamingServer.entries.firstOrNull { it.id.equals(p, ignoreCase = true) }?.displayName
                                            ?: p.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                                    }
                                    ?: uiState.selectedServer.displayName
                            }

                            PlayerProviderBadge(
                                providerName = providerName,
                                onClick = { if (!isLiveTvStream) viewModel.toggleStreamsDrawer() },
                                modifier = Modifier.padding(start = 2.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val isLiveTvBar = uiState.mediaType == MediaType.TV_CHANNEL || uiState.mediaId.startsWith("tv:", ignoreCase = true)
                            if (!isLiveTvBar) {
                                IconButton(
                                    onClick = { viewModel.downloadCurrentPlayingStream(context) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FileDownload,
                                        contentDescription = "Download",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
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
                                onClick = {
                                    resizeModeIndex = (resizeModeIndex + 1) % resizeOptions.size
                                    resizeHudTrigger++
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                PlayerResizeModeIcon(
                                    option = resizeOptions[resizeModeIndex % resizeOptions.size],
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            val speedText = if (playbackState.playbackSpeed == 1.0f) {
                                "1x"
                            } else {
                                "${playbackState.playbackSpeed}x"
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { isSpeedDialogOpen = true }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = speedText,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            if (!isLiveTvBar) {
                                val audioLangCode = formatAudioBadgeCode(
                                    selectedTrack = uiState.selectedAudioTrack,
                                    availableTracks = uiState.availableAudioTracks,
                                    streamAudioLangs = uiState.currentStream?.audioLangs
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { viewModel.toggleAudioTracksModal() }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "Audio Track",
                                        tint = playerAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = audioLangCode,
                                        color = playerAccent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                val isSubActive = uiState.isSubtitlesEnabled && uiState.selectedSubtitleTrack != null
                                val subLangCode = if (!isSubActive) {
                                    "OFF"
                                } else {
                                    uiState.selectedSubtitleTrack?.language?.uppercase()?.take(3)
                                        ?: uiState.selectedSubtitleTrack?.displayName?.take(3)?.uppercase()
                                        ?: "ENG"
                                }
                                val subColor = if (isSubActive) playerAccent else Color.White

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { viewModel.toggleSubtitlesModal() }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ClosedCaption,
                                        contentDescription = "Subtitles",
                                        tint = subColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = subLangCode,
                                        color = subColor,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSubActive) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            val qualityText = uiState.currentStream?.quality?.let { q ->
                                if (q.isNotBlank()) "Auto · $q" else "Auto · 1080p"
                            } ?: "Auto · 1080p"

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { viewModel.toggleStreamsDrawer() }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandLess,
                                    contentDescription = "Quality",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = qualityText,
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            IconButton(
                                onClick = { isPlayerSettingsOpen = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Player Settings",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        val currentSeg = uiState.currentSkipSegment
        AnimatedVisibility(
            visible = currentSeg != null &&
                !uiState.isStreamsDrawerOpen &&
                !uiState.isAudioTracksModalOpen &&
                !uiState.isSubtitlesModalOpen &&
                !isSpeedDialogOpen &&
                !isPlayerSettingsOpen,
            enter = fadeIn(tween(200)) + slideInHorizontally(tween(200)) { it / 2 },
            exit = fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 24.dp,
                    bottom = if (uiState.showControls) 88.dp else 28.dp
                )
        ) {
            if (currentSeg != null) {
                PlayerSkipButton(
                    segment = currentSeg,
                    hasNextEpisode = uiState.hasNextEpisode,
                    onSkip = { viewModel.skipCurrentSegment() },
                    onDismiss = { viewModel.dismissCurrentSkipSegment() }
                )
            }
        }

        AnimatedVisibility(
            visible = uiState.autoSkipNotice != null,
            enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { -it },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 14.dp).coerceAtLeast(20.dp))
        ) {
            val notice = uiState.autoSkipNotice
            if (notice != null) {
                PlayerAutoSkipNoticePill(
                    message = notice,
                    onDismiss = { viewModel.dismissAutoSkipNotice() }
                )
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
            visible = resizeHudVisible,
            option = resizeOptions[resizeModeIndex % resizeOptions.size]
        )

        DrawersAndDialogs(
            viewModel = viewModel,
            isSpeedDialogOpen = isSpeedDialogOpen,
            onDismissSpeedDialog = { isSpeedDialogOpen = false },
            isPlayerSettingsOpen = isPlayerSettingsOpen,
            onDismissPlayerSettings = { isPlayerSettingsOpen = false }
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
fun SeriesPlayerScreen(
    viewModel: PlayerViewModel,
    onBack: () -> Unit,
    onEnterPip: () -> Unit = {},
    onToggleFullscreen: () -> Unit = {},
    onShare: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val playerAccent = LocalPlayerAccent.current
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val playbackState by viewModel.playerManager.playbackState.collectAsState()
    val castState by viewModel.castState.collectAsState()
    val previewFrame by viewModel.thumbnailPreviewManager.previewFrame.collectAsState()

    var showForwardIndicator by remember { mutableStateOf(false) }
    var forwardSeekSeconds by remember { mutableIntStateOf(0) }
    var showRewindIndicator by remember { mutableStateOf(false) }
    var rewindSeekSeconds by remember { mutableIntStateOf(0) }
    var lastForwardTime by remember { mutableStateOf(0L) }
    var lastRewindTime by remember { mutableStateOf(0L) }
    val coroutineScope = rememberCoroutineScope()

    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderPosition by remember { mutableFloatStateOf(0f) }
    var isMuted by remember { mutableStateOf(false) }
    var isSpeedDialogOpen by remember { mutableStateOf(false) }
    var isPlayerSettingsOpen by remember { mutableStateOf(false) }
    var resizeModeIndex by remember { mutableIntStateOf(0) }
    var resizeHudVisible by remember { mutableStateOf(false) }
    var resizeHudTrigger by remember { mutableIntStateOf(0) }
    val resizeOptions = remember { PlayerResizeOption.entries }
    LaunchedEffect(resizeHudTrigger) {
        if (resizeHudTrigger > 0) {
            resizeHudVisible = true
            delay(1200L)
            resizeHudVisible = false
        }
    }

    var playerViewRef by remember { mutableStateOf<PlayerView?>(null) }
    val subFontSizeSp by viewModel.preferencesManager.subtitleFontSizeSp.collectAsState()
    val subTextColor by viewModel.preferencesManager.subtitleTextColor.collectAsState()
    val subEdgeType by viewModel.preferencesManager.subtitleEdgeType.collectAsState()
    val subEdgeColor by viewModel.preferencesManager.subtitleEdgeColor.collectAsState()
    val subBgOpacity by viewModel.preferencesManager.subtitleBackgroundOpacity.collectAsState()
    val subBoldText by viewModel.preferencesManager.subtitleBoldText.collectAsState()
    val showPlayerBackdrop by viewModel.preferencesManager.showPlayerBackdrop.collectAsState()

    LaunchedEffect(playerViewRef, subFontSizeSp, subTextColor, subEdgeType, subEdgeColor, subBgOpacity, subBoldText) {
        applyPlayerSubtitleStyle(
            playerView = playerViewRef,
            fontSizeSp = subFontSizeSp,
            textColorKey = subTextColor,
            edgeTypeKey = subEdgeType,
            edgeColorKey = subEdgeColor,
            bgOpacity = subBgOpacity,
            isBold = subBoldText
        )
    }

    val isInPipMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        (context as? Activity)?.isInPictureInPictureMode == true
    } else {
        false
    }
    val hasOpenOverlay = uiState.isEpisodesDrawerOpen ||
        uiState.isStreamsDrawerOpen ||
        uiState.isAudioTracksModalOpen ||
        uiState.isSubtitlesModalOpen ||
        isSpeedDialogOpen ||
        isPlayerSettingsOpen
    val gestureHolder = rememberPlayerGestureStateHolder(isInPipMode = isInPipMode)

    LaunchedEffect(castState.isCasting, castState.remoteVolume) {
        if (castState.isCasting) {
            gestureHolder.applyRemoteVolumeSync(castState.remoteVolume)
        }
    }

    LaunchedEffect(castState.isCasting) {
        gestureHolder.onVolumeGestureFractionChanged = if (castState.isCasting) {
            { fraction -> viewModel.setCastVolume(fraction) }
        } else {
            null
        }
        gestureHolder.onHardwareVolumeFractionChanged = if (castState.isCasting) {
            { fraction -> viewModel.setCastVolume(fraction) }
        } else {
            null
        }
    }
    val episodesListState = rememberLazyListState()

    val targetEpisodeIndex = remember(
        uiState.currentSeasonEpisodes,
        uiState.seasonNumber,
        uiState.episodeNumber,
        uiState.selectedDrawerSeason
    ) {
        if (uiState.selectedDrawerSeason == uiState.seasonNumber) {
            uiState.currentSeasonEpisodes.indexOfFirst {
                it.seasonNumber == uiState.seasonNumber && it.episodeNumber == uiState.episodeNumber
            }
        } else {
            -1
        }
    }

    LaunchedEffect(
        uiState.isEpisodesDrawerOpen,
        uiState.episodesDrawerTab,
        uiState.selectedDrawerSeason,
        uiState.currentSeasonEpisodes.size,
        targetEpisodeIndex
    ) {
        if (uiState.isEpisodesDrawerOpen && uiState.episodesDrawerTab == "EPISODES" && targetEpisodeIndex >= 0) {
            if (targetEpisodeIndex > 0) {
                delay(120L)
                episodesListState.animateScrollToItem(targetEpisodeIndex)
            } else {
                episodesListState.scrollToItem(0)
            }
        }
    }

    LaunchedEffect(resizeModeIndex, playerViewRef) {
        val option = resizeOptions[resizeModeIndex % resizeOptions.size]
        playerViewRef?.let { pv ->
            pv.resizeMode = option.exoResizeMode
            pv.scaleX = option.scaleFactor
            pv.scaleY = option.scaleFactor
        }
    }

    LaunchedEffect(
        uiState.showControls,
        playbackState.isPlaying,
        uiState.isStreamsDrawerOpen,
        uiState.isAudioTracksModalOpen,
        uiState.isSubtitlesModalOpen,
        uiState.isEpisodesDrawerOpen,
        isSpeedDialogOpen
    ) {
        if (
            uiState.showControls &&
            playbackState.isPlaying &&
            !uiState.isStreamsDrawerOpen &&
            !uiState.isAudioTracksModalOpen &&
            !uiState.isSubtitlesModalOpen &&
            !uiState.isEpisodesDrawerOpen &&
            !isSpeedDialogOpen
        ) {
            delay(4500L)
            viewModel.setControlsVisibility(false)
        }
    }

    val activeStream = uiState.currentStream
    val isEmbedStream = activeStream?.format.equals("EMBED", ignoreCase = true) ||
            activeStream?.url?.contains("playdrive.vip") == true

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .playerSurfaceGestures(
                gestureHolder = gestureHolder,
                enabled = !isEmbedStream && !hasOpenOverlay,
                isInPipMode = isInPipMode,
                onSingleTap = { viewModel.toggleControls() },
                onDoubleTap = { offset, viewportSize ->
                    val width = viewportSize.width
                    val now = System.currentTimeMillis()
                    val step = viewModel.seekStepSeconds
                    if (offset.x > width * 0.55f) {
                        val accumulated = if (now - lastForwardTime < 850L) forwardSeekSeconds + step else step
                        forwardSeekSeconds = accumulated
                        lastForwardTime = now
                        showForwardIndicator = true
                        showRewindIndicator = false
                        viewModel.seekRelativeUnified(step * 1000L)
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
                        viewModel.seekRelativeUnified(-step * 1000L)
                        coroutineScope.launch {
                            delay(750L)
                            if (System.currentTimeMillis() - lastRewindTime >= 700L) {
                                showRewindIndicator = false
                                rewindSeekSeconds = 0
                            }
                        }
                    } else {
                        viewModel.togglePlayPauseUnified()
                    }
                }
            )
    ) {

        if (isEmbedStream && activeStream != null) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.userAgentString = "Mozilla/5.0 (Linux; Android 13; SM-S908B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                        webViewClient = WebViewClient()
                        loadUrl(activeStream.url)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        player = viewModel.playerManager.getPlayer()
                        useController = false
                        resizeMode = resizeOptions[resizeModeIndex % resizeOptions.size].exoResizeMode
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        playerViewRef = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        ModernPlayerLoader(
            uiState = uiState,
            playbackState = playbackState,
            showBackdrop = showPlayerBackdrop
        )

        ModernEmptyStreamsOverlay(
            uiState = uiState,
            onOpenServers = { viewModel.toggleStreamsDrawer() }
        )

        AnimatedVisibility(
            visible = uiState.showControls,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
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
                val statusBarInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                val navBarInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(top = (statusBarInset + 8.dp).coerceAtLeast(16.dp))
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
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
                                contentDescription = "Back",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            val sPadded = String.format(Locale.US, "%02d", uiState.seasonNumber)
                            val ePadded = String.format(Locale.US, "%02d", uiState.episodeNumber)
                            val epTitlePart = if (!uiState.episodeTitle.isNullOrBlank()) " ${uiState.episodeTitle}" else ""
                            val cleanBase = cleanSeriesBaseTitle(uiState.mediaTitle)
                            val titleText = "$cleanBase S$sPadded - EP$ePadded$epTitlePart"

                            Text(
                                text = titleText,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(3.dp))

                            val languagesText = formatPlayerLanguagesSummary(
                                tracks = uiState.availableAudioTracks,
                                streamAudioLangs = uiState.currentStream?.audioLangs
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                val prefix = "S${String.format(Locale.US, "%02d", uiState.seasonNumber)}E${String.format(Locale.US, "%02d", uiState.episodeNumber)}"
                                Text(
                                    text = if (languagesText.isNotBlank()) "$prefix · " else prefix,
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Normal
                                )
                                if (languagesText.isNotBlank()) {
                                    Text(
                                        text = languagesText,
                                        color = playerAccent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (castState.isCasting) playerAccent else Color.Black.copy(alpha = 0.65f))
                                .border(
                                    BorderStroke(
                                        1.dp,
                                        if (castState.isCasting) playerAccent else Color.White.copy(alpha = 0.22f)
                                    ),
                                    CircleShape
                                )
                                .clickable {
                                    viewModel.openCastPicker()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (castState.isCasting) Icons.Default.CastConnected else Icons.Default.Cast,
                                contentDescription = "Chromecast",
                                tint = if (castState.isCasting) playerAccent.contrastInk else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        val isEpisodicMedia = uiState.mediaType == MediaType.SERIES ||
                            uiState.mediaType == MediaType.ANIME ||
                            uiState.mediaType == MediaType.DRAMA
                        if (isEpisodicMedia) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)), CircleShape)
                                    .clickable {
                                        viewModel.toggleEpisodesDrawer()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FormatListBulleted,
                                    contentDescription = "Episodes",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        if (uiState.mediaType != MediaType.TV_CHANNEL && !uiState.mediaId.startsWith("tv:", ignoreCase = true)) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)), CircleShape)
                                    .clickable {
                                        viewModel.openExternalPlayer(context)
                                    },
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
                    }
                }

                val effectiveIsBuffering = if (castState.isCasting) castState.remoteIsBuffering else playbackState.isBuffering
                val effectiveIsPlaying = if (castState.isCasting) castState.remoteIsPlaying else playbackState.isPlaying

                if (castState.isCasting) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 60.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.Black.copy(alpha = 0.7f))
                            .border(BorderStroke(1.dp, playerAccent.copy(alpha = 0.45f)), RoundedCornerShape(50))
                            .clickable { viewModel.openCastPicker() }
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
                            text = "Casting to ${castState.connectedDeviceName ?: "TV"}",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (!effectiveIsBuffering) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f))
                            .clickable {
                                viewModel.togglePlayPauseUnified()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (effectiveIsPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = if (effectiveIsPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(52.dp)
                        )
                    }
                }

                val configuration = LocalConfiguration.current
                val isPortraitOrCompact = configuration.orientation == Configuration.ORIENTATION_PORTRAIT ||
                    configuration.screenWidthDp < 600
                val bottomControlsScrollState = rememberScrollState()
                val shouldAutoScrollControls = isPortraitOrCompact ||
                    uiState.selectedServer == StreamingServer.MICROTV ||
                    uiState.selectedServer == StreamingServer.GOODSHORT ||
                    uiState.mediaId.startsWith("microtv:", ignoreCase = true) ||
                    uiState.mediaId.startsWith("goodshort:", ignoreCase = true)
                var hasAutoScrolledMicroTv by remember(uiState.mediaId, uiState.seasonNumber, uiState.episodeNumber, isPortraitOrCompact) {
                    mutableStateOf(false)
                }
                LaunchedEffect(shouldAutoScrollControls, isPortraitOrCompact, bottomControlsScrollState.maxValue) {
                    if (shouldAutoScrollControls && isPortraitOrCompact && !hasAutoScrolledMicroTv && bottomControlsScrollState.maxValue > 0) {
                        hasAutoScrolledMicroTv = true
                        bottomControlsScrollState.animateScrollTo(bottomControlsScrollState.maxValue)
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(bottom = if (isPortraitOrCompact) navBarInset.coerceAtLeast(8.dp) else (navBarInset + 6.dp).coerceAtLeast(10.dp))
                        .padding(horizontal = if (isPortraitOrCompact) 14.dp else 24.dp)
                ) {
                    val durationMs = (if (castState.isCasting) castState.remoteDurationMs else playbackState.durationMs).coerceAtLeast(0L)
                    val currentPosMs = if (isDraggingSlider) {
                        (sliderPosition * durationMs).toLong()
                    } else {
                        (if (castState.isCasting) castState.remotePositionMs else playbackState.currentPositionMs).coerceAtLeast(0L)
                    }

                    val progressFraction = if (durationMs > 0L) {
                        (currentPosMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    } else {
                        0f
                    }

                    val hasHours = durationMs >= 3600_000L

                    val isNearEnd = durationMs > 0L && (
                        (durationMs - currentPosMs) <= 80_000L ||
                        (durationMs > 60_000L && currentPosMs >= (durationMs * 0.95f).toLong())
                    )
                    val isCreditsActive = uiState.currentSkipSegment?.type == MediaSegmentType.CREDITS
                    val showNextEpisodeButton = uiState.hasNextEpisode &&
                        (isNearEnd || isCreditsActive)

                    if (uiState.hasPreviousEpisode || showNextEpisodeButton) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (uiState.hasPreviousEpisode) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(amoledSurface(Color(0xD9121217)))
                                        .border(
                                            BorderStroke(1.dp, Color(0xFF1F1F27)),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            viewModel.playPreviousEpisode()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipPrevious,
                                            contentDescription = "Previous Episode",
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

                            AnimatedVisibility(
                                visible = showNextEpisodeButton,
                                enter = fadeIn(tween(300)) + slideInHorizontally(tween(300)) { it / 2 },
                                exit = fadeOut(tween(200)) + slideOutHorizontally(tween(200)) { it / 2 }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(amoledSurface(Color(0xD9121217)))
                                        .border(
                                            BorderStroke(1.dp, Color(0xFF1F1F27)),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable {
                                            viewModel.playNextEpisode()
                                        }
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
                                            contentDescription = "Next Episode",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SeekPreviewView(
                        previewFrame = previewFrame,
                        progressFraction = progressFraction,
                        durationMs = durationMs
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formatModernTime(currentPosMs, showHours = hasHours),
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )

                        val isSeekEnabled = castState.isCasting || playbackState.isSeekable
                        val activeTrackTone = if (playbackState.isSeekable || castState.isCasting) playerAccent else Color.Gray
                        val bufferedFraction = if (!castState.isCasting && durationMs > 0L) {
                            (playbackState.bufferedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }
                        BufferedSeekBar(
                            value = if (isDraggingSlider) sliderPosition else progressFraction,
                            bufferedFraction = bufferedFraction,
                            showBuffered = !castState.isCasting && durationMs > 0L,
                            onValueChange = { newFrac ->
                                isDraggingSlider = true
                                sliderPosition = newFrac
                                val targetMs = (newFrac * durationMs).toLong()
                                viewModel.requestSeekPreview(targetMs)
                            },
                            onValueChangeFinished = {
                                isDraggingSlider = false
                                viewModel.clearSeekPreview(immediate = false)
                                if (castState.isCasting || playbackState.isSeekable) {
                                    val targetMs = (sliderPosition * durationMs).toLong()
                                    viewModel.seekToUnified(targetMs)
                                }
                            },
                            enabled = isSeekEnabled,
                            activeColor = activeTrackTone,
                            bufferedColor = Color.White.copy(alpha = 0.38f),
                            inactiveColor = Color(0xFF374151),
                            thumbColor = activeTrackTone,
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp)
                                .padding(horizontal = 10.dp)
                        )

                        Text(
                            text = formatModernTime(durationMs, showHours = hasHours),
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Spacer(modifier = Modifier.height(if (isPortraitOrCompact) 0.dp else 2.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (isPortraitOrCompact) {
                                    Modifier.horizontalScroll(bottomControlsScrollState)
                                } else {
                                    Modifier
                                }
                            ),
                        horizontalArrangement = if (isPortraitOrCompact) {
                            Arrangement.spacedBy(10.dp)
                        } else {
                            Arrangement.SpaceBetween
                        },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isPortraitOrCompact) 6.dp else 8.dp)
                        ) {
                            IconButton(
                                onClick = { viewModel.togglePlayPauseUnified() },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (effectiveIsPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = "Play/Pause",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            IconButton(
                                onClick = {
                                    isMuted = viewModel.playerManager.toggleMute()
                                },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                    contentDescription = "Volume",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            val isLiveTvStream = uiState.mediaType == MediaType.TV_CHANNEL || uiState.mediaId.startsWith("tv:", ignoreCase = true)
                            val providerName = if (isLiveTvStream) {
                                "Live TV"
                            } else if (uiState.currentStream?.mirrorName.equals("Anikoto", ignoreCase = true)) {
                                "Anikoto"
                            } else if (uiState.currentStream?.mirrorName.equals("Xanime", ignoreCase = true)) {
                                "Xanime"
                            } else {
                                uiState.serverDisplayName?.takeIf { it.isNotBlank() }
                                    ?: uiState.currentStream?.provider?.let { p ->
                                        StreamingServer.entries.firstOrNull { it.id.equals(p, ignoreCase = true) }?.displayName
                                            ?: p.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                                    }
                                    ?: uiState.selectedServer.displayName
                            }

                            PlayerProviderBadge(
                                providerName = providerName,
                                onClick = { if (!isLiveTvStream) viewModel.toggleStreamsDrawer() },
                                modifier = Modifier.padding(start = 2.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val isLiveTvBar = uiState.mediaType == MediaType.TV_CHANNEL || uiState.mediaId.startsWith("tv:", ignoreCase = true)
                            if (!isLiveTvBar) {
                                IconButton(
                                    onClick = { viewModel.downloadCurrentPlayingStream(context) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FileDownload,
                                        contentDescription = "Download",
                                        tint = Color.White,
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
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
                                onClick = {
                                    resizeModeIndex = (resizeModeIndex + 1) % resizeOptions.size
                                    resizeHudTrigger++
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                PlayerResizeModeIcon(
                                    option = resizeOptions[resizeModeIndex % resizeOptions.size],
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            val speedText = if (playbackState.playbackSpeed == 1.0f) {
                                "1x"
                            } else {
                                "${playbackState.playbackSpeed}x"
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { isSpeedDialogOpen = true }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = speedText,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            if (!isLiveTvBar) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { viewModel.toggleEpisodesDrawer() }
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
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            if (!isLiveTvBar) {
                                val audioLangCode = formatAudioBadgeCode(
                                    selectedTrack = uiState.selectedAudioTrack,
                                    availableTracks = uiState.availableAudioTracks,
                                    streamAudioLangs = uiState.currentStream?.audioLangs
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { viewModel.toggleAudioTracksModal() }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "Audio Track",
                                        tint = playerAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = audioLangCode,
                                        color = playerAccent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                val isSubActive = uiState.isSubtitlesEnabled && uiState.selectedSubtitleTrack != null
                                val subLangCode = if (!isSubActive) {
                                    "OFF"
                                } else {
                                    uiState.selectedSubtitleTrack?.language?.uppercase()?.take(3)
                                        ?: uiState.selectedSubtitleTrack?.displayName?.take(3)?.uppercase()
                                        ?: "ENG"
                                }
                                val subColor = if (isSubActive) playerAccent else Color.White

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { viewModel.toggleSubtitlesModal() }
                                        .padding(horizontal = 6.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ClosedCaption,
                                        contentDescription = "Subtitles",
                                        tint = subColor,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = subLangCode,
                                        color = subColor,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSubActive) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            val qualityText = uiState.currentStream?.quality?.let { q ->
                                if (q.isNotBlank()) "Auto · $q" else "Auto · 720p"
                            } ?: "Auto · 720p"

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { viewModel.toggleStreamsDrawer() }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ExpandLess,
                                    contentDescription = "Quality",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = qualityText,
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            IconButton(
                                onClick = { isPlayerSettingsOpen = true },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = "Player Settings",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        val currentSeg = uiState.currentSkipSegment
        AnimatedVisibility(
            visible = currentSeg != null &&
                !uiState.isEpisodesDrawerOpen &&
                !uiState.isStreamsDrawerOpen &&
                !uiState.isAudioTracksModalOpen &&
                !uiState.isSubtitlesModalOpen &&
                !isSpeedDialogOpen &&
                !isPlayerSettingsOpen,
            enter = fadeIn(tween(200)) + slideInHorizontally(tween(200)) { it / 2 },
            exit = fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(
                    end = 24.dp,
                    bottom = if (uiState.showControls) 88.dp else 28.dp
                )
        ) {
            if (currentSeg != null) {
                PlayerSkipButton(
                    segment = currentSeg,
                    hasNextEpisode = uiState.hasNextEpisode,
                    onSkip = { viewModel.skipCurrentSegment() },
                    onDismiss = { viewModel.dismissCurrentSkipSegment() }
                )
            }
        }

        AnimatedVisibility(
            visible = uiState.autoSkipNotice != null,
            enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { -it },
            exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 14.dp).coerceAtLeast(20.dp))
        ) {
            val notice = uiState.autoSkipNotice
            if (notice != null) {
                PlayerAutoSkipNoticePill(
                    message = notice,
                    onDismiss = { viewModel.dismissAutoSkipNotice() }
                )
            }
        }

        if (uiState.isEpisodesDrawerOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .clickable { viewModel.toggleEpisodesDrawer() }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(380.dp)
                        .align(Alignment.CenterEnd)
                        .background(darkDrawerBg)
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
                                val isEpisodesTab = uiState.episodesDrawerTab == "EPISODES"
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        viewModel.setEpisodesDrawerTab("EPISODES")
                                    }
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

                                val isSeasonsTab = uiState.episodesDrawerTab == "SEASONS"
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.clickable {
                                        viewModel.setEpisodesDrawerTab("SEASONS")
                                    }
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

                            IconButton(
                                onClick = { viewModel.toggleEpisodesDrawer() },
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

                        if (uiState.episodesDrawerTab == "EPISODES") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val seasonsToDisplay = if (uiState.seasonsList.isNotEmpty()) {
                                    uiState.seasonsList
                                } else {
                                    listOf(
                                        Season(1, "Season 1", 8),
                                        Season(2, "Season 2", 8),
                                        Season(3, "Season 3", 6)
                                    )
                                }

                                seasonsToDisplay.forEach { s ->
                                    val isSelected = s.seasonNumber == uiState.selectedDrawerSeason
                                    val pillText = "S${String.format(Locale.US, "%02d", s.seasonNumber)}"
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (isSelected) Color.White else Color(0xFF1F1F27))
                                            .clickable {
                                                viewModel.selectDrawerSeason(s.seasonNumber)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 7.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = pillText,
                                            color = if (isSelected) Color.Black else Color(0xFF9CA3AF),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val curSeason = uiState.seasonsList.firstOrNull { it.seasonNumber == uiState.selectedDrawerSeason }
                                ?: Season(uiState.selectedDrawerSeason, "Season ${uiState.selectedDrawerSeason}", uiState.currentSeasonEpisodes.size.coerceAtLeast(8))
                            val seasonYear = uiState.releaseYear ?: "2022"
                            val seasonMetaText = "S${String.format(Locale.US, "%02d", curSeason.seasonNumber)} - ${curSeason.name} · ${curSeason.episodeCount} eps · $seasonYear"
                            var isEpisodesGridView by rememberSaveable(uiState.mediaId) { mutableStateOf(false) }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = seasonMetaText,
                                    color = Color(0xFF9CA3AF),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { isEpisodesGridView = !isEpisodesGridView },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isEpisodesGridView) Icons.Default.ViewList else Icons.Default.GridView,
                                        contentDescription = if (isEpisodesGridView) "List view" else "Grid view",
                                        tint = if (isEpisodesGridView) playerAccent else Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (isEpisodesGridView) {
                                val isPortraitOrCompact = LocalConfiguration.current.orientation == Configuration.ORIENTATION_PORTRAIT
                                val gridColumns = if (isPortraitOrCompact) 5 else 7
                                val chunked = remember(uiState.currentSeasonEpisodes, gridColumns) {
                                    uiState.currentSeasonEpisodes.chunked(gridColumns)
                                }
                                LazyColumn(
                                    state = episodesListState,
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(chunked, key = { row -> row.joinToString("_") { "${it.seasonNumber}_${it.episodeNumber}" } }) { row ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            row.forEach { ep ->
                                                val isCurrentEp = ep.seasonNumber == uiState.seasonNumber && ep.episodeNumber == uiState.episodeNumber
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(44.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(
                                                            if (isCurrentEp) playerAccent
                                                            else amoledSurface(Color(0xFF16161D))
                                                        )
                                                        .border(
                                                            BorderStroke(
                                                                1.dp,
                                                                if (isCurrentEp) playerAccent
                                                                else Color.White.copy(alpha = 0.08f)
                                                            ),
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                        .clickable {
                                                            viewModel.playEpisode(ep.seasonNumber, ep.episodeNumber)
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = ep.episodeNumber.toString(),
                                                        color = if (isCurrentEp) playerAccent.contrastInk else Color.White,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            repeat(gridColumns - row.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    state = episodesListState,
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    items(uiState.currentSeasonEpisodes) { ep ->
                                        val isCurrentEp = ep.seasonNumber == uiState.seasonNumber && ep.episodeNumber == uiState.episodeNumber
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
                                                    viewModel.playEpisode(ep.seasonNumber, ep.episodeNumber)
                                                }
                                                .padding(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(108.dp)
                                                    .height(62.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(amoledSurface(Color(0xFF181820)))
                                            ) {
                                                val thumbCandidate = ep.stillUrl?.takeIf { it.isNotBlank() }
                                                    ?: uiState.backdropUrl?.takeIf { it.isNotBlank() }
                                                    ?: uiState.posterUrl?.takeIf { it.isNotBlank() }
                                                if (!thumbCandidate.isNullOrBlank()) {
                                                    val episodeThumbUrl = remember(thumbCandidate) {
                                                        thumbCandidate.replace(
                                                            Regex("""/t/p/(?:w\d+|original)/"""),
                                                            "/t/p/w300/"
                                                        )
                                                    }
                                                    AsyncImage(
                                                        model = episodeThumbUrl,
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

                                                val durationText = "${ep.durationMinutes ?: 68}m"
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .padding(4.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(Color.Black.copy(alpha = 0.75f))
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = durationText,
                                                        color = Color.White,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(10.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                val epNumPadded = String.format(Locale.US, "%02d", ep.episodeNumber)
                                                Text(
                                                    text = "$epNumPadded ${ep.title}",
                                                    color = Color.White,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.height(3.dp))
                                                Text(
                                                    text = ep.overview ?: "No overview available for this episode.",
                                                    color = Color(0xFF9CA3AF),
                                                    fontSize = 11.sp,
                                                    lineHeight = 14.sp,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            val seasonsToDisplay = if (uiState.seasonsList.isNotEmpty()) {
                                uiState.seasonsList
                            } else {
                                listOf(
                                    Season(1, "Season 1", 8),
                                    Season(2, "Season 2", 8),
                                    Season(3, "Season 3", 6)
                                )
                            }

                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(seasonsToDisplay) { s ->
                                    val isSelected = s.seasonNumber == uiState.selectedDrawerSeason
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
                                                viewModel.selectDrawerSeason(s.seasonNumber)
                                            }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(68.dp)
                                                .height(96.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFF1F1F27))
                                        ) {
                                            if (!s.posterUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = s.posterUrl,
                                                    contentDescription = s.name,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else if (!uiState.posterUrl.isNullOrBlank()) {
                                                AsyncImage(
                                                    model = uiState.posterUrl,
                                                    contentDescription = s.name,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(Color(0xFF1F1F27)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = "S${s.seasonNumber}",
                                                        color = Color.White.copy(alpha = 0.6f),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 18.sp
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            val sPadded = String.format(Locale.US, "%02d", s.seasonNumber)
                                            Text(
                                                text = "S$sPadded - ${s.name}",
                                                color = Color.White,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            val seasonDesc = when (s.seasonNumber) {
                                                1 -> "Beginning in a time of relative peace, the series follows an ensemble cast of characters."
                                                2 -> "Dark forces begin to gather and characters must confront the rising threats to their realm."
                                                else -> "The saga continues with epic confrontations and deep-rooted destinies."
                                            }
                                            Text(
                                                text = seasonDesc,
                                                color = Color(0xFF9CA3AF),
                                                fontSize = 11.sp,
                                                lineHeight = 14.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Text(
                                                text = "${s.episodeCount} episodes · ${uiState.releaseYear ?: "2022"}",
                                                color = Color(0xFF9CA3AF),
                                                fontSize = 11.sp,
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

        DoubleTapSeekOverlay(
            showForward = showForwardIndicator,
            forwardSeconds = forwardSeekSeconds,
            showRewind = showRewindIndicator,
            rewindSeconds = rewindSeekSeconds
        )

        GestureFeedbackOverlay(state = gestureHolder.uiState)

        ResizeModeFeedbackOverlay(
            visible = resizeHudVisible,
            option = resizeOptions[resizeModeIndex % resizeOptions.size]
        )

        DrawersAndDialogs(
            viewModel = viewModel,
            isSpeedDialogOpen = isSpeedDialogOpen,
            onDismissSpeedDialog = { isSpeedDialogOpen = false },
            isPlayerSettingsOpen = isPlayerSettingsOpen,
            onDismissPlayerSettings = { isPlayerSettingsOpen = false }
        )
    }
}

@Composable
private fun DrawersAndDialogs(
    viewModel: PlayerViewModel,
    isSpeedDialogOpen: Boolean,
    onDismissSpeedDialog: () -> Unit,
    isPlayerSettingsOpen: Boolean,
    onDismissPlayerSettings: () -> Unit
) {
    val playerAccent = LocalPlayerAccent.current
    val uiState by viewModel.uiState.collectAsState()
    val playbackState by viewModel.playerManager.playbackState.collectAsState()
    val castState by viewModel.castState.collectAsState()
    val previewFrame by viewModel.thumbnailPreviewManager.previewFrame.collectAsState()

    val isCastPickerOpen by viewModel.isCastPickerOpen.collectAsState()
    if (isCastPickerOpen) {
        CastDevicePickerDialog(
            castState = castState,
            accent = playerAccent,
            onSelectDevice = { routeId -> viewModel.selectCastDevice(routeId) },
            onDisconnect = { viewModel.disconnectCast() },
            onVolumeChange = { vol -> viewModel.setCastVolume(vol) },
            onDismiss = { viewModel.closeCastPicker() }
        )
    }

    if (isPlayerSettingsOpen) {
        ModernPlayerSettingsModal(
            viewModel = viewModel,
            onDismiss = onDismissPlayerSettings
        )
    }

    val audioDrawerContext = LocalContext.current
    val reduceMotion = remember(audioDrawerContext) {
        try {
            Settings.Global.getFloat(
                audioDrawerContext.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
    val drawerEaseOut = remember { CubicBezierEasing(0.32f, 0.72f, 0f, 1f) }
    val uiEaseOut = remember { CubicBezierEasing(0.23f, 1f, 0.32f, 1f) }

    AnimatedVisibility(
        visible = uiState.isAudioTracksModalOpen,
        enter = fadeIn(tween(if (reduceMotion) 100 else 220, easing = uiEaseOut)),
        exit = fadeOut(tween(if (reduceMotion) 100 else 180, easing = uiEaseOut))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.toggleAudioTracksModal() }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .animateEnterExit(
                        enter = if (reduceMotion) {
                            fadeIn(tween(120))
                        } else {
                            slideInHorizontally(
                                animationSpec = tween(280, easing = drawerEaseOut),
                                initialOffsetX = { it }
                            ) + fadeIn(tween(200, easing = uiEaseOut))
                        },
                        exit = if (reduceMotion) {
                            fadeOut(tween(100))
                        } else {
                            slideOutHorizontally(
                                animationSpec = tween(220, easing = drawerEaseOut),
                                targetOffsetX = { it }
                            ) + fadeOut(tween(160, easing = uiEaseOut))
                        }
                    )
            ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(340.dp)
                            .background(darkDrawerBg)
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
                                Text(
                                    text = appText(R.string.action_audio),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                )
                                IconButton(
                                    onClick = { viewModel.toggleAudioTracksModal() },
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

                            val boostInteraction = remember { MutableInteractionSource() }
                            val isBoostPressed by boostInteraction.collectIsPressedAsState()
                            val boostScale by animateFloatAsState(
                                targetValue = if (!reduceMotion && isBoostPressed) 0.97f else 1f,
                                animationSpec = tween(120, easing = uiEaseOut),
                                label = "boostScale"
                            )
                            val boostContainerBg by animateColorAsState(
                                targetValue = if (uiState.dialogueBoostEnabled) playerAccent.copy(alpha = 0.10f) else amoledSurface(Color(0xFF16161D)),
                                animationSpec = tween(180, easing = uiEaseOut),
                                label = "boostContainerBg"
                            )
                            val boostBorderColor by animateColorAsState(
                                targetValue = if (uiState.dialogueBoostEnabled) playerAccent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.06f),
                                animationSpec = tween(180, easing = uiEaseOut),
                                label = "boostBorderColor"
                            )
                            val boostPillBg by animateColorAsState(
                                targetValue = if (uiState.dialogueBoostEnabled) playerAccent else Color(0xFF1F1F27),
                                animationSpec = tween(180, easing = uiEaseOut),
                                label = "boostPillBg"
                            )
                            val boostPillText by animateColorAsState(
                                targetValue = if (uiState.dialogueBoostEnabled) Color.Black else Color(0xFF9CA3AF),
                                animationSpec = tween(180, easing = uiEaseOut),
                                label = "boostPillText"
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = boostScale
                                        scaleY = boostScale
                                    }
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(boostContainerBg)
                                    .border(BorderStroke(1.dp, boostBorderColor), RoundedCornerShape(8.dp))
                                    .clickable(
                                        interactionSource = boostInteraction,
                                        indication = null
                                    ) { viewModel.toggleDialogueBoost() }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Dialogue Boost",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(boostPillBg)
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    AnimatedContent(
                                        targetState = uiState.dialogueBoostEnabled,
                                        transitionSpec = {
                                            fadeIn(tween(140, easing = uiEaseOut)) togetherWith
                                                fadeOut(tween(100, easing = uiEaseOut))
                                        },
                                        label = "boostLabel"
                                    ) { enabled ->
                                        Text(
                                            text = if (enabled) "ON" else "OFF",
                                            color = boostPillText,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(18.dp))

                            Text(
                                text = "AUDIO TRACKS & LANGUAGES",
                                color = Color(0xFF9CA3AF),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            val displayAudioTracks = uiState.availableAudioTracks
                            val currentStreamLang = uiState.currentStream?.audioLangs
                            val alternateAudioStreams = uiState.availableStreams
                                .filter { !it.audioLangs.isNullOrBlank() && it.audioLangs != currentStreamLang }
                                .distinctBy { it.audioLangs }

                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (displayAudioTracks.isNotEmpty()) {
                                    items(displayAudioTracks, key = { it.id }) { track ->
                                        val isSelected = if (uiState.availableAudioTracks.isNotEmpty()) {
                                            track.id == uiState.selectedAudioTrack?.id
                                        } else {
                                            track.isSelected
                                        }

                                        val trackInteraction = remember { MutableInteractionSource() }
                                        val isTrackPressed by trackInteraction.collectIsPressedAsState()
                                        val trackScale by animateFloatAsState(
                                            targetValue = if (!reduceMotion && isTrackPressed) 0.97f else 1f,
                                            animationSpec = tween(120, easing = uiEaseOut),
                                            label = "trackScale"
                                        )
                                        val trackBg by animateColorAsState(
                                            targetValue = if (isSelected) playerAccent.copy(alpha = 0.12f) else amoledSurface(Color(0xFF16161D)),
                                            animationSpec = tween(180, easing = uiEaseOut),
                                            label = "trackBg"
                                        )
                                        val trackBorder by animateColorAsState(
                                            targetValue = if (isSelected) playerAccent else Color.White.copy(alpha = 0.06f),
                                            animationSpec = tween(180, easing = uiEaseOut),
                                            label = "trackBorder"
                                        )
                                        val trackTextColor by animateColorAsState(
                                            targetValue = if (isSelected) playerAccent else playerAccent.inactivePlayerText,
                                            animationSpec = tween(180, easing = uiEaseOut),
                                            label = "trackTextColor"
                                        )

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .graphicsLayer {
                                                    scaleX = trackScale
                                                    scaleY = trackScale
                                                }
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(trackBg)
                                                .border(
                                                    BorderStroke(1.dp, trackBorder),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable(
                                                    interactionSource = trackInteraction,
                                                    indication = null
                                                ) {
                                                    viewModel.selectAudioTrack(track)
                                                }
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val trackText = run {
                                                val junk = listOf("moviesmod", "vegamovies", "hdhub4u", "kmdl", ".plus", ".org", ".com", ".net", ".cc", ".site", ".xyz")
                                                if (junk.any { track.displayName.contains(it, ignoreCase = true) }) {
                                                    val lang = cleanAudioLanguageName(track) ?: "Audio Track"
                                                    val details = track.displayName.substringAfter("(", "").substringBeforeLast(")")
                                                    if (details.isNotBlank() && junk.none { details.contains(it, ignoreCase = true) }) "$lang ($details)" else lang
                                                } else {
                                                    track.displayName
                                                }
                                            }
                                            Text(
                                                text = trackText,
                                                color = trackTextColor,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                val tagText = when {
                                                    track.channelCount > 2 -> "${(track.language ?: "ENG").uppercase()} 5.1"
                                                    track.channelCount == 2 -> "Stereo"
                                                    else -> (track.language ?: "ENG").uppercase()
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(Color(0xFF1F1F27))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = tagText,
                                                        color = Color(0xFF9CA3AF),
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }

                                                AnimatedVisibility(
                                                    visible = isSelected,
                                                    enter = fadeIn(tween(150, easing = uiEaseOut)) +
                                                        if (reduceMotion) fadeIn(tween(1)) else scaleIn(tween(160, easing = uiEaseOut), initialScale = 0.85f),
                                                    exit = fadeOut(tween(120, easing = uiEaseOut)) +
                                                        if (reduceMotion) fadeOut(tween(1)) else scaleOut(tween(120, easing = uiEaseOut), targetScale = 0.85f)
                                                ) {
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
                                } else if (!currentStreamLang.isNullOrBlank()) {
                                    item {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(playerAccent.copy(alpha = 0.12f))
                                                .border(
                                                    BorderStroke(1.dp, playerAccent),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = currentStreamLang,
                                                color = playerAccent,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = "Selected",
                                                tint = playerAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                if (alternateAudioStreams.isNotEmpty()) {
                                    item {
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Text(
                                            text = "PROVIDER AUDIO VERSIONS",
                                            color = Color(0xFF9CA3AF),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }

                                    items(alternateAudioStreams) { altStream ->
                                        val altLang = altStream.audioLangs ?: "Alternate Audio"
                                        val altInteraction = remember { MutableInteractionSource() }
                                        val isAltPressed by altInteraction.collectIsPressedAsState()
                                        val altScale by animateFloatAsState(
                                            targetValue = if (!reduceMotion && isAltPressed) 0.97f else 1f,
                                            animationSpec = tween(120, easing = uiEaseOut),
                                            label = "altScale"
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .graphicsLayer {
                                                    scaleX = altScale
                                                    scaleY = altScale
                                                }
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(amoledSurface(Color(0xFF16161D)))
                                                .border(
                                                    BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                                                    RoundedCornerShape(8.dp)
                                                )
                                                .clickable(
                                                    interactionSource = altInteraction,
                                                    indication = null
                                                ) {
                                                    viewModel.switchStream(altStream)
                                                    viewModel.toggleAudioTracksModal()
                                                }
                                                .padding(horizontal = 14.dp, vertical = 11.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = altLang,
                                                    color = Color.White,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                                Text(
                                                    text = "${altStream.format} · ${altStream.getDisplayQuality()}",
                                                    color = Color(0xFF9CA3AF),
                                                    fontSize = 10.5.sp
                                                )
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(0xFF1F1F27))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = "SWITCH",
                                                    color = playerAccent,
                                                    fontSize = 10.sp,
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

    AnimatedVisibility(
        visible = uiState.isStreamsDrawerOpen,
        enter = fadeIn(tween(if (reduceMotion) 100 else 220, easing = uiEaseOut)),
        exit = fadeOut(tween(if (reduceMotion) 100 else 180, easing = uiEaseOut))
    ) {
        val currentServer = uiState.drawerSelectedServer
        val allStreamsForCurrentServer = uiState.serverStreamsMap[currentServer] ?: (if (uiState.selectedServer == currentServer) uiState.availableStreams else emptyList())
        val streamsForCurrentServer = remember(allStreamsForCurrentServer) {
            allStreamsForCurrentServer.filter { it.canStream() }.deduplicateStreams()
        }
        val isCurrentServerLoading = uiState.loadingServers.contains(currentServer) ||
            (uiState.isLoadingStreams && currentServer == uiState.selectedServer)
        val availableQualities = remember(streamsForCurrentServer) { getAvailableQualitiesForServer(streamsForCurrentServer) }
        val activeQuality = uiState.drawerSelectedQuality?.takeIf { availableQualities.contains(it) } ?: availableQualities.firstOrNull() ?: "1080p"

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.toggleStreamsDrawer() }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(500.dp)
                    .align(Alignment.CenterEnd)
                    .animateEnterExit(
                        enter = if (reduceMotion) {
                            fadeIn(tween(120))
                        } else {
                            slideInHorizontally(
                                initialOffsetX = { it },
                                animationSpec = tween(280, easing = drawerEaseOut)
                            ) + fadeIn(tween(200, easing = uiEaseOut))
                        },
                        exit = if (reduceMotion) {
                            fadeOut(tween(100))
                        } else {
                            slideOutHorizontally(
                                targetOffsetX = { it },
                                animationSpec = tween(220, easing = drawerEaseOut)
                            ) + fadeOut(tween(160, easing = uiEaseOut))
                        }
                    )
                    .background(amoledSurface(Color(0xFF121217)))
                    .border(
                        BorderStroke(1.dp, Color(0xFF1F1F27)),
                        RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
                    )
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
                        val closeBtnInteraction = remember { MutableInteractionSource() }
                        val isClosePressed by closeBtnInteraction.collectIsPressedAsState()
                        val closeBtnScale by animateFloatAsState(
                            targetValue = if (!reduceMotion && isClosePressed) 0.90f else 1f,
                            animationSpec = tween(120, easing = uiEaseOut),
                            label = "streamsCloseScale"
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .graphicsLayer {
                                    scaleX = closeBtnScale
                                    scaleY = closeBtnScale
                                }
                                .clip(CircleShape)
                                .background(amoledSurface(Color(0xFF181820)))
                                .border(BorderStroke(1.dp, Color(0xFF22222B)), CircleShape)
                                .clickable(
                                    interactionSource = closeBtnInteraction,
                                    indication = null
                                ) { viewModel.toggleStreamsDrawer() },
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

                    val contentCategory = com.sumanonline.sumanmovies.data.models.resolvePlayerContentCategory(
                        title = uiState.mediaTitle,
                        mediaType = uiState.mediaType,
                        mediaId = uiState.mediaId,
                        selectedServer = uiState.selectedServer,
                        drawerSelectedServer = uiState.drawerSelectedServer,
                        serverStreamsMap = uiState.serverStreamsMap
                    )

                    val animeServers = remember {
                        setOf(
                            StreamingServer.REANIME,
                            StreamingServer.XANIME,
                            StreamingServer.ANIMEXIN
                        )
                    }
                    val hasAnyAnimeStreams = remember(uiState.serverStreamsMap) {
                        uiState.serverStreamsMap.any { (srv, list) -> srv in animeServers && list.isNotEmpty() }
                    }
                    val isAnimeContent = contentCategory == ContentCategory.ANIME ||
                        uiState.mediaType == MediaType.ANIME ||
                        uiState.selectedServer in animeServers ||
                        uiState.drawerSelectedServer in animeServers ||
                        hasAnyAnimeStreams ||
                        com.sumanonline.sumanmovies.data.models.isAnimeCandidate(
                            title = uiState.mediaTitle,
                            mediaType = uiState.mediaType,
                            id = uiState.mediaId
                        )

                    val isTurkishContent = uiState.selectedServer == StreamingServer.YOTURKISH ||
                        uiState.mediaId.startsWith("yoturkish:", ignoreCase = true) ||
                        uiState.mediaTitle.contains("turkish", ignoreCase = true) ||
                        uiState.mediaTitle.contains("türk", ignoreCase = true) ||
                        uiState.mediaTitle.contains("dizi", ignoreCase = true)

                    val availableServers = remember(
                        contentCategory,
                        isAnimeContent,
                        isTurkishContent,
                        uiState.selectedServer,
                        uiState.drawerSelectedServer,
                        uiState.serverStreamsMap,
                        uiState.loadingServers
                    ) {
                        val effectiveCategory = if (isAnimeContent) ContentCategory.ANIME else contentCategory
                        val base = StreamingServer.getAvailableServers(
                            effectiveCategory,
                            isAnimeContent
                        ).filter { srv ->
                            when (srv) {
                                StreamingServer.REANIME,
                                StreamingServer.XANIME,
                                StreamingServer.ANIMEXIN ->
                                    isAnimeContent ||
                                        uiState.selectedServer == srv ||
                                        uiState.drawerSelectedServer == srv ||
                                        !uiState.serverStreamsMap[srv].isNullOrEmpty()
                                StreamingServer.YOTURKISH -> isTurkishContent
                                else -> true
                            }
                        }
                        val extraWithStreams = uiState.serverStreamsMap
                            .filterValues { it.isNotEmpty() }
                            .keys
                            .filter { it !in base }
                        (base + extraWithStreams).sortedBy { srv ->
                            val hasStreams = !uiState.serverStreamsMap[srv].isNullOrEmpty()
                            val isChecked = uiState.serverStreamsMap.containsKey(srv)
                            val isBusy = uiState.loadingServers.contains(srv)
                            when {
                                srv == uiState.selectedServer -> 0
                                hasStreams -> 1
                                isBusy || !isChecked -> 2
                                else -> 3
                            }
                        }
                    }

                    val serverListState = rememberLazyListState()
                    val targetServer = uiState.drawerSelectedServer ?: uiState.selectedServer
                    val activeServerIndex = remember(availableServers, targetServer, uiState.selectedServer) {
                        val idx = availableServers.indexOf(targetServer)
                        if (idx >= 0) idx else availableServers.indexOf(uiState.selectedServer).coerceAtLeast(0)
                    }

                    LaunchedEffect(uiState.isStreamsDrawerOpen, targetServer, activeServerIndex) {
                        if (uiState.isStreamsDrawerOpen && activeServerIndex in availableServers.indices) {
                            delay(120L)
                            val visibleItem = serverListState.layoutInfo.visibleItemsInfo.find { it.index == activeServerIndex }
                            val viewportWidth = serverListState.layoutInfo.viewportEndOffset - serverListState.layoutInfo.viewportStartOffset
                            val isFullyVisible = visibleItem != null &&
                                visibleItem.offset >= 0 &&
                                (visibleItem.offset + visibleItem.size) <= viewportWidth

                            if (!isFullyVisible) {
                                serverListState.animateScrollToItem(activeServerIndex)
                            }
                        }
                    }

                    LazyRow(
                        state = serverListState,
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(availableServers, key = { it.name }) { server ->
                            val isViewed = (uiState.drawerSelectedServer == server)
                            val isPlaying = (uiState.selectedServer == server && uiState.currentStream != null)
                            val isLoading = uiState.loadingServers.contains(server)
                            val isChecked = uiState.serverStreamsMap.containsKey(server)
                            val hasStreams = !uiState.serverStreamsMap[server].isNullOrEmpty()
                            val isUnavailable = !isLoading && isChecked && !hasStreams && !isPlaying

                            val srvInteraction = remember { MutableInteractionSource() }
                            val isSrvPressed by srvInteraction.collectIsPressedAsState()
                            val srvScale by animateFloatAsState(
                                targetValue = if (!reduceMotion && isSrvPressed) 0.95f else 1f,
                                animationSpec = tween(120, easing = uiEaseOut),
                                label = "srvScale"
                            )
                            val srvBg by animateColorAsState(
                                targetValue = if (isViewed) playerAccent.copy(alpha = 0.16f) else amoledSurface(Color(0xFF16161D)),
                                animationSpec = tween(180, easing = uiEaseOut),
                                label = "srvBg"
                            )
                            val srvBorder by animateColorAsState(
                                targetValue = if (isViewed) playerAccent else Color(0xFF1F1F27),
                                animationSpec = tween(180, easing = uiEaseOut),
                                label = "srvBorder"
                            )
                            val srvText by animateColorAsState(
                                targetValue = if (isViewed) Color.White else Color(0xFF94A3B8),
                                animationSpec = tween(180, easing = uiEaseOut),
                                label = "srvText"
                            )

                            Box(
                                modifier = Modifier
                                    .graphicsLayer {
                                        scaleX = srvScale
                                        scaleY = srvScale
                                    }
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(srvBg)
                                    .border(
                                        BorderStroke(1.dp, srvBorder),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable(
                                        interactionSource = srvInteraction,
                                        indication = null
                                    ) { viewModel.selectDrawerServer(server) }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val dotColor = when {
                                        isPlaying || hasStreams -> Color(0xFF22C55E)
                                        isUnavailable -> Color(0xFFEF4444)
                                        isViewed -> playerAccent
                                        else -> null
                                    }
                                    AnimatedVisibility(
                                        visible = dotColor != null && !isLoading,
                                        enter = fadeIn(tween(150, easing = uiEaseOut)) +
                                            if (reduceMotion) fadeIn(tween(1)) else scaleIn(tween(150, easing = uiEaseOut), initialScale = 0.6f),
                                        exit = fadeOut(tween(120, easing = uiEaseOut))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(dotColor ?: Color.Transparent)
                                        )
                                    }
                                    Text(
                                        text = server.displayName,
                                        color = srvText,
                                        fontSize = 12.sp,
                                        fontWeight = if (isViewed) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                    if (isLoading) {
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(94.dp)
                                .fillMaxHeight()
                        ) {
                            Text(
                                text = "RESOLUTIONS",
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            if (isCurrentServerLoading && streamsForCurrentServer.isEmpty()) {
                                val shimmerTransition = rememberInfiniteTransition(label = "resShimmer")
                                val shimmerAlpha by shimmerTransition.animateFloat(
                                    initialValue = 0.42f,
                                    targetValue = if (reduceMotion) 0.55f else 0.90f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(900, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "resShimmerAlpha"
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    repeat(3) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(44.dp)
                                                .graphicsLayer { alpha = shimmerAlpha }
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(amoledSurface(Color(0xFF1A1A23)))
                                        )
                                    }
                                }
                            } else if (availableQualities.isEmpty()) {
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
                                    items(availableQualities, key = { it }) { quality ->
                                        val isQualitySelected = (activeQuality == quality)
                                        val linkCount = streamsForCurrentServer.count { normalizeQualityBucket(it) == quality }

                                        val qInteraction = remember { MutableInteractionSource() }
                                        val isQPressed by qInteraction.collectIsPressedAsState()
                                        val qScale by animateFloatAsState(
                                            targetValue = if (!reduceMotion && isQPressed) 0.96f else 1f,
                                            animationSpec = tween(120, easing = uiEaseOut),
                                            label = "qScale"
                                        )
                                        val qBg by animateColorAsState(
                                            targetValue = if (isQualitySelected) playerAccent.copy(alpha = 0.16f) else amoledSurface(Color(0xFF16161D)),
                                            animationSpec = tween(180, easing = uiEaseOut),
                                            label = "qBg"
                                        )
                                        val qBorder by animateColorAsState(
                                            targetValue = if (isQualitySelected) playerAccent else Color(0xFF1F1F27),
                                            animationSpec = tween(180, easing = uiEaseOut),
                                            label = "qBorder"
                                        )
                                        val qText by animateColorAsState(
                                            targetValue = if (isQualitySelected) playerAccent else playerAccent.inactivePlayerText,
                                            animationSpec = tween(180, easing = uiEaseOut),
                                            label = "qText"
                                        )

                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .graphicsLayer {
                                                    scaleX = qScale
                                                    scaleY = qScale
                                                }
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(qBg)
                                                .border(
                                                    BorderStroke(1.dp, qBorder),
                                                    RoundedCornerShape(10.dp)
                                                )
                                                .clickable(
                                                    interactionSource = qInteraction,
                                                    indication = null
                                                ) { viewModel.selectDrawerQuality(quality) }
                                                .padding(horizontal = 12.dp, vertical = 11.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            Text(
                                                text = "$quality ($linkCount)",
                                                color = qText,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isQualitySelected) FontWeight.Bold else FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))
                        Box(modifier = Modifier.fillMaxHeight().width(1.dp).background(Color(0xFF1F1F27)))
                        Spacer(modifier = Modifier.width(8.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            val streamsForQuality = streamsForCurrentServer.filter { normalizeQualityBucket(it) == activeQuality }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "AVAILABLE SOURCES",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                                if (streamsForQuality.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF1F1F27))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        AnimatedContent(
                                            targetState = streamsForQuality.size,
                                            transitionSpec = {
                                                fadeIn(tween(150, easing = uiEaseOut)) togetherWith
                                                    fadeOut(tween(100, easing = uiEaseOut))
                                            },
                                            label = "sourceCountAnim"
                                        ) { count ->
                                            Text(
                                                text = "$count",
                                                color = Color.White,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            if (streamsForCurrentServer.isEmpty()) {
                                val retryInfiniteTransition = rememberInfiniteTransition(label = "serverRetry")
                                val spinAngle by retryInfiniteTransition.animateFloat(
                                    initialValue = 0f,
                                    targetValue = 360f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(800, easing = LinearEasing),
                                        repeatMode = RepeatMode.Restart
                                    ),
                                    label = "retrySpin"
                                )
                                val pulseScale by retryInfiniteTransition.animateFloat(
                                    initialValue = 1f,
                                    targetValue = 1.08f,
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(1200, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse
                                    ),
                                    label = "retryPulse"
                                )

                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = true,
                                        enter = fadeIn(tween(300)) + scaleIn(initialScale = 0.88f)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier.padding(horizontal = 16.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .graphicsLayer {
                                                        if (!isCurrentServerLoading) {
                                                            scaleX = pulseScale
                                                            scaleY = pulseScale
                                                        }
                                                    }
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (isCurrentServerLoading) playerAccent.copy(alpha = 0.18f)
                                                        else Color(0xFF1E1E26)
                                                    )
                                                    .border(
                                                        BorderStroke(
                                                            1.2.dp,
                                                            playerAccent.copy(alpha = if (isCurrentServerLoading) 0.85f else 0.45f)
                                                        ),
                                                        CircleShape
                                                    )
                                                    .clickable(enabled = !isCurrentServerLoading) {
                                                        viewModel.retryFetchServerStreams(currentServer)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Refresh,
                                                    contentDescription = "Retry fetching from ${currentServer.displayName}",
                                                    tint = playerAccent,
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .graphicsLayer {
                                                            rotationZ = if (isCurrentServerLoading) spinAngle else 0f
                                                        }
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(14.dp))

                                            Text(
                                                text = if (isCurrentServerLoading) {
                                                    "Fetching ${currentServer.displayName} streams..."
                                                } else {
                                                    "No streams found on ${currentServer.displayName}"
                                                },
                                                color = if (isCurrentServerLoading) playerAccent else Color(0xFFCBD5E1),
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )

                                            Spacer(modifier = Modifier.height(4.dp))

                                            Text(
                                                text = if (isCurrentServerLoading) {
                                                    "Checking available video sources..."
                                                } else {
                                                    "Tap icon to retry fetching"
                                                },
                                                color = Color(0xFF64748B),
                                                fontSize = 11.sp,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            } else if (streamsForQuality.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No $activeQuality streams found",
                                        color = Color(0xFF64748B),
                                        fontSize = 11.5.sp
                                    )
                                }
                            } else {
                                AnimatedContent(
                                    targetState = currentServer to activeQuality,
                                    transitionSpec = {
                                        if (reduceMotion) {
                                            fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                                        } else {
                                            (fadeIn(tween(200, easing = uiEaseOut)) +
                                                slideInHorizontally(tween(220, easing = uiEaseOut)) { (it * 0.08f).toInt() }) togetherWith
                                                (fadeOut(tween(120, easing = uiEaseOut)))
                                        }
                                    },
                                    label = "availableSourcesTransition",
                                    modifier = Modifier.fillMaxSize()
                                ) { targetPair ->
                                    val targetAllStreams = uiState.serverStreamsMap[targetPair.first]
                                        ?: (if (uiState.selectedServer == targetPair.first) uiState.availableStreams else emptyList())
                                    val animatedStreams = remember(targetAllStreams, targetPair.second) {
                                        targetAllStreams
                                            .filter { it.canStream() }
                                            .deduplicateStreams()
                                            .filter { normalizeQualityBucket(it) == targetPair.second }
                                    }
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        items(animatedStreams) { stream ->
                                            val isPlayingThis = (uiState.selectedServer == targetPair.first) && uiState.currentStream?.let { cur ->
                                                cur.isSameSourceAs(stream) || stream.mirrors.any { it.url == cur.url }
                                            } == true

                                            val formatBadge = stream.format.uppercase().trim().ifBlank { "MP4" }
                                            val qualityBadge = normalizeCompactQualityBadge(stream.quality, targetPair.second)
                                            val audioText = stream.audioLangs?.trim()?.ifBlank { null }
                                            val isDub = audioText?.contains("dub", ignoreCase = true) == true
                                            val isSub = audioText?.contains("sub", ignoreCase = true) == true

                                            val displayTitle = stream.getAvailableSourceFileName(
                                                mediaTitle = uiState.mediaTitle,
                                                mediaType = uiState.mediaType,
                                                seasonNumber = uiState.seasonNumber,
                                                episodeNumber = uiState.episodeNumber,
                                                releaseYear = uiState.releaseYear,
                                                server = targetPair.first
                                            )

                                            val isStreamOnline = stream.isOnline
                                            val activeGreen = Color(0xFF22C55E)
                                            val activeGreenLight = Color(0xFF4ADE80)
                                            val srcInteraction = remember { MutableInteractionSource() }
                                            val isSrcPressed by srcInteraction.collectIsPressedAsState()
                                            val srcScale by animateFloatAsState(
                                                targetValue = if (!reduceMotion && isSrcPressed) 0.98f else 1f,
                                                animationSpec = tween(120, easing = uiEaseOut),
                                                label = "srcCardScale"
                                            )
                                            val srcBg by animateColorAsState(
                                                targetValue = when {
                                                    !isStreamOnline -> Color(0xFF141419)
                                                    isPlayingThis -> activeGreen.copy(alpha = 0.12f)
                                                    else -> amoledSurface(Color(0xFF16161D))
                                                },
                                                animationSpec = tween(200, easing = uiEaseOut),
                                                label = "srcCardBg"
                                            )
                                            val srcBorder by animateColorAsState(
                                                targetValue = when {
                                                    !isStreamOnline -> Color(0xFFEF4444).copy(alpha = 0.35f)
                                                    isPlayingThis -> activeGreen
                                                    else -> Color(0xFF1F1F27)
                                                },
                                                animationSpec = tween(200, easing = uiEaseOut),
                                                label = "srcCardBorder"
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .graphicsLayer {
                                                        scaleX = srcScale
                                                        scaleY = srcScale
                                                    }
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(srcBg)
                                                    .border(
                                                        BorderStroke(1.dp, srcBorder),
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                    .padding(12.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable(
                                                            interactionSource = srcInteraction,
                                                            indication = null
                                                        ) {
                                                            viewModel.selectStreamFromDrawer(stream)
                                                        },
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .horizontalScroll(rememberScrollState()),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        if (!isStreamOnline) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(4.dp))
                                                                    .background(Color(0xFFEF4444).copy(alpha = 0.2f))
                                                                    .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                                            ) {
                                                                Text(
                                                                    text = "OFFLINE",
                                                                    color = Color(0xFFEF4444),
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    letterSpacing = 0.5.sp,
                                                                    maxLines = 1,
                                                                    softWrap = false
                                                                )
                                                            }
                                                        }

                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(Color(0xFF1F1F27))
                                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                text = formatBadge,
                                                                color = Color(0xFF93C5FD),
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                softWrap = false
                                                            )
                                                        }

                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(Color(0xFF1F1F27))
                                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                text = qualityBadge,
                                                                color = Color(0xFFCBD5E1),
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                softWrap = false
                                                            )
                                                        }

                                                        val streamSize = resolveStreamDisplaySize(stream, playbackState.durationMs, uiState.mediaType)
                                                        if (!streamSize.isNullOrBlank()) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(4.dp))
                                                                    .background(Color(0xFF1F1F27))
                                                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                                                            ) {
                                                                Text(
                                                                    text = streamSize,
                                                                    color = Color(0xFFA7F3D0),
                                                                    fontSize = 9.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    maxLines = 1,
                                                                    softWrap = false
                                                                )
                                                            }
                                                        }

                                                        val showDomainBadge = targetPair.first != StreamingServer.MOVIEBOX &&
                                                            !stream.provider.equals("moviebox", ignoreCase = true)
                                                        val domainBadge = if (showDomainBadge) extractStreamDomainBadge(stream.url) else null
                                                        if (!domainBadge.isNullOrBlank()) {
                                                            val isR2 = domainBadge == "R2"
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(4.dp))
                                                                    .background(
                                                                        if (isR2) Color(0xFFF97316).copy(alpha = 0.18f)
                                                                        else Color(0xFF1F1F27)
                                                                    )
                                                                    .then(
                                                                        if (isR2) Modifier.border(1.dp, Color(0xFFF97316).copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                                                                        else Modifier
                                                                    )
                                                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                                                            ) {
                                                                Text(
                                                                    text = domainBadge,
                                                                    color = if (isR2) Color(0xFFFDBA74) else Color(0xFFC4B5FD),
                                                                    fontSize = 9.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    maxLines = 1,
                                                                    softWrap = false
                                                                )
                                                            }
                                                        }

                                                        if (!stream.codec.isNullOrBlank()) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .clip(RoundedCornerShape(4.dp))
                                                                    .background(Color(0xFF0F766E).copy(alpha = 0.25f))
                                                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                                                            ) {
                                                                Text(
                                                                    text = stream.codec,
                                                                    color = Color(0xFF2DD4BF),
                                                                    fontSize = 9.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    maxLines = 1,
                                                                    softWrap = false
                                                                )
                                                            }
                                                        }
                                                    }

                                                    Spacer(modifier = Modifier.height(5.dp))

                                                    Text(
                                                        text = displayTitle,
                                                        color = if (isPlayingThis) Color.White else Color(0xFFE2E8F0),
                                                        fontSize = 12.sp,
                                                        lineHeight = 16.sp,
                                                        fontWeight = if (isPlayingThis) FontWeight.SemiBold else FontWeight.Medium,
                                                        maxLines = 1,
                                                        softWrap = false,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .basicMarquee(iterations = Int.MAX_VALUE)
                                                    )

                                                    if (!audioText.isNullOrBlank()) {
                                                        Spacer(modifier = Modifier.height(3.dp))
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = if (isDub) Icons.Default.Mic else Icons.Default.ClosedCaption,
                                                                contentDescription = null,
                                                                tint = if (isDub) Color(0xFFFBBF24) else Color(0xFF94A3B8),
                                                                modifier = Modifier.size(11.dp)
                                                            )
                                                            Text(
                                                                text = audioText,
                                                                color = if (isDub) Color(0xFFFBBF24) else Color(0xFF94A3B8),
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.Medium
                                                            )
                                                        }
                                                    }
                                                }

                                                if (isPlayingThis) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(CircleShape)
                                                            .background(activeGreen.copy(alpha = 0.22f))
                                                            .border(BorderStroke(1.dp, activeGreen.copy(alpha = 0.7f)), CircleShape),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.PlayArrow,
                                                            contentDescription = "Currently playing",
                                                            tint = activeGreenLight,
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                } else if (!isStreamOnline) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0xFF261418))
                                                            .clickable { viewModel.selectStreamFromDrawer(stream) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Close,
                                                            contentDescription = "Stream offline",
                                                            tint = Color(0xFFEF4444),
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                } else {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0xFF1F1F27))
                                                            .clickable { viewModel.selectStreamFromDrawer(stream) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.PlayArrow,
                                                            contentDescription = "Play stream",
                                                            tint = Color(0xFF94A3B8),
                                                            modifier = Modifier.size(15.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            if (stream.mirrors.isNotEmpty()) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    stream.mirrors.forEachIndexed { mirrorIdx, mirror ->
                                                        val isMirrorOnline = mirror.isOnline
                                                        val isMirrorActive = isPlayingThis && (
                                                            (uiState.currentStream?.mirrorName != null && uiState.currentStream?.mirrorName == mirror.name) ||
                                                            (uiState.currentStream?.mirrorName == null && mirrorIdx == 0)
                                                        )
                                                        val isMirrorResolving = uiState.resolvingStreamUrl == mirror.url

                                                        val serverLabel = when {
                                                            mirror.name.contains("Server 1", ignoreCase = true) -> "Server 1"
                                                            mirror.name.contains("Server 2", ignoreCase = true) -> "Server 2"
                                                            mirror.name.contains("Server 3", ignoreCase = true) -> "Server 3"
                                                            else -> mirror.name
                                                        }
                                                        val serverSub = when {
                                                            mirror.name.contains("PixelServer", ignoreCase = true) || mirror.name.contains("PixelDrain", ignoreCase = true) -> "PixelServer"
                                                            mirror.name.contains("10Gbps", ignoreCase = true) -> "10Gbps Google"
                                                            mirror.name.contains("HubDrive", ignoreCase = true) -> "HubDrive Direct"
                                                            else -> ""
                                                        }

                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(
                                                                    if (!isMirrorOnline) Color(0xFF1B1417)
                                                                    else if (isMirrorActive) playerAccent.copy(alpha = 0.22f)
                                                                    else amoledSurface(Color(0xFF16161D))
                                                                )
                                                                .border(
                                                                    BorderStroke(
                                                                        1.dp,
                                                                        if (!isMirrorOnline) Color(0xFFEF4444).copy(alpha = 0.35f)
                                                                        else if (isMirrorActive) playerAccent
                                                                        else Color.White.copy(alpha = 0.1f)
                                                                    ),
                                                                    RoundedCornerShape(6.dp)
                                                                )
                                                                .clickable(enabled = !isMirrorResolving) {
                                                                    viewModel.selectStreamMirror(stream, mirror)
                                                                }
                                                                .padding(vertical = 5.dp, horizontal = 2.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            if (isMirrorResolving) {
                                                                CircularProgressIndicator(
                                                                    modifier = Modifier.size(12.dp),
                                                                    strokeWidth = 1.5.dp,
                                                                    color = playerAccent
                                                                )
                                                            } else {
                                                                Column(
                                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                                    verticalArrangement = Arrangement.Center
                                                                ) {
                                                                    Row(
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                                    ) {
                                                                        if (isMirrorActive) {
                                                                            Icon(
                                                                                imageVector = Icons.Default.Check,
                                                                                contentDescription = null,
                                                                                tint = playerAccent,
                                                                                modifier = Modifier.size(9.dp)
                                                                            )
                                                                        }
                                                                        Text(
                                                                            text = serverLabel,
                                                                            color = if (isMirrorActive) playerAccent else if (!isMirrorOnline) Color(0xFF94A3B8) else playerAccent.inactivePlayerText,
                                                                            fontSize = 9.5.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            maxLines = 1
                                                                        )
                                                                    }
                                                                    if (!isMirrorOnline) {
                                                                        Text(
                                                                            text = "OFFLINE",
                                                                            color = Color(0xFFEF4444),
                                                                            fontSize = 7.5.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            maxLines = 1
                                                                        )
                                                                    } else if (serverSub.isNotBlank()) {
                                                                        Text(
                                                                            text = serverSub,
                                                                            color = if (isMirrorActive) playerAccent.copy(alpha = 0.85f) else Color(0xFF94A3B8),
                                                                            fontSize = 7.5.sp,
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
                            }
                        }
                    }
                }
            }
        }
    }

    AnimatedVisibility(
        visible = uiState.isSubtitlesModalOpen,
        enter = fadeIn(tween(if (reduceMotion) 100 else 220, easing = uiEaseOut)),
        exit = fadeOut(tween(if (reduceMotion) 100 else 180, easing = uiEaseOut))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { viewModel.toggleSubtitlesModal() }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .animateEnterExit(
                        enter = if (reduceMotion) {
                            fadeIn(tween(120))
                        } else {
                            slideInHorizontally(
                                animationSpec = tween(280, easing = drawerEaseOut),
                                initialOffsetX = { it }
                            ) + fadeIn(tween(200, easing = uiEaseOut))
                        },
                        exit = if (reduceMotion) {
                            fadeOut(tween(100))
                        } else {
                            slideOutHorizontally(
                                animationSpec = tween(220, easing = drawerEaseOut),
                                targetOffsetX = { it }
                            ) + fadeOut(tween(160, easing = uiEaseOut))
                        }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(340.dp)
                        .background(darkDrawerBg)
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
                            Text(
                                text = appText(R.string.action_subtitles),
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            IconButton(
                                onClick = { viewModel.toggleSubtitlesModal() },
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

                        val offInteraction = remember { MutableInteractionSource() }
                        val isOffPressed by offInteraction.collectIsPressedAsState()
                        val offScale by animateFloatAsState(
                            targetValue = if (!reduceMotion && isOffPressed) 0.97f else 1f,
                            animationSpec = tween(120, easing = uiEaseOut),
                            label = "subOffScale"
                        )
                        val offBg by animateColorAsState(
                            targetValue = if (!uiState.isSubtitlesEnabled) playerAccent.copy(alpha = 0.15f) else amoledSurface(Color(0xFF16161D)),
                            animationSpec = tween(180, easing = uiEaseOut),
                            label = "subOffBg"
                        )
                        val offBorder by animateColorAsState(
                            targetValue = if (!uiState.isSubtitlesEnabled) playerAccent else Color.White.copy(alpha = 0.08f),
                            animationSpec = tween(180, easing = uiEaseOut),
                            label = "subOffBorder"
                        )
                        val offTextColor by animateColorAsState(
                            targetValue = if (!uiState.isSubtitlesEnabled) playerAccent else playerAccent.inactivePlayerText,
                            animationSpec = tween(180, easing = uiEaseOut),
                            label = "subOffText"
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = offScale
                                    scaleY = offScale
                                }
                                .clip(RoundedCornerShape(8.dp))
                                .background(offBg)
                                .border(BorderStroke(1.dp, offBorder), RoundedCornerShape(8.dp))
                                .clickable(
                                    interactionSource = offInteraction,
                                    indication = null
                                ) { viewModel.disableSubtitles() }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Off",
                                color = offTextColor,
                                fontSize = 12.5.sp,
                                fontWeight = if (!uiState.isSubtitlesEnabled) FontWeight.Bold else FontWeight.Medium
                            )
                            AnimatedVisibility(
                                visible = !uiState.isSubtitlesEnabled,
                                enter = fadeIn(tween(150, easing = uiEaseOut)) +
                                    if (reduceMotion) fadeIn(tween(1)) else scaleIn(tween(160, easing = uiEaseOut), initialScale = 0.85f),
                                exit = fadeOut(tween(120, easing = uiEaseOut)) +
                                    if (reduceMotion) fadeOut(tween(1)) else scaleOut(tween(120, easing = uiEaseOut), targetScale = 0.85f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = playerAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val hasSourceSubs = uiState.availableSubtitleTracks.isNotEmpty()
                        val showCenteredOpenSubEmpty = !hasSourceSubs &&
                            !uiState.hasSearchedOpenSubtitles &&
                            !uiState.isSearchingOpenSubtitles

                        if (showCenteredOpenSubEmpty) {
                            val pulseTransition = rememberInfiniteTransition(label = "openSubPulse")
                            val pulseScale by pulseTransition.animateFloat(
                                initialValue = 1f,
                                targetValue = if (reduceMotion) 1f else 1.07f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1400, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "openSubPulseScale"
                            )
                            val searchBtnInteraction = remember { MutableInteractionSource() }
                            val isSearchPressed by searchBtnInteraction.collectIsPressedAsState()
                            val searchBtnScale by animateFloatAsState(
                                targetValue = if (!reduceMotion && isSearchPressed) 0.96f else 1f,
                                animationSpec = tween(120, easing = uiEaseOut),
                                label = "openSubSearchScale"
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(64.dp)
                                            .graphicsLayer {
                                                scaleX = pulseScale
                                                scaleY = pulseScale
                                            }
                                            .clip(CircleShape)
                                            .background(playerAccent.copy(alpha = 0.12f))
                                            .border(1.dp, playerAccent.copy(alpha = 0.30f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ClosedCaption,
                                            contentDescription = null,
                                            tint = playerAccent,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Text(
                                        text = "No Subtitles Available",
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = "No captions were provided by this source. Search OpenSubtitles to download synced subtitles.",
                                        color = Color(0xFF9CA3AF),
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(18.dp))

                                    Row(
                                        modifier = Modifier
                                            .graphicsLayer {
                                                scaleX = searchBtnScale
                                                scaleY = searchBtnScale
                                            }
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(playerAccent)
                                            .clickable(
                                                interactionSource = searchBtnInteraction,
                                                indication = null
                                            ) { viewModel.searchOpenSubtitles() }
                                            .padding(horizontal = 18.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Search,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Search OpenSubtitles",
                                            color = Color.Black,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (hasSourceSubs) {
                                    items(uiState.availableSubtitleTracks, key = { it.id }) { track ->
                                        val isSelected = uiState.isSubtitlesEnabled && uiState.selectedSubtitleTrack?.id == track.id
                                        val subInteraction = remember { MutableInteractionSource() }
                                        val isSubPressed by subInteraction.collectIsPressedAsState()
                                        val subScale by animateFloatAsState(
                                            targetValue = if (!reduceMotion && isSubPressed) 0.97f else 1f,
                                            animationSpec = tween(120, easing = uiEaseOut),
                                            label = "subTrackScale"
                                        )
                                        val subBg by animateColorAsState(
                                            targetValue = if (isSelected) playerAccent.copy(alpha = 0.15f) else amoledSurface(Color(0xFF16161D)),
                                            animationSpec = tween(180, easing = uiEaseOut),
                                            label = "subTrackBg"
                                        )
                                        val subBorder by animateColorAsState(
                                            targetValue = if (isSelected) playerAccent else Color.White.copy(alpha = 0.08f),
                                            animationSpec = tween(180, easing = uiEaseOut),
                                            label = "subTrackBorder"
                                        )
                                        val subTextColor by animateColorAsState(
                                            targetValue = if (isSelected) playerAccent else playerAccent.inactivePlayerText,
                                            animationSpec = tween(180, easing = uiEaseOut),
                                            label = "subTrackText"
                                        )

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .graphicsLayer {
                                                    scaleX = subScale
                                                    scaleY = subScale
                                                }
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(subBg)
                                                .border(BorderStroke(1.dp, subBorder), RoundedCornerShape(8.dp))
                                                .clickable(
                                                    interactionSource = subInteraction,
                                                    indication = null
                                                ) { viewModel.selectSubtitleTrack(track) }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            val subText = run {
                                                val junk = listOf("moviesmod", "vegamovies", "hdhub4u", "kmdl", ".plus", ".org", ".com", ".net", ".cc", ".site", ".xyz")
                                                if (junk.any { track.displayName.contains(it, ignoreCase = true) }) {
                                                    val mapped = track.language?.let { COMMON_LANGUAGE_MAP[it.lowercase()] }
                                                    mapped ?: "English"
                                                } else {
                                                    track.displayName
                                                }
                                            }
                                            Text(
                                                text = subText,
                                                color = subTextColor,
                                                fontSize = 12.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            AnimatedVisibility(
                                                visible = isSelected,
                                                enter = fadeIn(tween(150, easing = uiEaseOut)) +
                                                    if (reduceMotion) fadeIn(tween(1)) else scaleIn(tween(160, easing = uiEaseOut), initialScale = 0.85f),
                                                exit = fadeOut(tween(120, easing = uiEaseOut)) +
                                                    if (reduceMotion) fadeOut(tween(1)) else scaleOut(tween(120, easing = uiEaseOut), targetScale = 0.85f)
                                            ) {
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

                                item {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "OPENSUBTITLES",
                                            color = Color(0xFF9CA3AF),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.5.sp
                                        )
                                        if (!uiState.isSearchingOpenSubtitles) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF1F1F27))
                                                    .clickable { viewModel.searchOpenSubtitles() }
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Search,
                                                    contentDescription = null,
                                                    tint = playerAccent,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = if (uiState.hasSearchedOpenSubtitles) "Refresh" else "Search",
                                                    color = playerAccent,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                if (uiState.isSearchingOpenSubtitles) {
                                    item {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 28.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                color = playerAccent,
                                                strokeWidth = 2.5.dp,
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Text(
                                                text = "Searching OpenSubtitles...",
                                                color = Color(0xFF9CA3AF),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                        }
                                    }
                                } else if (uiState.openSubtitlesError != null && uiState.openSubtitlesResults.isEmpty()) {
                                    item {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(amoledSurface(Color(0xFF16161D)))
                                                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp))
                                                .padding(16.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = uiState.openSubtitlesError ?: "No subtitles found.",
                                                color = Color(0xFF9CA3AF),
                                                fontSize = 11.5.sp,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(playerAccent.copy(alpha = 0.16f))
                                                    .border(1.dp, playerAccent.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                                    .clickable { viewModel.searchOpenSubtitles() }
                                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Text(
                                                    text = "Retry Search",
                                                    color = playerAccent,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                } else if (uiState.openSubtitlesResults.isNotEmpty()) {
                                    item {
                                        val availableLanguages = remember(uiState.openSubtitlesResults) {
                                            listOf("All") + uiState.openSubtitlesResults
                                                .map { it.languageName }
                                                .distinct()
                                        }
                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp)
                                        ) {
                                            items(availableLanguages) { lang ->
                                                val active = uiState.openSubtitleLanguageFilter == lang
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(if (active) playerAccent else Color(0xFF1F1F27))
                                                        .clickable { viewModel.selectOpenSubtitleLanguageFilter(lang) }
                                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                                ) {
                                                    Text(
                                                        text = lang,
                                                        color = if (active) Color.Black else Color(0xFFD1D5DB),
                                                        fontSize = 10.5.sp,
                                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (uiState.openSubtitlesError != null) {
                                        item {
                                            Text(
                                                text = uiState.openSubtitlesError ?: "",
                                                color = Color(0xFFF87171),
                                                fontSize = 11.sp,
                                                modifier = Modifier.padding(vertical = 2.dp)
                                            )
                                        }
                                    }

                                    val filteredResults = if (uiState.openSubtitleLanguageFilter == "All") {
                                        uiState.openSubtitlesResults
                                    } else {
                                        uiState.openSubtitlesResults.filter { it.languageName == uiState.openSubtitleLanguageFilter }
                                    }

                                    items(filteredResults, key = { it.id }) { item ->
                                        val isDownloading = uiState.downloadingSubtitleId == item.id
                                        val isApplied = uiState.isSubtitlesEnabled && uiState.activeOpenSubtitleId == item.id
                                        val itemInteraction = remember { MutableInteractionSource() }
                                        val isItemPressed by itemInteraction.collectIsPressedAsState()
                                        val itemScale by animateFloatAsState(
                                            targetValue = if (!reduceMotion && isItemPressed) 0.97f else 1f,
                                            animationSpec = tween(120, easing = uiEaseOut),
                                            label = "osItemScale"
                                        )
                                        val itemBg by animateColorAsState(
                                            targetValue = if (isApplied) playerAccent.copy(alpha = 0.14f) else amoledSurface(Color(0xFF16161D)),
                                            animationSpec = tween(180, easing = uiEaseOut),
                                            label = "osItemBg"
                                        )
                                        val itemBorder by animateColorAsState(
                                            targetValue = if (isApplied) playerAccent else Color.White.copy(alpha = 0.07f),
                                            animationSpec = tween(180, easing = uiEaseOut),
                                            label = "osItemBorder"
                                        )

                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .graphicsLayer {
                                                    scaleX = itemScale
                                                    scaleY = itemScale
                                                }
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(itemBg)
                                                .border(BorderStroke(1.dp, itemBorder), RoundedCornerShape(8.dp))
                                                .clickable(
                                                    enabled = uiState.downloadingSubtitleId == null,
                                                    interactionSource = itemInteraction,
                                                    indication = null
                                                ) { viewModel.downloadAndApplyOpenSubtitle(item) }
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(4.dp))
                                                            .background(if (isApplied) playerAccent else Color(0xFF23232E))
                                                            .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                                    ) {
                                                        Text(
                                                            text = item.languageName,
                                                            color = if (isApplied) Color.Black else playerAccent,
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                    if (item.isHearingImpaired) {
                                                        Box(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(Color(0xFF1F1F27))
                                                                .padding(horizontal = 4.dp, vertical = 1.5.dp)
                                                        ) {
                                                            Text(
                                                                text = "SDH",
                                                                color = Color(0xFF9CA3AF),
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                    item.encoding?.let { enc ->
                                                        Text(
                                                            text = enc,
                                                            color = Color(0xFF6B7280),
                                                            fontSize = 9.5.sp
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = item.releaseName,
                                                    color = if (isApplied) playerAccent else playerAccent.inactivePlayerText,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = if (isApplied) FontWeight.SemiBold else FontWeight.Medium,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                    lineHeight = 14.5.sp
                                                )
                                            }

                                            when {
                                                isDownloading -> {
                                                    CircularProgressIndicator(
                                                        color = playerAccent,
                                                        strokeWidth = 2.dp,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                isApplied -> {
                                                    Icon(
                                                        imageVector = Icons.Default.Check,
                                                        contentDescription = "Applied",
                                                        tint = playerAccent,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                else -> {
                                                    Icon(
                                                        imageVector = Icons.Default.FileDownload,
                                                        contentDescription = "Download subtitle",
                                                        tint = Color(0xFF9CA3AF),
                                                        modifier = Modifier.size(18.dp)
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
    }

    if (isSpeedDialogOpen) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        AlertDialog(
            onDismissRequest = onDismissSpeedDialog,
            containerColor = amoledSurface(Color(0xFF121217)),
            title = {
                Text(text = "Playback Speed", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    speeds.forEach { spd ->
                        val isSelected = playbackState.playbackSpeed == spd
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) playerAccent.copy(alpha = 0.18f) else Color.Transparent)
                            .clickable {
                                viewModel.playerManager.setSpeed(spd)
                                onDismissSpeedDialog()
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
                TextButton(onClick = onDismissSpeedDialog) {
                    Text(text = appText(R.string.ap_close), color = playerAccent)
                }
            }
        )
    }

    if (uiState.playbackErrorMessage != null) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissPlaybackError() },
            containerColor = amoledSurface(Color(0xFF121217)),
            title = {
                Text(text = "Playback Error", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            },
            text = {
                Column {
                    Text(
                        text = uiState.playbackErrorMessage ?: "An error occurred during playback.",
                        color = Color(0xFF9CA3AF),
                        fontSize = 12.5.sp
                    )
                    if (uiState.pendingFallbackStream != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "A fallback stream is available. Would you like to switch?",
                            color = playerAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                if (uiState.pendingFallbackStream != null) {
                    TextButton(onClick = { viewModel.confirmFallback() }) {
                        Text(text = "Switch Stream", color = playerAccent)
                    }
                } else {
                    TextButton(onClick = { viewModel.retryCurrentStream() }) {
                        Text(text = appText(R.string.action_retry), color = playerAccent)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissPlaybackError() }) {
                    Text(text = "Dismiss", color = Color(0xFF9CA3AF))
                }
            }
        )
    }
}

private fun formatModernTime(ms: Long, showHours: Boolean = false): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0L)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (showHours || hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

@Composable
private fun PlayerProviderBadge(
    providerName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (providerName.isBlank()) return

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(
                BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                RoundedCornerShape(6.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(Color(0xFF10B981))
        )
        Text(
            text = providerName,
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.3.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}


@Composable
private fun ModernPlayerLoader(
    uiState: PlayerUiState,
    playbackState: PlayerPlaybackState,
    showBackdrop: Boolean = true,
    modifier: Modifier = Modifier
) {
    val playerAccent = LocalPlayerAccent.current
    val hasActiveStream = uiState.currentStream != null
    val isActivelyPlaying = playbackState.isPlaying && !playbackState.isBuffering
    val isReadyOrPaused = !playbackState.isBuffering && (playbackState.durationMs > 0 || playbackState.currentPositionMs > 0)

    var hasStartedPlaying by remember(uiState.currentStream?.url, uiState.seasonNumber, uiState.episodeNumber) {
        mutableStateOf(false)
    }
    LaunchedEffect(hasActiveStream, playbackState.isBuffering, playbackState.isPlaying, playbackState.durationMs, playbackState.currentPositionMs) {
        if (hasActiveStream && !playbackState.isBuffering && (playbackState.isPlaying || playbackState.durationMs > 0L || playbackState.currentPositionMs > 0L)) {
            hasStartedPlaying = true
        }
    }

    val isBusy = when {
        isActivelyPlaying -> false
        isReadyOrPaused && hasActiveStream -> false
        uiState.resolvingStreamUrl != null -> true
        !hasActiveStream -> uiState.isLoadingStreams || playbackState.isBuffering
        else -> playbackState.isBuffering
    }

    if (!isBusy) return

    val isRebufferingOverVideo = hasStartedPlaying &&
        hasActiveStream &&
        uiState.resolvingStreamUrl == null &&
        !uiState.isLoadingStreams &&
        uiState.recoveryMessage.isNullOrBlank()

    if (isRebufferingOverVideo) {
        Box(
            modifier = modifier.fillMaxSize(),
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
        return
    }

    var bufferingElapsedSeconds by remember { mutableIntStateOf(0) }
    LaunchedEffect(isBusy) {
        bufferingElapsedSeconds = 0
        while (isBusy) {
            delay(1000L)
            bufferingElapsedSeconds++
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "playerLoaderPulse")
    val borderProgress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "borderProgress"
    )

    val serverTitle = uiState.serverDisplayName ?: uiState.serverName ?: "Server"
    val isSeries = uiState.mediaType == MediaType.SERIES || uiState.mediaType == MediaType.ANIME || uiState.mediaType == MediaType.DRAMA

    val (primaryStatus, secondaryStatus) = when {
        !uiState.recoveryMessage.isNullOrBlank() -> {
            Pair("Reconnecting...", uiState.recoveryMessage)
        }
        uiState.resolvingStreamUrl != null -> {
            val mirrorTag = uiState.currentStream?.mirrorName ?: "Direct Mirror"
            Pair("Checking Host...", "Verifying $serverTitle • $mirrorTag")
        }
        !hasActiveStream && uiState.isLoadingStreams && isSeries && uiState.episodeNumber > 0 -> {
            Pair("Loading new Episode...", "Loading Episode ${uiState.episodeNumber} • $serverTitle")
        }
        !hasActiveStream && uiState.isLoadingStreams -> {
            Pair("Connecting to Server...", "Connecting to $serverTitle")
        }
        !uiState.loadingStageText.isNullOrBlank() -> {
            val sub = when {
                uiState.loadingStageText.contains("Episode", ignoreCase = true) -> {
                    "Loading Episode ${uiState.episodeNumber} • $serverTitle"
                }
                uiState.loadingStageText.contains("Host", ignoreCase = true) -> {
                    val mirrorTag = uiState.currentStream?.mirrorName ?: "Direct Mirror"
                    "Verifying $serverTitle • $mirrorTag"
                }
                uiState.loadingStageText.contains("Video", ignoreCase = true) -> {
                    val q = uiState.currentStream?.quality ?: "High-Speed Stream"
                    "Buffering $q • $serverTitle"
                }
                else -> "Connecting to $serverTitle"
            }
            Pair(uiState.loadingStageText, sub)
        }
        playbackState.isBuffering && playbackState.currentPositionMs <= 1500L -> {
            val q = uiState.currentStream?.quality ?: "High-Speed Stream"
            when {
                bufferingElapsedSeconds < 3 -> Pair("Loading Video...", "Preparing video player • $serverTitle")
                bufferingElapsedSeconds < 6 -> Pair("Buffering...", "Buffering $q • $serverTitle")
                else -> Pair("Optimizing Buffer...", "Connecting high-speed stream • $serverTitle")
            }
        }
        playbackState.isBuffering -> {
            val q = uiState.currentStream?.quality ?: "High-Speed Stream"
            when {
                bufferingElapsedSeconds < 3 -> Pair("Loading Video...", "Buffering $q • $serverTitle")
                else -> Pair("Buffering...", "Optimizing buffer with $serverTitle")
            }
        }
        else -> Pair("Loading...", "Please wait a moment")
    }

    val backdropImage = uiState.backdropUrl?.takeIf { it.isNotBlank() }
        ?: uiState.episodeStillUrl?.takeIf { it.isNotBlank() }
        ?: uiState.posterUrl?.takeIf { it.isNotBlank() }
    val shouldShowBackdrop = showBackdrop && !backdropImage.isNullOrBlank() && !isReadyOrPaused

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (shouldShowBackdrop) 0f else 0.5f)),
        contentAlignment = Alignment.Center
    ) {
        if (shouldShowBackdrop) {
            AsyncImage(
                model = backdropImage,
                contentDescription = uiState.mediaTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
            )
        }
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
                .padding(horizontal = 26.dp, vertical = 20.dp)
        ) {
            var isLogoError by remember(uiState.logoUrl) { mutableStateOf(false) }
            if (!uiState.logoUrl.isNullOrBlank() && !isLogoError) {
                AsyncImage(
                    model = uiState.logoUrl,
                    contentDescription = uiState.mediaTitle,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .widthIn(max = 190.dp)
                        .heightIn(min = 34.dp, max = 64.dp),
                    onError = { isLogoError = true }
                )
            } else {
                CircularProgressIndicator(
                    modifier = Modifier.size(40.dp),
                    color = playerAccent,
                    strokeWidth = 3.dp
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = primaryStatus,
                color = Color.White,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.3.sp
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = secondaryStatus,
                color = Color(0xFF9CA3AF),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
        MediaSegmentType.CREDITS -> if (hasNextEpisode && segment.endMs == null) "Next Episode" else "Skip Credits"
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
                        interactionSource = remember { MutableInteractionSource() },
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
private fun PlayerAutoSkipNoticePill(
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
private fun ModernEmptyStreamsOverlay(
    uiState: PlayerUiState,
    onOpenServers: () -> Unit,
    modifier: Modifier = Modifier
) {
    val playerAccent = LocalPlayerAccent.current
    if (uiState.currentStream != null || uiState.isLoadingStreams || uiState.resolvingStreamUrl != null || uiState.availableStreams.isNotEmpty()) {
        return
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(amoledSurface(Color(0xE610131A)))
                .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.09f)), RoundedCornerShape(18.dp))
                .padding(horizontal = 28.dp, vertical = 24.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = null,
                tint = Color(0xFFEF5350),
                modifier = Modifier.size(36.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No Streams Found",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "No stream sources found on ${uiState.selectedServer.displayName}",
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(playerAccent)
                    .clickable(onClick = onOpenServers)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text(
                    text = "Switch Server",
                    color = playerAccent.contrastInk,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
internal fun applyPlayerSubtitleStyle(
    playerView: PlayerView?,
    fontSizeSp: Float,
    textColorKey: String,
    edgeTypeKey: String,
    edgeColorKey: String,
    bgOpacity: Int,
    isBold: Boolean
) {
    val subView = playerView?.subtitleView ?: return
    val fgColor = when (textColorKey.uppercase()) {
        "YELLOW" -> android.graphics.Color.rgb(250, 204, 21)
        "CYAN" -> android.graphics.Color.rgb(34, 211, 238)
        "GREEN" -> android.graphics.Color.rgb(74, 222, 128)
        else -> android.graphics.Color.WHITE
    }
    val edgeColor = when (edgeColorKey.uppercase()) {
        "DARK_GRAY" -> android.graphics.Color.rgb(51, 51, 51)
        "NAVY" -> android.graphics.Color.rgb(15, 23, 42)
        "WHITE" -> android.graphics.Color.WHITE
        else -> android.graphics.Color.BLACK
    }
    val edgeType = when (edgeTypeKey.uppercase()) {
        "DROP_SHADOW" -> CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW
        "RAISED" -> CaptionStyleCompat.EDGE_TYPE_RAISED
        "DEPRESSED" -> CaptionStyleCompat.EDGE_TYPE_DEPRESSED
        "NONE" -> CaptionStyleCompat.EDGE_TYPE_NONE
        else -> CaptionStyleCompat.EDGE_TYPE_OUTLINE
    }
    val bgAlpha = (bgOpacity.coerceIn(0, 100) * 255) / 100
    val bgColor = if (bgAlpha == 0) {
        android.graphics.Color.TRANSPARENT
    } else {
        android.graphics.Color.argb(bgAlpha, 0, 0, 0)
    }
    val typeface = if (isBold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
    subView.setApplyEmbeddedStyles(false)
    subView.setApplyEmbeddedFontSizes(false)
    subView.setStyle(
        CaptionStyleCompat(
            fgColor,
            bgColor,
            android.graphics.Color.TRANSPARENT,
            edgeType,
            edgeColor,
            typeface
        )
    )
    subView.setFixedTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, fontSizeSp)
}

@Composable
private fun ModernPlayerSettingsModal(
    viewModel: PlayerViewModel,
    onDismiss: () -> Unit
) {
    ModernPlayerSettingsModal(
        prefs = viewModel.preferencesManager,
        onDismiss = onDismiss,
        onAutoPlayNextChanged = { viewModel.updateAutoPlayNextEpisode(it) },
        onAutoSkipIntroChanged = { viewModel.updateAutoSkipIntro(it) },
        onAutoSkipCreditsChanged = { viewModel.updateAutoSkipCredits(it) },
        onSubtitlesByDefaultChanged = { viewModel.updateSubtitlesByDefault(it) },
        onShowPlayerBackdropChanged = { viewModel.updateShowPlayerBackdrop(it) },
        onDefaultSpeedChanged = { viewModel.updateDefaultPlaybackSpeed(it) },
        onPreferredAudioChanged = { viewModel.updatePreferredAudioLanguage(it) },
        onPreferredSubtitleChanged = { viewModel.updatePreferredSubtitleLanguage(it) }
    )
}

@Composable
internal fun ModernPlayerSettingsModal(
    prefs: com.sumanonline.sumanmovies.data.local.AppPreferencesManager,
    onDismiss: () -> Unit,
    onAutoPlayNextChanged: (Boolean) -> Unit = { prefs.setAutoPlayNextEpisode(it) },
    onAutoSkipIntroChanged: (Boolean) -> Unit = { prefs.setAutoSkipIntro(it) },
    onAutoSkipCreditsChanged: (Boolean) -> Unit = { prefs.setAutoSkipCredits(it) },
    onSubtitlesByDefaultChanged: (Boolean) -> Unit = { prefs.setSubtitlesByDefault(it) },
    onShowPlayerBackdropChanged: (Boolean) -> Unit = { prefs.setShowPlayerBackdrop(it) },
    onDefaultSpeedChanged: (Float) -> Unit = { prefs.setDefaultPlaybackSpeed(it) },
    onPreferredAudioChanged: (String) -> Unit = { prefs.setPreferredAudioLanguage(it) },
    onPreferredSubtitleChanged: (String) -> Unit = { prefs.setPreferredSubtitleLanguage(it) }
) {
    val playerAccent = LocalPlayerAccent.current
    val preferredAudio by prefs.preferredAudioLanguage.collectAsState()
    val preferredSub by prefs.preferredSubtitleLanguage.collectAsState()
    val subtitlesByDefault by prefs.subtitlesByDefault.collectAsState()
    val defaultSpeed by prefs.defaultPlaybackSpeed.collectAsState()
    val autoPlayNext by prefs.autoPlayNextEpisode.collectAsState()
    val autoSkipIntro by prefs.autoSkipIntro.collectAsState()
    val autoSkipCredits by prefs.autoSkipCredits.collectAsState()
    val showPlayerBackdrop by prefs.showPlayerBackdrop.collectAsState()

    val subFontSizeSp by prefs.subtitleFontSizeSp.collectAsState()
    val subTextColor by prefs.subtitleTextColor.collectAsState()
    val subEdgeType by prefs.subtitleEdgeType.collectAsState()
    val subEdgeColor by prefs.subtitleEdgeColor.collectAsState()
    val subBgOpacity by prefs.subtitleBackgroundOpacity.collectAsState()
    val subBoldText by prefs.subtitleBoldText.collectAsState()

    val audioOptions = listOf("English", "Japanese", "Hindi", "Spanish", "French", "Arabic", "Korean", "German")
    val subtitleOptions = listOf("English", "Japanese", "Hindi", "Spanish", "French", "Arabic", "Korean", "None")
    val speedOptions = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
    val fontSizeOptions = listOf("Small" to 14f, "Medium" to 18f, "Large" to 22f, "XL" to 26f)
    val textColorOptions = listOf(
        Triple("WHITE", "White", Color.White),
        Triple("YELLOW", "Yellow", Color(0xFFFACC15)),
        Triple("CYAN", "Cyan", Color(0xFF22D3EE)),
        Triple("GREEN", "Green", Color(0xFF4ADE80))
    )
    val edgeTypeOptions = listOf(
        "OUTLINE" to "Outline",
        "DROP_SHADOW" to "Shadow",
        "RAISED" to "Raised",
        "DEPRESSED" to "Depressed",
        "NONE" to "None"
    )
    val edgeColorOptions = listOf(
        Triple("BLACK", "Black", Color.Black),
        Triple("DARK_GRAY", "Charcoal", Color(0xFF333333)),
        Triple("NAVY", "Navy", Color(0xFF0F172A)),
        Triple("WHITE", "White", Color.White)
    )
    val bgOpacityOptions = listOf("None" to 0, "35%" to 35, "65%" to 65, "85%" to 85)

    val previewFg = when (subTextColor.uppercase()) {
        "YELLOW" -> Color(0xFFFACC15)
        "CYAN" -> Color(0xFF22D3EE)
        "GREEN" -> Color(0xFF4ADE80)
        else -> Color.White
    }
    val previewEdge = when (subEdgeColor.uppercase()) {
        "DARK_GRAY" -> Color(0xFF333333)
        "NAVY" -> Color(0xFF0F172A)
        "WHITE" -> Color.White
        else -> Color.Black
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
                .width(420.dp)
                .align(Alignment.CenterEnd)
                .background(darkDrawerBg)
                .border(BorderStroke(1.dp, Color(0xFF1F1F27)), RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Player Settings",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Audio, subtitles, automation & caption style",
                            color = Color(0xFF94A3B8),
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

                Spacer(modifier = Modifier.height(10.dp))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PlayerSettingsSectionHeader("PLAYBACK & AUTOMATION")

                    PlayerSettingsToggleRow(
                        title = "Auto-Play Next Episode",
                        subtitle = "Automatically start the next episode when current ends",
                        checked = autoPlayNext,
                        onCheckedChange = onAutoPlayNextChanged
                    )

                    PlayerSettingsToggleRow(
                        title = "Auto-Skip Intro",
                        subtitle = "Automatically jump past opening credits when detected",
                        checked = autoSkipIntro,
                        onCheckedChange = onAutoSkipIntroChanged
                    )

                    PlayerSettingsToggleRow(
                        title = "Auto-Skip Outro / Credits",
                        subtitle = "Skip ending sequence or trigger next episode early",
                        checked = autoSkipCredits,
                        onCheckedChange = onAutoSkipCreditsChanged
                    )

                    PlayerSettingsToggleRow(
                        title = "Subtitles On by Default",
                        subtitle = "Show subtitles automatically when playback starts",
                        checked = subtitlesByDefault,
                        onCheckedChange = onSubtitlesByDefaultChanged
                    )

                    PlayerSettingsToggleRow(
                        title = "Backdrop Image",
                        subtitle = "Show backdrop poster on player while loading instead of black screen",
                        checked = showPlayerBackdrop,
                        onCheckedChange = onShowPlayerBackdropChanged
                    )

                    PlayerSettingsChoiceRow(
                        label = "Default Playback Speed",
                        options = speedOptions.map { sp -> "${if (sp == 1.0f) "1" else sp}x" to sp },
                        selected = defaultSpeed,
                        onSelect = onDefaultSpeedChanged
                    )

                    PlayerSettingsSectionHeader("DEFAULT TRACK PREFERENCES")

                    PlayerSettingsChoiceRow(
                        label = "Default Audio Language",
                        options = audioOptions.map { it to it },
                        selected = preferredAudio,
                        onSelect = onPreferredAudioChanged
                    )

                    PlayerSettingsChoiceRow(
                        label = "Default Subtitle Language",
                        options = subtitleOptions.map { it to it },
                        selected = preferredSub,
                        onSelect = onPreferredSubtitleChanged
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerSettingsSectionHeader("SUBTITLE APPEARANCE")
                        Text(
                            text = appText(R.string.action_reset),
                            color = playerAccent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { prefs.resetSubtitleStyle() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF1A1C26), Color(0xFF242838), Color(0xFF1A1C26))
                                )
                            )
                            .border(BorderStroke(1.dp, Color(0xFF2A2D3D)), RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color.Black.copy(alpha = (subBgOpacity / 100f).coerceIn(0f, 1f)))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Sample Subtitle Preview",
                                style = TextStyle(
                                    color = previewFg,
                                    fontSize = subFontSizeSp.coerceIn(13f, 22f).sp,
                                    fontWeight = if (subBoldText) FontWeight.Bold else FontWeight.Medium,
                                    shadow = if (subEdgeType == "NONE") null else Shadow(
                                        color = previewEdge,
                                        offset = if (subEdgeType == "DROP_SHADOW") Offset(2.5f, 2.5f) else Offset(0f, 0f),
                                        blurRadius = if (subEdgeType == "OUTLINE") 5f else 3f
                                    )
                                )
                            )
                        }
                    }

                    PlayerSettingsChoiceRow(
                        label = "Text Size",
                        options = fontSizeOptions,
                        selected = subFontSizeSp,
                        onSelect = { prefs.setSubtitleFontSizeSp(it) }
                    )

                    PlayerSettingsColorRow(
                        label = "Subtitle Text Color",
                        options = textColorOptions,
                        selectedKey = subTextColor,
                        onSelect = { prefs.setSubtitleTextColor(it) }
                    )

                    PlayerSettingsChoiceRow(
                        label = "Outline / Edge Style",
                        options = edgeTypeOptions.map { it.second to it.first },
                        selected = subEdgeType,
                        onSelect = { prefs.setSubtitleEdgeType(it) }
                    )

                    PlayerSettingsColorRow(
                        label = "Outline / Edge Color",
                        options = edgeColorOptions,
                        selectedKey = subEdgeColor,
                        onSelect = { prefs.setSubtitleEdgeColor(it) }
                    )

                    PlayerSettingsChoiceRow(
                        label = "Background Box Opacity",
                        options = bgOpacityOptions,
                        selected = subBgOpacity,
                        onSelect = { prefs.setSubtitleBackgroundOpacity(it) }
                    )

                    PlayerSettingsToggleRow(
                        title = "Bold Subtitle Text",
                        subtitle = "Render captions with heavier stroke weight",
                        checked = subBoldText,
                        onCheckedChange = { prefs.setSubtitleBoldText(it) }
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }
}

@Composable
private fun PlayerSettingsSectionHeader(title: String) {
    val playerAccent = LocalPlayerAccent.current
    Text(
        text = title,
        color = playerAccent,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp
    )
}

@Composable
private fun PlayerSettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val playerAccent = LocalPlayerAccent.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(amoledSurface(Color(0xFF181922)))
            .border(BorderStroke(1.dp, Color(0xFF232532)), RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = Color(0xFF94A3B8),
                fontSize = 10.5.sp
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = playerAccent,
                uncheckedThumbColor = Color(0xFF94A3B8),
                uncheckedTrackColor = Color(0xFF2A2D3D)
            )
        )
    }
}

@Composable
private fun <T> PlayerSettingsChoiceRow(
    label: String,
    options: List<Pair<String, T>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val playerAccent = LocalPlayerAccent.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (title, value) ->
                val isSelected = if (value is String && selected is String) {
                    value.equals(selected, ignoreCase = true)
                } else {
                    value == selected
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) playerAccent.copy(alpha = 0.2f) else amoledSurface(Color(0xFF181922)))
                        .border(
                            BorderStroke(1.dp, if (isSelected) playerAccent else Color(0xFF2A2D3D)),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelect(value) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = title,
                        color = if (isSelected) playerAccent else playerAccent.inactivePlayerText,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerSettingsColorRow(
    label: String,
    options: List<Triple<String, String, Color>>,
    selectedKey: String,
    onSelect: (String) -> Unit
) {
    val playerAccent = LocalPlayerAccent.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (key, title, swatch) ->
                val isSelected = key.equals(selectedKey, ignoreCase = true)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) playerAccent.copy(alpha = 0.2f) else amoledSurface(Color(0xFF181922)))
                        .border(
                            BorderStroke(1.dp, if (isSelected) playerAccent else Color(0xFF2A2D3D)),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onSelect(key) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.45f)), CircleShape)
                    )
                    Text(
                        text = title,
                        color = if (isSelected) playerAccent else playerAccent.inactivePlayerText,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

private fun normalizeCompactQualityBadge(rawQuality: String, fallbackBucket: String): String {
    val q = rawQuality.trim().lowercase()
    return when {
        q.contains("2160") || q.contains("4k") || q.contains("uhd") -> "4K"
        q.contains("1440") || q.contains("2k") || q.contains("qhd") -> "1440p"
        q.contains("1080") || q.contains("full hd") || q.contains("fhd") -> "1080p"
        q.contains("720") -> "720p"
        q.contains("480") -> "480p"
        q.contains("360") -> "360p"
        q.contains("240") -> "240p"
        q.contains("auto") -> "Auto"
        fallbackBucket.isNotBlank() -> fallbackBucket
        rawQuality.isNotBlank() -> rawQuality.replace(Regex("""(?i)\s*(full\s*hd|ultra\s*hd|fhd|uhd|hd|sd)\b"""), "").trim().ifBlank { "HD" }
        else -> "HD"
    }
}

@OptIn(UnstableApi::class)
internal enum class PlayerResizeOption(
    val label: String,
    val exoResizeMode: Int,
    val scaleFactor: Float
) {
    FIT_TO_SCREEN("FIT TO SCREEN", AspectRatioFrameLayout.RESIZE_MODE_FIT, 1f),
    STRETCH("STRETCH", AspectRatioFrameLayout.RESIZE_MODE_FILL, 1f),
    CROP("CROP", AspectRatioFrameLayout.RESIZE_MODE_ZOOM, 1f),
    PERCENT_100("100%", AspectRatioFrameLayout.RESIZE_MODE_FIT, 0.84f)
}

@Composable
internal fun PlayerResizeModeIcon(
    option: PlayerResizeOption,
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    AnimatedContent(
        targetState = option,
        transitionSpec = {
            (fadeIn(tween(120)) + scaleIn(initialScale = 0.82f, animationSpec = tween(120))) togetherWith
                (fadeOut(tween(100)) + scaleOut(targetScale = 0.86f, animationSpec = tween(100)))
        },
        label = "resize_icon_swap"
    ) { mode ->
        androidx.compose.foundation.Canvas(modifier = modifier) {
            val stroke = 1.7.dp.toPx()
            val w = size.width
            val h = size.height
            val padX = w * 0.08f
            val padY = h * 0.14f
            val rectW = w - padX * 2f
            val rectH = h - padY * 2f
            val corner = androidx.compose.ui.geometry.CornerRadius(2.4.dp.toPx(), 2.4.dp.toPx())
            val style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)

            drawRoundRect(
                color = tint,
                topLeft = androidx.compose.ui.geometry.Offset(padX, padY),
                size = androidx.compose.ui.geometry.Size(rectW, rectH),
                cornerRadius = corner,
                style = style
            )

            when (mode) {
                PlayerResizeOption.FIT_TO_SCREEN -> {
                    val cy = h / 2f
                    val leftTip = padX + rectW * 0.18f
                    val rightTip = padX + rectW * 0.82f
                    val ah = rectH * 0.22f
                    drawLine(tint, androidx.compose.ui.geometry.Offset(leftTip, cy), androidx.compose.ui.geometry.Offset(rightTip, cy), stroke)
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(leftTip + ah * 0.9f, cy - ah)
                        lineTo(leftTip, cy)
                        lineTo(leftTip + ah * 0.9f, cy + ah)
                        moveTo(rightTip - ah * 0.9f, cy - ah)
                        lineTo(rightTip, cy)
                        lineTo(rightTip - ah * 0.9f, cy + ah)
                    }
                    drawPath(p, tint, style = style)
                }
                PlayerResizeOption.STRETCH -> {
                    val cx = w / 2f
                    val cy = h / 2f
                    val lx = padX + rectW * 0.16f
                    val rx = padX + rectW * 0.84f
                    val ty = padY + rectH * 0.18f
                    val by = padY + rectH * 0.82f
                    val ah = rectH * 0.16f
                    drawLine(tint, androidx.compose.ui.geometry.Offset(lx, cy), androidx.compose.ui.geometry.Offset(rx, cy), stroke * 0.9f)
                    drawLine(tint, androidx.compose.ui.geometry.Offset(cx, ty), androidx.compose.ui.geometry.Offset(cx, by), stroke * 0.9f)
                    val p = androidx.compose.ui.graphics.Path().apply {
                        moveTo(lx + ah, cy - ah * 0.8f)
                        lineTo(lx, cy)
                        lineTo(lx + ah, cy + ah * 0.8f)
                        moveTo(rx - ah, cy - ah * 0.8f)
                        lineTo(rx, cy)
                        lineTo(rx - ah, cy + ah * 0.8f)
                        moveTo(cx - ah * 0.8f, ty + ah)
                        lineTo(cx, ty)
                        lineTo(cx + ah * 0.8f, ty + ah)
                        moveTo(cx - ah * 0.8f, by - ah)
                        lineTo(cx, by)
                        lineTo(cx + ah * 0.8f, by - ah)
                    }
                    drawPath(p, tint, style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke * 0.9f))
                }
                PlayerResizeOption.CROP -> {
                    val innerPadX = rectW * 0.18f
                    val innerPadY = rectH * 0.22f
                    drawRect(
                        color = tint,
                        topLeft = androidx.compose.ui.geometry.Offset(padX + innerPadX, padY + innerPadY),
                        size = androidx.compose.ui.geometry.Size(rectW - innerPadX * 2f, rectH - innerPadY * 2f),
                        style = style
                    )
                }
                PlayerResizeOption.PERCENT_100 -> {
                    val innerW = rectW * 0.44f
                    val innerH = rectH * 0.46f
                    drawRoundRect(
                        color = tint,
                        topLeft = androidx.compose.ui.geometry.Offset((w - innerW) / 2f, (h - innerH) / 2f),
                        size = androidx.compose.ui.geometry.Size(innerW, innerH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.2.dp.toPx(), 1.2.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
internal fun BoxScope.ResizeModeFeedbackOverlay(
    visible: Boolean,
    option: PlayerResizeOption
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(130)) + scaleIn(initialScale = 0.92f, animationSpec = tween(140)),
        exit = fadeOut(tween(260)) + scaleOut(targetScale = 0.96f, animationSpec = tween(240)),
        modifier = Modifier.align(Alignment.Center)
    ) {
        Text(
            text = option.label,
            color = Color.White,
            fontSize = 36.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.2.sp,
            style = androidx.compose.ui.text.TextStyle(
                shadow = androidx.compose.ui.graphics.Shadow(
                    color = Color.Black.copy(alpha = 0.65f),
                    offset = androidx.compose.ui.geometry.Offset(0f, 3f),
                    blurRadius = 10f
                )
            )
        )
    }
}

private fun extractStreamDomainBadge(url: String): String? {
    val host = try {
        android.net.Uri.parse(url).host?.lowercase()?.trim()?.removePrefix("www.")
    } catch (_: Throwable) {
        null
    } ?: return null
    if (host.isBlank()) return null
    return when {
        host == "r2.dev" || host.endsWith(".r2.dev") || host.endsWith(".r2.cloudflarestorage.com") -> "R2"
        host == "video-downloads.googleusercontent.com" || host.endsWith(".googleusercontent.com") -> "google"
        host == "megaplay.buzz" || host.endsWith(".megaplay.buzz") -> "megaplay"
        host == "flixcloud.cc" || host.endsWith(".flixcloud.cc") -> "flixcloud"
        host == "spacedl.top" || host.endsWith(".spacedl.top") -> "spacedl"
        else -> {
            val parts = host.split('.').filter { it.isNotBlank() }
            if (parts.size >= 2) parts[parts.size - 2] else host
        }
    }
}
