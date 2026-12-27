package com.sumanonline.sumanmovies.ui.screens.kantotero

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.sumanonline.sumanmovies.data.remote.kantotero.KantoteroFilter
import com.sumanonline.sumanmovies.data.remote.kantotero.KantoteroTaxonomy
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
fun KantoteroScreen(
    viewModel: KantoteroViewModel,
    onBack: () -> Unit,
    onPlayVideo: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val accent = LocalAppAccent.current.adaptive
    val onAccent = accent.contrastInk
    val gridState = rememberLazyGridState()
    var showCategoriesSheet by rememberSaveable { mutableStateOf(false) }
    var showGenresSheet by rememberSaveable { mutableStateOf(false) }

    val shouldLoadMore by remember {
        derivedStateOf {
            val layout = gridState.layoutInfo
            val total = layout.totalItemsCount
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 6
        }
    }

    LaunchedEffect(shouldLoadMore, state.isLoading, state.isLoadingMore, state.hasMore) {
        if (shouldLoadMore && !state.isLoading && !state.isLoadingMore && state.hasMore) {
            viewModel.loadMore()
        }
    }

    val filterKey = "${state.selectedFilter}:${state.selectedCategory?.slug}:${state.selectedGenre?.slug}:${state.searchQuery}"
    var lastFilterKey by rememberSaveable { mutableStateOf(filterKey) }
    LaunchedEffect(filterKey) {
        if (lastFilterKey != filterKey) {
            lastFilterKey = filterKey
            gridState.scrollToItem(0)
        }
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
                            text = "Kantotero",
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
                        Text(
                            text = "18+",
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "Direct HLS • Instant playback",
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
                    Text("Search Kantotero videos...", color = TextMuted, fontSize = 13.5.sp)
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
            items(listOf(KantoteroFilter.LATEST, KantoteroFilter.HOT, KantoteroFilter.VIRAL), key = { it.name }) { filter ->
                val isSelected = state.selectedCategory == null && state.selectedGenre == null && state.selectedFilter == filter
                KantoteroPill(
                    label = filter.label,
                    isSelected = isSelected,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = { viewModel.selectFilter(filter) }
                )
            }

            item(key = "dropdown_categories") {
                KantoteroDropdownPill(
                    label = state.selectedCategory?.name ?: "Categories",
                    isSelected = state.selectedCategory != null,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = {
                        viewModel.ensureTaxonomiesLoaded()
                        showCategoriesSheet = true
                    },
                    onClear = { viewModel.selectCategory(null) }
                )
            }

            item(key = "dropdown_genre") {
                KantoteroDropdownPill(
                    label = state.selectedGenre?.name ?: "Genre",
                    isSelected = state.selectedGenre != null,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = {
                        viewModel.ensureTaxonomiesLoaded()
                        showGenresSheet = true
                    },
                    onClear = { viewModel.selectGenre(null) }
                )
            }

            items(listOf(KantoteroFilter.EX_GFS, KantoteroFilter.RAPBEH), key = { it.name }) { filter ->
                val isSelected = state.selectedCategory == null && state.selectedGenre == null && state.selectedFilter == filter
                KantoteroPill(
                    label = filter.label,
                    isSelected = isSelected,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = { viewModel.selectFilter(filter) }
                )
            }
        }

        when {
            state.isLoading && state.items.isEmpty() -> {
                ProviderPosterSkeletonGrid(
                    columns = 2,
                    itemCount = 10,
                    aspectRatio = 16f / 9f,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            state.error != null && state.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(state.error ?: "Failed to load videos", color = TextSecondary, fontSize = 13.5.sp)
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

            state.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No videos found. Try adjusting filters.", color = TextSecondary, fontSize = 13.5.sp)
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
                    columns = GridCells.Fixed(2),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(state.items, key = { it.id }) { item ->
                        KantoteroVideoCard(item = item, onClick = { onPlayVideo(item) })
                    }
                    if (state.isLoadingMore) {
                        item(span = { GridItemSpan(2) }) {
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
                    item(span = { GridItemSpan(2) }) {
                        BrandFooterWatermark(modifier = Modifier.padding(top = 8.dp, bottom = 18.dp))
                    }
                }
            }
        }
    }

    if (showCategoriesSheet) {
        KantoteroTaxonomySheet(
            title = "Categories",
            items = state.categories,
            selectedSlug = state.selectedCategory?.slug,
            isLoading = state.isLoadingTaxonomies,
            accent = accent,
            onAccent = onAccent,
            onSelect = {
                viewModel.selectCategory(it)
                showCategoriesSheet = false
            },
            onClear = {
                viewModel.selectCategory(null)
                showCategoriesSheet = false
            },
            onDismiss = { showCategoriesSheet = false }
        )
    }

    if (showGenresSheet) {
        KantoteroTaxonomySheet(
            title = "Genre",
            items = state.genres,
            selectedSlug = state.selectedGenre?.slug,
            isLoading = state.isLoadingTaxonomies,
            accent = accent,
            onAccent = onAccent,
            onSelect = {
                viewModel.selectGenre(it)
                showGenresSheet = false
            },
            onClear = {
                viewModel.selectGenre(null)
                showGenresSheet = false
            },
            onDismiss = { showGenresSheet = false }
        )
    }
}

@Composable
private fun KantoteroPill(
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
private fun KantoteroDropdownPill(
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

@Composable
private fun KantoteroVideoCard(
    item: MediaItem,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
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
            item.overview?.takeIf { it.isNotBlank() }?.let { duration ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = duration,
                        color = Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KantoteroTaxonomySheet(
    title: String,
    items: List<KantoteroTaxonomy>,
    selectedSlug: String?,
    isLoading: Boolean,
    accent: Color,
    onAccent: Color,
    onSelect: (KantoteroTaxonomy) -> Unit,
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
                if (selectedSlug != null) {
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
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(items, key = { it.slug }) { entry ->
                        val isSelected = entry.slug == selectedSlug
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) accent else BgDark)
                                .border(
                                    BorderStroke(1.dp, if (isSelected) accent else BorderDark),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onSelect(entry) }
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            Text(
                                text = entry.name,
                                color = if (isSelected) onAccent else TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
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
