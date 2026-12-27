package com.sumanonline.sumanmovies.ui.screens.hentaimama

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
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
import com.sumanonline.sumanmovies.data.remote.hentaimama.HentaiMamaTab
import com.sumanonline.sumanmovies.data.remote.hentaimama.HentaiMamaTaxonomy
import com.sumanonline.sumanmovies.ui.components.BrandFooterWatermark
import com.sumanonline.sumanmovies.ui.components.ProviderPosterSkeletonGrid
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
fun HentaiMamaScreen(
    viewModel: HentaiMamaViewModel,
    onBack: () -> Unit,
    onSeriesClick: (MediaItem) -> Unit,
    onPlayEpisode: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val accent = LocalAppAccent.current.adaptive
    val onAccent = accent.contrastInk
    val gridState = rememberLazyGridState()
    var showGenresSheet by rememberSaveable { mutableStateOf(false) }
    var showStudiosSheet by rememberSaveable { mutableStateOf(false) }

    val shouldLoadMore by remember {
        derivedStateOf {
            val layout = gridState.layoutInfo
            val total = layout.totalItemsCount
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 9
        }
    }

    LaunchedEffect(shouldLoadMore, state.isShowingHome, state.isLoading, state.isLoadingMore, state.hasMore) {
        if (shouldLoadMore && !state.isShowingHome && !state.isLoading && !state.isLoadingMore && state.hasMore) {
            viewModel.loadMore()
        }
    }

    val handleItemClick: (MediaItem) -> Unit = { item ->
        if (item.id.contains("/episodes/", ignoreCase = true) || item.mediaType == MediaType.MOVIE) {
            onPlayEpisode(item)
        } else {
            onSeriesClick(item)
        }
    }

    val genreLabel = when (state.selectedGenres.size) {
        0 -> "Genres"
        1 -> state.selectedGenres.first()
        else -> "${state.selectedGenres.first()} +${state.selectedGenres.size - 1}"
    }
    val studioLabel = when (state.selectedStudios.size) {
        0 -> "Studios"
        1 -> state.selectedStudios.first()
        else -> "${state.selectedStudios.first()} +${state.selectedStudios.size - 1}"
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
                            text = "HentaiMama",
                            color = TextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFFE11D48))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("18+", color = Color.White, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = "1080p Direct MP4 • Series & Episodes",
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
                    Text("Search HentaiMama...", color = TextMuted, fontSize = 13.5.sp)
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
            items(HentaiMamaTab.entries, key = { it.name }) { tab ->
                val isSelected = !state.hasActiveFilters && state.selectedTab == tab
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) accent else CardDark)
                        .border(
                            BorderStroke(1.dp, if (isSelected) accent else CardElevated),
                            RoundedCornerShape(20.dp)
                        )
                        .clickable { viewModel.selectTab(tab) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = tab.label,
                        color = if (isSelected) onAccent else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }

            item(key = "dropdown_genres") {
                HentaiMamaDropdownPill(
                    label = genreLabel,
                    isSelected = state.selectedGenres.isNotEmpty(),
                    accent = accent,
                    onAccent = onAccent,
                    onClick = {
                        viewModel.ensureTaxonomiesLoaded()
                        showGenresSheet = true
                    },
                    onClear = { viewModel.clearGenres() }
                )
            }

            item(key = "dropdown_studios") {
                HentaiMamaDropdownPill(
                    label = studioLabel,
                    isSelected = state.selectedStudios.isNotEmpty(),
                    accent = accent,
                    onAccent = onAccent,
                    onClick = {
                        viewModel.ensureTaxonomiesLoaded()
                        showStudiosSheet = true
                    },
                    onClear = { viewModel.clearStudios() }
                )
            }
        }

        if (state.isShowingHome) {
            val feed = state.homeFeed
            when {
                state.isLoadingHome && feed == null -> {
                    ProviderPosterSkeletonGrid(
                        columns = 3,
                        itemCount = 12,
                        aspectRatio = 0.68f,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                feed == null -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(state.error ?: "Failed to load HentaiMama", color = TextSecondary, fontSize = 13.5.sp)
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
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (feed.latest.isNotEmpty()) {
                            item(span = { GridItemSpan(3) }, key = "sec_latest") {
                                HentaiMamaHorizontalSection(
                                    title = "Latest",
                                    items = feed.latest,
                                    accent = accent,
                                    isLandscape = true,
                                    onSeeAll = { viewModel.selectTab(HentaiMamaTab.RECENT) },
                                    onItemClick = handleItemClick
                                )
                            }
                        }
                        if (feed.monthly.isNotEmpty()) {
                            item(span = { GridItemSpan(3) }, key = "sec_monthly") {
                                HentaiMamaHorizontalSection(
                                    title = "Monthly",
                                    items = feed.monthly,
                                    accent = accent,
                                    onSeeAll = { viewModel.selectTab(HentaiMamaTab.TRENDING) },
                                    onItemClick = handleItemClick
                                )
                            }
                        }
                        if (feed.threeD.isNotEmpty()) {
                            item(span = { GridItemSpan(3) }, key = "sec_3d") {
                                HentaiMamaHorizontalSection(
                                    title = "3D",
                                    items = feed.threeD,
                                    accent = accent,
                                    onSeeAll = { viewModel.selectTab(HentaiMamaTab.THREE_D) },
                                    onItemClick = handleItemClick
                                )
                            }
                        }
                        if (feed.uncensored.isNotEmpty()) {
                            item(span = { GridItemSpan(3) }, key = "sec_uncensored") {
                                HentaiMamaHorizontalSection(
                                    title = "Uncensored",
                                    items = feed.uncensored,
                                    accent = accent,
                                    onSeeAll = { viewModel.selectTab(HentaiMamaTab.UNCENSORED) },
                                    onItemClick = handleItemClick
                                )
                            }
                        }
                        if (feed.recentlyAdded.isNotEmpty()) {
                            item(span = { GridItemSpan(3) }, key = "sec_recent_hdr") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "Recently Added",
                                        color = TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "See all",
                                        color = accent,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable { viewModel.selectTab(HentaiMamaTab.SERIES) }
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            items(feed.recentlyAdded, key = { "home_ra_${it.id}" }) { item ->
                                HentaiMamaPosterCard(item = item, onClick = { handleItemClick(item) })
                            }
                        }
                        item(span = { GridItemSpan(3) }) {
                            BrandFooterWatermark(modifier = Modifier.padding(top = 8.dp, bottom = 18.dp))
                        }
                    }
                }
            }
        } else {
            val isEpisodeGrid = !state.hasActiveFilters && state.selectedTab == HentaiMamaTab.RECENT
            val gridColumns = if (isEpisodeGrid) 2 else 3
            val gridAspect = if (isEpisodeGrid) 16f / 9f else 0.68f
            when {
                state.isLoading && state.items.isEmpty() -> {
                    ProviderPosterSkeletonGrid(
                        columns = gridColumns,
                        itemCount = if (isEpisodeGrid) 10 else 12,
                        aspectRatio = gridAspect,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                state.items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = state.error ?: "No titles found. Try adjusting filters.",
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
                        columns = GridCells.Fixed(gridColumns),
                        state = gridState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(state.items, key = { it.id }) { item ->
                            val itemLandscape = isEpisodeGrid || item.id.contains("/episodes/", ignoreCase = true)
                            HentaiMamaPosterCard(
                                item = item,
                                isLandscape = itemLandscape,
                                onClick = { handleItemClick(item) }
                            )
                        }
                        if (state.isLoadingMore) {
                            item(span = { GridItemSpan(gridColumns) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = accent, modifier = Modifier.size(26.dp))
                                }
                            }
                        }
                        item(span = { GridItemSpan(gridColumns) }) {
                            BrandFooterWatermark(modifier = Modifier.padding(top = 8.dp, bottom = 18.dp))
                        }
                    }
                }
            }
        }
    }

    if (showGenresSheet) {
        HentaiMamaMultiSelectSheet(
            title = "Genres",
            items = state.genres,
            selectedValues = state.selectedGenres,
            isLoading = state.isLoadingTaxonomies,
            accent = accent,
            onAccent = onAccent,
            onToggle = { viewModel.toggleGenre(it) },
            onClear = { viewModel.clearGenres() },
            onDismiss = { showGenresSheet = false }
        )
    }

    if (showStudiosSheet) {
        HentaiMamaMultiSelectSheet(
            title = "Studios",
            items = state.studios,
            selectedValues = state.selectedStudios,
            isLoading = state.isLoadingTaxonomies,
            accent = accent,
            onAccent = onAccent,
            onToggle = { viewModel.toggleStudio(it) },
            onClear = { viewModel.clearStudios() },
            onDismiss = { showStudiosSheet = false }
        )
    }
}

@Composable
private fun HentaiMamaHorizontalSection(
    title: String,
    items: List<MediaItem>,
    accent: Color,
    isLandscape: Boolean = false,
    onSeeAll: () -> Unit,
    onItemClick: (MediaItem) -> Unit
) {
    val cardWidth = if (isLandscape) 178.dp else 114.dp
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(
                text = "See all",
                color = accent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onSeeAll)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(items, key = { "${title}_${it.id}" }) { item ->
                HentaiMamaPosterCard(
                    item = item,
                    isLandscape = isLandscape,
                    onClick = { onItemClick(item) },
                    modifier = Modifier.width(cardWidth)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun HentaiMamaPosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLandscape: Boolean = false
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (isLandscape) 16f / 9f else 0.68f)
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
            item.rating?.takeIf { it > 0f }?.let { r ->
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "★ %.1f".format(r),
                        color = Color(0xFFFACC15),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = item.title,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val meta = buildList {
            item.year?.takeIf { it.isNotBlank() }?.let { add(it) }
            add(if (item.mediaType == MediaType.SERIES) "Series" else "Episode")
        }.joinToString(" • ")
        Text(
            text = meta,
            color = TextMuted,
            fontSize = 10.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HentaiMamaDropdownPill(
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
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HentaiMamaMultiSelectSheet(
    title: String,
    items: List<HentaiMamaTaxonomy>,
    selectedValues: Set<String>,
    isLoading: Boolean,
    accent: Color,
    onAccent: Color,
    onToggle: (String) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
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
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (selectedValues.isNotEmpty()) {
                    Text(
                        text = "Clear",
                        color = accent,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onClear)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            if (isLoading && items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = accent)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.value }) { option ->
                        val isSelected = option.value in selectedValues
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) accent else BgDark)
                                .border(
                                    BorderStroke(1.dp, if (isSelected) accent else BorderDark),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onToggle(option.value) }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = onAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                }
                                Text(
                                    text = option.label,
                                    color = if (isSelected) onAccent else TextPrimary,
                                    fontSize = 11.5.sp,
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
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (selectedValues.isEmpty()) "Done" else "Apply (${selectedValues.size})",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
