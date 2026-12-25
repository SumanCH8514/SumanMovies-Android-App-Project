package com.sumanonline.sumanmovies.ui.screens.yoturkish

import com.sumanonline.sumanmovies.ui.theme.contrastInk
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.ui.theme.amoledSurface

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.yoturkish.YoTurkishActor
import com.sumanonline.sumanmovies.data.remote.yoturkish.YoTurkishMobileClient
import com.sumanonline.sumanmovies.data.remote.yoturkish.YoTurkishShowDetails
import com.sumanonline.sumanmovies.ui.components.rememberProviderShimmerBrush
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YoTurkishDetailsScreen(
    showSlug: String,
    onBack: () -> Unit,
    onActorClick: (YoTurkishActor) -> Unit,
    onPlayEpisode: (MediaItem, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = LocalAppAccent.current.adaptive
    val scope = rememberCoroutineScope()
    val client = remember { YoTurkishMobileClient() }

    var details by remember(showSlug) { mutableStateOf<YoTurkishShowDetails?>(null) }
    var isLoading by remember(showSlug) { mutableStateOf(true) }
    var errorMessage by remember(showSlug) { mutableStateOf<String?>(null) }
    var retryCount by remember(showSlug) { mutableIntStateOf(0) }

    var isDownloadSheetOpen by remember { mutableStateOf(false) }
    var isFetchingDownloads by remember { mutableStateOf(false) }
    var downloadLinks by remember { mutableStateOf<List<StreamSource>>(emptyList()) }
    var downloadEpisodeNum by remember { mutableIntStateOf(1) }
    var downloadError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(showSlug, retryCount) {
        isLoading = true
        errorMessage = null
        val loaded = try {
            client.getShowDetails(showSlug)
        } catch (_: Exception) {
            null
        }
        details = loaded
        isLoading = false
        if (loaded == null) {
            errorMessage = "Unable to load show details right now."
        }
    }

    fun requestDownloads(epNum: Int, epSlug: String, title: String) {
        downloadEpisodeNum = epNum
        downloadLinks = emptyList()
        downloadError = null
        isFetchingDownloads = true
        isDownloadSheetOpen = true
        scope.launch {
            val streams = try {
                client.resolveEpisodeStreams(
                    mediaIdOrSlug = "${YoTurkishMobileClient.PREFIX}$showSlug:ep:$epSlug",
                    episodeNumber = epNum,
                    mediaTitle = title
                )
            } catch (_: Exception) {
                emptyList()
            }
            val directMp4s = streams.filter { it.format.equals("MP4", ignoreCase = true) }
            downloadLinks = directMp4s.ifEmpty { streams }
            isFetchingDownloads = false
            if (downloadLinks.isEmpty()) {
                downloadError = "No direct download links found for Episode $epNum."
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(amoledSurface(Color(0xFF0B0C10)))
    ) {
        when {
            isLoading -> {
                YoTurkishDetailsSkeleton(onBack = onBack)
            }
            details == null -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(16.dp)
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = errorMessage ?: "Unable to load show details",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { retryCount++ },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(appText(R.string.action_retry), color = accent.contrastInk, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            else -> {
                val show = details!!
                var isInfoExpanded by remember(show.slug) { mutableStateOf(false) }
                var isReversed by remember(show.slug) { mutableStateOf(false) }
                var isGridView by remember(show.slug) { mutableStateOf(true) }
                val chunkSize = 50
                val chunkCount = ((show.episodes.size + chunkSize - 1) / chunkSize).coerceAtLeast(1)
                var selectedChunk by remember(show.slug) { mutableIntStateOf(0) }

                val orderedEpisodes = remember(show.episodes, isReversed) {
                    if (isReversed) show.episodes.reversed() else show.episodes
                }
                val visibleEpisodes = remember(orderedEpisodes, selectedChunk) {
                    if (orderedEpisodes.size <= chunkSize) {
                        orderedEpisodes
                    } else {
                        val start = (selectedChunk * chunkSize).coerceAtMost(orderedEpisodes.size)
                        val end = (start + chunkSize).coerceAtMost(orderedEpisodes.size)
                        orderedEpisodes.subList(start, end)
                    }
                }

                fun playEp(epNumber: Int, epSlug: String) {
                    val mediaItem = MediaItem(
                        id = "${YoTurkishMobileClient.PREFIX}${show.slug}:ep:$epSlug",
                        title = show.title,
                        mediaType = MediaType.SERIES,
                        posterUrl = show.posterUrl,
                        backdropUrl = show.backdropUrl,
                        year = show.year,
                        provider = "yoturkish"
                    )
                    onPlayEpisode(mediaItem, 1, epNumber)
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    contentPadding = PaddingValues(bottom = 36.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp)
                        ) {
                            val heroImg = show.backdropUrl ?: show.posterUrl
                            if (!heroImg.isNullOrBlank()) {
                                AsyncImage(
                                    model = heroImg,
                                    contentDescription = show.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.0f to Color.Black.copy(alpha = 0.35f),
                                            0.55f to Color.Transparent,
                                            1.0f to amoledSurface(Color(0xFF0B0C10))
                                        )
                                    )
                            )
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.55f))
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = show.title,
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { isInfoExpanded = !isInfoExpanded }
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (isInfoExpanded) "Less" else "Info",
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Tv,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                val metaParts = buildList {
                                    add("Series")
                                    show.year?.let { add(it) }
                                    show.status?.let { add(it) }
                                    if (show.genres.isNotEmpty()) add(show.genres.take(2).joinToString(" • "))
                                    if (show.episodes.isNotEmpty()) add("${show.episodes.size} Episodes")
                                }
                                Text(
                                    text = metaParts.joinToString("  |  "),
                                    color = TextSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1
                                )
                            }

                            AnimatedVisibility(
                                visible = isInfoExpanded && show.overview.isNotBlank(),
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Text(
                                    text = show.overview,
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp,
                                    modifier = Modifier.padding(top = 10.dp)
                                )
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val firstEp = show.episodes.firstOrNull()
                                if (firstEp != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.White)
                                            .clickable { playEp(firstEp.number, firstEp.slug) }
                                            .padding(horizontal = 18.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = Color.Black,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Play Ep ${firstEp.number}",
                                            color = Color.Black,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(amoledSurface(Color(0xFF191B24)))
                                            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(50))
                                            .clickable { requestDownloads(firstEp.number, firstEp.slug, show.title) }
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FileDownload,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = appText(R.string.action_download),
                                            color = Color.White,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(amoledSurface(Color(0xFF191B24)))
                                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(50))
                                        .clickable {
                                            val shareText = com.sumanonline.sumanmovies.util.ShareLinkBuilder.buildShareMessage(
                                                mediaId = "${YoTurkishMobileClient.PREFIX}${show.slug}",
                                                mediaType = MediaType.SERIES,
                                                title = show.title,
                                                posterUrl = show.posterUrl,
                                                year = show.year?.toIntOrNull()
                                            )
                                            val sendIntent = Intent().apply {
                                                action = Intent.ACTION_SEND
                                                putExtra(Intent.EXTRA_SUBJECT, show.title)
                                                putExtra(Intent.EXTRA_TEXT, shareText)
                                                type = "text/plain"
                                            }
                                            context.startActivity(Intent.createChooser(sendIntent, "Share via"))
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = appText(R.string.action_share),
                                        color = Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (show.actors.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(20.dp))
                                Text(
                                    text = "Actors",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    show.actors.forEach { actor ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(amoledSurface(Color(0xFF191B24)))
                                                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(50))
                                                .clickable { onActorClick(actor) }
                                                .padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(accent.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (!actor.photoUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = actor.photoUrl,
                                                        contentDescription = actor.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.Person,
                                                        contentDescription = null,
                                                        tint = accent,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = actor.name,
                                                color = Color.White,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(22.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = appText(R.string.action_episodes),
                                        color = Color.White,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(amoledSurface(Color(0xFF191B24)))
                                            .clickable { isReversed = !isReversed },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SwapVert,
                                            contentDescription = "Sort Episodes",
                                            tint = if (isReversed) accent else Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(amoledSurface(Color(0xFF191B24)))
                                        .clickable { isGridView = !isGridView },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isGridView) Icons.Default.ViewList else Icons.Default.GridView,
                                        contentDescription = "Toggle View",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

                            if (chunkCount > 1) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    repeat(chunkCount) { chunkIdx ->
                                        val startIdx = chunkIdx * chunkSize
                                        val endIdx = (startIdx + chunkSize).coerceAtMost(orderedEpisodes.size)
                                        val startEp = orderedEpisodes.getOrNull(startIdx)?.number ?: (startIdx + 1)
                                        val endEp = orderedEpisodes.getOrNull(endIdx - 1)?.number ?: endIdx
                                        val chunkLabel = if (isReversed) "$endEp-$startEp" else "$startEp-$endEp"
                                        val isSelected = selectedChunk == chunkIdx
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(if (isSelected) Color.White else amoledSurface(Color(0xFF191B24)))
                                                .border(
                                                    1.dp,
                                                    if (isSelected) Color.White else Color.White.copy(alpha = 0.08f),
                                                    RoundedCornerShape(50)
                                                )
                                                .clickable { selectedChunk = chunkIdx }
                                                .padding(horizontal = 16.dp, vertical = 7.dp)
                                        ) {
                                            Text(
                                                text = chunkLabel,
                                                color = if (isSelected) Color.Black else Color.White,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            if (isGridView) {
                                val columns = 6
                                val rows = visibleEpisodes.chunked(columns)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    rows.forEachIndexed { rowIdx, rowItems ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowItems.forEachIndexed { colIdx, ep ->
                                                val isFirstHighlight = selectedChunk == 0 && rowIdx == 0 && colIdx == 0
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(if (isFirstHighlight) Color.White else amoledSurface(Color(0xFF171923)))
                                                        .border(
                                                            1.dp,
                                                            if (isFirstHighlight) Color.White else Color.White.copy(alpha = 0.06f),
                                                            RoundedCornerShape(10.dp)
                                                        )
                                                        .clickable { playEp(ep.number, ep.slug) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = ep.number.toString(),
                                                        color = if (isFirstHighlight) Color.Black else Color.White,
                                                        fontSize = 13.5.sp,
                                                        fontWeight = if (isFirstHighlight) FontWeight.Bold else FontWeight.SemiBold,
                                                        maxLines = 1
                                                    )
                                                }
                                            }
                                            repeat(columns - rowItems.size) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    visibleEpisodes.forEach { ep ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(amoledSurface(Color(0xFF171923)))
                                                .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(10.dp))
                                                .clickable { playEp(ep.number, ep.slug) }
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = ep.title,
                                                color = Color.White,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White.copy(alpha = 0.08f))
                                                        .clickable { requestDownloads(ep.number, ep.slug, show.title) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.FileDownload,
                                                        contentDescription = "Download",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(CircleShape)
                                                        .background(accent.copy(alpha = 0.18f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = "Play",
                                                        tint = accent,
                                                        modifier = Modifier.size(16.dp)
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

    if (isDownloadSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { isDownloadSheetOpen = false },
            containerColor = amoledSurface(Color(0xFF12141B))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Download Episode $downloadEpisodeNum",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(14.dp))
                when {
                    isFetchingDownloads -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 18.dp)
                        ) {
                            CircularProgressIndicator(
                                color = accent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Fetching direct download links...",
                                color = TextSecondary,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                    downloadError != null -> {
                        Text(
                            text = downloadError.orEmpty(),
                            color = TextSecondary,
                            fontSize = 13.5.sp,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                    else -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            downloadLinks.forEach { link ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(amoledSurface(Color(0xFF191B24)))
                                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                        .clickable {
                                            val currentShow = details
                                            val mediaItem = MediaItem(
                                                id = "${YoTurkishMobileClient.PREFIX}${currentShow?.slug ?: showSlug}",
                                                title = currentShow?.title ?: showSlug,
                                                mediaType = MediaType.SERIES,
                                                posterUrl = currentShow?.posterUrl,
                                                backdropUrl = currentShow?.backdropUrl,
                                                year = currentShow?.year,
                                                provider = "yoturkish"
                                            )
                                            val episodeObj = Episode(
                                                id = "${mediaItem.id}_s1e$downloadEpisodeNum",
                                                seasonNumber = 1,
                                                episodeNumber = downloadEpisodeNum,
                                                title = "Episode $downloadEpisodeNum"
                                            )
                                            isDownloadSheetOpen = false
                                            scope.launch {
                                                runCatching {
                                                    SumanMoviesApp.get().downloadManager.enqueueDownload(
                                                        item = mediaItem,
                                                        stream = link,
                                                        episode = episodeObj
                                                    )
                                                }.onSuccess {
                                                    Toast.makeText(
                                                        context,
                                                        "Added to Downloads: ${mediaItem.title} Ep $downloadEpisodeNum",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }.onFailure {
                                                    Toast.makeText(
                                                        context,
                                                        "Unable to queue download",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = link.label.ifBlank { link.quality },
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        val meta = listOfNotNull(link.format, link.sizeFormatted).joinToString(" • ")
                                        if (meta.isNotBlank()) {
                                            Text(
                                                text = meta,
                                                color = TextSecondary,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Default.FileDownload,
                                        contentDescription = "Download",
                                        tint = accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun YoTurkishDetailsSkeleton(onBack: () -> Unit) {
    val brush = rememberProviderShimmerBrush()
    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(290.dp)
                    .background(brush)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(24.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(brush)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .width(100.dp)
                                .height(40.dp)
                                .clip(RoundedCornerShape(50))
                                .background(brush)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                repeat(4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        repeat(6) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(brush)
                            )
                        }
                    }
                }
            }
        }
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White
            )
        }
    }
}
