package com.sumanonline.sumanmovies.ui.screens.goojam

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.remote.goojam.GoojaMContentType
import com.sumanonline.sumanmovies.data.remote.goojam.GoojaMEpisode
import com.sumanonline.sumanmovies.data.remote.goojam.GoojaMMobileClient
import com.sumanonline.sumanmovies.ui.components.BrandFooterWatermark
import com.sumanonline.sumanmovies.ui.components.ProviderContinueWatchingSection
import com.sumanonline.sumanmovies.ui.components.ProviderPosterSkeletonGrid
import com.sumanonline.sumanmovies.ui.components.toResumeMediaItem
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
fun GoojaMScreen(
    viewModel: GoojaMViewModel,
    onBack: () -> Unit,
    onPlayMovie: (MediaItem) -> Unit,
    onPlayEpisode: (MediaItem, Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val accent = LocalAppAccent.current.adaptive
    val onAccent = accent.contrastInk
    val gridState = rememberLazyGridState()
    var showGenreSheet by rememberSaveable { mutableStateOf(false) }
    var showYearSheet by rememberSaveable { mutableStateOf(false) }

    val shouldLoadMore by remember {
        derivedStateOf {
            val layout = gridState.layoutInfo
            val total = layout.totalItemsCount
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 9
        }
    }

    LaunchedEffect(shouldLoadMore, state.isLoading, state.isLoadingMore, state.hasMore) {
        if (shouldLoadMore && !state.isLoading && !state.isLoadingMore && state.hasMore) {
            viewModel.loadMore()
        }
    }

    val filterKey = "${state.selectedType}:${state.popularOnly}:${state.selectedGenres.sorted().joinToString(",")}:${state.selectedYear}"
    var lastFilterKey by rememberSaveable { mutableStateOf(filterKey) }
    LaunchedEffect(filterKey) {
        if (lastFilterKey != filterKey) {
            lastFilterKey = filterKey
            gridState.scrollToItem(0)
        }
    }

    val genrePillLabel = when (state.selectedGenres.size) {
        0 -> "Genre"
        1 -> state.selectedGenres.first()
        else -> "${state.selectedGenres.first()} +${state.selectedGenres.size - 1}"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SumanMovies",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(CardDark)
                            .border(BorderStroke(1.dp, BorderDark), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "GoojaM",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = "Movies & Series • Wootly Direct MP4",
                    color = TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { viewModel.refresh() }) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = TextPrimary)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CardDark)
                .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (state.searchQuery.isBlank()) {
                    Text("Filter loaded GoojaM titles...", color = TextMuted, fontSize = 13.5.sp)
                }
                BasicTextField(
                    value = state.searchQuery,
                    onValueChange = viewModel::onSearchQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(color = TextPrimary, fontSize = 13.5.sp),
                    cursorBrush = SolidColor(accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (state.searchQuery.isNotBlank()) {
                Icon(
                    Icons.Default.Close,
                    contentDescription = "Clear search",
                    tint = TextMuted,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { viewModel.onSearchQueryChange("") }
                )
            }
        }

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 6.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(GoojaMContentType.entries, key = { it.name }) { type ->
                val isSelected = state.selectedType == type
                FilterPill(
                    label = type.label,
                    isSelected = isSelected,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = { viewModel.selectType(type) }
                )
            }

            item(key = "filter_popular") {
                FilterPill(
                    label = "Popular",
                    isSelected = state.popularOnly,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = { viewModel.togglePopular() }
                )
            }

            item(key = "dropdown_genre") {
                GoojaMDropdownPill(
                    label = genrePillLabel,
                    isSelected = state.selectedGenres.isNotEmpty(),
                    accent = accent,
                    onAccent = onAccent,
                    onClick = { showGenreSheet = true },
                    onClear = { viewModel.clearGenres() }
                )
            }

            item(key = "dropdown_year") {
                GoojaMDropdownPill(
                    label = state.selectedYear ?: "Year",
                    isSelected = state.selectedYear != null,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = { showYearSheet = true },
                    onClear = { viewModel.selectYear(null) }
                )
            }
        }

        if (state.hasActiveFilters) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.selectedType != GoojaMContentType.ALL) {
                    item(key = "chip_type") {
                        ActiveChip(state.selectedType.label, accent) {
                            viewModel.selectType(GoojaMContentType.ALL)
                        }
                    }
                }
                if (state.popularOnly) {
                    item(key = "chip_popular") {
                        ActiveChip("Popular", accent) { viewModel.togglePopular() }
                    }
                }
                items(state.selectedGenres.sorted(), key = { "chip_g_$it" }) { genre ->
                    ActiveChip(genre, accent) { viewModel.toggleGenre(genre) }
                }
                state.selectedYear?.let { yr ->
                    item(key = "chip_year") {
                        ActiveChip(yr, accent) { viewModel.selectYear(null) }
                    }
                }
                item(key = "chip_clear_all") {
                    Text(
                        text = "Clear all",
                        color = accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.clearAllFilters() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        val displayed = state.filteredItems
        when {
            state.isLoading && displayed.isEmpty() -> {
                ProviderPosterSkeletonGrid(
                    columns = 3,
                    itemCount = 12,
                    aspectRatio = 0.68f,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            state.error != null && displayed.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.error ?: "Failed to load content",
                            color = TextSecondary,
                            fontSize = 13.5.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { viewModel.refresh() },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }

            displayed.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "No matching titles found. Try adjusting filters.",
                            color = TextSecondary,
                            fontSize = 13.5.sp
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                if (state.hasActiveFilters) viewModel.clearAllFilters() else viewModel.refresh()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                        ) {
                            Text(if (state.hasActiveFilters) "Reset Filters" else "Retry")
                        }
                    }
                }
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!state.hasActiveFilters && state.searchQuery.isBlank()) {
                        item(span = { GridItemSpan(3) }) {
                            ProviderContinueWatchingSection(
                                providerKey = "GOOJAM",
                                mediaIdPrefix = "goojam",
                                onResume = { entity ->
                                    val resumeItem = entity.toResumeMediaItem()
                                    if (resumeItem.mediaType == MediaType.SERIES) {
                                        onPlayEpisode(
                                            resumeItem,
                                            entity.seasonNumber.coerceAtLeast(1),
                                            entity.episodeNumber.coerceAtLeast(1)
                                        )
                                    } else {
                                        onPlayMovie(resumeItem)
                                    }
                                }
                            )
                        }
                    }
                    items(displayed, key = { it.id }) { item ->
                        GoojaMMediaCard(
                            item = item,
                            accent = accent,
                            onClick = {
                                if (item.mediaType == MediaType.SERIES) {
                                    viewModel.openSeries(item)
                                } else {
                                    onPlayMovie(item)
                                }
                            }
                        )
                    }
                    if (state.isLoadingMore) {
                        item(span = { GridItemSpan(3) }) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp))
                            }
                        }
                    }
                    item(span = { GridItemSpan(3) }) {
                        BrandFooterWatermark(modifier = Modifier.padding(top = 8.dp, bottom = 18.dp))
                    }
                }
            }
        }
    }

    if (showGenreSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showGenreSheet = false },
            sheetState = sheetState,
            containerColor = CardDark
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Select Genres",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pick one or multiple genres together",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                    }
                    if (state.selectedGenres.isNotEmpty()) {
                        Text(
                            text = "Clear",
                            color = accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { viewModel.clearGenres() }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(GoojaMMobileClient.GENRES, key = { it.value }) { option ->
                        val isSelected = option.value in state.selectedGenres
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) accent else BgDark)
                                .border(
                                    BorderStroke(1.dp, if (isSelected) accent else BorderDark),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { viewModel.toggleGenre(option.value) }
                                .padding(horizontal = 8.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = onAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(
                                    text = option.label,
                                    color = if (isSelected) onAccent else TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = { showGenreSheet = false },
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (state.selectedGenres.isEmpty()) "Done" else "Apply (${state.selectedGenres.size})",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showYearSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showYearSheet = false },
            sheetState = sheetState,
            containerColor = CardDark
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Select Year",
                            color = TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Filter titles by release year",
                            color = TextMuted,
                            fontSize = 12.sp
                        )
                    }
                    if (state.selectedYear != null) {
                        Text(
                            text = "All Years",
                            color = accent,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    viewModel.selectYear(null)
                                    showYearSheet = false
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(GoojaMMobileClient.YEARS, key = { it.value }) { option ->
                        val isSelected = state.selectedYear == option.value
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) accent else BgDark)
                                .border(
                                    BorderStroke(1.dp, if (isSelected) accent else BorderDark),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    viewModel.selectYear(option.value)
                                    showYearSheet = false
                                }
                                .padding(horizontal = 10.dp, vertical = 11.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.label,
                                color = if (isSelected) onAccent else TextPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }

    if (state.seriesSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.closeSeriesSheet() },
            sheetState = sheetState,
            containerColor = CardDark
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 18.dp)
            ) {
                Text(
                    text = state.seriesSheetDetails?.title ?: state.seriesSheetTitle,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(10.dp))
                val details = state.seriesSheetDetails
                if (details != null && details.seasons.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(details.seasons, key = { it }) { s ->
                            FilterPill(
                                label = "Season $s",
                                isSelected = details.currentSeason == s,
                                accent = accent,
                                onAccent = onAccent,
                                onClick = { viewModel.switchSeriesSeason(s) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                when {
                    state.seriesSheetLoading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = accent)
                        }
                    }

                    state.seriesSheetError != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(state.seriesSheetError ?: "Error loading episodes", color = TextSecondary)
                        }
                    }

                    details != null && details.episodes.isNotEmpty() -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 380.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(details.episodes, key = { it.code }) { ep ->
                                GoojaMEpisodeRow(
                                    episode = ep,
                                    accent = accent,
                                    onClick = {
                                        viewModel.closeSeriesSheet()
                                        val mediaItem = MediaItem(
                                            id = "goojam:${details.seriesCode}",
                                            title = details.title,
                                            mediaType = MediaType.SERIES,
                                            provider = "goojam"
                                        )
                                        onPlayEpisode(mediaItem, ep.season, ep.number)
                                    }
                                )
                            }
                        }
                    }

                    else -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No episodes available for this season", color = TextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    isSelected: Boolean,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) accent else CardDark)
            .border(
                BorderStroke(1.dp, if (isSelected) accent else CardElevated),
                RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) onAccent else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun GoojaMDropdownPill(
    label: String,
    isSelected: Boolean,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit,
    onClear: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) accent else CardDark)
            .border(
                BorderStroke(1.dp, if (isSelected) accent else CardElevated),
                RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(start = 13.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (isSelected) onAccent else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
        Spacer(Modifier.width(3.dp))
        if (isSelected) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Clear",
                tint = onAccent,
                modifier = Modifier
                    .size(15.dp)
                    .clickable(onClick = onClear)
            )
        } else {
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun ActiveChip(
    label: String,
    accent: Color,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.14f))
            .border(BorderStroke(1.dp, accent.copy(alpha = 0.45f)), RoundedCornerShape(14.dp))
            .clickable(onClick = onRemove)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = accent,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
        Spacer(Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Remove $label",
            tint = accent,
            modifier = Modifier.size(12.dp)
        )
    }
}

@Composable
private fun GoojaMMediaCard(
    item: MediaItem,
    accent: Color,
    onClick: () -> Unit
) {
    val isSeries = item.mediaType == MediaType.SERIES
    val typeLabel = if (isSeries) "Series" else "Movie"
    val metaText = if (!item.year.isNullOrBlank()) "${item.year} • $typeLabel" else typeLabel
    val topRightBadge = when {
        item.rating != null && item.rating > 0f -> "★ %.1f".format(item.rating)
        !item.overview.isNullOrBlank() -> item.overview
        else -> null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(10.dp))
                .background(CardDark)
                .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
        ) {
            AsyncImage(
                model = item.posterUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.58f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isSeries) Icons.Default.Tv else Icons.Default.Movie,
                    contentDescription = typeLabel,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
            if (!topRightBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .border(
                            BorderStroke(0.5.dp, Color.White.copy(alpha = 0.18f)),
                            RoundedCornerShape(6.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = topRightBadge,
                        color = if (topRightBadge.startsWith("★")) Color(0xFFFACC15) else Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.title,
            color = TextPrimary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = metaText,
            color = TextMuted,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GoojaMEpisodeRow(
    episode: GoojaMEpisode,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(BgDark)
            .border(BorderStroke(1.dp, BorderDark), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "%02d".format(episode.number),
                color = accent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = episode.title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (episode.airDate.isNotBlank()) {
                Text(
                    text = episode.airDate,
                    color = TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = "Play Episode",
                tint = accent.contrastInk,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
