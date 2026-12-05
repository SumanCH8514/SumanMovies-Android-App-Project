package com.sumanonline.sumanmovies.tv.ui.screens.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.sumanonline.sumanmovies.tv.ui.tv.tvScrollToTopOnFocus
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.tv.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.tv.data.models.MediaItem
import com.sumanonline.sumanmovies.tv.data.models.MediaType
import com.sumanonline.sumanmovies.tv.data.repository.MediaRepository
import com.sumanonline.sumanmovies.tv.ui.components.TvActionButton
import com.sumanonline.sumanmovies.tv.ui.components.TvLandscapeCard
import com.sumanonline.sumanmovies.tv.ui.components.TvPosterCard
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.ProvideTvBringIntoViewSpec
import com.sumanonline.sumanmovies.tv.ui.tv.TvBgDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextMuted
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import kotlinx.coroutines.launch

@Composable
fun TvLibraryScreen(
    repository: MediaRepository,
    railFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester,
    onMediaClick: (MediaItem) -> Unit,
    onContinueClick: (WatchHistoryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTvLayoutTokens.current
    val scope = rememberCoroutineScope()
    val continueList by repository.getContinueWatchingFlow().collectAsState(initial = emptyList())
    val favoritesList by repository.getFavoritesFlow().collectAsState(initial = emptyList())
    val historyList by repository.getAllHistoryFlow().collectAsState(initial = emptyList())
    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        runCatching { contentFocusRequester.requestFocus() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TvBgDark)
            .padding(
                start = tokens.overscanHorizontal,
                end = tokens.overscanHorizontal,
                top = tokens.overscanVertical + 12.dp,
                bottom = tokens.overscanVertical
            ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "My List & Watch History",
                color = TvTextPrimary,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold
            )

            if (selectedTab == 0 && continueList.isNotEmpty()) {
                TvActionButton(
                    label = "Clear Continue",
                    icon = Icons.Default.DeleteSweep,
                    onClick = { scope.launch { repository.clearContinueWatching() } }
                )
            } else if (selectedTab == 2 && historyList.isNotEmpty()) {
                TvActionButton(
                    label = "Clear History",
                    icon = Icons.Default.DeleteSweep,
                    onClick = { scope.launch { repository.clearHistory() } }
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TvActionButton(
                label = "Continue Watching (${continueList.size})",
                icon = Icons.Default.PlayCircle,
                isPrimary = selectedTab == 0,
                onClick = { selectedTab = 0 },
                modifier = Modifier
                    .focusRequester(contentFocusRequester)
                    .focusProperties { left = railFocusRequester }
            )
            TvActionButton(
                label = "My List (${favoritesList.size})",
                icon = Icons.Default.Bookmark,
                isPrimary = selectedTab == 1,
                onClick = { selectedTab = 1 }
            )
            TvActionButton(
                label = "Watch History (${historyList.size})",
                icon = Icons.Default.History,
                isPrimary = selectedTab == 2,
                onClick = { selectedTab = 2 }
            )
        }

        when (selectedTab) {
            0 -> {
                if (continueList.isEmpty()) {
                    EmptyLibraryNotice("No active titles in Continue Watching.")
                } else {
                    val cwGridState = rememberLazyGridState()
                    ProvideTvBringIntoViewSpec {
                        LazyVerticalGrid(
                            state = cwGridState,
                            columns = GridCells.Fixed(tokens.gridColumnsLandscape),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 12.dp, start = 6.dp, end = 6.dp, bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            itemsIndexed(continueList, key = { _, it -> "cw_${it.id}" }) { index, entry ->
                                val progress = if (entry.durationMs > 0L) {
                                    (entry.positionMs.toFloat() / entry.durationMs.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                TvLandscapeCard(
                                    title = entry.title,
                                    subtitle = if (entry.seasonNumber > 0 && entry.episodeNumber > 0) {
                                        "S${entry.seasonNumber} E${entry.episodeNumber}"
                                    } else {
                                        "Resume playback"
                                    },
                                    imageUrl = entry.backdropUrl ?: entry.posterUrl,
                                    progressFraction = progress,
                                    onClick = { onContinueClick(entry) },
                                    modifier = Modifier
                                        .then(
                                            if (index < tokens.gridColumnsLandscape) {
                                                Modifier.tvScrollToTopOnFocus(cwGridState)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .then(
                                            if (index % tokens.gridColumnsLandscape == 0) {
                                                Modifier.focusProperties { left = railFocusRequester }
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }

            1 -> {
                if (favoritesList.isEmpty()) {
                    EmptyLibraryNotice("Your My List is empty. Add titles from Home or Details.")
                } else {
                    val favGridState = rememberLazyGridState()
                    ProvideTvBringIntoViewSpec {
                        LazyVerticalGrid(
                            state = favGridState,
                            columns = GridCells.Fixed(tokens.gridColumnsPortrait),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 12.dp, start = 6.dp, end = 6.dp, bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing),
                            verticalArrangement = Arrangement.spacedBy(22.dp)
                        ) {
                            itemsIndexed(favoritesList, key = { _, fav -> "fav_${fav.id}" }) { index, fav ->
                                val item = MediaItem(
                                    id = fav.id,
                                    title = fav.title,
                                    mediaType = runCatching { MediaType.valueOf(fav.mediaType) }.getOrDefault(MediaType.MOVIE),
                                    posterUrl = fav.posterUrl,
                                    rating = fav.rating,
                                    year = fav.year
                                )
                                TvPosterCard(
                                    item = item,
                                    onClick = { onMediaClick(item) },
                                    modifier = Modifier
                                        .then(
                                            if (index < tokens.gridColumnsPortrait) {
                                                Modifier.tvScrollToTopOnFocus(favGridState)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .then(
                                            if (index % tokens.gridColumnsPortrait == 0) {
                                                Modifier.focusProperties { left = railFocusRequester }
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }

            else -> {
                if (historyList.isEmpty()) {
                    EmptyLibraryNotice("No watch history recorded yet.")
                } else {
                    val histGridState = rememberLazyGridState()
                    ProvideTvBringIntoViewSpec {
                        LazyVerticalGrid(
                            state = histGridState,
                            columns = GridCells.Fixed(tokens.gridColumnsLandscape),
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 12.dp, start = 6.dp, end = 6.dp, bottom = 28.dp),
                            horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            itemsIndexed(historyList, key = { _, h -> "hist_${h.id}" }) { index, entry ->
                                TvLandscapeCard(
                                    title = entry.title,
                                    subtitle = if (entry.isCompleted) "Completed" else "In Progress",
                                    imageUrl = entry.backdropUrl ?: entry.posterUrl,
                                    onClick = { onContinueClick(entry) },
                                    modifier = Modifier
                                        .then(
                                            if (index < tokens.gridColumnsLandscape) {
                                                Modifier.tvScrollToTopOnFocus(histGridState)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .then(
                                            if (index % tokens.gridColumnsLandscape == 0) {
                                                Modifier.focusProperties { left = railFocusRequester }
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryNotice(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            color = TvTextMuted,
            fontSize = 16.sp
        )
    }
}
