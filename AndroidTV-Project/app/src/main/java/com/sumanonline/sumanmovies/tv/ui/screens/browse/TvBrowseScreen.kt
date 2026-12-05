package com.sumanonline.sumanmovies.tv.ui.screens.browse

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import com.sumanonline.sumanmovies.tv.ui.tv.tvScrollToTopOnFocus
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.tv.data.models.MediaItem
import com.sumanonline.sumanmovies.tv.ui.components.TvActionButton
import com.sumanonline.sumanmovies.tv.ui.components.TvPosterCard
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvAccent
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.ProvideTvBringIntoViewSpec
import com.sumanonline.sumanmovies.tv.ui.tv.TvBgDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvBorderSubtle
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceElevated
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextMuted
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextSecondary
import com.sumanonline.sumanmovies.tv.ui.tv.tvFocusableSurface
import kotlinx.coroutines.delay

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvBrowseScreen(
    viewModel: TvBrowseViewModel,
    railFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val tokens = LocalTvLayoutTokens.current
    val accent = LocalTvAccent.current.color
    val gridState = rememberLazyGridState()
    val searchInputFocus = remember { FocusRequester() }
    val genreModalFocus = remember { FocusRequester() }
    val gridFocusRequester = remember { FocusRequester() }
    val headerFocusRequester = remember { FocusRequester() }
    var headerHasFocus by remember { mutableStateOf(false) }
    var showHeader by remember { mutableStateOf(true) }

    val shouldLoadMore by remember {
        derivedStateOf {
            val total = gridState.layoutInfo.totalItemsCount
            val last = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && last >= total - tokens.gridColumnsPortrait * 2
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && state.hasMore && !state.isLoading) {
            viewModel.loadNextPage()
        }
    }

    LaunchedEffect(gridState.isScrollInProgress, state.isSearchOpen, state.isGenreModalOpen, headerHasFocus) {
        if (state.isSearchOpen || state.isGenreModalOpen || headerHasFocus) {
            showHeader = true
        } else if (gridState.isScrollInProgress) {
            showHeader = false
        } else {
            delay(200L)
            showHeader = true
        }
    }

    LaunchedEffect(state.isSearchOpen) {
        if (state.isSearchOpen) {
            delay(60L)
            runCatching { searchInputFocus.requestFocus() }
        }
    }

    LaunchedEffect(state.isGenreModalOpen) {
        if (state.isGenreModalOpen) {
            delay(60L)
            runCatching { genreModalFocus.requestFocus() }
        }
    }

    LaunchedEffect(Unit) {
        runCatching { contentFocusRequester.requestFocus() }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TvBgDark)
            .focusRequester(contentFocusRequester)
            .focusGroup()
    ) {
        when {
            state.isLoading && state.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = accent, modifier = Modifier.size(40.dp))
                }
            }

            state.errorMessage != null && state.items.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = state.errorMessage ?: "Unavailable",
                            color = TvTextSecondary,
                            fontSize = 15.sp
                        )
                        TvActionButton(
                            label = "Retry",
                            icon = Icons.Default.Refresh,
                            isPrimary = true,
                            onClick = { viewModel.refresh() }
                        )
                    }
                }
            }

            else -> {
                ProvideTvBringIntoViewSpec {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .focusRequester(gridFocusRequester)
                            .focusGroup()
                    ) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(tokens.gridColumnsPortrait),
                            state = gridState,
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = tokens.overscanHorizontal,
                                end = tokens.overscanHorizontal,
                                bottom = tokens.overscanVertical + 28.dp
                            ),
                            horizontalArrangement = Arrangement.spacedBy(tokens.itemSpacing),
                            verticalArrangement = Arrangement.spacedBy(22.dp)
                        ) {
                            item(span = { GridItemSpan(tokens.gridColumnsPortrait) }) {
                                Spacer(
                                    modifier = Modifier.height(
                                        if (state.isSearchOpen) 168.dp else 118.dp
                                    )
                                )
                            }

                            itemsIndexed(
                                items = state.items,
                                key = { idx, item -> "${item.id}_$idx" }
                            ) { index, item ->
                                val isLeftEdge = index % tokens.gridColumnsPortrait == 0
                                val isTopRow = index < tokens.gridColumnsPortrait
                                TvPosterCard(
                                    item = item,
                                    onClick = { onMediaClick(item) },
                                    modifier = Modifier
                                        .then(
                                            if (isTopRow) {
                                                Modifier.tvScrollToTopOnFocus(gridState)
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .focusProperties {
                                            if (isLeftEdge) left = railFocusRequester
                                            if (isTopRow && showHeader) up = headerFocusRequester
                                        }
                                )
                            }

                            if (state.isLoading && state.items.isNotEmpty()) {
                                item(span = { GridItemSpan(tokens.gridColumnsPortrait) }) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(color = accent, modifier = Modifier.size(28.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showHeader,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                TvBgDark.copy(alpha = 0.96f),
                                TvBgDark.copy(alpha = 0.88f),
                                Color.Transparent
                            )
                        )
                    )
                    .focusRequester(headerFocusRequester)
                    .focusGroup()
                    .onFocusChanged { headerHasFocus = it.hasFocus }
                    .padding(
                        start = tokens.overscanHorizontal,
                        end = tokens.overscanHorizontal,
                        top = tokens.overscanVertical,
                        bottom = 14.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.title,
                        color = TvTextPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "${state.items.size} titles",
                            color = TvTextMuted,
                            fontSize = 13.sp
                        )
                        TvActionButton(
                            label = if (state.isSearchOpen) "Close Search" else "Search",
                            icon = if (state.isSearchOpen) Icons.Default.Close else Icons.Default.Search,
                            isPrimary = state.searchQuery.isNotBlank(),
                            onClick = { viewModel.toggleSearchOpen() },
                            modifier = Modifier.focusProperties {
                                if (!state.isSearchOpen) {
                                    down = if (state.items.isNotEmpty()) gridFocusRequester else FocusRequester.Cancel
                                }
                            }
                        )
                    }
                }

                if (state.isSearchOpen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TvSurfaceDark)
                            .border(BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)), RoundedCornerShape(12.dp))
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        BasicTextField(
                            value = state.searchQuery,
                            onValueChange = { viewModel.onSearchQueryChange(it) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
                            singleLine = true,
                            textStyle = TextStyle(color = TvTextPrimary, fontSize = 15.sp),
                            cursorBrush = SolidColor(accent),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchInputFocus)
                                .focusProperties { left = railFocusRequester },
                            decorationBox = { inner ->
                                if (state.searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search inside ${state.title}...",
                                        color = TvTextMuted,
                                        fontSize = 14.sp
                                    )
                                }
                                inner()
                            }
                        )
                        if (state.searchQuery.isNotEmpty()) {
                            TvActionButton(
                                label = "Clear",
                                icon = Icons.Default.Close,
                                onClick = { viewModel.clearSearch() }
                            )
                        }
                    }
                }

                ProvideTvBringIntoViewSpec {
                    val downTarget = if (state.items.isNotEmpty()) gridFocusRequester else FocusRequester.Cancel
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(state.filters, key = { _, f -> f.key }) { index, filter ->
                            val selected = filter.key == state.selectedFilterKey &&
                                state.selectedGenre == null &&
                                state.searchQuery.isBlank()
                            TvActionButton(
                                label = filter.label,
                                icon = Icons.Default.FilterList,
                                isPrimary = selected,
                                onClick = { viewModel.selectFilter(filter.key) },
                                modifier = Modifier.focusProperties {
                                    if (index == 0) left = railFocusRequester
                                    down = downTarget
                                }
                            )
                        }

                        if (state.supportsDubToggle) {
                            item(key = "dub_toggle") {
                                TvActionButton(
                                    label = if (state.isDubOnly) "Dub: ON" else "Dub",
                                    icon = Icons.Default.GraphicEq,
                                    isPrimary = state.isDubOnly,
                                    onClick = { viewModel.toggleDubOnly() },
                                    modifier = Modifier.focusProperties { down = downTarget }
                                )
                            }
                        }

                        if (state.availableGenres.isNotEmpty()) {
                            item(key = "genre_picker") {
                                val selectedGenre = state.selectedGenre
                                TvActionButton(
                                    label = selectedGenre?.let { "Genre: ${it.name}" } ?: "Genres",
                                    icon = Icons.Default.Category,
                                    isPrimary = selectedGenre != null,
                                    onClick = { viewModel.openGenreModal() },
                                    modifier = Modifier.focusProperties { down = downTarget }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (state.isGenreModalOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.82f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .heightIn(max = 440.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(TvSurfaceDark)
                        .border(BorderStroke(1.5.dp, TvBorderSubtle), RoundedCornerShape(20.dp))
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${state.title} • Genres",
                            color = TvTextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (state.selectedGenre != null) {
                                TvActionButton(
                                    label = "Clear Genre",
                                    icon = Icons.Default.Refresh,
                                    onClick = { viewModel.clearGenre() }
                                )
                            }
                            TvActionButton(
                                label = "Close",
                                icon = Icons.Default.Close,
                                onClick = { viewModel.closeGenreModal() },
                                modifier = if (state.availableGenres.isEmpty()) Modifier.focusRequester(genreModalFocus) else Modifier
                            )
                        }
                    }

                    val genreGridState = rememberLazyGridState()
                    LazyVerticalGrid(
                        state = genreGridState,
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(
                            items = state.availableGenres,
                            key = { idx, g -> "${g.name}_${g.filterValue}_$idx" }
                        ) { index, genre ->
                            val isSelected = state.selectedGenre?.filterValue == genre.filterValue &&
                                state.selectedGenre?.name == genre.name
                            Row(
                                modifier = Modifier
                                    .then(if (index < 3) Modifier.tvScrollToTopOnFocus(genreGridState) else Modifier)
                                    .then(if (index == 0) Modifier.focusRequester(genreModalFocus) else Modifier)
                                    .tvFocusableSurface(
                                        onClick = { viewModel.selectGenre(genre) },
                                        shape = RoundedCornerShape(12.dp),
                                        focusedScale = 1.03f,
                                        focusedBorderColor = accent,
                                        unfocusedBackgroundColor = if (isSelected) accent.copy(alpha = 0.18f) else TvSurfaceElevated
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (genre.count > 0) "${genre.name} (${genre.count})" else genre.name,
                                    color = if (isSelected) accent else TvTextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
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
