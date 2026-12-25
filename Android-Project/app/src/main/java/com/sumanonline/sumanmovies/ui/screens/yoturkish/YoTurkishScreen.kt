package com.sumanonline.sumanmovies.ui.screens.yoturkish

import com.sumanonline.sumanmovies.ui.theme.contrastInk
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.ui.theme.CardElevated

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.remote.yoturkish.YoTurkishActor
import com.sumanonline.sumanmovies.data.remote.yoturkish.YoTurkishMobileClient
import com.sumanonline.sumanmovies.data.remote.yoturkish.YoTurkishShowItem
import com.sumanonline.sumanmovies.ui.components.ProviderContinueWatchingSection
import com.sumanonline.sumanmovies.ui.components.ProviderPosterSkeletonCard
import com.sumanonline.sumanmovies.ui.components.ProviderPosterSkeletonGrid
import com.sumanonline.sumanmovies.ui.components.rememberProviderShimmerBrush
import com.sumanonline.sumanmovies.ui.components.toResumeMediaItem
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import kotlinx.coroutines.flow.distinctUntilChanged

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun YoTurkishScreen(
    viewModel: YoTurkishViewModel,
    onBack: () -> Unit,
    onOpenDetails: (YoTurkishShowItem) -> Unit,
    onPlayEpisode: (MediaItem, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val accent = LocalAppAccent.current.adaptive
    val gridState = rememberLazyGridState(
        initialFirstVisibleItemIndex = viewModel.savedScrollIndex,
        initialFirstVisibleItemScrollOffset = viewModel.savedScrollOffset
    )
    var genreMenuExpanded by remember { mutableStateOf(false) }
    var yearMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(gridState) {
        snapshotFlow {
            gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset
        }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                viewModel.saveScrollPosition(index, offset)
            }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = gridState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 5
        }
    }

    LaunchedEffect(shouldLoadMore, state.hasMore, state.isLoading, state.isLoadingMore) {
        if (shouldLoadMore && state.hasMore && !state.isLoading && !state.isLoadingMore) {
            viewModel.loadMore()
        }
    }

    val showContinueWatching = state.selectedTab == YoTurkishTab.ALL &&
        state.selectedGenre == null &&
        state.selectedYear == null &&
        state.selectedActor == null &&
        state.searchQuery.isBlank()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "SumanMovies",
                        color = TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = 0.16f))
                            .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "YoTurkish",
                            color = accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "Turkish series â€¢ English subtitles â€¢ HLS & MP4",
                    color = TextMuted,
                    fontSize = 11.5.sp
                )
            }
            IconButton(
                onClick = { viewModel.refresh() },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = TextSecondary
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(CardDark)
                .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 11.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (state.searchQuery.isEmpty()) {
                        Text(
                            text = "Search Turkish series (e.g. Arafta)...",
                            color = TextMuted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = { viewModel.onSearchQueryChange(it) },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                AnimatedVisibility(
                    visible = state.searchQuery.isNotEmpty(),
                    enter = fadeIn() + scaleIn(),
                    exit = fadeOut()
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear",
                        tint = TextMuted,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { viewModel.clearSearch() }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val allActive = state.selectedTab == YoTurkishTab.ALL && state.selectedGenre == null && state.selectedYear == null && state.selectedActor == null
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (allActive) accent else CardDark)
                    .border(1.dp, if (allActive) accent else BorderDark, RoundedCornerShape(50))
                    .clickable {
                        viewModel.selectTab(YoTurkishTab.ALL)
                    }
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "All",
                    color = if (allActive) accent.contrastInk else TextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = if (allActive) FontWeight.Bold else FontWeight.Medium
                )
            }

            val episodesActive = state.selectedTab == YoTurkishTab.EPISODES && state.selectedGenre == null && state.selectedYear == null && state.selectedActor == null
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (episodesActive) accent else CardDark)
                    .border(1.dp, if (episodesActive) accent else BorderDark, RoundedCornerShape(50))
                    .clickable { viewModel.selectTab(YoTurkishTab.EPISODES) }
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    text = appText(R.string.action_episodes),
                    color = if (episodesActive) accent.contrastInk else TextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = if (episodesActive) FontWeight.Bold else FontWeight.Medium
                )
            }

            val completedActive = state.selectedTab == YoTurkishTab.COMPLETED && state.selectedGenre == null && state.selectedYear == null && state.selectedActor == null
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(if (completedActive) accent else CardDark)
                    .border(1.dp, if (completedActive) accent else BorderDark, RoundedCornerShape(50))
                    .clickable { viewModel.selectTab(YoTurkishTab.COMPLETED) }
                    .padding(horizontal = 16.dp, vertical = 7.dp)
            ) {
                Text(
                    text = "Completed",
                    color = if (completedActive) accent.contrastInk else TextSecondary,
                    fontSize = 12.5.sp,
                    fontWeight = if (completedActive) FontWeight.Bold else FontWeight.Medium
                )
            }

            Box {
                val genreLabel = state.selectedGenre?.let { slug ->
                    YoTurkishMobileClient.GENRES.firstOrNull { it.first == slug }?.second ?: slug
                } ?: "Genre"
                val genreActive = state.selectedGenre != null
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (genreActive) accent else CardDark)
                        .border(1.dp, if (genreActive) accent else BorderDark, RoundedCornerShape(50))
                        .clickable { genreMenuExpanded = true }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = genreLabel,
                        color = if (genreActive) accent.contrastInk else TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = if (genreActive) FontWeight.Bold else FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (genreActive) accent.contrastInk else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                DropdownMenu(
                    expanded = genreMenuExpanded,
                    onDismissRequest = { genreMenuExpanded = false },
                    modifier = Modifier.background(CardDark)
                ) {
                    DropdownMenuItem(
                        text = { Text("All Genres", color = TextPrimary) },
                        onClick = {
                            genreMenuExpanded = false
                            viewModel.selectGenre(null)
                        }
                    )
                    YoTurkishMobileClient.GENRES.forEach { (slug, label) ->
                        DropdownMenuItem(
                            text = {
                                val selected = state.selectedGenre == slug
                                Text(
                                    label,
                                    color = if (selected) accent else TextPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                genreMenuExpanded = false
                                viewModel.selectGenre(slug)
                            }
                        )
                    }
                }
            }

            Box {
                val yearLabel = state.selectedYear ?: "Year"
                val yearActive = state.selectedYear != null
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (yearActive) accent else CardDark)
                        .border(1.dp, if (yearActive) accent else BorderDark, RoundedCornerShape(50))
                        .clickable { yearMenuExpanded = true }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = yearLabel,
                        color = if (yearActive) accent.contrastInk else TextSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = if (yearActive) FontWeight.Bold else FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = if (yearActive) accent.contrastInk else TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                DropdownMenu(
                    expanded = yearMenuExpanded,
                    onDismissRequest = { yearMenuExpanded = false },
                    modifier = Modifier
                        .background(CardDark)
                        .heightIn(max = 320.dp)
                ) {
                    DropdownMenuItem(
                        text = { Text("All Years", color = TextPrimary) },
                        onClick = {
                            yearMenuExpanded = false
                            viewModel.selectYear(null)
                        }
                    )
                    YoTurkishMobileClient.YEARS.forEach { y ->
                        DropdownMenuItem(
                            text = {
                                val selected = state.selectedYear == y
                                Text(
                                    y,
                                    color = if (selected) accent else TextPrimary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                yearMenuExpanded = false
                                viewModel.selectYear(y)
                            }
                        )
                    }
                }
            }

            val actor = state.selectedActor
            if (actor != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(accent.copy(alpha = 0.2f))
                        .border(1.dp, accent, RoundedCornerShape(50))
                        .clickable { viewModel.clearActor() }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = actor.name,
                        color = accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear Actor",
                        tint = accent,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        AnimatedContent(
            targetState = when {
                state.isLoading -> "loading"
                state.errorMessage != null && state.items.isEmpty() -> "error"
                state.items.isEmpty() -> "empty"
                else -> "content"
            },
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
            label = "yoturkish_state",
            modifier = Modifier.weight(1f)
        ) { mode ->
            when (mode) {
                "loading" -> {
                    ProviderPosterSkeletonGrid(
                        columns = 3,
                        itemCount = 12,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier.fillMaxSize()
                    )
                }
                "error" -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text(
                                text = state.errorMessage ?: "Unable to load YoTurkish",
                                color = TextPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.refresh() },
                                colors = ButtonDefaults.buttonColors(containerColor = accent),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(appText(R.string.action_retry), color = accent.contrastInk, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                "empty" -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No series found",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                }
                else -> {
                    val shimmerBrush = rememberProviderShimmerBrush()
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (showContinueWatching) {
                            item(span = { GridItemSpan(3) }, key = "yt_cw") {
                                ProviderContinueWatchingSection(
                                    providerKey = "YoTurkish",
                                    mediaIdPrefix = "yoturkish",
                                    onResume = { entity ->
                                        onPlayEpisode(
                                            entity.toResumeMediaItem(),
                                            entity.seasonNumber.coerceAtLeast(1),
                                            entity.episodeNumber.coerceAtLeast(1)
                                        )
                                    }
                                )
                            }
                        }

                        item(span = { GridItemSpan(3) }, key = "yt_header") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when {
                                        state.selectedActor != null -> "Starring ${state.selectedActor?.name}"
                                        state.searchQuery.isNotBlank() -> "Search Results"
                                        state.selectedGenre != null -> YoTurkishMobileClient.GENRES
                                            .firstOrNull { it.first == state.selectedGenre }?.second ?: "Filtered"
                                        state.selectedYear != null -> "Year ${state.selectedYear}"
                                        state.selectedTab == YoTurkishTab.EPISODES -> "Latest Episodes"
                                        state.selectedTab == YoTurkishTab.COMPLETED -> "Completed Series"
                                        else -> "Latest Series"
                                    },
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${state.items.size} titles",
                                    color = TextMuted,
                                    fontSize = 11.5.sp
                                )
                            }
                        }

                        items(state.items, key = { it.id }) { item ->
                            YoTurkishShowCard(
                                item = item,
                                onClick = {
                                    viewModel.saveScrollPosition(
                                        gridState.firstVisibleItemIndex,
                                        gridState.firstVisibleItemScrollOffset
                                    )
                                    if (item.isEpisodeCard && item.episodeNumber != null) {
                                        onPlayEpisode(item.toMediaItem(), 1, item.episodeNumber)
                                    } else {
                                        onOpenDetails(item)
                                    }
                                },
                                modifier = Modifier.animateItem()
                            )
                        }

                        if (state.isLoadingMore) {
                            items(3, key = { "yt_skel_$it" }) {
                                ProviderPosterSkeletonCard(brush = shimmerBrush)
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.isShowDetailsLoading || state.activeShowDetails != null || state.showDetailsError != null) {
        val context = LocalContext.current
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.dismissShowDetails() },
            sheetState = sheetState,
            containerColor = BgDark,
            dragHandle = null
        ) {
            when {
                state.isShowDetailsLoading -> {
                    val shimmer = rememberProviderShimmerBrush()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 28.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .background(shimmer)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.68f)
                                    .height(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(shimmer)
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.52f)
                                    .height(13.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(shimmer)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                repeat(3) {
                                    Box(
                                        modifier = Modifier
                                            .width(96.dp)
                                            .height(38.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(shimmer)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            repeat(2) {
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
                                                .background(shimmer)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                state.showDetailsError != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = state.showDetailsError.orEmpty(),
                            color = TextPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.dismissShowDetails() },
                            colors = ButtonDefaults.buttonColors(containerColor = accent),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(appText(R.string.ap_close), color = accent.contrastInk, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                state.activeShowDetails != null -> {
                    val details = state.activeShowDetails!!
                    var isInfoExpanded by remember(details.slug) { mutableStateOf(false) }
                    var isReversed by remember(details.slug) { mutableStateOf(false) }
                    var isGridView by remember(details.slug) { mutableStateOf(true) }
                    val chunkSize = 50
                    val chunkCount = ((details.episodes.size + chunkSize - 1) / chunkSize).coerceAtLeast(1)
                    var selectedChunk by remember(details.slug) { mutableIntStateOf(0) }

                    val orderedEpisodes = remember(details.episodes, isReversed) {
                        if (isReversed) details.episodes.reversed() else details.episodes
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
                            id = "${YoTurkishMobileClient.PREFIX}${details.slug}:ep:$epSlug",
                            title = details.title,
                            mediaType = MediaType.SERIES,
                            posterUrl = details.posterUrl,
                            backdropUrl = details.backdropUrl,
                            year = details.year,
                            provider = "yoturkish"
                        )
                        viewModel.dismissShowDetails()
                        onPlayEpisode(mediaItem, 1, epNumber)
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 680.dp),
                        contentPadding = PaddingValues(bottom = 28.dp)
                    ) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                            ) {
                                val heroImg = details.backdropUrl ?: details.posterUrl
                                if (!heroImg.isNullOrBlank()) {
                                    AsyncImage(
                                        model = heroImg,
                                        contentDescription = details.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                0.0f to Color.Black.copy(alpha = 0.25f),
                                                0.6f to Color.Transparent,
                                                1.0f to BgDark
                                            )
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(14.dp)
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.58f))
                                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                                        .clickable { viewModel.dismissShowDetails() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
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
                                        text = details.title,
                                        color = TextPrimary,
                                        fontSize = 20.sp,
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
                                            color = TextSecondary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = TextSecondary,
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
                                        details.year?.let { add(it) }
                                        if (details.genres.isNotEmpty()) add(details.genres.take(2).joinToString(" â€¢ "))
                                        if (details.episodes.isNotEmpty()) add("${details.episodes.size} Episodes")
                                    }
                                    Text(
                                        text = metaParts.joinToString("  |  "),
                                        color = TextSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }

                                AnimatedVisibility(
                                    visible = isInfoExpanded && details.overview.isNotBlank(),
                                    enter = fadeIn() + expandVertically(),
                                    exit = fadeOut() + shrinkVertically()
                                ) {
                                    Text(
                                        text = details.overview,
                                        color = TextSecondary,
                                        fontSize = 13.sp,
                                        lineHeight = 19.sp,
                                        modifier = Modifier.padding(top = 10.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val firstEp = details.episodes.firstOrNull()
                                    if (firstEp != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(accent)
                                                .clickable { playEp(firstEp.number, firstEp.slug) }
                                                .padding(horizontal = 18.dp, vertical = 9.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.PlayArrow,
                                                contentDescription = null,
                                                tint = accent.contrastInk,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "Play Ep ${firstEp.number}",
                                                color = accent.contrastInk,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(CardElevated)
                                            .border(1.dp, BorderDark, RoundedCornerShape(50))
                                            .clickable {
                                                val sendIntent = Intent().apply {
                                                    action = Intent.ACTION_SEND
                                                    putExtra(Intent.EXTRA_SUBJECT, details.title)
                                                    putExtra(Intent.EXTRA_TEXT, "Watch ${details.title} on SumanMovies")
                                                    type = "text/plain"
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "Share via"))
                                            }
                                            .padding(horizontal = 16.dp, vertical = 9.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Share,
                                            contentDescription = null,
                                            tint = TextPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = appText(R.string.action_share),
                                            color = TextPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    if (details.overview.isNotBlank()) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(CardElevated)
                                                .border(1.dp, BorderDark, RoundedCornerShape(50))
                                                .clickable { isInfoExpanded = !isInfoExpanded }
                                                .padding(horizontal = 16.dp, vertical = 9.dp)
                                        ) {
                                            Text(
                                                text = if (isInfoExpanded) "Hide Synopsis" else "Synopsis",
                                                color = TextPrimary,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                if (details.actors.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(18.dp))
                                    Text(
                                        text = "Actors",
                                        color = TextPrimary,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        details.actors.forEach { actor ->
                                            ActorChip(
                                                actor = actor,
                                                accent = accent,
                                                onClick = { viewModel.openActor(actor) }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))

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
                                            color = TextPrimary,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(if (isReversed) accent else CardElevated)
                                                .clickable { isReversed = !isReversed },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SwapVert,
                                                contentDescription = "Sort Episodes",
                                                tint = if (isReversed) accent.contrastInk else TextPrimary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(CardElevated)
                                            .clickable { isGridView = !isGridView },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isGridView) Icons.Default.ViewList else Icons.Default.GridView,
                                            contentDescription = "Toggle View",
                                            tint = TextPrimary,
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
                                                    .background(if (isSelected) accent else CardElevated)
                                                    .border(
                                                        1.dp,
                                                        if (isSelected) accent else BorderDark,
                                                        RoundedCornerShape(50)
                                                    )
                                                    .clickable { selectedChunk = chunkIdx }
                                                    .padding(horizontal = 16.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = chunkLabel,
                                                    color = if (isSelected) accent.contrastInk else TextPrimary,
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
                                                            .background(
                                                                if (isFirstHighlight) accent else CardElevated
                                                            )
                                                            .border(
                                                                1.dp,
                                                                if (isFirstHighlight) accent else BorderDark,
                                                                RoundedCornerShape(10.dp)
                                                            )
                                                            .clickable { playEp(ep.number, ep.slug) },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = ep.number.toString(),
                                                            color = if (isFirstHighlight) accent.contrastInk else TextPrimary,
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
                                                    .background(CardElevated)
                                                    .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
                                                    .clickable { playEp(ep.number, ep.slug) }
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = ep.title,
                                                    color = TextPrimary,
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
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
}

@Composable
private fun ActorChip(
    actor: YoTurkishActor,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(CardElevated)
            .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = actor.name,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun YoTurkishShowCard(
    item: YoTurkishShowItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(10.dp))
                .background(CardDark)
                .border(0.8.dp, BorderDark, RoundedCornerShape(10.dp))
        ) {
            if (!item.posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.6f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.65f)
                        )
                    )
            )
            if (!item.quality.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.quality,
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.title,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 15.sp
        )
    }
}
