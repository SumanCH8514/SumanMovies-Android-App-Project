package com.sumanonline.sumanmovies.ui.screens.home

import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.ui.components.BrandFooterWatermark
import com.sumanonline.sumanmovies.ui.components.SectionHeader
import com.sumanonline.sumanmovies.ui.components.VerticalPosterCard
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.sumanonline.sumanmovies.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.ui.components.ContinueWatchingOptionsSheet
import com.sumanonline.sumanmovies.ui.components.DownloadFullScreenModal
import com.sumanonline.sumanmovies.ui.components.NxshaVerificationDialog
import com.sumanonline.sumanmovies.ui.screens.customization.HomeTabsStyle
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onMediaClick: (MediaItem) -> Unit,
    onPlayClick: (MediaItem) -> Unit,
    onSearchClick: () -> Unit,
    homeTabsStyle: HomeTabsStyle = HomeTabsStyle.SEGMENTED,
    onSeeAllCategory: (String, String) -> Unit = { _, _ -> },
    onNavigateHistory: () -> Unit = {},
    onNavigateToDownloads: () -> Unit = {},
    onPlayContinueWatching: (WatchHistoryEntity) -> Unit = { _ -> },
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showClearContinueWatchingDialog by remember { mutableStateOf(false) }
    var selectedContinueOptionsItem by remember { mutableStateOf<WatchHistoryEntity?>(null) }

    LaunchedEffect(state.userToastMessage) {
        state.userToastMessage?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearToastMessage()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (LocalThemeIsDark.current) Color.Black else MaterialTheme.colorScheme.background)
    ) {
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        val shouldLoadMoreAnime by androidx.compose.runtime.remember {
            androidx.compose.runtime.derivedStateOf {
                val total = listState.layoutInfo.totalItemsCount
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                total > 0 && lastVisible >= total - 4
            }
        }
        LaunchedEffect(shouldLoadMoreAnime, state.isLoading, state.selectedCategory, state.exploreAnimeHasMore, state.isLoadingMoreAnimeCatalog) {
            if (state.selectedCategory == "Anime" && !state.isLoading &&
                shouldLoadMoreAnime &&
                state.exploreAnimeHasMore &&
                !state.isLoadingMoreAnimeCatalog
            ) {
                viewModel.loadNextExploreAnimePage()
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            item(key = "home_feature") {
                HomeFeature(state, viewModel, homeTabsStyle, onPlayClick, onMediaClick, onSearchClick)
            }
            if (state.continueWatching.isNotEmpty()) {
                item(key = "home_continue") {
                    ContinueShelf(
                        history = state.continueWatching,
                        seeAll = onNavigateHistory,
                        clear = { showClearContinueWatchingDialog = true },
                        play = onPlayContinueWatching,
                        more = { selectedContinueOptionsItem = it }
                    )
                }
            }
            if (state.isLoading && state.heroItems.isEmpty()) {
                item(key = "loading_shelf") { HomeShelfSkeleton() }
            }
            when (state.selectedCategory) {
                "Movies" -> {
                    if (state.trendingMovies.isNotEmpty()) {
                        item(key = "home_top_movies") {
                            TrendingMoviesShelf(state.trendingMovies, state.heroItems, onMediaClick, onSeeAllCategory)
                        }
                    }
                    mediaSectionItem("Indian Cinema", state.indianCinemaMovies, "indian_cinema", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Anime Movies", state.animeMovies, "anime_movies", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Popular Movies", state.popularMovies, "popular_movies", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Action & Adventure", state.actionAdventureMovies, "action_adventure_movies", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Sci-Fi & Fantasy", state.sciFiFantasyMovies, "scifi_fantasy_movies", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Comedy Movies", state.comedyMovies, "comedy_movies", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Horror & Thriller", state.horrorThrillerMovies, "horror_thriller_movies", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Romance Movies", state.romanceMovies, "romance_movies", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Crime & Mystery", state.crimeMysteryMovies, "crime_mystery_movies", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Top Rated Movies", state.topRatedMovies, "top_rated_movies", onMediaClick, onSeeAllCategory)
                }
                "Series" -> {
                    mediaSectionItem("Top 10 Trending Series", state.trendingTv, "top_10_trending_series", onMediaClick, onSeeAllCategory, isTop10 = true)
                    mediaSectionItem("Indian webseries", state.indianWebseries, "indian_webseries", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Popular TV Shows", state.popularTv, "popular_tv", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Drama Series", state.dramaSeries, "drama_series", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Crime Stories", state.crimeStories, "crime_stories", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Comedy Series", state.comedySeries, "comedy_series", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Sci-Fi & Fantasy Series", state.sciFiFantasySeries, "scifi_fantasy_series", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Action & Adventure", state.actionAdventureSeries, "action_adventure_series", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Mystery & Suspense", state.mysterySuspenseSeries, "mystery_suspense_series", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("K-Drama Sensations", state.kDramaSensations, "kdrama_sensations", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Top Rated TV Series", state.topRatedTv, "top_rated_tv", onMediaClick, onSeeAllCategory)
                }
                "Anime" -> {
                    animeHomeSections(
                        state = state,
                        onMediaClick = onMediaClick,
                        onSeeAllCategory = onSeeAllCategory
                    )
                }
                "Drama" -> {
                    mediaSectionItem("K-Drama", state.kDrama, "k_drama", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Chinese Drama", state.chineseDrama, "chinese_drama", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Indian Drama", state.indianDrama, "indian_drama", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Turkish Drama", state.turkishDrama, "turkish_drama", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Pakistani Drama", state.pakistaniDrama, "pakistani_drama", onMediaClick, onSeeAllCategory)
                    mediaSectionItem("Other Popular Dramas", state.popularDramas, "popular_dramas", onMediaClick, onSeeAllCategory)
                }
            }
            item(key = "home_brand_footer") {
                BrandFooterWatermark()
            }
        }

        if (showClearContinueWatchingDialog) {
            AlertDialog(
                onDismissRequest = { showClearContinueWatchingDialog = false },
                title = {
                    Text(
                        text = "Clear Continue Watching?",
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Text(
                        text = "This will remove all in-progress titles from your Continue Watching row. Your completed watch history will remain safe.",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.clearAllContinueWatching()
                            showClearContinueWatchingDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                    ) {
                        Text(appText(R.string.ui_clear), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearContinueWatchingDialog = false }) {
                        Text(appText(R.string.action_cancel), color = TextSecondary)
                    }
                },
                containerColor = CardElevated,
                shape = RoundedCornerShape(16.dp)
            )
        }

        selectedContinueOptionsItem?.let { target ->
            val media = MediaItem(
                id = target.mediaId,
                title = target.title,
                posterUrl = target.posterUrl,
                mediaType = try {
                    MediaType.valueOf(target.mediaType)
                } catch (_: Exception) {
                    MediaType.MOVIE
                }
            )
            ContinueWatchingOptionsSheet(
                item = target,
                onDismiss = { selectedContinueOptionsItem = null },
                onResumeClick = {
                    selectedContinueOptionsItem = null
                    onPlayContinueWatching(target)
                },
                onRestartClick = {
                    selectedContinueOptionsItem = null
                    viewModel.restartProgress(target.id)
                    onPlayContinueWatching(target)
                },
                onDownloadClick = {
                    selectedContinueOptionsItem = null
                    viewModel.openDownloadModal(target)
                },
                onInfoClick = {
                    selectedContinueOptionsItem = null
                    onMediaClick(media)
                },
                onMarkWatchedClick = {
                    selectedContinueOptionsItem = null
                    viewModel.markWatched(target.id, target.mediaId)
                },
                onDeleteClick = {
                    selectedContinueOptionsItem = null
                    viewModel.removeContinueWatching(target.id, target.mediaId)
                }
            )
        }

        if (state.showDownloadModal) {
            val activeServer = state.downloadModalServer
            val currentStreams = state.downloadServerStates[activeServer]?.streams ?: emptyList()

            DownloadFullScreenModal(
                server = activeServer,
                pageTitle = state.downloadPageTitle,
                streams = currentStreams,
                isLoading = state.isDownloadModalLoading,
                serverStates = state.downloadServerStates,
                isAnime = state.downloadIsAnime,
                resolvingStreamUrl = state.resolvingStreamUrl,
                expandingMirrorUrls = state.expandingMirrorUrls,
                onExpandStreamMirrors = { stream -> viewModel.expandStreamMirrors(activeServer, stream) },
                onSelectServer = { srv -> viewModel.selectDownloadServer(srv) },
                onDismiss = { viewModel.closeDownloadModal() },
                onRefresh = { viewModel.retryDownloadFetch() },
                onDownloadStream = { stream, mirror ->
                    viewModel.downloadStreamOption(context, stream, mirror) {
                        onNavigateToDownloads()
                    }
                },
                resolveDownload = viewModel::resolveDownload
            )

            if (state.showNxshaVerification && !state.nxshaTargetUrl.isNullOrBlank()) {
                NxshaVerificationDialog(
                    targetUrl = state.nxshaTargetUrl!!,
                    title = state.downloadPageTitle,
                    onLinksExtracted = { extracted -> viewModel.onNxshaLinksExtracted(extracted) },
                    onDismiss = { viewModel.dismissNxshaVerification() }
                )
            }
        }
    }
}

internal fun androidx.compose.foundation.lazy.LazyListScope.mediaSectionItem(
    title: String,
    items: List<MediaItem>,
    categoryKey: String,
    onMediaClick: (MediaItem) -> Unit,
    onSeeAllCategory: (String, String) -> Unit,
    isTop10: Boolean = false
) {
    if (items.isNotEmpty()) {
        val displayItems = if (isTop10) items.take(10) else items
        item {
            SectionHeader(
                title = title,
                onSeeAllClick = { onSeeAllCategory(categoryKey, title) }
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(displayItems) { index, item ->
                    VerticalPosterCard(
                        item = item,
                        onClick = { onMediaClick(item) },
                        rank = if (isTop10) index + 1 else null
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
