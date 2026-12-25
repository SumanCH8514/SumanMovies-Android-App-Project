package com.sumanonline.sumanmovies.ui.screens.xanime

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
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
import com.sumanonline.sumanmovies.data.remote.xanime.XanimeFilterChip
import com.sumanonline.sumanmovies.data.remote.xanime.XanimeMobileClient
import com.sumanonline.sumanmovies.ui.components.BrandFooterWatermark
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
fun XanimeScreen(
    viewModel: XanimeViewModel,
    onBack: () -> Unit,
    onPlayMedia: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val explicitAllowed by viewModel.explicitContentAllowed.collectAsState()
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

    val filterKey = "${state.selectedSort}:${state.selectedStatus}:${state.selectedGenre}:${state.selectedYear}:${state.includeNsfw}:${state.searchQuery}"
    var lastFilterKey by rememberSaveable { mutableStateOf(filterKey) }
    LaunchedEffect(filterKey) {
        if (lastFilterKey != filterKey) {
            lastFilterKey = filterKey
            gridState.scrollToItem(0)
        }
    }

    val genresList = remember(explicitAllowed) {
        val base = XanimeMobileClient.GENRES.filter { it.value != "all" }
        if (explicitAllowed) base + XanimeMobileClient.ADULT_GENRES else base
    }
    val yearsList = remember {
        XanimeMobileClient.YEARS.filter { it.value != "all" }
    }

    val selectedGenreLabel = remember(state.selectedGenre, genresList) {
        if (state.selectedGenre == "all") null
        else genresList.firstOrNull { it.value == state.selectedGenre }?.label ?: state.selectedGenre
    }
    val selectedYearLabel = remember(state.selectedYear) {
        if (state.selectedYear == "all") null else state.selectedYear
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
                        text = "SumanAnime",
                        color = TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .border(BorderStroke(1.dp, accent.copy(alpha = 0.5f)), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "Xanime",
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Text(
                    text = "Anime Series & Movies • Direct 1080p HLS",
                    color = TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (explicitAllowed) {
                val nsfwActive = state.includeNsfw
                Box(
                    modifier = Modifier
                        .padding(end = 2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (nsfwActive) Color(0xFFE11D48) else CardDark)
                        .border(
                            BorderStroke(1.dp, if (nsfwActive) Color(0xFFE11D48) else BorderDark),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { viewModel.toggleNsfw() }
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "18+",
                        color = if (nsfwActive) Color.White else TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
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
                    Text("Search anime on Xanime...", color = TextMuted, fontSize = 13.5.sp)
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
            items(XanimeMobileClient.SORTS, key = { "sort_${it.value}" }) { chip ->
                val isSelected = state.selectedSort == chip.value
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) accent else CardDark)
                        .border(
                            BorderStroke(1.dp, if (isSelected) accent else CardElevated),
                            RoundedCornerShape(20.dp)
                        )
                        .clickable { viewModel.selectSort(chip.value) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = chip.label,
                        color = if (isSelected) onAccent else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }

            item(key = "dropdown_genre") {
                DropdownFilterPill(
                    label = selectedGenreLabel ?: "Genre",
                    isSelected = selectedGenreLabel != null,
                    accent = accent,
                    onAccent = onAccent,
                    contentDescription = "Select Genre",
                    onClick = { showGenreSheet = true },
                    onClear = { viewModel.selectGenre("all") }
                )
            }

            item(key = "dropdown_year") {
                DropdownFilterPill(
                    label = selectedYearLabel ?: "Year",
                    isSelected = selectedYearLabel != null,
                    accent = accent,
                    onAccent = onAccent,
                    contentDescription = "Select Year",
                    onClick = { showYearSheet = true },
                    onClear = { viewModel.selectYear("all") }
                )
            }

            items(XanimeMobileClient.STATUSES.filter { it.value != "all" }, key = { "st_${it.value}" }) { chip ->
                val isSelected = state.selectedStatus == chip.value
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) accent else CardDark)
                        .border(
                            BorderStroke(1.dp, if (isSelected) accent else CardElevated),
                            RoundedCornerShape(20.dp)
                        )
                        .clickable { viewModel.selectStatus(if (isSelected) "all" else chip.value) }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = chip.label,
                        color = if (isSelected) onAccent else TextSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading && state.items.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent)
                    }
                }
                state.items.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = state.error ?: "No anime found",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = { viewModel.refresh() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accent,
                                contentColor = onAccent
                            )
                        ) {
                            Text("Retry", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                else -> {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(state.items, key = { it.id }) { item ->
                            XanimeMediaCard(
                                item = item,
                                accent = accent,
                                onClick = { onPlayMedia(item) }
                            )
                        }
                        if (state.isLoadingMore) {
                            item(span = { GridItemSpan(3) }, key = "xanime_loading_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = accent,
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                        }
                        item(span = { GridItemSpan(3) }, key = "xanime_footer") {
                            BrandFooterWatermark()
                        }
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
            containerColor = CardDark,
            contentColor = TextPrimary
        ) {
            SelectionFilterSheetContent(
                title = "Browse by Genre",
                subtitle = "Select a genre to filter Xanime catalog",
                options = genresList,
                selectedValue = state.selectedGenre,
                columns = 2,
                clearLabel = "Clear Genre Filter",
                accent = accent,
                onAccent = onAccent,
                onSelect = { value ->
                    showGenreSheet = false
                    viewModel.selectGenre(value)
                },
                onClear = {
                    showGenreSheet = false
                    viewModel.selectGenre("all")
                }
            )
        }
    }

    if (showYearSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showYearSheet = false },
            sheetState = sheetState,
            containerColor = CardDark,
            contentColor = TextPrimary
        ) {
            SelectionFilterSheetContent(
                title = "Filter by Year",
                subtitle = "Select a release year to filter Xanime catalog",
                options = yearsList,
                selectedValue = state.selectedYear,
                columns = 4,
                clearLabel = "Clear Year Filter",
                accent = accent,
                onAccent = onAccent,
                onSelect = { value ->
                    showYearSheet = false
                    viewModel.selectYear(value)
                },
                onClear = {
                    showYearSheet = false
                    viewModel.selectYear("all")
                }
            )
        }
    }
}

@Composable
private fun DropdownFilterPill(
    label: String,
    isSelected: Boolean,
    accent: Color,
    onAccent: Color,
    contentDescription: String,
    onClick: () -> Unit,
    onClear: () -> Unit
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = label,
                color = if (isSelected) onAccent else TextSecondary,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(onAccent.copy(alpha = 0.22f))
                        .clickable(onClick = onClear),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear $contentDescription",
                        tint = onAccent,
                        modifier = Modifier.size(10.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = contentDescription,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SelectionFilterSheetContent(
    title: String,
    subtitle: String,
    options: List<XanimeFilterChip>,
    selectedValue: String,
    columns: Int,
    clearLabel: String,
    accent: Color,
    onAccent: Color,
    onSelect: (String) -> Unit,
    onClear: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp)
            .padding(bottom = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    color = TextMuted,
                    fontSize = 12.sp
                )
            }
            if (selectedValue != "all") {
                Text(
                    text = clearLabel,
                    color = accent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClear)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(options, key = { it.value }) { option ->
                val isSelected = selectedValue == option.value
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSelected) accent else BgDark)
                        .border(
                            BorderStroke(1.dp, if (isSelected) accent else BorderDark),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelect(option.value) }
                        .padding(horizontal = 10.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.label,
                        color = if (isSelected) onAccent else TextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun XanimeMediaCard(
    item: MediaItem,
    accent: Color,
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
                    .fillMaxWidth()
                    .height(44.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Play",
                    tint = accent.contrastInk,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(5.dp))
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
