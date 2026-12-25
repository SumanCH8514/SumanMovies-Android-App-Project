package com.sumanonline.sumanmovies.ui.screens.downloader

import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.ui.theme.amoledSurface

import com.sumanonline.sumanmovies.ui.components.BrandFooterWatermark
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.downloader.YtdlAudioExt
import com.sumanonline.sumanmovies.data.remote.downloader.YtdlCustomOptionsResult
import com.sumanonline.sumanmovies.data.remote.downloader.YtdlFormatOption
import com.sumanonline.sumanmovies.data.remote.downloader.YtdlLolClient
import com.sumanonline.sumanmovies.data.remote.downloader.YtdlMediaMode
import com.sumanonline.sumanmovies.data.remote.downloader.YtdlQuality
import com.sumanonline.sumanmovies.data.remote.downloader.YtdlSession
import com.sumanonline.sumanmovies.data.remote.downloader.YtdlTaskUpdate
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class DownloadUiPhase {
    IDLE,
    INITIALIZING,
    PROCESSING,
    READY,
    ERROR
}

@Composable
fun YouTubeDownloaderScreen(
    isShortsMode: Boolean = false,
    platformId: String = if (isShortsMode) "youtube_shorts" else "youtube",
    initialUrl: String = "",
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val client = remember { YtdlLolClient() }
    val resolvedPlatform = remember(platformId, isShortsMode) {
        when (platformId.lowercase()) {
            "instagram" -> "instagram"
            "facebook" -> "facebook"
            "twitter" -> "twitter"
            "youtube_shorts" -> "youtube_shorts"
            else -> if (isShortsMode) "youtube_shorts" else "youtube"
        }
    }
    val brandRed = when (resolvedPlatform) {
        "instagram" -> Color(0xFFE1306C)
        "facebook" -> Color(0xFF1877F2)
        "twitter" -> Color.White
        "youtube_shorts" -> Color(0xFFFF1744)
        else -> Color(0xFFFF0000)
    }
    val onBrandAccent = if (resolvedPlatform == "twitter") Color.Black else Color.White
    val platformTitle = when (resolvedPlatform) {
        "instagram" -> "Instagram Downloader"
        "facebook" -> "Facebook Downloader"
        "twitter" -> "Twitter / X Downloader"
        "youtube_shorts" -> "YouTube Shorts"
        else -> "YouTube Downloader"
    }
    val platformSubtitle = when (resolvedPlatform) {
        "instagram" -> "Reels, stories & videos • Powered by ytdl"
        "facebook" -> "Reels, Watch & HD videos • Powered by ytdl"
        "twitter" -> "Videos, clips & GIFs • Powered by ytdl"
        else -> "MP4 video & MP3 music • Powered by ytdl"
    }
    val platformLogoRes = when (resolvedPlatform) {
        "instagram" -> R.drawable.ic_brand_instagram
        "facebook" -> R.drawable.ic_brand_facebook
        "twitter" -> R.drawable.ic_brand_x_twitter
        "youtube_shorts" -> R.drawable.ic_brand_youtube_shorts
        else -> R.drawable.ic_brand_youtube
    }
    val urlPlaceholder = when (resolvedPlatform) {
        "instagram" -> "https://instagram.com/reel/... or /p/..."
        "facebook" -> "https://facebook.com/watch/... or fb.watch/..."
        "twitter" -> "https://x.com/.../status/..."
        "youtube_shorts" -> "https://youtube.com/shorts/..."
        else -> "https://youtu.be/... or youtube.com/watch?v=..."
    }
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp

    var urlInput by remember { mutableStateOf(initialUrl) }
    LaunchedEffect(initialUrl) {
        if (initialUrl.isNotBlank() && initialUrl != urlInput) {
            urlInput = initialUrl
        }
    }
    var isInputFocused by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf(YtdlMediaMode.VIDEO) }
    var selectedAudioExt by remember { mutableStateOf(YtdlAudioExt.MP3) }
    var selectedQuality by remember { mutableStateOf(YtdlQuality.BEST) }

    var phase by remember { mutableStateOf(DownloadUiPhase.IDLE) }
    var progressPercent by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("Ready to fetch media") }
    var readyTitle by remember { mutableStateOf("") }
    var readyUrl by remember { mutableStateOf("") }
    var readyExt by remember { mutableStateOf("MP4") }
    var readyQualityLabel by remember { mutableStateOf("High") }
    var errorMessage by remember { mutableStateOf("") }
    var isSavingToManager by remember { mutableStateOf(false) }
    var activeTaskId by remember { mutableStateOf<String?>(null) }
    var activeSession by remember { mutableStateOf<YtdlSession?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    var isPullingOptions by remember { mutableStateOf(false) }
    var customOptions by remember { mutableStateOf<YtdlCustomOptionsResult?>(null) }
    var selectedCustomVideo by remember { mutableStateOf<YtdlFormatOption?>(null) }
    var selectedCustomAudio by remember { mutableStateOf<YtdlFormatOption?>(null) }

    val videoId = remember(urlInput) { YtdlLolClient.extractYouTubeVideoId(urlInput) }
    var socialThumbUrl by remember { mutableStateOf<String?>(null) }
    var socialTitle by remember { mutableStateOf<String?>(null) }
    var isLoadingPreview by remember { mutableStateOf(false) }

    LaunchedEffect(urlInput) {
        val trimmed = urlInput.trim()
        if (videoId != null) {
            socialThumbUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"
            socialTitle = null
            isLoadingPreview = false
            return@LaunchedEffect
        }
        if (!YtdlLolClient.isValidUrl(trimmed)) {
            socialThumbUrl = null
            socialTitle = null
            isLoadingPreview = false
            return@LaunchedEffect
        }
        isLoadingPreview = true
        delay(350L)
        val meta = client.fetchSocialPreview(trimmed)
        socialThumbUrl = meta?.thumbnailUrl
        socialTitle = meta?.title
        isLoadingPreview = false
    }

    val thumbUrl = remember(videoId, socialThumbUrl) {
        videoId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" } ?: socialThumbUrl
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (progressPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(260),
        label = "ytdlProgressBar"
    )

    val isWorking = phase == DownloadUiPhase.INITIALIZING || phase == DownloadUiPhase.PROCESSING

    DisposableEffect(Unit) {
        onDispose {
            activeJob?.cancel()
        }
    }

    suspend fun runTaskPolling(
        taskId: String,
        session: YtdlSession,
        targetExt: String,
        qualityLabel: String
    ) {
        activeTaskId = taskId
        phase = DownloadUiPhase.PROCESSING
        statusText = "Connected to worker..."
        if (progressPercent < 8f) progressPercent = 8f

        var attempts = 0
        val maxAttempts = 300
        while (attempts < maxAttempts) {
            delay(450L)
            attempts++
            when (val update = client.pollTaskStatus(taskId, session)) {
                is YtdlTaskUpdate.Progress -> {
                    val nextPct = update.percent.coerceIn(progressPercent, 99f)
                    progressPercent = nextPct
                    statusText = update.status
                }
                is YtdlTaskUpdate.Success -> {
                    progressPercent = 100f
                    readyTitle = update.title
                    readyUrl = update.downloadUrl
                    readyExt = (update.ext ?: targetExt).uppercase()
                    readyQualityLabel = qualityLabel
                    statusText = "Complete"
                    phase = DownloadUiPhase.READY
                    return
                }
                is YtdlTaskUpdate.Failure -> {
                    phase = DownloadUiPhase.ERROR
                    errorMessage = update.message
                    return
                }
                YtdlTaskUpdate.Pending -> {
                    if (progressPercent < 28f && attempts % 2 == 0) {
                        progressPercent = (progressPercent + 1.5f).coerceAtMost(28f)
                        statusText = if (attempts < 6) "Queued on worker..." else "Extracting stream info..."
                    }
                }
            }
        }
        phase = DownloadUiPhase.ERROR
        errorMessage = "Request timed out. Please try again."
    }

    fun startQuickDownloadWorkflow() {
        val targetUrl = urlInput.trim()
        if (!YtdlLolClient.isValidUrl(targetUrl)) {
            Toast.makeText(context, "Please paste a valid YouTube URL", Toast.LENGTH_SHORT).show()
            return
        }
        activeJob?.cancel()
        phase = DownloadUiPhase.INITIALIZING
        progressPercent = 3f
        statusText = "Establishing session..."
        errorMessage = ""
        readyTitle = ""
        readyUrl = ""

        val useDirectAudioExt = selectedMode == YtdlMediaMode.AUDIO && selectedAudioExt != YtdlAudioExt.MP3

        activeJob = scope.launch {
            val session = client.fetchSession().getOrElse { err ->
                phase = DownloadUiPhase.ERROR
                errorMessage = err.message ?: "Unable to connect"
                return@launch
            }
            activeSession = session

            if (useDirectAudioExt) {
                progressPercent = 12f
                statusText = "Finding ${selectedAudioExt.label} audio stream..."
                val opts = client.fetchCustomOptions(targetUrl, session).getOrElse { err ->
                    phase = DownloadUiPhase.ERROR
                    errorMessage = err.message ?: "Unable to fetch ${selectedAudioExt.label} format"
                    return@launch
                }
                activeSession = opts.session
                val match = opts.audioOptions.firstOrNull { it.ext.equals(selectedAudioExt.ext, ignoreCase = true) }
                    ?: opts.audioOptions.firstOrNull()
                if (match == null) {
                    phase = DownloadUiPhase.ERROR
                    errorMessage = "No ${selectedAudioExt.label} stream available for this link"
                    return@launch
                }
                progressPercent = 36f
                statusText = "Preparing ${match.ext.uppercase()} link..."
                val result = client.requestSingleFormatUrl(targetUrl, match, opts.session).getOrElse { err ->
                    phase = DownloadUiPhase.ERROR
                    errorMessage = err.message ?: "Failed to prepare ${selectedAudioExt.label}"
                    return@launch
                }
                if (result.startsWith("TASK:")) {
                    runTaskPolling(result.removePrefix("TASK:"), opts.session, match.ext, "${match.ext.uppercase()} · ${match.size}")
                } else {
                    progressPercent = 100f
                    readyTitle = opts.title
                    readyUrl = result
                    readyExt = match.ext.uppercase()
                    readyQualityLabel = match.size
                    statusText = "Complete"
                    phase = DownloadUiPhase.READY
                }
                return@launch
            }

            progressPercent = 6f
            statusText = if (selectedMode == YtdlMediaMode.AUDIO) {
                "Starting MP3 conversion worker..."
            } else {
                "Starting ${selectedQuality.label} MP4 worker..."
            }

            val taskId = client.initiateDownload(
                url = targetUrl,
                mode = selectedMode,
                quality = selectedQuality,
                session = session
            ).getOrElse { err ->
                phase = DownloadUiPhase.ERROR
                errorMessage = err.message ?: "Unable to start download job"
                return@launch
            }

            val outExt = if (selectedMode == YtdlMediaMode.AUDIO) selectedAudioExt.ext else "mp4"
            runTaskPolling(taskId, session, outExt, selectedQuality.label)
        }
    }

    fun pullCustomOptionsWorkflow() {
        val targetUrl = urlInput.trim()
        if (!YtdlLolClient.isValidUrl(targetUrl)) {
            Toast.makeText(context, "Please paste a valid YouTube URL first", Toast.LENGTH_SHORT).show()
            return
        }
        isPullingOptions = true
        errorMessage = ""
        phase = DownloadUiPhase.IDLE
        scope.launch {
            try {
                val session = activeSession ?: client.fetchSession().getOrElse { err ->
                    phase = DownloadUiPhase.ERROR
                    errorMessage = err.message ?: "Unable to connect"
                    return@launch
                }
                val result = client.fetchCustomOptions(targetUrl, session).getOrElse { err ->
                    phase = DownloadUiPhase.ERROR
                    errorMessage = err.message ?: "Failed to pull custom options"
                    return@launch
                }
                activeSession = result.session
                customOptions = result
                selectedCustomVideo = result.videoOptions.firstOrNull()
                selectedCustomAudio = result.audioOptions.firstOrNull()
            } finally {
                isPullingOptions = false
            }
        }
    }

    fun downloadSingleCustomFormat(option: YtdlFormatOption) {
        val targetUrl = urlInput.trim()
        val session = activeSession ?: return
        activeJob?.cancel()
        phase = DownloadUiPhase.INITIALIZING
        progressPercent = 18f
        statusText = "Preparing ${option.ext.uppercase()} stream..."
        activeJob = scope.launch {
            val res = client.requestSingleFormatUrl(targetUrl, option, session).getOrElse { err ->
                phase = DownloadUiPhase.ERROR
                errorMessage = err.message ?: "Failed to prepare format"
                return@launch
            }
            if (res.startsWith("TASK:")) {
                runTaskPolling(res.removePrefix("TASK:"), session, option.ext, if (option.isVideo) option.resolution else option.size)
            } else {
                progressPercent = 100f
                readyTitle = customOptions?.title ?: "YouTube Media"
                readyUrl = res
                readyExt = option.ext.uppercase()
                readyQualityLabel = if (option.isVideo) "${option.resolution} · ${option.size}" else option.size
                phase = DownloadUiPhase.READY
            }
        }
    }

    fun startMixAndDownload() {
        val vOpt = selectedCustomVideo ?: return
        val aOpt = selectedCustomAudio ?: return
        val targetUrl = urlInput.trim()
        val session = activeSession ?: return
        activeJob?.cancel()
        phase = DownloadUiPhase.INITIALIZING
        progressPercent = 10f
        statusText = "Mixing ${vOpt.resolution} ${vOpt.ext.uppercase()} + ${aOpt.ext.uppercase()}..."
        activeJob = scope.launch {
            val res = client.startMixDownload(targetUrl, vOpt, aOpt, session).getOrElse { err ->
                phase = DownloadUiPhase.ERROR
                errorMessage = err.message ?: "Mix failed"
                return@launch
            }
            if (res.startsWith("TASK:")) {
                runTaskPolling(res.removePrefix("TASK:"), session, "mp4", "${vOpt.resolution} + ${aOpt.ext.uppercase()}")
            } else {
                progressPercent = 100f
                readyTitle = customOptions?.title ?: "Mixed YouTube Video"
                readyUrl = res
                readyExt = "MP4"
                readyQualityLabel = "${vOpt.resolution} · Mixed"
                phase = DownloadUiPhase.READY
            }
        }
    }

    fun cancelActiveDownload() {
        val taskId = activeTaskId
        val session = activeSession
        activeJob?.cancel()
        activeJob = null
        phase = DownloadUiPhase.IDLE
        progressPercent = 0f
        statusText = "Cancelled"
        if (taskId != null && session != null) {
            scope.launch {
                client.cancelTask(taskId, session)
            }
        }
        activeTaskId = null
    }

    fun saveToDownloadsManager() {
        val finalUrl = readyUrl
        val session = activeSession
        if (finalUrl.isBlank() || isSavingToManager) return
        isSavingToManager = true
        scope.launch {
            try {
                val cleanTitle = YtdlLolClient.cleanMediaTitle(readyTitle, fallback = "Media $readyExt")
                val mediaItem = MediaItem(
                    id = "ytdl:${activeTaskId ?: System.currentTimeMillis()}",
                    title = cleanTitle,
                    overview = "Downloaded from YouTube via Media Downloader",
                    posterUrl = thumbUrl,
                    backdropUrl = thumbUrl,
                    mediaType = MediaType.MOVIE,
                    provider = "ytdl"
                )
                val platformFolderName = when (resolvedPlatform) {
                    "youtube_shorts" -> "YouTube Shorts"
                    "instagram" -> "Instagram"
                    "facebook" -> "Facebook"
                    "twitter" -> "Twitter"
                    else -> "YouTube"
                }
                val isAudioResult = readyExt.equals("MP3", ignoreCase = true) ||
                    readyExt.equals("M4A", ignoreCase = true) ||
                    selectedMode == YtdlMediaMode.AUDIO
                val headers = buildMap {
                    put("User-Agent", YtdlLolClient.USER_AGENT)
                    put("Referer", "${YtdlLolClient.BASE_URL}/")
                    put("__ytdl_platform", platformFolderName)
                    put("__ytdl_media_kind", if (isAudioResult) "Audio" else "Video")
                    if (session != null && session.cookieHeader.isNotBlank()) {
                        put("Cookie", session.cookieHeader)
                    }
                }
                val stream = StreamSource(
                    quality = readyQualityLabel,
                    format = readyExt,
                    url = finalUrl,
                    headers = headers,
                    directFile = true,
                    label = "$cleanTitle • $readyExt",
                    provider = "ytdl",
                    title = cleanTitle,
                    isOnline = true,
                    mirrorName = "YTDL"
                )
                SumanMoviesApp.get().downloadManager.enqueueDownload(mediaItem, stream)
                Toast.makeText(context, "Added to Downloads: $cleanTitle", Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(context, e.message ?: "Failed to enqueue download", Toast.LENGTH_SHORT).show()
            } finally {
                isSavingToManager = false
            }
        }
    }

    val inputBorder by animateColorAsState(
        targetValue = if (isInputFocused) brandRed.copy(alpha = 0.72f) else Color(0xFF282830),
        animationSpec = tween(180),
        label = "ytdlInputBorder"
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
            .verticalScroll(rememberScrollState())
            .padding(bottom = 42.dp)
    ) {
        Spacer(modifier = Modifier.height(topInset))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    activeJob?.cancel()
                    onBack()
                },
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Image(
                painter = painterResource(id = platformLogoRes),
                contentDescription = null,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = platformTitle,
                    color = TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )
                Text(
                    text = platformSubtitle,
                    color = Color(0xFF94A3B8),
                    fontSize = 11.5.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "PASTE VIDEO OR MUSIC URL",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(amoledSurface(Color(0xFF141418)))
                        .border(BorderStroke(1.dp, inputBorder), RoundedCornerShape(14.dp))
                        .padding(start = 14.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (urlInput.isEmpty()) {
                            Text(
                                text = urlPlaceholder,
                                color = Color(0xFF6B7280),
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = urlInput,
                            onValueChange = {
                                urlInput = it
                                customOptions = null
                                selectedCustomVideo = null
                                selectedCustomAudio = null
                            },
                            singleLine = true,
                            enabled = !isWorking,
                            textStyle = TextStyle(color = TextPrimary, fontSize = 13.5.sp),
                            cursorBrush = SolidColor(brandRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isInputFocused = it.isFocused }
                        )
                    }
                    if (urlInput.isNotEmpty() && !isWorking) {
                        IconButton(
                            onClick = {
                                urlInput = ""
                                customOptions = null
                                selectedCustomVideo = null
                                selectedCustomAudio = null
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1F1F27))
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(10.dp))
                            .clickable(enabled = !isWorking) {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                                if (!clipText.isNullOrBlank()) {
                                    urlInput = clipText
                                    customOptions = null
                                } else {
                                    Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = "Paste",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Paste",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = thumbUrl != null || isLoadingPreview,
                enter = fadeIn(tween(220)) + scaleIn(tween(240), initialScale = 0.96f),
                exit = fadeOut(tween(150)) + scaleOut(tween(150), targetScale = 0.96f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(amoledSurface(Color(0xFF141418)))
                        .border(BorderStroke(1.dp, Color(0xFF23232C)), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (thumbUrl != null) {
                        AsyncImage(
                            model = thumbUrl,
                            contentDescription = "Preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (isLoadingPreview) {
                        CircularProgressIndicator(
                            color = brandRed,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                    if (!socialTitle.isNullOrBlank()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.72f))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = socialTitle.orEmpty(),
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (selectedMode == YtdlMediaMode.AUDIO) "Audio Preview • ${selectedAudioExt.label}" else "Video Preview • MP4",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "FORMAT",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(amoledSurface(Color(0xFF141418)))
                        .border(BorderStroke(1.dp, Color(0xFF23232C)), RoundedCornerShape(12.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    YtdlMediaMode.entries.forEach { mode ->
                        val isSel = selectedMode == mode
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isSel) brandRed.copy(alpha = 0.22f) else Color.Transparent)
                                .border(
                                    BorderStroke(1.dp, if (isSel) brandRed.copy(alpha = 0.65f) else Color.Transparent),
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable(enabled = !isWorking) { selectedMode = mode }
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (mode == YtdlMediaMode.VIDEO) Icons.Default.Videocam else Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = if (isSel) Color.White else Color(0xFF9CA3AF),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (mode == YtdlMediaMode.AUDIO) "Audio (${selectedAudioExt.label})" else mode.label,
                                color = if (isSel) Color.White else Color(0xFF9CA3AF),
                                fontSize = 13.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedMode == YtdlMediaMode.AUDIO,
                enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { -it / 4 },
                exit = fadeOut(tween(120))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "AUDIO EXTENSION",
                        color = Color(0xFF94A3B8),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        YtdlAudioExt.entries.forEach { extOpt ->
                            val isSel = selectedAudioExt == extOpt
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSel) brandRed.copy(alpha = 0.2f) else amoledSurface(Color(0xFF141418)))
                                    .border(
                                        BorderStroke(1.dp, if (isSel) brandRed else Color(0xFF23232C)),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable(enabled = !isWorking) { selectedAudioExt = extOpt }
                                    .padding(vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = extOpt.label,
                                    color = if (isSel) Color.White else Color(0xFFA1A1AA),
                                    fontSize = 12.5.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "QUALITY PRESET",
                    color = Color(0xFF94A3B8),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    YtdlQuality.entries.forEach { q ->
                        val isSel = selectedQuality == q
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (isSel) Color.White else amoledSurface(Color(0xFF141418)))
                                .border(
                                    BorderStroke(1.dp, if (isSel) Color.White else Color(0xFF23232C)),
                                    RoundedCornerShape(9.dp)
                                )
                                .clickable(enabled = !isWorking) { selectedQuality = q }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = q.label,
                                color = if (isSel) Color.Black else Color(0xFFA1A1AA),
                                fontSize = 11.5.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (!isWorking && phase != DownloadUiPhase.READY) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val btnInteraction = remember { MutableInteractionSource() }
                    val pressed by btnInteraction.collectIsPressedAsState()
                    val scale by animateFloatAsState(
                        targetValue = if (pressed) 0.97f else 1f,
                        animationSpec = tween(120),
                        label = "ytdlCtaScale"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1.25f)
                            .height(50.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                            }
                            .clip(RoundedCornerShape(13.dp))
                            .background(brandRed)
                            .clickable(
                                interactionSource = btnInteraction,
                                indication = null,
                                onClick = { startQuickDownloadWorkflow() }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = null,
                                tint = onBrandAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (selectedMode == YtdlMediaMode.AUDIO) "Fetch ${selectedAudioExt.label}" else "Fetch Video",
                                color = onBrandAccent,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(amoledSurface(Color(0xFF16161D)))
                            .border(BorderStroke(1.dp, Color(0xFF2D2D38)), RoundedCornerShape(13.dp))
                            .clickable(enabled = !isPullingOptions) { pullCustomOptionsWorkflow() },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isPullingOptions) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Tune,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Text(
                                text = if (isPullingOptions) "Pulling..." else "Pull Options",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isWorking,
                enter = fadeIn(tween(220)) + slideInVertically(tween(240)) { it / 6 },
                exit = fadeOut(tween(180))
            ) {
                YtdlNeonProgressCard(
                    accentColor = brandRed,
                    progressFraction = animatedProgress,
                    percentInt = progressPercent.toInt().coerceIn(0, 100),
                    statusText = statusText,
                    modeLabel = if (selectedMode == YtdlMediaMode.AUDIO) "Audio (${selectedAudioExt.label})" else "Video (MP4)",
                    onCancel = { cancelActiveDownload() }
                )
            }

            AnimatedVisibility(
                visible = phase == DownloadUiPhase.ERROR,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(150))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF261214))
                        .border(BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = Color(0xFFF87171),
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = errorMessage.ifBlank { "Something went wrong" },
                        color = Color(0xFFFECACA),
                        fontSize = 12.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = appText(R.string.action_retry),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color(0xFFEF4444))
                            .clickable { startQuickDownloadWorkflow() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            customOptions?.let { opts ->
                if (!isWorking && phase != DownloadUiPhase.READY) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(amoledSurface(Color(0xFF141418)))
                            .border(BorderStroke(1.dp, Color(0xFF24242E)), RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = null,
                                    tint = Color(0xFFF59E0B),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Custom Formats",
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Select 1 video + 1 audio track to mix, or tap download icon on any single format",
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }

                        if (opts.videoOptions.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "VIDEO OPTIONS (${opts.videoOptions.size})",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                )
                                opts.videoOptions.forEach { vOpt ->
                                    val isSel = selectedCustomVideo?.formatId == vOpt.formatId
                                    FormatOptionRow(
                                        option = vOpt,
                                        selected = isSel,
                                        accentColor = brandRed,
                                        onSelect = { selectedCustomVideo = vOpt },
                                        onDirectDownload = { downloadSingleCustomFormat(vOpt) }
                                    )
                                }
                            }
                        }

                        if (opts.audioOptions.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "AUDIO OPTIONS (${opts.audioOptions.size})",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                )
                                opts.audioOptions.forEach { aOpt ->
                                    val isSel = selectedCustomAudio?.formatId == aOpt.formatId
                                    FormatOptionRow(
                                        option = aOpt,
                                        selected = isSel,
                                        accentColor = Color(0xFF10B981),
                                        onSelect = { selectedCustomAudio = aOpt },
                                        onDirectDownload = { downloadSingleCustomFormat(aOpt) }
                                    )
                                }
                            }
                        }

                        val canMix = selectedCustomVideo != null && selectedCustomAudio != null
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (canMix) Color(0xFFF59E0B) else Color(0xFF23232C))
                                .clickable(enabled = canMix) { startMixAndDownload() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (canMix) {
                                    "Mix & Download (${selectedCustomVideo!!.resolution} + ${selectedCustomAudio!!.ext.uppercase()})"
                                } else {
                                    "Select Video & Audio to Mix"
                                },
                                color = if (canMix) Color.Black else Color(0xFF6B7280),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        BrandFooterWatermark()
    }

    if (phase == DownloadUiPhase.READY) {
        var secondsLeft by remember(readyUrl) { mutableIntStateOf(5) }
        val countdownFraction by animateFloatAsState(
            targetValue = (secondsLeft / 5f).coerceIn(0f, 1f),
            animationSpec = tween(450),
            label = "ytdlAutoSaveBar"
        )
        LaunchedEffect(readyUrl) {
            for (s in 5 downTo 1) {
                secondsLeft = s
                delay(1000L)
            }
            secondsLeft = 0
            saveToDownloadsManager()
            phase = DownloadUiPhase.IDLE
            progressPercent = 0f
        }

        Dialog(
            onDismissRequest = {
                phase = DownloadUiPhase.IDLE
                progressPercent = 0f
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(amoledSurface(Color(0xFF13151B)))
                    .border(BorderStroke(1.dp, brandRed.copy(alpha = 0.55f)), RoundedCornerShape(22.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = brandRed,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Media Ready",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(brandRed.copy(alpha = 0.18f))
                            .border(BorderStroke(1.dp, brandRed.copy(alpha = 0.65f)), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${secondsLeft}s",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(brandRed.copy(alpha = 0.12f))
                            .border(BorderStroke(1.dp, brandRed.copy(alpha = 0.35f)), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!thumbUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = thumbUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.FileDownload,
                                contentDescription = null,
                                tint = brandRed,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(brandRed.copy(alpha = 0.22f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = readyExt,
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color.White.copy(alpha = 0.1f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = readyQualityLabel,
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = readyTitle.ifBlank { "Processed successfully" },
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 18.sp
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (secondsLeft > 0) "Starting download automatically in ${secondsLeft}s..." else "Starting download...",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.5.sp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(amoledSurface(Color(0xFF232632)))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(countdownFraction)
                                .clip(RoundedCornerShape(50))
                                .background(brandRed)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(brandRed)
                        .clickable(enabled = !isSavingToManager) {
                            saveToDownloadsManager()
                            phase = DownloadUiPhase.IDLE
                            progressPercent = 0f
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileDownload,
                            contentDescription = null,
                            tint = onBrandAccent,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "Save to Downloads",
                            color = onBrandAccent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(amoledSurface(Color(0xFF18221F)))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(11.dp))
                        .clickable {
                            phase = DownloadUiPhase.IDLE
                            progressPercent = 0f
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = appText(R.string.action_cancel),
                        color = Color(0xFFCBD5E1),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatOptionRow(
    option: YtdlFormatOption,
    selected: Boolean,
    accentColor: Color,
    onSelect: () -> Unit,
    onDirectDownload: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(if (selected) accentColor.copy(alpha = 0.14f) else amoledSurface(Color(0xFF1A1A22)))
            .border(
                BorderStroke(1.dp, if (selected) accentColor.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.06f)),
                RoundedCornerShape(11.dp)
            )
            .clickable { onSelect() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (selected) accentColor else Color.Transparent)
                .border(
                    BorderStroke(1.5.dp, if (selected) accentColor else Color(0xFF4B5563)),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        Icon(
            imageVector = if (option.isVideo) Icons.Default.Videocam else Icons.Default.Audiotrack,
            contentDescription = null,
            tint = if (selected) accentColor else Color(0xFF9CA3AF),
            modifier = Modifier.size(17.dp)
        )

        Column(modifier = Modifier.weight(1f)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (option.isVideo) option.resolution else option.ext.uppercase(),
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF262632))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = option.ext.uppercase(),
                        color = Color(0xFFCBD5E1),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (option.isVideo && option.fps != "-") {
                    Text(
                        text = "${option.fps}fps",
                        color = Color(0xFF94A3B8),
                        fontSize = 10.sp
                    )
                }
            }
            Text(
                text = "${option.codec} • ${option.size}",
                color = Color(0xFF94A3B8),
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF262632))
                .clickable { onDirectDownload() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.FileDownload,
                contentDescription = "Download single",
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun YtdlNeonProgressCard(
    accentColor: Color,
    progressFraction: Float,
    percentInt: Int,
    statusText: String,
    modeLabel: String,
    onCancel: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "ytdlNeonBorder")
    val borderProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ytdlBorderSeg"
    )
    val dotAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ytdlDotPulse"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(amoledSurface(Color(0xFF10131A)))
            .drawWithCache {
                val cornerPx = 16.dp.toPx()
                val inset = 1.dp.toPx()
                val rrPath = Path().apply {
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
                val pm = PathMeasure().apply { setPath(rrPath, false) }
                val totalLen = pm.length
                val segLen = totalLen * 0.32f
                val segPath = Path()
                val brush = Brush.sweepGradient(
                    colors = listOf(accentColor, Color(0xFF22D3EE), Color(0xFFFBBF24), accentColor),
                    center = Offset(size.width / 2f, size.height / 2f)
                )
                val halo = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                val core = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                val base = Stroke(width = 1.dp.toPx())
                onDrawWithContent {
                    drawContent()
                    drawPath(rrPath, Color.White.copy(alpha = 0.08f), style = base)
                    if (totalLen > 0f) {
                        val s = borderProgress * totalLen
                        val e = s + segLen
                        segPath.reset()
                        if (e <= totalLen) {
                            pm.getSegment(s, e, segPath, true)
                        } else {
                            pm.getSegment(s, totalLen, segPath, true)
                            pm.getSegment(0f, e - totalLen, segPath, true)
                        }
                        drawPath(segPath, brush, alpha = 0.28f, style = halo)
                        drawPath(segPath, brush, alpha = 1f, style = core)
                    }
                }
            }
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = dotAlpha))
                )
                Text(
                    text = "Generating $modeLabel",
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "$percentInt%",
                color = accentColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50))
                .background(amoledSurface(Color(0xFF1E222E)))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progressFraction.coerceAtLeast(0.04f))
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(accentColor, Color(0xFFFBBF24))
                        )
                    )
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = statusText,
                color = Color(0xFF94A3B8),
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = appText(R.string.action_cancel),
                color = Color(0xFFF87171),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onCancel() }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
