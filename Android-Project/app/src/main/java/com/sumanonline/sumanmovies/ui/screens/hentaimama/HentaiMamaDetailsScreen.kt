package com.sumanonline.sumanmovies.ui.screens.hentaimama

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.hentaimama.HentaiMamaEpisode
import com.sumanonline.sumanmovies.data.remote.hentaimama.HentaiMamaMobileClient
import kotlinx.coroutines.launch
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import com.sumanonline.sumanmovies.ui.theme.contrastInk

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HentaiMamaDetailsScreen(
    seriesIdOrUrl: String,
    viewModel: HentaiMamaViewModel,
    onBack: () -> Unit,
    onPlayEpisode: (MediaItem, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.detailsState.collectAsState()
    val accent = LocalAppAccent.current.adaptive
    val onAccent = accent.contrastInk
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sortDescending by rememberSaveable { mutableStateOf(false) }
    var isGridView by rememberSaveable { mutableStateOf(true) }
    var isLoadingDownload by remember { mutableStateOf(false) }
    var downloadOptions by remember { mutableStateOf<List<StreamSource>>(emptyList()) }
    var showDownloadDialog by remember { mutableStateOf(false) }

    LaunchedEffect(seriesIdOrUrl) {
        viewModel.loadSeriesDetails(seriesIdOrUrl)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
            .navigationBarsPadding()
    ) {
        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent)
                }
            }

            state.details == null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error ?: "Failed to load details", color = TextSecondary)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.loadSeriesDetails(seriesIdOrUrl) },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }

            else -> {
                val details = state.details!!
                val displayedEpisodes = remember(details.episodes, sortDescending) {
                    if (sortDescending) details.episodes.sortedByDescending { it.number }
                    else details.episodes.sortedBy { it.number }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp)
                        ) {
                            AsyncImage(
                                model = details.backdropUrl ?: details.posterUrl,
                                contentDescription = details.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Black.copy(alpha = 0.45f),
                                                Color.Transparent,
                                                BgDark
                                            )
                                        )
                                    )
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(106.dp)
                                        .aspectRatio(0.68f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CardDark)
                                        .border(1.dp, BorderDark, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AsyncImage(
                                        model = details.posterUrl,
                                        contentDescription = details.title,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = details.title,
                                        color = TextPrimary,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        details.year?.let {
                                            Text(it, color = TextSecondary, fontSize = 12.sp)
                                        }
                                        details.rating?.takeIf { it > 0f }?.let {
                                            Text(
                                                "★ %.1f".format(it),
                                                color = Color(0xFFFACC15),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        details.studio?.let {
                                            Text(
                                                it,
                                                color = accent,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (details.episodes.isNotEmpty()) {
                        item {
                            val firstEp = details.episodes.minByOrNull { it.number } ?: details.episodes.first()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        onPlayEpisode(
                                            MediaItem(
                                                id = "hentaimama:${details.url}",
                                                title = details.title,
                                                posterUrl = details.posterUrl,
                                                backdropUrl = details.backdropUrl,
                                                mediaType = MediaType.SERIES,
                                                provider = "hentaimama"
                                            ),
                                            firstEp.number
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Watch Episode ${firstEp.number}", fontWeight = FontWeight.Bold, maxLines = 1)
                                }
                                OutlinedButton(
                                    enabled = !isLoadingDownload,
                                    onClick = {
                                        isLoadingDownload = true
                                        scope.launch {
                                            val fetched = runCatching {
                                                HentaiMamaMobileClient().getStreams(firstEp.url, firstEp.number)
                                            }.getOrDefault(emptyList())
                                            isLoadingDownload = false
                                            if (fetched.isNotEmpty()) {
                                                downloadOptions = fetched
                                                showDownloadDialog = true
                                            } else {
                                                Toast.makeText(context, "No download links found", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    },
                                    border = BorderStroke(1.dp, BorderDark),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = CardDark,
                                        contentColor = TextPrimary
                                    )
                                ) {
                                    if (isLoadingDownload) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = accent
                                        )
                                    } else {
                                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text("Download", fontWeight = FontWeight.SemiBold, maxLines = 1)
                                }
                            }
                        }
                    }

                    if (details.genres.isNotEmpty()) {
                        item {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(details.genres, key = { it }) { g ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(CardDark)
                                            .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                                            .padding(horizontal = 11.dp, vertical = 5.dp)
                                    ) {
                                        Text(g, color = TextSecondary, fontSize = 11.5.sp, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    if (details.synopsis.isNotBlank()) {
                        item {
                            Text(
                                text = details.synopsis,
                                color = TextSecondary,
                                fontSize = 13.sp,
                                lineHeight = 19.sp,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Episodes (${details.episodes.size})",
                                color = TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { sortDescending = !sortDescending }) {
                                Icon(
                                    imageVector = Icons.Default.SwapVert,
                                    contentDescription = if (sortDescending) "Sort Ascending" else "Sort Descending",
                                    tint = if (sortDescending) accent else TextSecondary
                                )
                            }
                            IconButton(onClick = { isGridView = !isGridView }) {
                                Icon(
                                    imageVector = if (isGridView) Icons.AutoMirrored.Filled.ViewList else Icons.Default.GridView,
                                    contentDescription = if (isGridView) "List View" else "Grid View",
                                    tint = TextSecondary
                                )
                            }
                        }
                    }

                    if (isGridView) {
                        val rows = displayedEpisodes.chunked(2)
                        items(rows, key = { row -> row.joinToString(",") { it.url } }) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { ep ->
                                    HentaiMamaEpisodeGridCard(
                                        episode = ep,
                                        fallbackPoster = details.posterUrl,
                                        accent = accent,
                                        onClick = {
                                            onPlayEpisode(
                                                MediaItem(
                                                    id = "hentaimama:${details.url}",
                                                    title = details.title,
                                                    posterUrl = details.posterUrl,
                                                    backdropUrl = details.backdropUrl,
                                                    mediaType = MediaType.SERIES,
                                                    provider = "hentaimama"
                                                ),
                                                ep.number
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (row.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(displayedEpisodes, key = { it.url }) { ep ->
                            HentaiMamaEpisodeRow(
                                episode = ep,
                                fallbackPoster = details.posterUrl,
                                accent = accent,
                                onClick = {
                                    onPlayEpisode(
                                        MediaItem(
                                            id = "hentaimama:${details.url}",
                                            title = details.title,
                                            posterUrl = details.posterUrl,
                                            backdropUrl = details.backdropUrl,
                                            mediaType = MediaType.SERIES,
                                            provider = "hentaimama"
                                        ),
                                        ep.number
                                    )
                                }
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
                .padding(8.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
        }

        if (showDownloadDialog && state.details != null) {
            val details = state.details!!
            val firstEp = details.episodes.minByOrNull { it.number } ?: details.episodes.firstOrNull()
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val servers = remember(downloadOptions) {
                downloadOptions.map { it.mirrorName?.takeIf { m -> m.isNotBlank() } ?: "HentaiMama" }.distinct()
            }
            var selectedServer by remember(downloadOptions) { mutableStateOf("All") }
            val filteredOptions = remember(downloadOptions, selectedServer) {
                if (selectedServer == "All") downloadOptions
                else downloadOptions.filter {
                    (it.mirrorName?.takeIf { m -> m.isNotBlank() } ?: "HentaiMama") == selectedServer
                }
            }

            ModalBottomSheet(
                onDismissRequest = { showDownloadDialog = false },
                sheetState = sheetState,
                containerColor = Color(0xFF0B0B0F)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp)
                        .padding(bottom = 20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(52.dp)
                                .height(74.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(CardDark)
                                .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
                        ) {
                            AsyncImage(
                                model = details.posterUrl,
                                contentDescription = details.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (firstEp != null) "Episode ${firstEp.number}" else "Download",
                                color = TextPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = if (firstEp != null) "S1 E${firstEp.number} · ${details.title}" else details.title,
                                color = TextSecondary,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = { showDownloadDialog = false },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(CardElevated)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = BorderDark, thickness = 1.dp)
                    Spacer(Modifier.height(14.dp))

                    Text(
                        text = "Server",
                        color = TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val tabs = listOf("All") + servers
                        items(tabs, key = { it }) { serverName ->
                            val active = selectedServer == serverName
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(if (active) accent else CardElevated)
                                    .border(
                                        BorderStroke(1.dp, if (active) accent else BorderDark),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .clickable { selectedServer = serverName }
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = serverName,
                                    color = if (active) onAccent else TextPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "Download options",
                        color = TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(10.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredOptions.forEach { stream ->
                            val mirror = stream.mirrorName?.takeIf { it.isNotBlank() } ?: "HentaiMama"
                            val subtitleText = listOfNotNull(
                                stream.sizeFormatted?.takeIf { it.isNotBlank() },
                                "${stream.format} · $mirror"
                            ).joinToString(" · ")

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(CardDark)
                                    .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stream.quality.ifBlank { "HD" },
                                        color = TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        text = subtitleText,
                                        color = TextMuted,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Button(
                                    onClick = {
                                        showDownloadDialog = false
                                        scope.launch {
                                            val item = MediaItem(
                                                id = "hentaimama:${details.url}",
                                                title = details.title,
                                                posterUrl = details.posterUrl,
                                                backdropUrl = details.backdropUrl,
                                                mediaType = MediaType.SERIES,
                                                provider = "hentaimama"
                                            )
                                            val epObj = firstEp?.let {
                                                Episode(
                                                    id = "${item.id}-1-${it.number}",
                                                    episodeNumber = it.number,
                                                    seasonNumber = 1,
                                                    title = it.title,
                                                    overview = it.overview.ifBlank { null },
                                                    stillUrl = it.thumbUrl ?: details.posterUrl,
                                                    airDate = it.airDate.ifBlank { null }
                                                )
                                            }
                                            SumanMoviesApp.get().downloadManager.enqueueDownload(item, stream, epObj)
                                            Toast.makeText(context, "Download started (${stream.quality})", Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = accent,
                                        contentColor = onAccent
                                    ),
                                    shape = RoundedCornerShape(24.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Download,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = "Download",
                                        fontSize = 13.sp,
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

@Composable
private fun HentaiMamaEpisodeRow(
    episode: HentaiMamaEpisode,
    fallbackPoster: String?,
    accent: Color,
    onClick: () -> Unit
) {
    val showDistinctTitle = episode.title.isNotBlank() &&
        !episode.title.equals("Episode ${episode.number}", ignoreCase = true)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(CardDark)
            .border(BorderStroke(1.dp, BorderDark), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = episode.thumbUrl ?: fallbackPoster,
            contentDescription = episode.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(104.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(7.dp))
                .background(BgDark)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            val headerText = if (episode.airDate.isNotBlank()) {
                "Episode ${episode.number} - ${episode.airDate}"
            } else {
                "Episode ${episode.number}"
            }
            Text(
                text = headerText,
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showDistinctTitle) {
                Text(
                    text = episode.title,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (episode.overview.isNotBlank()) {
                Text(
                    text = episode.overview,
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Play",
                tint = accent.contrastInk,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun HentaiMamaEpisodeGridCard(
    episode: HentaiMamaEpisode,
    fallbackPoster: String?,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CardDark)
            .border(BorderStroke(1.dp, BorderDark), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(BgDark)
        ) {
            AsyncImage(
                model = episode.thumbUrl ?: fallbackPoster,
                contentDescription = episode.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play",
                    tint = accent.contrastInk,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
            val headerText = if (episode.airDate.isNotBlank()) {
                "Episode ${episode.number} - ${episode.airDate}"
            } else {
                "Episode ${episode.number}"
            }
            Text(
                text = headerText,
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (episode.overview.isNotBlank()) {
                Text(
                    text = episode.overview,
                    color = TextSecondary,
                    fontSize = 10.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
