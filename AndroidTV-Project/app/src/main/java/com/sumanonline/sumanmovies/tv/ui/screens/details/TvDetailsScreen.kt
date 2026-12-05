package com.sumanonline.sumanmovies.tv.ui.screens.details

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.tv.data.models.Episode
import com.sumanonline.sumanmovies.tv.data.models.MediaItem
import com.sumanonline.sumanmovies.tv.data.models.MediaType
import com.sumanonline.sumanmovies.tv.data.models.StreamSource
import com.sumanonline.sumanmovies.tv.data.models.StreamingServer
import com.sumanonline.sumanmovies.tv.ui.components.TvActionButton
import com.sumanonline.sumanmovies.tv.ui.components.TvLandscapeCard
import com.sumanonline.sumanmovies.tv.ui.components.TvPosterCard
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvAccent
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.ProvideTvBringIntoViewSpec
import com.sumanonline.sumanmovies.tv.ui.tv.TvBgDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvBorderSubtle
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceElevated
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextMuted
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextSecondary
import com.sumanonline.sumanmovies.tv.ui.tv.tvFocusableSurface
import kotlinx.coroutines.delay

@Composable
fun TvDetailsScreen(
    viewModel: TvDetailsViewModel,
    onBack: () -> Unit,
    onPlayMedia: (MediaItem, StreamingServer, StreamSource?, Int?, Int?) -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val tokens = LocalTvLayoutTokens.current
    val accent = LocalTvAccent.current.color
    val playFocusRequester = remember { FocusRequester() }
    val serverButtonFocus = remember { FocusRequester() }
    var wasServerModalOpen by remember { mutableStateOf(false) }

    LaunchedEffect(state.details != null) {
        if (state.details != null) {
            runCatching { playFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(state.isServerModalOpen) {
        if (wasServerModalOpen && !state.isServerModalOpen) {
            delay(50L)
            runCatching { serverButtonFocus.requestFocus() }
        }
        wasServerModalOpen = state.isServerModalOpen
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TvBgDark)
    ) {
        when {
            state.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(44.dp))
                }
            }

            state.details == null -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = state.errorMessage ?: "Details unavailable",
                        color = TvTextSecondary,
                        fontSize = 16.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TvActionButton(
                            label = "Retry",
                            icon = Icons.Default.Refresh,
                            isPrimary = true,
                            onClick = { viewModel.loadDetails() }
                        )
                        TvActionButton(
                            label = "Back",
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            onClick = onBack
                        )
                    }
                }
            }

            else -> {
                val details = state.details!!
                val mediaItem = viewModel.toMediaItem()

                ProvideTvBringIntoViewSpec {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = tokens.overscanVertical + 32.dp),
                        verticalArrangement = Arrangement.spacedBy(26.dp)
                    ) {
                        item(key = "header_backdrop") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = tokens.heroHeight + 24.dp)
                            ) {
                                AsyncImage(
                                    model = details.backdropUrl ?: details.posterUrl,
                                    contentDescription = details.title,
                                    contentScale = ContentScale.Crop,
                                    alignment = BiasAlignment(0f, -0.22f),
                                    modifier = Modifier.matchParentSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                0.0f to TvBgDark.copy(alpha = 0.98f),
                                                0.38f to TvBgDark.copy(alpha = 0.80f),
                                                0.70f to TvBgDark.copy(alpha = 0.25f),
                                                1.0f to Color.Transparent
                                            )
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to TvBgDark.copy(alpha = 0.78f),
                                                0.16f to TvBgDark.copy(alpha = 0.22f),
                                                0.42f to Color.Transparent,
                                                0.75f to TvBgDark.copy(alpha = 0.65f),
                                                1.0f to TvBgDark
                                            )
                                        )
                                )

                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(
                                            start = tokens.overscanHorizontal,
                                            end = tokens.overscanHorizontal,
                                            top = tokens.overscanVertical + 44.dp,
                                            bottom = 26.dp
                                        )
                                        .fillMaxWidth(0.72f),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    details.rating?.let { rating ->
                                        if (rating > 0f) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(TvSurfaceElevated.copy(alpha = 0.9f))
                                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Star,
                                                    contentDescription = null,
                                                    tint = accent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Text(
                                                    text = String.format("%.1f", rating),
                                                    color = TvTextPrimary,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                    details.year?.takeIf { it.isNotBlank() }?.let {
                                        Text(text = it, color = TvTextSecondary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    details.runtimeMinutes?.takeIf { it > 0 }?.let {
                                        Text(text = "${it}m", color = TvTextSecondary, fontSize = 13.sp)
                                    }
                                    if (details.genres.isNotEmpty()) {
                                        Text(
                                            text = details.genres.take(3).joinToString(" • "),
                                            color = accent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                Text(
                                    text = details.title,
                                    color = TvTextPrimary,
                                    style = TextStyle(
                                        fontSize = tokens.heroTitleSize,
                                        fontWeight = FontWeight.ExtraBold,
                                        shadow = Shadow(
                                            color = Color.Black.copy(alpha = 0.7f),
                                            offset = Offset(0f, 2f),
                                            blurRadius = 8f
                                        )
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                details.overview?.takeIf { it.isNotBlank() }?.let { overview ->
                                    Text(
                                        text = overview,
                                        color = TvTextSecondary,
                                        fontSize = tokens.bodyTextSize,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                        lineHeight = 20.sp
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    val resume = state.resumeHistory
                                    val playLabel = if (resume != null && resume.positionMs > 15_000L && !resume.isCompleted) {
                                        if (resume.seasonNumber > 0 && resume.episodeNumber > 0) {
                                            "Resume S${resume.seasonNumber} E${resume.episodeNumber}"
                                        } else {
                                            "Resume"
                                        }
                                    } else {
                                        "Play"
                                    }
                                    TvActionButton(
                                        label = playLabel,
                                        icon = Icons.Default.PlayArrow,
                                        isPrimary = true,
                                        onClick = {
                                            if (mediaItem != null) {
                                                val targetSeason = resume?.seasonNumber
                                                    ?: if (details.mediaType != MediaType.MOVIE) state.selectedSeasonNumber else null
                                                val targetEp = resume?.episodeNumber
                                                    ?: if (details.mediaType != MediaType.MOVIE) {
                                                        state.episodes.firstOrNull()?.episodeNumber ?: 1
                                                    } else {
                                                        null
                                                    }
                                                onPlayMedia(mediaItem, state.selectedServer, null, targetSeason, targetEp)
                                            }
                                        },
                                        modifier = Modifier.focusRequester(playFocusRequester)
                                    )
                                    TvActionButton(
                                        label = "Server: ${state.selectedServer.displayName}",
                                        icon = Icons.Default.Dns,
                                        onClick = { viewModel.openServerModal() },
                                        modifier = Modifier.focusRequester(serverButtonFocus)
                                    )
                                    TvActionButton(
                                        label = if (state.isFavorite) "In My List" else "My List",
                                        icon = if (state.isFavorite) Icons.Default.Check else Icons.Default.Add,
                                        onClick = { viewModel.toggleFavorite() }
                                    )
                                    TvActionButton(
                                        label = "Back",
                                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                                        onClick = onBack
                                    )
                                }
                            }
                        }
                    }

                    if (details.seasons.isNotEmpty() || state.episodes.isNotEmpty()) {
                        item(key = "seasons_episodes") {
                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    text = "Seasons & Episodes",
                                    color = TvTextPrimary,
                                    fontSize = tokens.sectionTitleSize,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = tokens.overscanHorizontal)
                                )

                                if (details.seasons.isNotEmpty()) {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = tokens.overscanHorizontal),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(details.seasons, key = { it.seasonNumber }) { season ->
                                            val isSelected = season.seasonNumber == state.selectedSeasonNumber
                                            TvActionButton(
                                                label = season.name.ifBlank { "Season ${season.seasonNumber}" },
                                                icon = Icons.Default.PlayArrow,
                                                isPrimary = isSelected,
                                                onClick = { viewModel.selectSeason(season.seasonNumber) }
                                            )
                                        }
                                    }
                                }

                                if (state.isEpisodesLoading) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = accent, modifier = Modifier.size(30.dp))
                                    }
                                } else if (state.episodes.isNotEmpty()) {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = tokens.overscanHorizontal),
                                        horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing)
                                    ) {
                                        items(state.episodes, key = { "${it.seasonNumber}_${it.episodeNumber}" }) { ep ->
                                            val isWatched = (state.resumeHistory?.seasonNumber == ep.seasonNumber &&
                                                state.resumeHistory?.episodeNumber == ep.episodeNumber)
                                            TvLandscapeCard(
                                                title = "E${ep.episodeNumber} • ${ep.title}",
                                                subtitle = ep.durationMinutes?.let { "${it}m" } ?: "Episode ${ep.episodeNumber}",
                                                imageUrl = ep.stillUrl ?: details.backdropUrl ?: details.posterUrl,
                                                badge = if (isWatched) "RESUME" else null,
                                                onClick = {
                                                    if (mediaItem != null) {
                                                        onPlayMedia(
                                                            mediaItem,
                                                            state.selectedServer,
                                                            null,
                                                            ep.seasonNumber,
                                                            ep.episodeNumber
                                                        )
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (details.cast.isNotEmpty()) {
                        item(key = "cast_row") {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text(
                                    text = "Cast & Crew",
                                    color = TvTextPrimary,
                                    fontSize = tokens.sectionTitleSize,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = tokens.overscanHorizontal)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = tokens.overscanHorizontal),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    items(details.cast.take(15), key = { "${it.id}_${it.name}" }) { member ->
                                        Column(
                                            modifier = Modifier.width(104.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            AsyncImage(
                                                model = member.profileUrl,
                                                contentDescription = member.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(76.dp)
                                                    .clip(CircleShape)
                                                    .background(TvSurfaceElevated)
                                            )
                                            Text(
                                                text = member.name,
                                                color = TvTextPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            member.character?.let { role ->
                                                Text(
                                                    text = role,
                                                    color = TvTextMuted,
                                                    fontSize = 11.sp,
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

                    val related = details.recommendations.ifEmpty { details.similar }
                    if (related.isNotEmpty()) {
                        item(key = "more_like_this") {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Text(
                                    text = "More Like This",
                                    color = TvTextPrimary,
                                    fontSize = tokens.sectionTitleSize,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = tokens.overscanHorizontal)
                                )
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = tokens.overscanHorizontal),
                                    horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing)
                                ) {
                                    itemsIndexed(related, key = { idx, item -> "rel_${item.id}_$idx" }) { _, item ->
                                        TvPosterCard(
                                            item = item,
                                            onClick = { onMediaClick(item) }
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

        if (state.isServerModalOpen) {
            Dialog(
                onDismissRequest = { viewModel.closeServerModal() },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                val modalFocusRequester = remember { FocusRequester() }
                val closeButtonFocus = remember { FocusRequester() }
                val serversRowFocus = remember { FocusRequester() }
                val streamsListFocus = remember { FocusRequester() }

                LaunchedEffect(Unit) {
                    delay(50L)
                    runCatching { modalFocusRequester.requestFocus() }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.80f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.70f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(TvSurfaceDark)
                            .border(BorderStroke(1.5.dp, TvBorderSubtle), RoundedCornerShape(20.dp))
                            .padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Select Streaming Source & Quality",
                                color = TvTextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                            TvActionButton(
                                label = "Close",
                                icon = Icons.Default.Close,
                                onClick = { viewModel.closeServerModal() },
                                modifier = Modifier
                                    .focusRequester(closeButtonFocus)
                                    .focusProperties { down = serversRowFocus }
                            )
                        }

                        ProvideTvBringIntoViewSpec {
                            LazyRow(
                                modifier = Modifier
                                    .focusRequester(modalFocusRequester)
                                    .focusRequester(serversRowFocus)
                                    .focusGroup(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(StreamingServer.entries) { server ->
                                    val selected = server == state.selectedServer
                                    TvActionButton(
                                        label = server.displayName,
                                        icon = Icons.Default.Dns,
                                        isPrimary = selected,
                                        onClick = { viewModel.selectServer(server) },
                                        modifier = Modifier.focusProperties {
                                            up = closeButtonFocus
                                            if (state.resolvedStreams.isNotEmpty()) {
                                                down = streamsListFocus
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        if (state.isResolvingStreams) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(color = accent, modifier = Modifier.size(22.dp))
                                Text(
                                    text = "Probing ${state.selectedServer.displayName} streams...",
                                    color = TvTextSecondary,
                                    fontSize = 14.sp
                                )
                            }
                        } else if (state.resolvedStreams.isEmpty()) {
                            Text(
                                text = "No direct streams pre-resolved for this server yet. Press Play to auto-resolve with fallback.",
                                color = TvTextMuted,
                                fontSize = 13.sp
                            )
                        } else {
                            ProvideTvBringIntoViewSpec {
                                LazyColumn(
                                    modifier = Modifier
                                        .height(220.dp)
                                        .focusRequester(streamsListFocus)
                                        .focusGroup(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    itemsIndexed(state.resolvedStreams) { index, stream ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .then(
                                                    if (index == 0) {
                                                        Modifier.focusProperties { up = serversRowFocus }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .tvFocusableSurface(
                                                    onClick = {
                                                        val item = viewModel.toMediaItem()
                                                        if (item != null) {
                                                            viewModel.closeServerModal()
                                                            onPlayMedia(
                                                                item,
                                                                state.selectedServer,
                                                                stream,
                                                                state.selectedSeasonNumber.takeIf { item.mediaType != MediaType.MOVIE },
                                                                state.episodes.firstOrNull()?.episodeNumber.takeIf { item.mediaType != MediaType.MOVIE }
                                                            )
                                                        }
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    focusedScale = 1.02f,
                                                    focusedBorderColor = accent
                                                )
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    text = stream.label ?: stream.quality,
                                                    color = TvTextPrimary,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = "${stream.quality} • ${stream.format.uppercase()}",
                                                    color = accent,
                                                    fontSize = 12.sp
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = "Play",
                                                tint = accent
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
