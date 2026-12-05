package com.sumanonline.sumanmovies.tv.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import com.sumanonline.sumanmovies.tv.ui.tv.tvScrollToTopOnFocus
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.tv.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.tv.data.models.MediaItem
import com.sumanonline.sumanmovies.tv.data.models.TvChannel
import com.sumanonline.sumanmovies.tv.ui.components.TvActionButton
import com.sumanonline.sumanmovies.tv.ui.components.TvHeroCarousel
import com.sumanonline.sumanmovies.tv.ui.components.TvLandscapeCard
import com.sumanonline.sumanmovies.tv.ui.components.TvLiveChannelCard
import com.sumanonline.sumanmovies.tv.ui.components.TvPosterCard
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvAccent
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.ProvideTvBringIntoViewSpec
import com.sumanonline.sumanmovies.tv.ui.tv.TvBgDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextMuted
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextSecondary
import com.sumanonline.sumanmovies.tv.ui.tv.tvFocusableSurface

@Composable
fun TvHomeScreen(
    viewModel: TvHomeViewModel,
    railFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester,
    onMediaClick: (MediaItem) -> Unit,
    onPlayClick: (MediaItem) -> Unit,
    onContinueClick: (WatchHistoryEntity) -> Unit,
    onLiveChannelClick: (TvChannel) -> Unit,
    onProviderClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val tokens = LocalTvLayoutTokens.current
    val accent = LocalTvAccent.current.color

    LaunchedEffect(state.heroItems.isNotEmpty()) {
        if (state.heroItems.isNotEmpty()) {
            runCatching { contentFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TvBgDark)
    ) {
        when {
            state.isLoading && state.heroItems.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(44.dp))
                }
            }

            state.errorMessage != null && state.heroItems.isEmpty() -> {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = state.errorMessage ?: "Failed to load",
                        color = TvTextSecondary,
                        fontSize = 16.sp
                    )
                    TvActionButton(
                        label = "Retry",
                        icon = Icons.Default.Refresh,
                        isPrimary = true,
                        onClick = { viewModel.loadHome() },
                        modifier = Modifier.focusRequester(contentFocusRequester)
                    )
                }
            }

            else -> {
                val listState = rememberLazyListState()
                ProvideTvBringIntoViewSpec {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = tokens.overscanVertical + 24.dp),
                        verticalArrangement = Arrangement.spacedBy(tokens.rowSpacing)
                    ) {
                    item(key = "hero") {
                        TvHeroCarousel(
                            items = state.heroItems,
                            favoriteIds = state.favoriteIds,
                            firstFocusRequester = contentFocusRequester,
                            railFocusRequester = railFocusRequester,
                            onPlayClick = onPlayClick,
                            onDetailsClick = onMediaClick,
                            onToggleFavorite = { viewModel.toggleFavorite(it) },
                            modifier = Modifier.tvScrollToTopOnFocus(listState)
                        )
                    }

                    if (state.continueWatching.isNotEmpty()) {
                        item(key = "continue_watching") {
                            TvSwimlaneSection(
                                title = "Continue Watching",
                                horizontalPadding = tokens.overscanHorizontal
                            ) {
                                LazyRow(
                                    contentPadding = PaddingValues(
                                        horizontal = tokens.overscanHorizontal,
                                        vertical = 10.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing)
                                ) {
                                    itemsIndexed(
                                        items = state.continueWatching,
                                        key = { idx, entry -> "cw_${entry.id}_$idx" }
                                    ) { index, entry ->
                                        val progress = if (entry.durationMs > 0L) {
                                            (entry.positionMs.toFloat() / entry.durationMs.toFloat()).coerceIn(0f, 1f)
                                        } else {
                                            0f
                                        }
                                        val remainingMin = ((entry.durationMs - entry.positionMs).coerceAtLeast(0L) / 60_000L)
                                        val epPrefix = if (entry.seasonNumber > 0 && entry.episodeNumber > 0) {
                                            "S${entry.seasonNumber} E${entry.episodeNumber} • "
                                        } else {
                                            ""
                                        }
                                        val subtitle = "${epPrefix}${remainingMin}m left"
                                        TvLandscapeCard(
                                            title = entry.title,
                                            subtitle = subtitle,
                                            imageUrl = entry.backdropUrl ?: entry.posterUrl,
                                            progressFraction = progress,
                                            onClick = { onContinueClick(entry) },
                                            modifier = if (index == 0) {
                                                Modifier.focusProperties { left = railFocusRequester }
                                            } else {
                                                Modifier
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.trendingNow.isNotEmpty()) {
                        item(key = "trending_now") {
                            TvPosterSwimlane(
                                title = "Trending Now",
                                items = state.trendingNow,
                                railFocusRequester = railFocusRequester,
                                onMediaClick = onMediaClick
                            )
                        }
                    }

                    if (state.popularMovies.isNotEmpty()) {
                        item(key = "popular_movies") {
                            TvPosterSwimlane(
                                title = "Popular Movies",
                                items = state.popularMovies,
                                railFocusRequester = railFocusRequester,
                                onMediaClick = onMediaClick
                            )
                        }
                    }

                    if (state.topSeries.isNotEmpty()) {
                        item(key = "top_series") {
                            TvPosterSwimlane(
                                title = "Top Series",
                                items = state.topSeries,
                                railFocusRequester = railFocusRequester,
                                onMediaClick = onMediaClick
                            )
                        }
                    }

                    if (state.animePicks.isNotEmpty()) {
                        item(key = "anime_picks") {
                            TvPosterSwimlane(
                                title = "Anime Picks",
                                items = state.animePicks,
                                railFocusRequester = railFocusRequester,
                                onMediaClick = onMediaClick
                            )
                        }
                    }

                    if (state.liveChannels.isNotEmpty()) {
                        item(key = "live_tv") {
                            TvSwimlaneSection(
                                title = "Live TV Channels",
                                horizontalPadding = tokens.overscanHorizontal
                            ) {
                                LazyRow(
                                    contentPadding = PaddingValues(
                                        horizontal = tokens.overscanHorizontal,
                                        vertical = 10.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing)
                                ) {
                                    itemsIndexed(
                                        items = state.liveChannels.take(14),
                                        key = { idx, ch -> "live_${ch.id}_$idx" }
                                    ) { index, channel ->
                                        TvLiveChannelCard(
                                            channel = channel,
                                            onClick = { onLiveChannelClick(channel) },
                                            modifier = if (index == 0) {
                                                Modifier.focusProperties { left = railFocusRequester }
                                            } else {
                                                Modifier
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "providers_hub") {
                        TvSwimlaneSection(
                            title = "Streaming Providers",
                            horizontalPadding = tokens.overscanHorizontal
                        ) {
                            LazyRow(
                                contentPadding = PaddingValues(
                                    horizontal = tokens.overscanHorizontal,
                                    vertical = 10.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing)
                            ) {
                                itemsIndexed(
                                    items = state.providerShortcuts,
                                    key = { _, p -> "provider_${p.id}" }
                                ) { index, provider ->
                                    Box(
                                        modifier = Modifier
                                            .size(width = 230.dp, height = 112.dp)
                                            .then(
                                                if (index == 0) {
                                                    Modifier.focusProperties { left = railFocusRequester }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .tvFocusableSurface(
                                                onClick = { onProviderClick(provider.id) },
                                                shape = RoundedCornerShape(14.dp),
                                                focusedBorderColor = accent
                                            )
                                            .padding(16.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = provider.badge,
                                                color = accent,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Column {
                                                Text(
                                                    text = provider.name,
                                                    color = TvTextPrimary,
                                                    fontSize = 17.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = provider.subtitle,
                                                    color = TvTextMuted,
                                                    fontSize = 12.sp,
                                                    maxLines = 1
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

@Composable
private fun TvSwimlaneSection(
    title: String,
    horizontalPadding: androidx.compose.ui.unit.Dp,
    content: @Composable () -> Unit
) {
    val tokens = LocalTvLayoutTokens.current
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            color = TvTextPrimary,
            fontSize = tokens.sectionTitleSize,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = horizontalPadding)
        )
        content()
    }
}

@Composable
private fun TvPosterSwimlane(
    title: String,
    items: List<MediaItem>,
    railFocusRequester: FocusRequester,
    onMediaClick: (MediaItem) -> Unit
) {
    val tokens = LocalTvLayoutTokens.current
    TvSwimlaneSection(
        title = title,
        horizontalPadding = tokens.overscanHorizontal
    ) {
        LazyRow(
            contentPadding = PaddingValues(
                horizontal = tokens.overscanHorizontal,
                vertical = 10.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing)
        ) {
            itemsIndexed(
                items = items,
                key = { idx, item -> "${title}_${item.id}_$idx" }
            ) { index, item ->
                TvPosterCard(
                    item = item,
                    onClick = { onMediaClick(item) },
                    modifier = if (index == 0) {
                        Modifier.focusProperties { left = railFocusRequester }
                    } else {
                        Modifier
                    }
                )
            }
        }
    }
}
