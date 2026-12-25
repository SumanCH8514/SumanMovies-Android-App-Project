package com.sumanonline.sumanmovies.ui.screens.details

import com.sumanonline.sumanmovies.ui.theme.contrastInk
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.ui.theme.GlassHeader
import com.sumanonline.sumanmovies.ui.theme.amoledSurface

import android.content.Intent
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.sumanonline.sumanmovies.ui.components.DownloadFullScreenModal
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.sumanonline.sumanmovies.ui.components.rememberProviderShimmerBrush
import com.sumanonline.sumanmovies.ui.components.PlayNowButton
import com.sumanonline.sumanmovies.ui.components.PlayNowStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaDetails
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ServerAvailability
import com.sumanonline.sumanmovies.ui.components.NxshaVerificationDialog
import com.sumanonline.sumanmovies.data.models.ServerState
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.data.models.SubtitleTrack
import com.sumanonline.sumanmovies.data.models.TrailerItem
import com.sumanonline.sumanmovies.data.models.sortedByAvailability
import com.sumanonline.sumanmovies.ui.components.VerticalPosterCard
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary

@Composable
fun DetailsScreen(
    viewModel: DetailsViewModel,
    onBack: () -> Unit,
    onPlay: (MediaItem, StreamSource?, StreamingServer?, List<StreamSource>, List<SubtitleTrack>) -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    onShowAllEpisodesClick: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToDownloads: () -> Unit = {}
) {
    val state by viewModel.uiState.collectAsState()
    val accent = LocalAppAccent.current.adaptive
    val details = state.details
    val context = LocalContext.current
    var previewScreenshotIndex by remember { mutableStateOf<Int?>(null) }
    var showTrailersSection by remember(state.details?.id) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        if (state.isLoading) {
            DetailsScreenSkeleton(onBack = onBack)
        } else if (details != null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 60.dp)
            ) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(350.dp)
                    ) {
                        val backdropImg = details.backdropUrl
                        val posterFallback = details.posterUrl
                        if (!posterFallback.isNullOrBlank() && posterFallback != backdropImg) {
                            AsyncImage(
                                model = posterFallback,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        val img = backdropImg ?: posterFallback
                        if (!img.isNullOrBlank()) {
                            AsyncImage(
                                model = img,
                                contentDescription = details.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        GlassHeader(img)

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.35f),
                                            Color.Transparent,
                                            BgDark.copy(alpha = 0.75f),
                                            BgDark
                                        )
                                    )
                                )
                        )

                        Box(
                            modifier = Modifier
                                .statusBarsPadding()
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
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
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!details.logoUrl.isNullOrBlank()) {
                            var isLogoError by remember(details.logoUrl) { mutableStateOf(false) }
                            if (!isLogoError) {
                                AsyncImage(
                                    model = details.logoUrl,
                                    contentDescription = details.title,
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp, max = 80.dp)
                                        .padding(horizontal = 24.dp, vertical = 6.dp),
                                    onError = { isLogoError = true }
                                )
                            } else {
                                var isTitleExpanded by remember(details.id) { mutableStateOf(false) }
                                Text(
                                    text = details.title,
                                    color = TextPrimary,
                                    fontSize = 26.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = if (isTitleExpanded) Int.MAX_VALUE else 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { isTitleExpanded = !isTitleExpanded }
                                )
                            }
                        } else {
                            var isTitleExpanded by remember(details.id) { mutableStateOf(false) }
                            Text(
                                text = details.title,
                                color = TextPrimary,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = if (isTitleExpanded) Int.MAX_VALUE else 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { isTitleExpanded = !isTitleExpanded }
                            )
                        }

                        if (details.genres.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = details.genres.take(3).joinToString(" • "),
                                color = Color(0xFFCBD5E1),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        val durationOrSeasons = if (details.mediaType == MediaType.MOVIE) {
                            details.runtimeMinutes?.takeIf { it > 0 }?.let { dur ->
                                val h = dur / 60
                                val m = dur % 60
                                if (h > 0) "${h}h ${m}m" else "${m}m"
                            }
                        } else {
                            val seasonsCount = details.totalSeasons ?: details.seasons.size
                            if (seasonsCount > 0) {
                                if (seasonsCount == 1) "1 Season" else "$seasonsCount Seasons"
                            } else null
                        }

                        val cleanYear = details.year?.trim()?.takeIf { it.isNotBlank() }
                        val cleanCert = details.contentRating?.trim()?.takeIf { it.isNotBlank() }
                        val imdbScore = details.imdbRating?.takeIf { it > 0f }
                        val tmdbScore = details.rating?.takeIf { it > 0f }

                        if (cleanYear != null || cleanCert != null || durationOrSeasons != null || imdbScore != null || tmdbScore != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (cleanYear != null) {
                                    Text(
                                        text = cleanYear,
                                        color = TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                if (cleanCert != null) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(amoledSurface(Color(0xFF1A1D24)))
                                            .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(5.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = cleanCert,
                                            color = Color(0xFFE2E8F0),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                if (durationOrSeasons != null) {
                                    Text(
                                        text = durationOrSeasons,
                                        color = TextSecondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                if (imdbScore != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xFFF5C518))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            androidx.compose.foundation.Image(
                                                painter = androidx.compose.ui.res.painterResource(
                                                    id = com.sumanonline.sumanmovies.R.drawable.ic_imdb_star
                                                ),
                                                contentDescription = "IMDb",
                                                modifier = Modifier.size(9.dp)
                                            )
                                            Text(
                                                text = "IMDb",
                                                color = Color.Black,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = (-0.4).sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        Text(
                                            text = String.format(java.util.Locale.US, "%.1f", imdbScore),
                                            color = TextPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                if (tmdbScore != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(Color(0xFF0D253F))
                                                .border(0.8.dp, Color(0xFF01B4E4).copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            androidx.compose.foundation.Image(
                                                painter = androidx.compose.ui.res.painterResource(
                                                    id = com.sumanonline.sumanmovies.R.drawable.ic_tmdb_mark
                                                ),
                                                contentDescription = "TMDB",
                                                modifier = Modifier
                                                    .width(13.dp)
                                                    .height(9.dp)
                                            )
                                            Text(
                                                text = "TMDB",
                                                color = Color(0xFF90CEA1),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.2.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                        Text(
                                            text = String.format(java.util.Locale.US, "%.1f", tmdbScore),
                                            color = TextPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val overviewText = details.overview ?: "No synopsis available."
                        Text(
                            text = overviewText,
                            color = TextSecondary,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            maxLines = if (state.isOverviewExpanded) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (overviewText.length > 70) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (state.isOverviewExpanded) "Read less" else "Read more",
                                color = accent,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clickable { viewModel.toggleOverviewExpanded() }
                                    .padding(vertical = 2.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        PlayNowButton(
                            onClick = {
                                viewModel.playDirectOrOpenModal(context) { item, stream, srv, allStreams, subs ->
                                    onPlay(item, stream, srv, allStreams, subs)
                                }
                            },
                            style = PlayNowStyle.DETAILS_PRIMARY,
                            isLoading = state.isDirectPlaying,
                            enabled = !state.isDirectPlaying,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ActionIconButton(
                                icon = Icons.Default.FileDownload,
                                label = "Download",
                                onClick = { viewModel.onDownloadClicked(context) }
                            )

                            ActionIconButton(
                                icon = if (state.isFavorite) Icons.Default.Check else Icons.Default.Add,
                                label = if (state.isFavorite) "Saved" else "Add to Library",
                                onClick = { viewModel.toggleFavorite() }
                            )

                            ActionIconButton(
                                icon = Icons.Default.Share,
                                label = "Share",
                                onClick = {
                                    val shareText = com.sumanonline.sumanmovies.util.ShareLinkBuilder.buildShareMessage(
                                        mediaId = details.id,
                                        mediaType = details.mediaType,
                                        title = details.title,
                                        posterUrl = details.posterUrl,
                                        year = details.year?.toIntOrNull()
                                    )
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_SUBJECT, details.title)
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Share via"))
                                }
                            )

                            if (!details.id.startsWith("xprimehub:") && !details.id.startsWith("japanjav:") && !details.id.startsWith("kissjav:")) {
                                ActionIconButton(
                                    icon = Icons.Default.Movie,
                                    label = "Trailer",
                                    onClick = {
                                        if (details.trailers.isNotEmpty()) {
                                            showTrailersSection = !showTrailersSection
                                        } else {
                                            android.widget.Toast.makeText(
                                                context,
                                                "No trailers available for this title",
                                                android.widget.Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    }
                                )
                            }
                        }

                        val contentCategory = com.sumanonline.sumanmovies.data.models.resolveContentCategory(
                            title = state.details?.title.orEmpty(),
                            mediaType = state.details?.mediaType,
                            genres = state.details?.genres,
                            id = state.details?.id,
                            originalLanguage = state.details?.originalLanguage,
                            originCountry = state.details?.originCountry ?: emptyList()
                        )
                        val availableServers = if (details.id.startsWith("xprimehub:") || details.id.startsWith("japanjav:") || details.id.startsWith("kissjav:")) {
                            emptyList()
                        } else {
                            val base = StreamingServer.getAvailableServers(contentCategory)
                            if (state.selectedServer in base) base else listOf(state.selectedServer) + base
                        }

                        val orderedServers = remember(availableServers, state.serverStates) {
                            availableServers.sortedByAvailability(state.serverStates)
                        }

                        if (availableServers.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(20.dp))

                            Text(
                                text = "Available Servers",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            val serversListState = rememberLazyListState()
                            val topServerId = orderedServers.firstOrNull()?.id
                            val topServerStatus = orderedServers.firstOrNull()?.let { state.serverStates[it]?.status }

                            LaunchedEffect(topServerId, topServerStatus) {
                                if (!serversListState.isScrollInProgress &&
                                    (topServerStatus == ServerAvailability.AVAILABLE || serversListState.firstVisibleItemIndex <= 1)
                                ) {
                                    serversListState.animateScrollToItem(0)
                                }
                            }

                            LazyRow(
                                state = serversListState,
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(
                                    items = orderedServers,
                                    key = { it.id }
                                ) { server ->
                                    val serverState = state.serverStates[server]
                                    val isSelected = (state.selectedServer == server)
                                    ServerCard(
                                        server = server,
                                        serverState = serverState,
                                        isSelected = isSelected,
                                        modifier = Modifier.animateItem(
                                            fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                            placementSpec = spring(
                                                dampingRatio = Spring.DampingRatioNoBouncy,
                                                stiffness = Spring.StiffnessMediumLow
                                            ),
                                            fadeOutSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                        ),
                                        onSelect = {
                                            if ((server == StreamingServer.PLAY4U || server == StreamingServer.DRAMACHI) &&
                                                isSelected &&
                                                serverState?.status == ServerAvailability.AVAILABLE
                                            ) {
                                                viewModel.playDirect(context, server) { item, stream, srv, allStreams, subs ->
                                                    onPlay(item, stream, srv, allStreams, subs)
                                                }
                                            } else {
                                                viewModel.selectServer(server)
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        val selectedServerState = state.serverStates[state.selectedServer]
                        val showServerStatusBanner = selectedServerState != null &&
                            (selectedServerState.status == ServerAvailability.OFFLINE ||
                                selectedServerState.status == ServerAvailability.NOT_FOUND ||
                                selectedServerState.status == ServerAvailability.CONTENT_UNAVAILABLE)

                        AnimatedVisibility(
                            visible = showServerStatusBanner,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            if (selectedServerState != null) {
                                val fallbackServer = orderedServers.firstOrNull {
                                    it != state.selectedServer && state.serverStates[it]?.status == ServerAvailability.AVAILABLE
                                }
                                ServerStatusNoticeBanner(
                                    server = state.selectedServer,
                                    serverState = selectedServerState,
                                    fallbackServer = fallbackServer,
                                    onRetry = { viewModel.retryServer(state.selectedServer) },
                                    onSwitchServer = { srv -> viewModel.switchToFallbackServer(srv) },
                                    modifier = Modifier.padding(top = 10.dp)
                                )
                            }
                        }
                    }
                }

                if (details.networks.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(22.dp))

                        Text(
                            text = "Networks",
                            color = TextPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(
                                items = details.networks,
                                key = { "${it.id}_${it.name}" }
                            ) { network ->
                                NetworkLogoCard(network = network)
                            }
                        }
                    }
                }

                if (details.mediaType != MediaType.MOVIE && state.seasons.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(26.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Seasons & Episodes",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { onShowAllEpisodesClick(details.id, details.title) }
                                    .padding(4.dp)
                            ) {
                                Text(
                                    text = "Show All Episodes",
                                    color = TextSecondary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(
                                    imageVector = Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(state.seasons) { s ->
                                val isSelected = s.seasonNumber == state.selectedSeason
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(if (isSelected) accent else CardElevated)
                                        .border(BorderStroke(1.dp, if (isSelected) accent else BorderDark), RoundedCornerShape(20.dp))
                                        .clickable { viewModel.selectSeason(s.seasonNumber) }
                                        .padding(horizontal = 18.dp, vertical = 9.dp)
                                ) {
                                    Text(
                                        text = s.name.ifBlank { "Season ${s.seasonNumber}" },
                                        color = if (isSelected) accent.contrastInk else TextSecondary,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(state.episodes) { ep ->
                                EpisodePreviewCard(
                                    episode = ep,
                                    onClick = {
                                        viewModel.onEpisodeClicked(ep) { item, stream, server, all, subs ->
                                            onPlay(item, stream, server, all, subs)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                if (details.id.startsWith("xprimehub:")) {
                    if (details.screenshots.isNotEmpty()) {
                        item {
                            Spacer(modifier = Modifier.height(26.dp))

                            Text(
                                text = "Screenshots",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            if (details.screenshots.size == 1) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CardDark)
                                        .clickable { previewScreenshotIndex = 0 }
                                ) {
                                    AsyncImage(
                                        model = details.screenshots.first(),
                                        contentDescription = "${details.title} screenshot",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    itemsIndexed(details.screenshots) { idx, shotUrl ->
                                        Box(
                                            modifier = Modifier
                                                .width(260.dp)
                                                .height(146.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(CardDark)
                                                .clickable { previewScreenshotIndex = idx }
                                        ) {
                                            AsyncImage(
                                                model = shotUrl,
                                                contentDescription = "${details.title} screenshot ${idx + 1}",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (!details.id.startsWith("japanjav:") && !details.id.startsWith("kissjav:") && details.trailers.isNotEmpty()) {
                    item {
                        AnimatedVisibility(
                            visible = showTrailersSection,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Spacer(modifier = Modifier.height(26.dp))

                                Text(
                                    text = "Trailers & Teasers",
                                    color = TextPrimary,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    items(details.trailers) { tr ->
                                        Column(
                                            modifier = Modifier
                                                .width(210.dp)
                                                .clickable {
                                                    openYouTubeTrailer(context, tr.key)
                                                }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .width(210.dp)
                                                    .height(118.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(CardDark)
                                            ) {
                                                val thumb = tr.thumbnailUrl ?: details.backdropUrl
                                                if (!thumb.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = thumb,
                                                        contentDescription = tr.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.Black.copy(alpha = 0.65f))
                                                        .align(Alignment.Center),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = "Play",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(6.dp))

                                            Text(
                                                text = tr.title,
                                                color = TextPrimary,
                                                fontSize = 13.sp,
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
                }

                if (details.cast.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(26.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cast & Crew",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            Text(
                                text = "See All >",
                                color = TextSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(details.cast.chunked(2)) { pair ->
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    pair.forEach { castMember ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.width(180.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(CircleShape)
                                                    .background(CardElevated)
                                            ) {
                                                if (!castMember.profileUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = castMember.profileUrl,
                                                        contentDescription = castMember.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.width(10.dp))

                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = castMember.name,
                                                    color = TextPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )

                                                Spacer(modifier = Modifier.height(2.dp))

                                                Text(
                                                    text = castMember.character ?: "Actor",
                                                    color = TextMuted,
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
                }

                item {
                    Spacer(modifier = Modifier.height(26.dp))

                    Text(
                        text = "Rating & Reviews",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CardDark)
                            .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(110.dp)
                            ) {
                                Text(
                                    text = String.format("%.1f", details.rating ?: 8.0f),
                                    color = TextPrimary,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    val stars = ((details.rating ?: 8.0f) / 2.0f).toInt().coerceIn(1, 5)
                                    repeat(5) { i ->
                                        Icon(
                                            imageVector = if (i < stars) Icons.Default.Star else Icons.Outlined.Star,
                                            contentDescription = null,
                                            tint = if (i < stars) Color(0xFFF59E0B) else Color.Gray,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = "${String.format("%,d", details.ratingsCount)} ratings",
                                    color = TextMuted,
                                    fontSize = 11.5.sp
                                )
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val weights = details.ratingBreakdown
                                listOf(5, 4, 3, 2, 1).forEachIndexed { idx, starNum ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "$starNum",
                                            color = TextSecondary,
                                            fontSize = 11.sp,
                                            modifier = Modifier.width(12.dp)
                                        )

                                        Spacer(modifier = Modifier.width(6.dp))

                                        LinearProgressIndicator(
                                            progress = { weights.getOrElse(idx) { 0.1f } },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = Color(0xFFF59E0B),
                                            trackColor = CardElevated
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                val youMayLike = details.recommendations.ifEmpty { details.similar }
                if (youMayLike.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(26.dp))

                        Text(
                            text = "You May also Like",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(youMayLike) { item ->
                                VerticalPosterCard(
                                    item = item,
                                    onClick = { onMediaClick(item) }
                                )
                            }
                        }
                    }
                }

                if (details.similar.isNotEmpty() && details.recommendations.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(26.dp))

                        Text(
                            text = "Similar Titles",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 16.dp)
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(details.similar) { item ->
                                VerticalPosterCard(
                                    item = item,
                                    onClick = { onMediaClick(item) }
                                )
                            }
                        }
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(54.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Unable to load title details",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Check your connection or try again",
                        color = TextSecondary,
                        fontSize = 13.sp,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = { viewModel.retry() },
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(text = appText(R.string.action_retry), color = accent.contrastInk, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (state.serverErrorMessage != null) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissServerError() },
                title = {
                    Text(
                        text = state.serverErrorTitle ?: "Server Unavailable",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column {
                        Text(
                            text = state.serverErrorMessage ?: "The selected server could not resolve a stream.",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                        if (state.fallbackCandidates.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Switch to ${state.fallbackCandidates.first().displayName} to play now?",
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                },
                confirmButton = {
                    if (state.fallbackCandidates.isNotEmpty()) {
                        val fallback = state.fallbackCandidates.first()
                        TextButton(
                            onClick = { viewModel.switchToFallbackServer(fallback) }
                        ) {
                            Text(
                                text = "Switch to ${fallback.displayName}",
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        TextButton(
                            onClick = { viewModel.retryServer(state.selectedServer) }
                        ) {
                            Text(
                                text = appText(R.string.action_retry),
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.dismissServerError() }
                    ) {
                        Text(text = appText(R.string.action_cancel), color = TextMuted)
                    }
                },
                containerColor = CardElevated
            )
        }

        val modalServer = state.qualityModalServer
        if (state.showQualityModal && modalServer != null && details != null) {
            val serverState = state.serverStates[modalServer]
            val liveStreams = serverState?.streams ?: emptyList()
            val fallbackServers = state.serverStates
                .filter { it.key != modalServer && it.value.status == ServerAvailability.AVAILABLE }
                .keys
                .toList()

            if (state.qualityModalMode == QualityModalMode.DOWNLOAD) {
                val year = details.year?.takeIf { it.isNotBlank() } ?: details.releaseDate?.take(4)
                DownloadFullScreenModal(
                    server = modalServer,
                    pageTitle = if (year.isNullOrBlank() || details.title.contains("($year)")) details.title else "${details.title} ($year)",
                    isAnime = details.mediaType == MediaType.ANIME || details.id.startsWith("reanime:") ||
                        details.genres.any { it.equals("Anime", true) || it.equals("Animation", true) },
                    streams = liveStreams,
                    serverStates = state.serverStates,
                    isLoading = state.isQualityModalLoading,
                    resolvingStreamUrl = state.resolvingStreamUrl,
                    expandingMirrorUrls = state.expandingMirrorUrls,
                    onExpandStreamMirrors = { stream -> viewModel.expandStreamMirrors(modalServer, stream) },
                    onSelectServer = { srv -> viewModel.selectDownloadServer(srv) },
                    onDismiss = { viewModel.closeQualityModal() },
                    onRefresh = { viewModel.fetchRealtimeQualities(modalServer, forceRefresh = true) },
                    onDownloadStream = { stream, mirror ->
                        viewModel.downloadStreamOption(context, stream, mirror)
                        viewModel.closeQualityModal()
                        onNavigateToDownloads()
                    },
                    resolveDownload = viewModel::resolveDownload
                )

            } else {
                StreamLinksModal(
                    server = modalServer,
                    details = details,
                    streams = liveStreams,
                    serverState = serverState,
                    fallbackServers = fallbackServers,
                    isLoading = state.isQualityModalLoading,
                    resolvingStreamUrl = state.resolvingStreamUrl,
                    onDismiss = { viewModel.closeQualityModal() },
                    onRefresh = { viewModel.fetchRealtimeQualities(modalServer, forceRefresh = true) },
                    onSwitchServer = { srv ->
                        viewModel.selectServer(srv, openModalIfSupported = false)
                        viewModel.openStreamModal(srv)
                    },
                    onPlayStream = { stream, mirror ->
                        viewModel.playStreamOption(context, stream, mirror) { item, s, srv ->
                            val all = state.serverStates[srv]?.streams ?: state.availableStreams
                            val subs = state.serverStates[srv]?.subtitles ?: emptyList()
                            onPlay(item, s, srv, all, subs)
                        }
                    }
                )
            }
            if (state.showNxshaVerification && !state.nxshaTargetUrl.isNullOrBlank()) {
                NxshaVerificationDialog(
                    targetUrl = state.nxshaTargetUrl!!,
                    title = details.title,
                    onLinksExtracted = { extracted -> viewModel.onNxshaLinksExtracted(extracted) },
                    onDismiss = { viewModel.dismissNxshaVerification() }
                )
            }
        }

        val activeShotIdx = previewScreenshotIndex
        val shots = details?.screenshots.orEmpty()
        if (activeShotIdx != null && shots.isNotEmpty()) {
            val safeInitial = activeShotIdx.coerceIn(0, shots.lastIndex)
            val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { shots.size })
            Dialog(
                onDismissRequest = { previewScreenshotIndex = null },
                properties = DialogProperties(usePlatformDefaultWidth = false)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.96f))
                ) {
                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier.fillMaxSize()
                    ) { page ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = shots[page],
                                contentDescription = "Screenshot ${page + 1}",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .align(Alignment.TopCenter),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.65f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${shots.size}",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        IconButton(
                            onClick = { previewScreenshotIndex = null },
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.65f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(CardElevated)
                .border(1.dp, BorderDark, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = label,
            color = TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun EpisodePreviewCard(
    episode: Episode,
    onClick: () -> Unit
) {
    val accent = LocalAppAccent.current.adaptive
    Row(
        modifier = Modifier
            .width(280.dp)
            .height(86.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(CardDark)
            .border(1.dp, BorderDark, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(100.dp)
                .height(70.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(CardElevated)
        ) {
            if (!episode.stillUrl.isNullOrBlank()) {
                AsyncImage(
                    model = episode.stillUrl,
                    contentDescription = episode.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f))
                .align(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "EPISODE ${episode.episodeNumber} • 1h 6m",
                color = accent,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = episode.title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = episode.overview ?: "No episode description.",
                color = TextMuted,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ServerCard(
    server: StreamingServer,
    serverState: ServerState?,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAppAccent.current.adaptive
    val status = serverState?.status ?: ServerAvailability.CHECKING

    val borderColor = if (isSelected) accent else BorderDark
    val bgColor = if (isSelected) accent.copy(alpha = 0.16f) else CardElevated

    Box(
        modifier = modifier
            .widthIn(min = 120.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(
                border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
                shape = RoundedCornerShape(14.dp)
            )
            .background(bgColor)
            .clickable { onSelect() }
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = server.displayName,
                    color = if (isSelected) TextPrimary else TextSecondary,
                    fontSize = 13.5.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false
                )

                if (isSelected) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = accent.contrastInk,
                            modifier = Modifier.size(11.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                when (status) {
                    ServerAvailability.CHECKING -> {
                        CircularProgressIndicator(
                            color = accent,
                            strokeWidth = 1.5.dp,
                            modifier = Modifier.size(9.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Checking...",
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    ServerAvailability.AVAILABLE -> {
                        Box(
                            modifier = Modifier
                                .size(7.5.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF4CAF50))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Online",
                            color = Color(0xFF4CAF50),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    ServerAvailability.NOT_FOUND -> {
                        Box(
                            modifier = Modifier
                                .size(7.5.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF59E0B))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Not Found",
                            color = Color(0xFFF59E0B),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    ServerAvailability.CONTENT_UNAVAILABLE -> {
                        Box(
                            modifier = Modifier
                                .size(7.5.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFB923C))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Unavailable",
                            color = Color(0xFFFB923C),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    ServerAvailability.OFFLINE -> {
                        Box(
                            modifier = Modifier
                                .size(7.5.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE53935))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Offline",
                            color = Color(0xFFE53935),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerStatusNoticeBanner(
    server: StreamingServer,
    serverState: ServerState,
    fallbackServer: StreamingServer?,
    onRetry: () -> Unit,
    onSwitchServer: (StreamingServer) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAppAccent.current.adaptive
    val (statusColor, statusIcon, statusHeading) = when (serverState.status) {
        ServerAvailability.NOT_FOUND -> Triple(
            Color(0xFFF59E0B),
            Icons.Default.SearchOff,
            "Not Found on ${server.displayName}"
        )
        ServerAvailability.CONTENT_UNAVAILABLE -> Triple(
            Color(0xFFFB923C),
            Icons.Default.Info,
            "Content Unavailable on ${server.displayName}"
        )
        else -> Triple(
            Color(0xFFE53935),
            Icons.Default.CloudOff,
            "${server.displayName} Offline"
        )
    }

    val detailText = serverState.errorMessage?.takeIf { it.isNotBlank() } ?: when (serverState.status) {
        ServerAvailability.NOT_FOUND -> "This title could not be matched on ${server.displayName}."
        ServerAvailability.CONTENT_UNAVAILABLE -> "Matched on ${server.displayName}, but no playable streams are listed."
        else -> "${server.displayName} cannot be reached right now."
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(CardDark)
            .border(1.dp, statusColor.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = statusHeading,
                    color = statusColor,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = detailText,
                    color = TextSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(CardElevated)
                    .border(1.dp, BorderDark, RoundedCornerShape(8.dp))
                    .clickable { onRetry() }
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = appText(R.string.action_retry),
                    color = TextPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (fallbackServer != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent)
                        .clickable { onSwitchServer(fallbackServer) }
                        .padding(horizontal = 11.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Use ${fallbackServer.displayName}",
                        color = accent.contrastInk,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailsScreenSkeleton(onBack: () -> Unit) {
    val brush = rememberProviderShimmerBrush()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 60.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(350.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Transparent,
                                    BgDark.copy(alpha = 0.75f),
                                    BgDark
                                )
                            )
                        )
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .width(184.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(brush)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .width(168.dp)
                        .height(13.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(brush)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(16.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(brush)
                    )
                    Box(
                        modifier = Modifier
                            .width(50.dp)
                            .height(15.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                    Box(
                        modifier = Modifier
                            .width(58.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                    Box(
                        modifier = Modifier
                            .width(58.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(brush)
                )
                Spacer(modifier = Modifier.height(7.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.74f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(brush)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .width(74.dp)
                        .height(11.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(brush)
                )

                Spacer(modifier = Modifier.height(18.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(brush)
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(4) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(brush)
                            )
                            Spacer(modifier = Modifier.height(7.dp))
                            Box(
                                modifier = Modifier
                                    .width(54.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(brush)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Box(
                    modifier = Modifier
                        .align(Alignment.Start)
                        .width(136.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(brush)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                repeat(3) {
                    Column(
                        modifier = Modifier
                            .width(128.dp)
                            .height(66.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(CardElevated)
                            .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .width(66.dp)
                                .height(13.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(brush)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(brush)
                            )
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(brush)
                            )
                        }
                    }
                }
            }

                Spacer(modifier = Modifier.height(22.dp))

                Box(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .width(86.dp)
                        .height(16.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(brush)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    repeat(3) {
                        Box(
                            modifier = Modifier
                                .width(112.dp)
                                .height(50.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(brush)
                        )
                    }
                }

            Spacer(modifier = Modifier.height(26.dp))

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
                    Box(
                        modifier = Modifier
                            .width(110.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(brush)
                    )
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                repeat(2) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        repeat(2) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(brush)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .width(86.dp)
                                            .height(12.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(brush)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(58.dp)
                                            .height(10.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(brush)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(26.dp))

                Box(
                    modifier = Modifier
                        .width(146.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(brush)
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(CardDark)
                        .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(110.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(62.dp)
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(brush)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .width(78.dp)
                                    .height(12.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(brush)
                            )
                            Spacer(modifier = Modifier.height(7.dp))
                            Box(
                                modifier = Modifier
                                    .width(60.dp)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(brush)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(0.95f, 0.72f, 0.48f, 0.30f, 0.18f).forEach { fraction ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(brush)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(CardElevated)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(brush)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            SkeletonPosterRow(titleWidth = 158.dp, brush = brush)

            Spacer(modifier = Modifier.height(26.dp))

            SkeletonPosterRow(titleWidth = 128.dp, brush = brush)
        }

        Box(
            modifier = Modifier
                .statusBarsPadding()
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.CenterStart)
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
}

@Composable
private fun NetworkLogoCard(
    network: com.sumanonline.sumanmovies.data.models.NetworkInfo
) {
    var logoFailed by remember(network.logoUrl) { mutableStateOf(false) }
    val showLogo = !network.logoUrl.isNullOrBlank() && !logoFailed

    Box(
        modifier = Modifier
            .height(50.dp)
            .widthIn(min = 96.dp, max = 148.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF3F4F6))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        if (showLogo) {
            AsyncImage(
                model = network.logoUrl,
                contentDescription = network.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
                onError = { logoFailed = true }
            )
        } else {
            Text(
                text = network.name,
                color = Color(0xFF111827),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 2,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 13.sp
            )
        }
    }
}

@Composable
private fun SkeletonPosterRow(
    titleWidth: androidx.compose.ui.unit.Dp,
    brush: Brush
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .width(titleWidth)
                .height(18.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(brush)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            repeat(3) {
                Column(modifier = Modifier.width(120.dp)) {
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(176.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.56f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(brush)
                    )
                }
            }
        }
    }
}

private fun openYouTubeTrailer(context: android.content.Context, videoKey: String) {
    val cleanKey = videoKey.trim()
    if (cleanKey.isBlank()) {
        android.widget.Toast.makeText(context, "Trailer unavailable", android.widget.Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val appIntent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("vnd.youtube:$cleanKey")).apply {
            setPackage("com.google.android.youtube")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(appIntent)
    } catch (_: Exception) {
        try {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                android.net.Uri.parse("https://www.youtube.com/watch?v=$cleanKey")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(webIntent)
        } catch (_: Exception) {
            android.widget.Toast.makeText(context, "Unable to open YouTube trailer", android.widget.Toast.LENGTH_SHORT).show()
        }
    }
}
