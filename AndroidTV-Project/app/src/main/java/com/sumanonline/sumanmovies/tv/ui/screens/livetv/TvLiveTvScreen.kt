package com.sumanonline.sumanmovies.tv.ui.screens.livetv

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.sumanonline.sumanmovies.tv.ui.tv.tvScrollToTopOnFocus
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
import com.sumanonline.sumanmovies.tv.data.models.TvChannel
import com.sumanonline.sumanmovies.tv.data.repository.MediaRepository
import com.sumanonline.sumanmovies.tv.ui.components.TvActionButton
import com.sumanonline.sumanmovies.tv.ui.components.TvLiveChannelCard
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvAccent
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.ProvideTvBringIntoViewSpec
import com.sumanonline.sumanmovies.tv.ui.tv.TvBgDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextMuted
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import kotlinx.coroutines.launch

@Composable
fun TvLiveTvScreen(
    repository: MediaRepository,
    railFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester,
    onChannelClick: (TvChannel, List<TvChannel>) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTvLayoutTokens.current
    val accent = LocalTvAccent.current.color
    val scope = rememberCoroutineScope()

    var channels by remember { mutableStateOf<List<TvChannel>>(emptyList()) }
    var selectedCategory by remember { mutableStateOf("All") }
    var isLoading by remember { mutableStateOf(true) }

    fun loadChannels(force: Boolean = false) {
        scope.launch {
            isLoading = true
            channels = runCatching { repository.getLiveChannels(forceRefresh = force) }
                .getOrDefault(emptyList())
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        loadChannels()
        runCatching { contentFocusRequester.requestFocus() }
    }

    val categories = remember(channels) {
        listOf("All") + channels.mapNotNull { it.groupTitle?.takeIf { g -> g.isNotBlank() } }.distinct().sorted()
    }
    val filtered = remember(channels, selectedCategory) {
        if (selectedCategory == "All") channels
        else channels.filter { it.groupTitle.equals(selectedCategory, ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(TvBgDark)
            .focusRequester(contentFocusRequester)
            .focusGroup()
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
            Column {
                Text(
                    text = "Live TV",
                    color = TvTextPrimary,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "${filtered.size} channels ready • Use CH+ / CH- during playback to zap",
                    color = TvTextMuted,
                    fontSize = 13.sp
                )
            }
            TvActionButton(
                label = "Refresh",
                icon = Icons.Default.Refresh,
                onClick = { loadChannels(force = true) }
            )
        }

        ProvideTvBringIntoViewSpec {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(categories) { index, cat ->
                    TvActionButton(
                        label = cat,
                        icon = Icons.Default.LiveTv,
                        isPrimary = cat == selectedCategory,
                        onClick = { selectedCategory = cat },
                        modifier = if (index == 0) {
                            Modifier.focusProperties { left = railFocusRequester }
                        } else {
                            Modifier
                        }
                    )
                }
            }
        }

        if (isLoading && channels.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = accent, modifier = Modifier.size(40.dp))
            }
        } else {
            val gridState = rememberLazyGridState()
            ProvideTvBringIntoViewSpec {
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(tokens.gridColumnsLandscape),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 12.dp, start = 6.dp, end = 6.dp, bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    itemsIndexed(
                        items = filtered,
                        key = { idx, ch -> "${ch.id}_$idx" }
                    ) { index, channel ->
                        TvLiveChannelCard(
                            channel = channel,
                            onClick = { onChannelClick(channel, filtered) },
                            modifier = Modifier
                                .then(
                                    if (index < tokens.gridColumnsLandscape) {
                                        Modifier.tvScrollToTopOnFocus(gridState)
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
