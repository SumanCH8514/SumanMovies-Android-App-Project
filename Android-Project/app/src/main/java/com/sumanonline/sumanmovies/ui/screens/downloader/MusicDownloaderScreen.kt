package com.sumanonline.sumanmovies.ui.screens.downloader

import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.ui.theme.amoledSurface

import com.sumanonline.sumanmovies.ui.components.BrandFooterWatermark
import android.content.ClipboardManager
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.downloader.MusicSearchClient
import com.sumanonline.sumanmovies.data.remote.downloader.MusicSearchTrack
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

private enum class MusicDlPhase {
    IDLE,
    WORKING,
    READY,
    ERROR
}

@Composable
fun MusicDownloaderScreen(
    initialQueryOrUrl: String = "",
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val musicClient = remember { MusicSearchClient() }
    val ytdlClient = remember { YtdlLolClient() }
    val spotifyGreen = Color(0xFF1DB954)
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var queryInput by remember { mutableStateOf(initialQueryOrUrl) }
    var isInputFocused by remember { mutableStateOf(false) }

    var isSearching by remember { mutableStateOf(false) }
    var tracks by remember { mutableStateOf<List<MusicSearchTrack>>(emptyList()) }
    var searchError by remember { mutableStateOf<String?>(null) }

    var phase by remember { mutableStateOf(MusicDlPhase.IDLE) }
    var activeTrack by remember { mutableStateOf<MusicSearchTrack?>(null) }
    var progressPercent by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var readyUrl by remember { mutableStateOf("") }
    var readyTitle by remember { mutableStateOf("") }
    var activeSession by remember { mutableStateOf<YtdlSession?>(null) }
    var activeTaskId by remember { mutableStateOf<String?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    var previewTrack by remember { mutableStateOf<MusicSearchTrack?>(null) }
    var isPreviewPlaying by remember { mutableStateOf(false) }
    var isPreviewMuted by remember { mutableStateOf(false) }
    var isPreviewPreparing by remember { mutableStateOf(false) }
    var previewPosMs by remember { mutableLongStateOf(0L) }
    var previewDurMs by remember { mutableLongStateOf(0L) }
    var isSeekingPreview by remember { mutableStateOf(false) }
    val mediaPlayerRef = remember { mutableStateOf<MediaPlayer?>(null) }

    val animatedProgress by animateFloatAsState(
        targetValue = (progressPercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(260),
        label = "musicDlProgress"
    )

    fun releasePreviewPlayer() {
        try {
            mediaPlayerRef.value?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayerRef.value?.release()
        } catch (_: Exception) {}
        mediaPlayerRef.value = null
        isPreviewPlaying = false
        isPreviewPreparing = false
        previewPosMs = 0L
        previewDurMs = 0L
    }

    fun closePreview() {
        releasePreviewPlayer()
        previewTrack = null
    }

    fun togglePreviewForTrack(track: MusicSearchTrack) {
        val url = track.previewUrl
        if (url.isNullOrBlank()) {
            Toast.makeText(context, "No preview available for this track", Toast.LENGTH_SHORT).show()
            return
        }
        val current = previewTrack
        val mp = mediaPlayerRef.value
        if (current?.id == track.id && mp != null) {
            try {
                if (mp.isPlaying) {
                    mp.pause()
                    isPreviewPlaying = false
                } else {
                    mp.start()
                    isPreviewPlaying = true
                }
            } catch (_: Exception) {}
            return
        }

        releasePreviewPlayer()
        previewTrack = track
        isPreviewPreparing = true
        try {
            val newMp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(url)
                val vol = if (isPreviewMuted) 0f else 1f
                setVolume(vol, vol)
                setOnPreparedListener { player ->
                    previewDurMs = player.duration.toLong().coerceAtLeast(0L)
                    isPreviewPreparing = false
                    player.start()
                    isPreviewPlaying = true
                }
                setOnCompletionListener {
                    closePreview()
                }
                setOnErrorListener { _, _, _ ->
                    isPreviewPreparing = false
                    isPreviewPlaying = false
                    Toast.makeText(context, "Unable to play preview", Toast.LENGTH_SHORT).show()
                    true
                }
                prepareAsync()
            }
            mediaPlayerRef.value = newMp
        } catch (_: Exception) {
            isPreviewPreparing = false
            Toast.makeText(context, "Unable to play preview", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(isPreviewPlaying, isSeekingPreview, previewTrack?.id) {
        while (isPreviewPlaying && !isSeekingPreview) {
            val mp = mediaPlayerRef.value ?: break
            try {
                if (mp.isPlaying) {
                    previewPosMs = mp.currentPosition.toLong().coerceAtLeast(0L)
                    if (previewDurMs <= 0L) {
                        previewDurMs = mp.duration.toLong().coerceAtLeast(0L)
                    }
                }
            } catch (_: Exception) {}
            delay(200L)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeJob?.cancel()
            releasePreviewPlayer()
        }
    }

    fun executeSearch(raw: String) {
        val clean = raw.trim()
        if (clean.isBlank()) {
            tracks = emptyList()
            searchError = null
            return
        }
        isSearching = true
        searchError = null
        scope.launch {
            try {
                when {
                    MusicSearchClient.isSpotifyUrl(clean) -> {
                        val res = musicClient.lookupSpotifyUrl(clean)
                        res.onSuccess { t -> tracks = listOf(t) }
                            .onFailure { err ->
                                tracks = emptyList()
                                searchError = err.message ?: "Unable to read Spotify link"
                            }
                    }
                    MusicSearchClient.isYouTubeMusicUrl(clean) -> {
                        val res = musicClient.lookupYouTubeMusicUrl(clean)
                        res.onSuccess { t -> tracks = listOf(t) }
                            .onFailure { err ->
                                tracks = emptyList()
                                searchError = err.message ?: "Unable to read YouTube Music link"
                            }
                    }
                    else -> {
                        val found = musicClient.searchSongs(clean)
                        tracks = found
                        if (found.isEmpty()) {
                            searchError = "No songs found for \"$clean\""
                        }
                    }
                }
            } finally {
                isSearching = false
            }
        }
    }

    LaunchedEffect(initialQueryOrUrl) {
        if (initialQueryOrUrl.isNotBlank()) {
            queryInput = initialQueryOrUrl
            executeSearch(initialQueryOrUrl)
        }
    }

    fun startTrackDownload(track: MusicSearchTrack) {
        activeJob?.cancel()
        activeTrack = track
        phase = MusicDlPhase.WORKING
        progressPercent = 4f
        statusText = "Matching high-quality audio source..."
        errorMessage = ""
        readyUrl = ""
        readyTitle = track.title

        activeJob = scope.launch {
            val ytUrl = musicClient.resolveYouTubeUrlForTrack(track).getOrElse { err ->
                phase = MusicDlPhase.ERROR
                errorMessage = err.message ?: "Unable to locate audio source"
                return@launch
            }
            progressPercent = 12f
            statusText = "Connecting to audio worker..."

            val session = ytdlClient.fetchSession().getOrElse { err ->
                phase = MusicDlPhase.ERROR
                errorMessage = err.message ?: "Unable to connect to download server"
                return@launch
            }
            activeSession = session

            progressPercent = 18f
            statusText = "Starting MP3 conversion worker..."
            val taskId = ytdlClient.initiateDownload(
                url = ytUrl,
                mode = YtdlMediaMode.AUDIO,
                quality = YtdlQuality.BEST,
                session = session
            ).getOrElse { err ->
                phase = MusicDlPhase.ERROR
                errorMessage = err.message ?: "Failed to start MP3 conversion"
                return@launch
            }
            activeTaskId = taskId

            var attempts = 0
            while (attempts < 300) {
                delay(450L)
                attempts++
                when (val update = ytdlClient.pollTaskStatus(taskId, session)) {
                    is YtdlTaskUpdate.Progress -> {
                        progressPercent = update.percent.coerceIn(progressPercent, 99f)
                        statusText = update.status
                    }
                    is YtdlTaskUpdate.Success -> {
                        progressPercent = 100f
                        readyUrl = update.downloadUrl
                        readyTitle = YtdlLolClient.cleanMediaTitle(track.title.ifBlank { update.title }, "Song")
                        statusText = "Complete"
                        phase = MusicDlPhase.READY
                        return@launch
                    }
                    is YtdlTaskUpdate.Failure -> {
                        phase = MusicDlPhase.ERROR
                        errorMessage = update.message
                        return@launch
                    }
                    YtdlTaskUpdate.Pending -> {
                        if (progressPercent < 30f && attempts % 2 == 0) {
                            progressPercent = (progressPercent + 1.5f).coerceAtMost(30f)
                            statusText = if (attempts < 6) "Queued on worker..." else "Converting to MP3..."
                        }
                    }
                }
            }
            phase = MusicDlPhase.ERROR
            errorMessage = "Timed out waiting for MP3 conversion."
        }
    }

    fun cancelActiveJob() {
        val tid = activeTaskId
        val s = activeSession
        activeJob?.cancel()
        activeJob = null
        phase = MusicDlPhase.IDLE
        progressPercent = 0f
        if (tid != null && s != null) {
            scope.launch { ytdlClient.cancelTask(tid, s) }
        }
        activeTaskId = null
    }

    fun saveToDownloads() {
        val finalUrl = readyUrl
        val session = activeSession
        if (finalUrl.isBlank() || isSaving) return
        isSaving = true
        val track = activeTrack
        scope.launch {
            try {
                val cleanTitle = YtdlLolClient.cleanMediaTitle(readyTitle, "Song")
                val mediaItem = MediaItem(
                    id = "ytdl:${activeTaskId ?: System.currentTimeMillis()}",
                    title = cleanTitle,
                    overview = track?.artist ?: "Music Downloader",
                    posterUrl = track?.coverUrl,
                    backdropUrl = track?.coverUrl,
                    mediaType = MediaType.MOVIE,
                    provider = "ytdl"
                )
                val headers = buildMap {
                    put("User-Agent", YtdlLolClient.USER_AGENT)
                    put("Referer", "${YtdlLolClient.BASE_URL}/")
                    put("__ytdl_platform", "Spotify")
                    put("__ytdl_media_kind", "Audio")
                    put("__music_tag", "1")
                    put("__music_title", cleanTitle)
                    if (track != null) {
                        put("__music_track_id", track.id)
                        if (track.artist.isNotBlank()) put("__music_artist", track.artist)
                        if (track.album.isNotBlank()) put("__music_album", track.album)
                        if (track.durationText.isNotBlank()) put("__music_duration", track.durationText)
                        if (!track.coverUrl.isNullOrBlank()) put("__music_cover", track.coverUrl)
                    }
                    if (session != null && session.cookieHeader.isNotBlank()) {
                        put("Cookie", session.cookieHeader)
                    }
                }
                val stream = StreamSource(
                    quality = "Best",
                    format = "MP3",
                    url = finalUrl,
                    headers = headers,
                    directFile = true,
                    label = "$cleanTitle • MP3",
                    provider = "ytdl",
                    title = cleanTitle,
                    isOnline = true,
                    mirrorName = "Music"
                )
                SumanMoviesApp.get().downloadManager.enqueueDownload(mediaItem, stream)
                Toast.makeText(context, "Added to Downloads: $cleanTitle", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, e.message ?: "Failed to enqueue download", Toast.LENGTH_SHORT).show()
            } finally {
                isSaving = false
            }
        }
    }

    val inputBorder by animateColorAsState(
        targetValue = if (isInputFocused) spotifyGreen.copy(alpha = 0.72f) else Color(0xFF282830),
        animationSpec = tween(180),
        label = "musicSearchBorder"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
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
                        closePreview()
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
                    painter = painterResource(id = R.drawable.ic_brand_spotify),
                    contentDescription = null,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Music Downloader",
                        color = TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    )
                    Text(
                        text = "Search songs, Spotify & YT Music • High Quality MP3",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.5.sp
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(amoledSurface(Color(0xFF141418)))
                        .border(BorderStroke(1.dp, inputBorder), RoundedCornerShape(26.dp))
                        .padding(start = 16.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (queryInput.isEmpty()) {
                            Text(
                                text = "Search song or paste Spotify / YT link...",
                                color = Color(0xFF6B7280),
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = queryInput,
                            onValueChange = { queryInput = it },
                            singleLine = true,
                            textStyle = TextStyle(color = TextPrimary, fontSize = 13.5.sp),
                            cursorBrush = SolidColor(spotifyGreen),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { executeSearch(queryInput) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { isInputFocused = it.isFocused }
                        )
                    }
                    if (queryInput.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                queryInput = ""
                                tracks = emptyList()
                                searchError = null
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
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(amoledSurface(Color(0xFF1F222A)))
                            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)), CircleShape)
                            .clickable {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                                if (!clip.isNullOrBlank()) {
                                    queryInput = clip
                                    executeSearch(clip)
                                } else {
                                    Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentPaste,
                            contentDescription = "Paste",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(spotifyGreen)
                            .clickable { executeSearch(queryInput) }
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = appText(R.string.ui_search),
                            color = Color.Black,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                AnimatedVisibility(
                    visible = phase == MusicDlPhase.ERROR,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(140))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF261214))
                            .border(BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)), RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = errorMessage,
                            color = Color(0xFFFECACA),
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = Color(0xFFFCA5A5),
                            modifier = Modifier
                                .size(18.dp)
                                .clickable { phase = MusicDlPhase.IDLE }
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when {
                    isSearching -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = spotifyGreen,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(30.dp)
                                )
                                Text(
                                    text = "Searching songs...",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 12.5.sp
                                )
                            }
                        }
                    }
                    tracks.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier.size(116.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(116.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    colors = listOf(
                                                        (if (searchError != null) Color(0xFFEF4444) else spotifyGreen).copy(alpha = 0.22f),
                                                        (if (searchError != null) Color(0xFFEF4444) else spotifyGreen).copy(alpha = 0.05f),
                                                        Color.Transparent
                                                    )
                                                )
                                            )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(88.dp)
                                            .clip(CircleShape)
                                            .border(
                                                BorderStroke(
                                                    1.dp,
                                                    (if (searchError != null) Color(0xFFEF4444) else spotifyGreen).copy(alpha = 0.24f)
                                                ),
                                                CircleShape
                                            )
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = if (searchError != null) {
                                                        listOf(Color(0xFF2B1718), Color(0xFF170F10))
                                                    } else {
                                                        listOf(Color(0xFF172A1E), Color(0xFF0E1511))
                                                    }
                                                )
                                            )
                                            .border(
                                                BorderStroke(
                                                    1.dp,
                                                    (if (searchError != null) Color(0xFFEF4444) else spotifyGreen).copy(alpha = 0.45f)
                                                ),
                                                CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (searchError != null) Icons.Default.ErrorOutline else Icons.Default.MusicNote,
                                            contentDescription = null,
                                            tint = if (searchError != null) Color(0xFFF87171) else spotifyGreen,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                    if (searchError == null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(start = 6.dp, bottom = 10.dp)
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(BgDark)
                                                .border(BorderStroke(1.dp, Color(0xFF2A2F38)), CircleShape)
                                                .padding(3.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_brand_spotify),
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(end = 6.dp, bottom = 10.dp)
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(BgDark)
                                                .border(BorderStroke(1.dp, Color(0xFF2A2F38)), CircleShape)
                                                .padding(4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Image(
                                                painter = painterResource(id = R.drawable.ic_brand_youtube),
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                Text(
                                    text = if (searchError != null) "Couldn't Find Track" else "Find Your Next Track",
                                    color = TextPrimary,
                                    fontSize = 18.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = searchError ?: "Search any song by name or paste a Spotify or YouTube Music link to preview and save in MP3.",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 13.5.sp,
                                    lineHeight = 20.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                )

                                if (searchError == null) {
                                    Spacer(modifier = Modifier.height(20.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        listOf("30s Preview", "MP3 Audio", "Offline Ready").forEach { label ->
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(amoledSurface(Color(0xFF131815)))
                                                    .border(
                                                        BorderStroke(1.dp, spotifyGreen.copy(alpha = 0.2f)),
                                                        RoundedCornerShape(50)
                                                    )
                                                    .padding(horizontal = 11.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(spotifyGreen)
                                                )
                                                Text(
                                                    text = label,
                                                    color = Color(0xFFD1D5DB),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        val bottomPad = if (previewTrack != null) 132.dp + navInset else 36.dp + navInset
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPad),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(tracks, key = { _, t -> t.id }) { idx, track ->
                                val isThisPreviewing = previewTrack?.id == track.id
                                val isThisDownloading = phase == MusicDlPhase.WORKING && activeTrack?.id == track.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            when {
                                                isThisDownloading -> spotifyGreen.copy(alpha = 0.12f)
                                                isThisPreviewing -> Color(0xFF171E19)
                                                else -> amoledSurface(Color(0xFF141418))
                                            }
                                        )
                                        .border(
                                            BorderStroke(
                                                1.dp,
                                                when {
                                                    isThisDownloading || isThisPreviewing -> spotifyGreen.copy(alpha = 0.55f)
                                                    else -> Color(0xFF23232C)
                                                }
                                            ),
                                            RoundedCornerShape(14.dp)
                                        )
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        color = if (isThisPreviewing) spotifyGreen else Color(0xFF6B7280),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.width(18.dp)
                                    )

                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(amoledSurface(Color(0xFF1E1E26)))
                                            .clickable(enabled = !track.previewUrl.isNullOrBlank()) {
                                                togglePreviewForTrack(track)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (!track.coverUrl.isNullOrBlank()) {
                                            AsyncImage(
                                                model = track.coverUrl,
                                                contentDescription = track.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.MusicNote,
                                                contentDescription = null,
                                                tint = spotifyGreen,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }

                                        if (!track.previewUrl.isNullOrBlank()) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(spotifyGreen.copy(alpha = 0.94f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (isThisPreviewing && isPreviewPreparing) {
                                                    CircularProgressIndicator(
                                                        color = Color.Black,
                                                        strokeWidth = 2.dp,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = if (isThisPreviewing && isPreviewPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                        contentDescription = "Preview",
                                                        tint = Color.Black,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            color = if (isThisPreviewing) spotifyGreen else TextPrimary,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = listOfNotNull(
                                                track.durationText.takeIf { it.isNotBlank() },
                                                track.artist.takeIf { it.isNotBlank() }
                                            ).joinToString("  |  "),
                                            color = Color(0xFF94A3B8),
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (track.album.isNotBlank()) {
                                            Text(
                                                text = track.album,
                                                color = Color(0xFF6B7280),
                                                fontSize = 10.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(amoledSurface(Color(0xFF1F222A)))
                                            .border(BorderStroke(1.dp, spotifyGreen.copy(alpha = 0.45f)), CircleShape)
                                            .clickable(enabled = phase != MusicDlPhase.WORKING) {
                                                startTrackDownload(track)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isThisDownloading) {
                                            CircularProgressIndicator(
                                                color = spotifyGreen,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Default.FileDownload,
                                                contentDescription = "Download MP3",
                                                tint = spotifyGreen,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            item(key = "music_dl_brand_footer") {
                                BrandFooterWatermark(
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = previewTrack != null,
            enter = slideInVertically(tween(260)) { it } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 12.dp, end = 12.dp, bottom = navInset + 10.dp)
        ) {
            previewTrack?.let { pTrack ->
                MusicPreviewMiniPlayer(
                    track = pTrack,
                    accentColor = spotifyGreen,
                    isPlaying = isPreviewPlaying,
                    isPreparing = isPreviewPreparing,
                    isMuted = isPreviewMuted,
                    positionMs = previewPosMs,
                    durationMs = previewDurMs.coerceAtLeast(1L),
                    onTogglePlayPause = { togglePreviewForTrack(pTrack) },
                    onToggleMute = {
                        isPreviewMuted = !isPreviewMuted
                        val v = if (isPreviewMuted) 0f else 1f
                        try {
                            mediaPlayerRef.value?.setVolume(v, v)
                        } catch (_: Exception) {}
                    },
                    onSeekStart = { isSeekingPreview = true },
                    onSeekChange = { ms -> previewPosMs = ms },
                    onSeekFinished = {
                        isSeekingPreview = false
                        try {
                            mediaPlayerRef.value?.seekTo(previewPosMs.toInt())
                        } catch (_: Exception) {}
                    },
                    onClose = { closePreview() }
                )
            }
        }
    }

    if (phase == MusicDlPhase.WORKING) {
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(
                dismissOnBackPress = true,
                dismissOnClickOutside = false,
                usePlatformDefaultWidth = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                MusicNeonProgressCard(
                    accentColor = spotifyGreen,
                    coverUrl = activeTrack?.coverUrl,
                    title = activeTrack?.title.orEmpty().ifBlank { "Track" },
                    artist = activeTrack?.artist.orEmpty(),
                    progressFraction = animatedProgress,
                    percentInt = progressPercent.toInt().coerceIn(0, 100),
                    statusText = statusText,
                    onCancel = { cancelActiveJob() }
                )
            }
        }
    }

    if (phase == MusicDlPhase.READY) {
        var secondsLeft by remember(readyUrl) { mutableIntStateOf(5) }
        val countdownFraction by animateFloatAsState(
            targetValue = (secondsLeft / 5f).coerceIn(0f, 1f),
            animationSpec = tween(450),
            label = "musicAutoSaveBar"
        )
        LaunchedEffect(readyUrl) {
            for (s in 5 downTo 1) {
                secondsLeft = s
                delay(1000L)
            }
            secondsLeft = 0
            saveToDownloads()
            phase = MusicDlPhase.IDLE
            progressPercent = 0f
        }

        Dialog(
            onDismissRequest = {
                phase = MusicDlPhase.IDLE
                progressPercent = 0f
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(amoledSurface(Color(0xFF111613)))
                    .border(BorderStroke(1.dp, spotifyGreen.copy(alpha = 0.55f)), RoundedCornerShape(22.dp))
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
                            tint = spotifyGreen,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "Song Ready",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(spotifyGreen.copy(alpha = 0.18f))
                            .border(BorderStroke(1.dp, spotifyGreen.copy(alpha = 0.65f)), CircleShape),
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
                            .size(64.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(amoledSurface(Color(0xFF1A221D))),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!activeTrack?.coverUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = activeTrack?.coverUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = spotifyGreen,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(spotifyGreen.copy(alpha = 0.22f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "MP3",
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
                                    text = "High Quality",
                                    color = Color(0xFFE2E8F0),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        Text(
                            text = readyTitle,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!activeTrack?.artist.isNullOrBlank()) {
                            Text(
                                text = activeTrack?.artist.orEmpty(),
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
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
                            .background(amoledSurface(Color(0xFF1F2B23)))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(countdownFraction)
                                .clip(RoundedCornerShape(50))
                                .background(spotifyGreen)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(spotifyGreen)
                        .clickable(enabled = !isSaving) {
                            saveToDownloads()
                            phase = MusicDlPhase.IDLE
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
                            tint = Color.Black,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "Save to Downloads",
                            color = Color.Black,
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
                        .background(amoledSurface(Color(0xFF19221C)))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(11.dp))
                        .clickable {
                            phase = MusicDlPhase.IDLE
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
private fun MusicPreviewMiniPlayer(
    track: MusicSearchTrack,
    accentColor: Color,
    isPlaying: Boolean,
    isPreparing: Boolean,
    isMuted: Boolean,
    positionMs: Long,
    durationMs: Long,
    onTogglePlayPause: () -> Unit,
    onToggleMute: () -> Unit,
    onSeekStart: () -> Unit,
    onSeekChange: (Long) -> Unit,
    onSeekFinished: () -> Unit,
    onClose: () -> Unit
) {
    fun fmt(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        return String.format(java.util.Locale.US, "%02d:%02d", totalSec / 60L, totalSec % 60L)
    }

    val safeDur = durationMs.coerceAtLeast(1L)
    val fraction = (positionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
    val transition = rememberInfiniteTransition(label = "previewNeon")
    val borderProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "previewBorderSeg"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(amoledSurface(Color(0xFF101613)))
            .drawWithCache {
                val cornerPx = 20.dp.toPx()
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
                val segLen = totalLen * 0.3f
                val segPath = Path()
                val brush = Brush.sweepGradient(
                    colors = listOf(accentColor, Color(0xFF22D3EE), accentColor),
                    center = Offset(size.width / 2f, size.height / 2f)
                )
                val core = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                val halo = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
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
                        drawPath(segPath, brush, alpha = 0.25f, style = halo)
                        drawPath(segPath, brush, alpha = 1f, style = core)
                    }
                }
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(amoledSurface(Color(0xFF1E2420))),
                contentAlignment = Alignment.Center
            ) {
                if (!track.coverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = track.coverUrl,
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = track.title,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    color = Color(0xFF94A3B8),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .clickable { onTogglePlayPause() },
                contentAlignment = Alignment.Center
            ) {
                if (isPreparing) {
                    CircularProgressIndicator(
                        color = Color.Black,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.Black,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor.copy(alpha = 0.18f))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "PREVIEW",
                        color = accentColor,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Mute",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close preview",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = fmt(positionMs),
                color = Color(0xFF94A3B8),
                fontSize = 10.5.sp
            )
            Slider(
                value = fraction,
                onValueChange = { f ->
                    onSeekStart()
                    onSeekChange((f * safeDur).toLong())
                },
                onValueChangeFinished = onSeekFinished,
                colors = SliderDefaults.colors(
                    thumbColor = accentColor,
                    activeTrackColor = accentColor,
                    inactiveTrackColor = Color(0xFF28332C)
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(20.dp)
            )
            Text(
                text = fmt(if (durationMs > 1L) durationMs else 29_000L),
                color = Color(0xFF94A3B8),
                fontSize = 10.5.sp
            )
        }
    }
}

@Composable
private fun MusicNeonProgressCard(
    accentColor: Color,
    coverUrl: String?,
    title: String,
    artist: String,
    progressFraction: Float,
    percentInt: Int,
    statusText: String,
    onCancel: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "musicNeon")
    val borderProgress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "musicBorderSeg"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(amoledSurface(Color(0xFF101613)))
            .drawWithCache {
                val cornerPx = 22.dp.toPx()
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
                val segLen = totalLen * 0.3f
                val segPath = Path()
                val brush = Brush.sweepGradient(
                    colors = listOf(accentColor, Color(0xFF22D3EE), accentColor),
                    center = Offset(size.width / 2f, size.height / 2f)
                )
                val core = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                val halo = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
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
                        drawPath(segPath, brush, alpha = 0.25f, style = halo)
                        drawPath(segPath, brush, alpha = 1f, style = core)
                    }
                }
            }
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(amoledSurface(Color(0xFF1A221D))),
                contentAlignment = Alignment.Center
            ) {
                if (!coverUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = coverUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Preparing MP3",
                    color = accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (artist.isNotBlank()) {
                    Text(
                        text = artist,
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = "$percentInt%",
                color = accentColor,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50))
                .background(amoledSurface(Color(0xFF1F2B23)))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progressFraction.coerceAtLeast(0.04f))
                    .clip(RoundedCornerShape(50))
                    .background(accentColor)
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
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFF261416))
                    .clickable { onCancel() }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}
