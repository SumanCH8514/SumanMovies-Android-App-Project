package com.sumanonline.sumanmovies.ui.screens.downloader

import com.sumanonline.sumanmovies.ui.theme.appText
import android.content.ClipboardManager
import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfDocument
import android.media.MediaScannerConnection
import android.os.Environment
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.local.entities.DownloadEntity
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.downloader.YtdlLolClient
import com.sumanonline.sumanmovies.data.remote.downloader.YtdlMediaMode
import com.sumanonline.sumanmovies.data.remote.downloader.YtdlQuality
import com.sumanonline.sumanmovies.data.remote.downloader.YtdlSession
import com.sumanonline.sumanmovies.data.remote.downloader.YtdlTaskUpdate
import com.sumanonline.sumanmovies.ui.components.BrandFooterWatermark
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

private enum class LinkedInMode {
    VIDEO, IMAGES
}

private enum class LinkedInPhase {
    IDLE, WORKING, READY, ERROR
}

@Composable
fun LinkedInDownloaderScreen(
    initialUrl: String = "",
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ytdlClient = remember { YtdlLolClient() }
    val imageHttpClient = remember {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }
    val linkedInBlue = Color(0xFF0A66C2)
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var urlInput by remember { mutableStateOf(initialUrl) }
    var isFocused by remember { mutableStateOf(false) }
    var selectedMode by remember { mutableStateOf(LinkedInMode.VIDEO) }
    var selectedQuality by remember { mutableStateOf(YtdlQuality.BEST) }
    var phase by remember { mutableStateOf(LinkedInPhase.IDLE) }
    var progressPercent by remember { mutableFloatStateOf(0f) }
    var statusText by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var readyUrl by remember { mutableStateOf("") }
    var readyTitle by remember { mutableStateOf("") }
    var activeTaskId by remember { mutableStateOf<String?>(null) }
    var activeSession by remember { mutableStateOf<YtdlSession?>(null) }
    var activeJob by remember { mutableStateOf<Job?>(null) }
    var isSavingVideo by remember { mutableStateOf(false) }

    var isFetchingImages by remember { mutableStateOf(false) }
    var isDetectingMedia by remember { mutableStateOf(false) }
    var lastDetectedUrl by remember { mutableStateOf("") }
    var imagePostTitle by remember { mutableStateOf("LinkedIn Post") }
    var fetchedImages by remember { mutableStateOf<List<String>>(emptyList()) }
    var nativePdfUrl by remember { mutableStateOf<String?>(null) }
    var directVideoUrl by remember { mutableStateOf<String?>(null) }
    var directVideoTitle by remember { mutableStateOf<String?>(null) }
    var savedImageUrls by remember { mutableStateOf<Set<String>>(emptySet()) }
    var savingImageUrl by remember { mutableStateOf<String?>(null) }
    var isExportingZip by remember { mutableStateOf(false) }
    var isExportingPdf by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose { activeJob?.cancel() }
    }

    fun startVideoFetch() {
        val clean = urlInput.trim()
        if (!YtdlLolClient.isValidUrl(clean)) {
            phase = LinkedInPhase.ERROR
            errorMessage = "Please paste a valid LinkedIn post URL."
            return
        }
        activeJob?.cancel()
        phase = LinkedInPhase.WORKING
        progressPercent = 6f
        statusText = "Connecting to ytdl worker..."
        errorMessage = ""
        readyUrl = ""
        readyTitle = ""

        activeJob = scope.launch {
            val cachedDirect = directVideoUrl?.takeIf { it.startsWith("http") }
            if (cachedDirect != null) {
                progressPercent = 100f
                readyUrl = cachedDirect
                readyTitle = YtdlLolClient.cleanMediaTitle(directVideoTitle.orEmpty(), "LinkedIn Video")
                statusText = "Complete"
                phase = LinkedInPhase.READY
                return@launch
            }

            statusText = "Checking fast LinkedIn extractor..."
            progressPercent = 10f
            val lnkdRes = ytdlClient.extractViaLnkdDownloader(clean).getOrNull()
            val fastVid = lnkdRes?.videos?.firstOrNull()?.url
            if (!fastVid.isNullOrBlank()) {
                directVideoUrl = fastVid
                directVideoTitle = lnkdRes.title
                progressPercent = 100f
                readyUrl = fastVid
                readyTitle = YtdlLolClient.cleanMediaTitle(lnkdRes.title, "LinkedIn Video")
                statusText = "Complete"
                phase = LinkedInPhase.READY
                return@launch
            }

            val session = ytdlClient.fetchSession().getOrElse { err ->
                phase = LinkedInPhase.ERROR
                errorMessage = err.message ?: "Unable to connect to ytdl"
                return@launch
            }
            activeSession = session
            progressPercent = 16f
            statusText = "Starting ${selectedQuality.label} MP4 worker..."
            val taskId = ytdlClient.initiateDownload(
                url = clean,
                mode = YtdlMediaMode.VIDEO,
                quality = selectedQuality,
                session = session
            ).getOrElse { err ->
                phase = LinkedInPhase.ERROR
                errorMessage = err.message ?: "Failed to start LinkedIn video download"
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
                        readyTitle = YtdlLolClient.cleanMediaTitle(update.title, "LinkedIn Video")
                        statusText = "Complete"
                        phase = LinkedInPhase.READY
                        return@launch
                    }
                    is YtdlTaskUpdate.Failure -> {
                        phase = LinkedInPhase.ERROR
                        errorMessage = update.message
                        return@launch
                    }
                    YtdlTaskUpdate.Pending -> {
                        if (progressPercent < 30f && attempts % 2 == 0) {
                            progressPercent = (progressPercent + 1.5f).coerceAtMost(30f)
                            statusText = if (attempts < 6) "Queued on worker..." else "Processing LinkedIn video..."
                        }
                    }
                }
            }
            phase = LinkedInPhase.ERROR
            errorMessage = "Timed out waiting for LinkedIn video."
        }
    }

    fun autoDetectAndSelectMode(rawUrl: String) {
        val clean = rawUrl.trim()
        if (!YtdlLolClient.isValidUrl(clean)) return
        lastDetectedUrl = clean
        isDetectingMedia = true
        phase = LinkedInPhase.IDLE
        errorMessage = ""
        fetchedImages = emptyList()
        nativePdfUrl = null
        directVideoUrl = null
        directVideoTitle = null
        savedImageUrls = emptySet()

        scope.launch {
            val detection = ytdlClient.detectLinkedInPostMedia(clean)
            isDetectingMedia = false
            val imgs = detection.imagesResult
            if (!detection.directVideoUrl.isNullOrBlank()) {
                directVideoUrl = detection.directVideoUrl
                directVideoTitle = detection.directVideoTitle
            }
            if (!imgs?.documentPdfUrl.isNullOrBlank()) {
                nativePdfUrl = imgs?.documentPdfUrl
            }
            when {
                detection.hasVideo -> {
                    selectedMode = LinkedInMode.VIDEO
                    Toast.makeText(context, "Video detected • Video (MP4) selected", Toast.LENGTH_SHORT).show()
                }
                imgs != null && imgs.imageUrls.isNotEmpty() -> {
                    selectedMode = LinkedInMode.IMAGES
                    imagePostTitle = imgs.title
                    fetchedImages = imgs.imageUrls
                    Toast.makeText(context, "${imgs.imageUrls.size} image${if (imgs.imageUrls.size == 1) "" else "s"} detected", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun startImagesFetch() {
        val clean = urlInput.trim()
        if (!YtdlLolClient.isValidUrl(clean)) {
            phase = LinkedInPhase.ERROR
            errorMessage = "Please paste a valid LinkedIn post URL."
            return
        }
        isFetchingImages = true
        phase = LinkedInPhase.IDLE
        errorMessage = ""
        fetchedImages = emptyList()
        savedImageUrls = emptySet()

        scope.launch {
            val res = ytdlClient.fetchLinkedInPostImages(clean)
            isFetchingImages = false
            res.onSuccess { result ->
                imagePostTitle = result.title
                fetchedImages = result.imageUrls
                nativePdfUrl = result.documentPdfUrl
            }.onFailure { err ->
                phase = LinkedInPhase.ERROR
                errorMessage = err.message ?: "No images found on this LinkedIn post."
            }
        }
    }

    LaunchedEffect(urlInput) {
        val clean = urlInput.trim()
        val lower = clean.lowercase()
        val looksLikeLinkedIn = YtdlLolClient.isValidUrl(clean) &&
            (lower.contains("linkedin.com") || lower.contains("lnkd.in"))
        if (looksLikeLinkedIn && clean != lastDetectedUrl && !isDetectingMedia) {
            delay(350L)
            if (urlInput.trim() == clean && clean != lastDetectedUrl) {
                autoDetectAndSelectMode(clean)
            }
        }
    }

    LaunchedEffect(initialUrl) {
        if (initialUrl.isNotBlank()) {
            urlInput = initialUrl
        }
    }

    fun saveVideoToDownloads() {
        val finalUrl = readyUrl
        val session = activeSession
        if (finalUrl.isBlank() || isSavingVideo) return
        isSavingVideo = true
        scope.launch {
            try {
                val cleanTitle = YtdlLolClient.cleanMediaTitle(readyTitle, "LinkedIn Video")
                val mediaItem = MediaItem(
                    id = "ytdl:${activeTaskId ?: System.currentTimeMillis()}",
                    title = cleanTitle,
                    overview = "LinkedIn Video",
                    mediaType = MediaType.MOVIE,
                    provider = "ytdl"
                )
                val headers = buildMap {
                    put("User-Agent", YtdlLolClient.USER_AGENT)
                    put("Referer", "${YtdlLolClient.BASE_URL}/")
                    put("__ytdl_platform", "LinkedIn")
                    put("__ytdl_media_kind", "Video")
                    if (session != null && session.cookieHeader.isNotBlank()) {
                        put("Cookie", session.cookieHeader)
                    }
                }
                val stream = StreamSource(
                    quality = selectedQuality.label,
                    format = "MP4",
                    url = finalUrl,
                    headers = headers,
                    directFile = true,
                    label = "$cleanTitle • MP4",
                    provider = "ytdl",
                    title = cleanTitle,
                    isOnline = true,
                    mirrorName = "LinkedIn"
                )
                SumanMoviesApp.get().downloadManager.enqueueDownload(mediaItem, stream)
                Toast.makeText(context, "Added to Downloads: $cleanTitle", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, e.message ?: "Failed to enqueue download", Toast.LENGTH_SHORT).show()
            } finally {
                isSavingVideo = false
                phase = LinkedInPhase.IDLE
            }
        }
    }

    fun saveSingleImage(imgUrl: String, index: Int) {
        if (savingImageUrl != null) return
        savingImageUrl = imgUrl
        scope.launch {
            val savedFile = withContext(Dispatchers.IO) {
                downloadLinkedInImage(context, imageHttpClient, imgUrl, imagePostTitle, index)
            }
            savingImageUrl = null
            if (savedFile != null) {
                savedImageUrls = savedImageUrls + imgUrl
                Toast.makeText(context, "Saved image to Downloads", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Failed to save image", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun saveAllImages() {
        val pending = fetchedImages.filterNot { it in savedImageUrls }
        if (pending.isEmpty()) return
        scope.launch {
            var count = 0
            for ((idx, imgUrl) in fetchedImages.withIndex()) {
                if (imgUrl in savedImageUrls) continue
                savingImageUrl = imgUrl
                val saved = withContext(Dispatchers.IO) {
                    downloadLinkedInImage(context, imageHttpClient, imgUrl, imagePostTitle, idx + 1)
                }
                if (saved != null) {
                    savedImageUrls = savedImageUrls + imgUrl
                    count++
                }
            }
            savingImageUrl = null
            Toast.makeText(context, "Saved $count image${if (count == 1) "" else "s"}", Toast.LENGTH_SHORT).show()
        }
    }

    fun saveAllAsZip() {
        if (fetchedImages.isEmpty() || isExportingZip || isExportingPdf) return
        isExportingZip = true
        val urls = fetchedImages
        val postTitle = imagePostTitle
        scope.launch {
            val zipFile = withContext(Dispatchers.IO) {
                exportLinkedInImagesAsZip(context, imageHttpClient, urls, postTitle)
            }
            isExportingZip = false
            if (zipFile != null && zipFile.exists()) {
                Toast.makeText(context, "Saved ZIP to Downloads: ${zipFile.name}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Failed to create ZIP archive", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun saveAllAsPdf() {
        if ((fetchedImages.isEmpty() && nativePdfUrl.isNullOrBlank()) || isExportingPdf || isExportingZip) return
        isExportingPdf = true
        val urls = fetchedImages
        val postTitle = imagePostTitle
        val docUrl = nativePdfUrl
        scope.launch {
            val pdfFile = withContext(Dispatchers.IO) {
                if (!docUrl.isNullOrBlank()) {
                    downloadNativeLinkedInPdf(context, imageHttpClient, docUrl, postTitle, urls.firstOrNull())
                        ?: exportLinkedInImagesAsPdf(context, imageHttpClient, urls, postTitle)
                } else {
                    exportLinkedInImagesAsPdf(context, imageHttpClient, urls, postTitle)
                }
            }
            isExportingPdf = false
            if (pdfFile != null && pdfFile.exists()) {
                Toast.makeText(context, "Saved PDF to Downloads: ${pdfFile.name}", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Failed to create PDF document", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun cancelVideoJob() {
        val tid = activeTaskId
        val s = activeSession
        activeJob?.cancel()
        activeJob = null
        phase = LinkedInPhase.IDLE
        progressPercent = 0f
        if (tid != null && s != null) {
            scope.launch { ytdlClient.cancelTask(tid, s) }
        }
        activeTaskId = null
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(top = 6.dp, bottom = navInset + 24.dp)
    ) {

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
                painter = painterResource(id = R.drawable.ic_brand_linkedin),
                contentDescription = "LinkedIn",
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "LinkedIn Downloader",
                    color = TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.3).sp
                )
                Text(
                    text = "Videos & images • Powered by ytdl",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.5.sp
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "PASTE LINKEDIN POST URL",
                color = Color(0xFF94A3B8),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF141418))
                    .border(
                        BorderStroke(1.dp, if (isFocused) linkedInBlue else Color(0xFF282830)),
                        RoundedCornerShape(14.dp)
                    )
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (urlInput.isEmpty()) {
                        Text(
                            text = "https://www.linkedin.com/posts/...",
                            color = Color(0xFF6B7280),
                            fontSize = 13.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        singleLine = true,
                        textStyle = TextStyle(color = TextPrimary, fontSize = 13.5.sp),
                        cursorBrush = SolidColor(linkedInBlue),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(
                            onGo = { autoDetectAndSelectMode(urlInput) }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isFocused = it.isFocused }
                    )
                }
                if (urlInput.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            urlInput = ""
                            lastDetectedUrl = ""
                            fetchedImages = emptyList()
                            nativePdfUrl = null
                            directVideoUrl = null
                            directVideoTitle = null
                            phase = LinkedInPhase.IDLE
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1F222A))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)), RoundedCornerShape(10.dp))
                        .clickable {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val clip = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                            if (!clip.isNullOrBlank()) {
                                lastDetectedUrl = ""
                                urlInput = clip
                            } else {
                                Toast.makeText(context, "Clipboard is empty", Toast.LENGTH_SHORT).show()
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentPaste,
                        contentDescription = "Paste",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Paste",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Text(
                text = "FORMAT",
                color = Color(0xFF94A3B8),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(
                    Triple(LinkedInMode.VIDEO, "Video (MP4)", Icons.Default.Videocam),
                    Triple(LinkedInMode.IMAGES, "Images (JPG)", Icons.Default.Image)
                ).forEach { (mode, label, icon) ->
                    val selected = selectedMode == mode
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) linkedInBlue.copy(alpha = 0.22f) else Color(0xFF141418))
                            .border(
                                BorderStroke(1.dp, if (selected) linkedInBlue else Color(0xFF282830)),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                selectedMode = mode
                                phase = LinkedInPhase.IDLE
                                errorMessage = ""
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) Color.White else Color(0xFF9CA3AF),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = label,
                            color = if (selected) Color.White else Color(0xFF9CA3AF),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (selectedMode == LinkedInMode.VIDEO) {
                Text(
                    text = "QUALITY PRESET",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    YtdlQuality.entries.forEach { q ->
                        val isSel = selectedQuality == q
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSel) Color.White else Color(0xFF141418))
                                .border(
                                    BorderStroke(1.dp, if (isSel) Color.White else Color(0xFF282830)),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { selectedQuality = q },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = q.label,
                                color = if (isSel) Color.Black else Color(0xFFD1D5DB),
                                fontSize = 11.5.sp,
                                fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (isDetectingMedia) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircularProgressIndicator(
                        color = linkedInBlue,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Detecting post media type...",
                        color = Color(0xFF93C5FD),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(linkedInBlue)
                    .clickable(enabled = !isFetchingImages && !isDetectingMedia && phase != LinkedInPhase.WORKING) {
                        if (selectedMode == LinkedInMode.VIDEO) startVideoFetch() else startImagesFetch()
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                if (isFetchingImages) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Fetching Images...",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedMode == LinkedInMode.VIDEO) "Fetch Video" else "Fetch Images",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            AnimatedVisibility(
                visible = phase == LinkedInPhase.ERROR,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(120))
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
                            .clickable { phase = LinkedInPhase.IDLE }
                    )
                }
            }

            if (selectedMode == LinkedInMode.IMAGES && fetchedImages.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${fetchedImages.size} Image${if (fetchedImages.size == 1) "" else "s"} Found",
                        color = TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF1A222E))
                                .border(BorderStroke(1.dp, linkedInBlue.copy(alpha = 0.55f)), RoundedCornerShape(9.dp))
                                .clickable(enabled = !isExportingZip && !isExportingPdf) { saveAllAsZip() },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isExportingZip) {
                                CircularProgressIndicator(
                                    color = Color(0xFF93C5FD),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Text(
                                    text = "Save as Zip",
                                    color = Color(0xFF93C5FD),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF28191D))
                                .border(BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.5f)), RoundedCornerShape(9.dp))
                                .clickable(enabled = !isExportingPdf && !isExportingZip) { saveAllAsPdf() },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isExportingPdf) {
                                CircularProgressIndicator(
                                    color = Color(0xFFFCA5A5),
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Text(
                                    text = "Download PDF",
                                    color = Color(0xFFFCA5A5),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                        if (fetchedImages.size > 1) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(linkedInBlue)
                                    .clickable(enabled = !isExportingZip && !isExportingPdf) { saveAllImages() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Save All",
                                    color = Color.White,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    fetchedImages.chunked(2).forEachIndexed { rowIdx, pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEachIndexed { colIdx, imgUrl ->
                                val itemNumber = rowIdx * 2 + colIdx + 1
                                val isSaved = imgUrl in savedImageUrls
                                val isSaving = savingImageUrl == imgUrl
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF141418))
                                        .border(
                                            BorderStroke(1.dp, if (isSaved) Color(0xFF10B981).copy(alpha = 0.6f) else Color(0xFF282830)),
                                            RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    AsyncImage(
                                        model = imgUrl,
                                        contentDescription = "LinkedIn Image $itemNumber",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(Color.Black.copy(alpha = 0.62f))
                                            .clickable(enabled = !isSaving && !isSaved) {
                                                saveSingleImage(imgUrl, itemNumber)
                                            }
                                            .padding(vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when {
                                            isSaving -> CircularProgressIndicator(
                                                color = Color.White,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            isSaved -> Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.CheckCircle,
                                                    contentDescription = null,
                                                    tint = Color(0xFF34D399),
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "Saved",
                                                    color = Color(0xFF34D399),
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            else -> Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Download,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = appText(R.string.action_save),
                                                    color = Color.White,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        BrandFooterWatermark()
    }

    if (phase == LinkedInPhase.WORKING) {
        val transition = rememberInfiniteTransition(label = "liNeon")
        val borderProgress by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(2100, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "liSeg"
        )
        Dialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF101318))
                    .drawWithCache {
                        val cornerPx = 20.dp.toPx()
                        val inset = 1.dp.toPx()
                        val rrPath = Path().apply {
                            addRoundRect(
                                RoundRect(inset, inset, size.width - inset, size.height - inset, CornerRadius(cornerPx, cornerPx)),
                                Path.Direction.Clockwise
                            )
                        }
                        val pm = PathMeasure().apply { setPath(rrPath, false) }
                        val totalLen = pm.length
                        val segLen = totalLen * 0.3f
                        val segPath = Path()
                        val brush = Brush.sweepGradient(
                            colors = listOf(linkedInBlue, Color(0xFF60A5FA), linkedInBlue),
                            center = Offset(size.width / 2f, size.height / 2f)
                        )
                        val core = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                        val halo = Stroke(6.dp.toPx(), cap = StrokeCap.Round)
                        val base = Stroke(1.dp.toPx())
                        onDrawWithContent {
                            drawContent()
                            drawPath(rrPath, Color.White.copy(alpha = 0.08f), style = base)
                            if (totalLen > 0f) {
                                val s = borderProgress * totalLen
                                val e = s + segLen
                                segPath.reset()
                                if (e <= totalLen) pm.getSegment(s, e, segPath, true)
                                else {
                                    pm.getSegment(s, totalLen, segPath, true)
                                    pm.getSegment(0f, e - totalLen, segPath, true)
                                }
                                drawPath(segPath, brush, alpha = 0.25f, style = halo)
                                drawPath(segPath, brush, alpha = 1f, style = core)
                            }
                        }
                    }
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Preparing LinkedIn Video",
                        color = Color.White,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${progressPercent.toInt()}%",
                        color = Color(0xFF60A5FA),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF1F242E))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth((progressPercent / 100f).coerceIn(0.04f, 1f))
                            .clip(RoundedCornerShape(50))
                            .background(linkedInBlue)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = statusText,
                        color = TextMuted,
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
                            .clickable { cancelVideoJob() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }

    if (phase == LinkedInPhase.READY) {
        var secondsLeft by remember(readyUrl) { mutableIntStateOf(5) }
        val countdownFraction by animateFloatAsState(
            targetValue = (secondsLeft / 5f).coerceIn(0f, 1f),
            animationSpec = tween(450),
            label = "liCountdown"
        )
        LaunchedEffect(readyUrl) {
            while (secondsLeft > 0) {
                delay(1000L)
                secondsLeft--
            }
            saveVideoToDownloads()
        }
        Dialog(onDismissRequest = { phase = LinkedInPhase.IDLE }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF101318))
                    .border(BorderStroke(1.dp, linkedInBlue.copy(alpha = 0.55f)), RoundedCornerShape(22.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Media Ready",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(linkedInBlue.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${secondsLeft}s",
                            color = Color(0xFF93C5FD),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = readyTitle,
                    color = Color(0xFFD1D5DB),
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFF1F242E))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(countdownFraction)
                            .clip(RoundedCornerShape(50))
                            .background(linkedInBlue)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(linkedInBlue)
                        .clickable { saveVideoToDownloads() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Save to Downloads",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun downloadLinkedInImage(
    context: Context,
    client: OkHttpClient,
    url: String,
    rawTitle: String,
    index: Int
): File? {
    return try {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", YtdlLolClient.USER_AGENT)
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val bytes = resp.body?.bytes() ?: return null
            if (bytes.isEmpty()) return null
            val contentType = resp.header("Content-Type").orEmpty().lowercase()
            val ext = when {
                contentType.contains("png") -> ".png"
                contentType.contains("webp") -> ".webp"
                else -> ".jpg"
            }
            val publicDl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val primaryDir = File(publicDl, "SumanOnline Web Services/SumanMovies/MediaDownloader/LinkedIn/Images")
            val dir = if (try { primaryDir.mkdirs(); primaryDir.exists() && primaryDir.canWrite() } catch (_: Exception) { false }) {
                primaryDir
            } else {
                val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
                File(base, "SumanOnline Web Services/SumanMovies/MediaDownloader/LinkedIn/Images").apply { mkdirs() }
            }
            val safeName = YtdlLolClient.cleanMediaTitle(rawTitle, "LinkedIn_Post")
                .replace(Regex("""[\\/:*?"<>|]"""), "_")
                .take(48)
                .trim()
                .ifBlank { "LinkedIn_Post" }
            val dest = File(dir, "${safeName}_$index - SumanMovies_App$ext")
            FileOutputStream(dest).use { it.write(bytes) }
            MediaScannerConnection.scanFile(context, arrayOf(dest.absolutePath), null, null)
            dest
        }
    } catch (_: Exception) {
        null
    }
}

private fun resolveLinkedInDir(context: Context, subfolder: String): File {
    val publicDl = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
    val primaryDir = File(publicDl, "SumanOnline Web Services/SumanMovies/MediaDownloader/LinkedIn/$subfolder")
    val ok = try {
        primaryDir.mkdirs()
        primaryDir.exists() && primaryDir.canWrite()
    } catch (_: Exception) {
        false
    }
    if (ok) return primaryDir
    val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
    return File(base, "SumanOnline Web Services/SumanMovies/MediaDownloader/LinkedIn/$subfolder").apply { mkdirs() }
}

private suspend fun exportLinkedInImagesAsZip(
    context: Context,
    client: OkHttpClient,
    urls: List<String>,
    rawTitle: String
): File? {
    return try {
        val dir = resolveLinkedInDir(context, "Images")
        val safeName = YtdlLolClient.cleanMediaTitle(rawTitle, "LinkedIn_Images")
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .take(52)
            .trim()
            .ifBlank { "LinkedIn_Images" }
        val destZip = File(dir, "$safeName - SumanMovies_App.zip")
        var addedCount = 0
        ZipOutputStream(FileOutputStream(destZip)).use { zos ->
            urls.forEachIndexed { idx, imgUrl ->
                try {
                    val req = Request.Builder()
                        .url(imgUrl)
                        .header("User-Agent", YtdlLolClient.USER_AGENT)
                        .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) return@use
                        val bytes = resp.body?.bytes() ?: return@use
                        if (bytes.isEmpty()) return@use
                        val ct = resp.header("Content-Type").orEmpty().lowercase()
                        val ext = when {
                            ct.contains("png") -> "png"
                            ct.contains("webp") -> "webp"
                            else -> "jpg"
                        }
                        zos.putNextEntry(ZipEntry("${safeName}_${idx + 1}.$ext"))
                        zos.write(bytes)
                        zos.closeEntry()
                        addedCount++
                    }
                } catch (_: Exception) {}
            }
        }
        if (addedCount == 0 || destZip.length() <= 0L) {
            try { destZip.delete() } catch (_: Exception) {}
            return null
        }
        MediaScannerConnection.scanFile(context, arrayOf(destZip.absolutePath), arrayOf("application/zip"), null)
        registerCompletedBundleDownload(destZip, safeName, "ZIP", urls.firstOrNull())
        destZip
    } catch (_: Exception) {
        null
    }
}

private suspend fun downloadNativeLinkedInPdf(
    context: Context,
    client: OkHttpClient,
    pdfUrl: String,
    rawTitle: String,
    posterUrl: String?
): File? {
    return try {
        val dir = resolveLinkedInDir(context, "Documents")
        val safeName = YtdlLolClient.cleanMediaTitle(rawTitle, "LinkedIn_Post")
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .take(52)
            .trim()
            .ifBlank { "LinkedIn_Post" }
        val destPdf = File(dir, "$safeName - SumanMovies_App.pdf")
        val req = Request.Builder()
            .url(pdfUrl)
            .header("User-Agent", YtdlLolClient.USER_AGENT)
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val bytes = resp.body?.bytes() ?: return null
            if (bytes.size < 100) return null
            FileOutputStream(destPdf).use { it.write(bytes) }
        }
        MediaScannerConnection.scanFile(context, arrayOf(destPdf.absolutePath), arrayOf("application/pdf"), null)
        registerCompletedBundleDownload(destPdf, safeName, "PDF", posterUrl)
        destPdf
    } catch (_: Exception) {
        null
    }
}

private suspend fun exportLinkedInImagesAsPdf(
    context: Context,
    client: OkHttpClient,
    urls: List<String>,
    rawTitle: String
): File? {
    val pdfDoc = PdfDocument()
    return try {
        val dir = resolveLinkedInDir(context, "Documents")
        val safeName = YtdlLolClient.cleanMediaTitle(rawTitle, "LinkedIn_Post")
            .replace(Regex("""[\\/:*?"<>|]"""), "_")
            .take(52)
            .trim()
            .ifBlank { "LinkedIn_Post" }
        val destPdf = File(dir, "$safeName - SumanMovies_App.pdf")
        var pageNum = 0
        for (imgUrl in urls) {
            try {
                val req = Request.Builder()
                    .url(imgUrl)
                    .header("User-Agent", YtdlLolClient.USER_AGENT)
                    .build()
                val bytes = client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) null else resp.body?.bytes()
                } ?: continue
                if (bytes.isEmpty()) continue
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: continue
                pageNum++
                val pageInfo = PdfDocument.PageInfo.Builder(bmp.width.coerceAtLeast(1), bmp.height.coerceAtLeast(1), pageNum).create()
                val page = pdfDoc.startPage(pageInfo)
                page.canvas.drawBitmap(bmp, 0f, 0f, null)
                pdfDoc.finishPage(page)
                bmp.recycle()
            } catch (_: Exception) {}
        }
        if (pageNum == 0) {
            pdfDoc.close()
            return null
        }
        FileOutputStream(destPdf).use { out ->
            pdfDoc.writeTo(out)
        }
        pdfDoc.close()
        MediaScannerConnection.scanFile(context, arrayOf(destPdf.absolutePath), arrayOf("application/pdf"), null)
        registerCompletedBundleDownload(destPdf, safeName, "PDF", urls.firstOrNull())
        destPdf
    } catch (_: Exception) {
        try { pdfDoc.close() } catch (_: Exception) {}
        null
    }
}

private suspend fun registerCompletedBundleDownload(
    file: File,
    title: String,
    format: String,
    posterUrl: String?
) {
    try {
        val now = System.currentTimeMillis()
        val len = file.length()
        val entity = DownloadEntity(
            id = "linkedin_${format.lowercase()}_$now",
            downloadId = now,
            mediaId = "linkedin:${file.nameWithoutExtension}",
            title = "$title ($format)",
            mediaType = "MOVIE",
            posterUrl = posterUrl,
            streamUrl = file.absolutePath,
            localFilePath = file.absolutePath,
            quality = format,
            fileSizeBytes = len,
            downloadedBytes = len,
            status = "COMPLETED",
            seasonNumber = 0,
            episodeNumber = 0,
            createdAt = now,
            failureReason = null,
            headersJson = """{"__stream_format":"$format","__stream_provider":"LinkedIn","__ytdl_platform":"LinkedIn"}"""
        )
        SumanMoviesApp.get().database.downloadDao().insert(entity)
    } catch (_: Exception) {}
}
