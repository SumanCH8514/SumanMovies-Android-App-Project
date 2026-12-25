package com.sumanonline.sumanmovies.ui.screens.play4u

import com.sumanonline.sumanmovies.ui.theme.contrastInk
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import com.sumanonline.sumanmovies.ui.components.ProviderContinueWatchingSection
import com.sumanonline.sumanmovies.ui.components.ProviderPaginationSkeletonRow
import com.sumanonline.sumanmovies.ui.components.ProviderPosterSkeletonGrid
import com.sumanonline.sumanmovies.ui.components.toResumeMediaItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.remote.play4u.Play4UPlatform
import com.sumanonline.sumanmovies.ui.components.VerticalPosterCard
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Play4UScreen(
    viewModel: Play4UViewModel,
    onBack: () -> Unit,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val accent = LocalAppAccent.current.adaptive
    val gridState = rememberLazyGridState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItems = gridState.layoutInfo.totalItemsCount
            val lastVisibleIndex = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisibleIndex >= totalItems - 6
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && state.hasMore && !state.isLoading && state.query.isBlank()) {
            viewModel.loadNextPage()
        }
    }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val primaryTabs = remember {
        listOf(Play4UFilterTab.ALL, Play4UFilterTab.MOVIES, Play4UFilterTab.SERIES)
    }
    val secondaryTabs = remember {
        listOf(Play4UFilterTab.HOLLYWOOD, Play4UFilterTab.BOLLYWOOD)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(topInset))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "SumanMovies",
                            color = TextPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(accent.copy(alpha = 0.18f))
                                .border(BorderStroke(1.dp, accent.copy(alpha = 0.5f)), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Play4u",
                                color = accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = "Curated HD Movies & Series • Multi-Audio",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                IconButton(onClick = { viewModel.refresh() }) {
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
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardDark)
                    .border(BorderStroke(1.dp, CardElevated), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = if (state.query.isNotBlank()) accent else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    BasicTextField(
                        value = state.query,
                        onValueChange = { viewModel.onQueryChange(it) },
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = { viewModel.searchImmediately() }
                        ),
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        maxLines = 1,
                        textStyle = TextStyle(
                            color = TextPrimary,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(accent),
                        decorationBox = { innerTextField ->
                            if (state.query.isEmpty()) {
                                Text(
                                    text = "Search Play4U titles (e.g. Beast, Dune, Avengers)...",
                                    color = TextMuted,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            innerTextField()
                        }
                    )
                    if (state.query.isNotEmpty()) {
                        IconButton(
                            onClick = { viewModel.clearSearch() },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(primaryTabs, key = { it.name }) { tab ->
                    val isSelected = if (tab == Play4UFilterTab.ALL) {
                        state.selectedTab == tab &&
                            state.selectedPlatform == null &&
                            state.selectedLanguage == null &&
                            state.selectedGenre == null &&
                            state.query.isBlank()
                    } else {
                        state.selectedTab == tab && state.query.isBlank()
                    }
                    Play4UFilterTabChip(
                        label = tab.label,
                        isSelected = isSelected,
                        accent = accent,
                        onClick = { viewModel.selectTab(tab) }
                    )
                }

                if (state.availablePlatforms.isNotEmpty()) {
                    item(key = "play4u_platform_filter") {
                        val isPlatformSelected = state.selectedPlatform != null && state.query.isBlank()
                        val platformLabel = state.selectedPlatform?.name ?: "Platform"
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isPlatformSelected) accent else CardDark)
                                .border(
                                    BorderStroke(1.dp, if (isPlatformSelected) accent else CardElevated),
                                    CircleShape
                                )
                                .clickable { viewModel.openPlatformSheet() }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                state.selectedPlatform?.takeIf { isPlatformSelected }?.let { plat ->
                                    Play4UPlatformLogo(
                                        platform = plat,
                                        sizeDp = 16
                                    )
                                }
                                Text(
                                    text = platformLabel,
                                    color = if (isPlatformSelected) accent.contrastInk else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (isPlatformSelected) FontWeight.Bold else FontWeight.Medium
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Select Platform",
                                    tint = if (isPlatformSelected) accent.contrastInk else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (state.availableLanguages.isNotEmpty()) {
                    item(key = "play4u_language_filter") {
                        val isLangSelected = state.selectedLanguage != null && state.query.isBlank()
                        val langLabel = state.selectedLanguage?.name ?: "Languages"
                        Play4UDropdownChip(
                            label = langLabel,
                            isSelected = isLangSelected,
                            accent = accent,
                            contentDescription = "Select Language",
                            onClick = { viewModel.openLanguageSheet() }
                        )
                    }
                }

                if (state.availableGenres.isNotEmpty()) {
                    item(key = "play4u_genre_filter") {
                        val isGenreSelected = state.selectedGenre != null && state.query.isBlank()
                        val genreLabel = state.selectedGenre?.name ?: "Genre"
                        Play4UDropdownChip(
                            label = genreLabel,
                            isSelected = isGenreSelected,
                            accent = accent,
                            contentDescription = "Select Genre",
                            onClick = { viewModel.openGenreSheet() }
                        )
                    }
                }

                items(secondaryTabs, key = { it.name }) { tab ->
                    val isSelected = state.selectedTab == tab && state.query.isBlank()
                    Play4UFilterTabChip(
                        label = tab.label,
                        isSelected = isSelected,
                        accent = accent,
                        onClick = { viewModel.selectTab(tab) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val catalogTitle = when {
                    state.query.isNotBlank() -> "Search Results"
                    else -> {
                        val parts = buildList {
                            state.selectedPlatform?.let { add(it.name) }
                            state.selectedLanguage?.let { add(it.name) }
                            state.selectedGenre?.let { add(it.name) }
                            if (state.selectedTab != Play4UFilterTab.ALL || isEmpty()) {
                                add(state.selectedTab.label)
                            }
                        }
                        "${parts.joinToString(" • ")} Catalog"
                    }
                }
                Text(
                    text = catalogTitle,
                    color = TextSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (state.totalCount > 0) {
                    Text(
                        text = "${state.totalCount} titles",
                        color = TextMuted,
                        fontSize = 12.sp
                    )
                }
            }

            if (state.isSearching || (state.isLoading && state.items.isEmpty())) {
                ProviderPosterSkeletonGrid(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    columns = 3,
                    itemCount = 12,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 80.dp)
                )
            } else if (state.errorMessage != null && state.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = state.errorMessage ?: "Failed to connect to Play4U",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(onClick = { viewModel.refresh() }) {
                            Text(text = "Try Again", color = accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else if (state.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (state.query.isNotBlank()) "No titles found on Play4U for '${state.query}'" else "No titles found in this category",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        TextButton(onClick = { viewModel.refresh() }) {
                            Text(text = "Refresh", color = accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    state = gridState,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 80.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f)
                ) {
                    if (state.selectedTab.name == "ALL" && state.selectedGenre == null && state.query.isBlank()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ProviderContinueWatchingSection(
                                providerKey = "PLAY4U",
                                mediaIdPrefix = "play4u",
                                onResume = { entity -> onMediaClick(entity.toResumeMediaItem()) }
                            )
                        }
                    }

                    itemsIndexed(state.items, key = { index, item -> "${item.id}_$index" }) { _, item ->
                        VerticalPosterCard(
                            item = item,
                            onClick = { onMediaClick(item) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (state.isLoading && state.items.isNotEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            ProviderPaginationSkeletonRow(count = 3)
                        }
                    }
                }
            }
        }

        if (state.isPlatformSheetOpen) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { viewModel.closePlatformSheet() },
                sheetState = sheetState,
                containerColor = CardDark,
                contentColor = TextPrimary,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = bottomInset + 24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Browse by Platform",
                                color = TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Select a streaming platform on Play4U",
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        IconButton(onClick = { viewModel.closePlatformSheet() }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.availablePlatforms, key = { it.key }) { platform ->
                            val isCurrent = state.selectedPlatform?.key == platform.key
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isCurrent) accent.copy(alpha = 0.16f) else CardElevated)
                                    .border(
                                        BorderStroke(1.dp, if (isCurrent) accent else BorderDark),
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.selectPlatform(platform) }
                                    .padding(horizontal = 12.dp, vertical = 11.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Play4UPlatformLogo(
                                            platform = platform,
                                            sizeDp = 28
                                        )
                                        Text(
                                            text = platform.name,
                                            color = if (isCurrent) accent else TextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (isCurrent) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected",
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (state.selectedPlatform != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        TextButton(
                            onClick = { viewModel.selectPlatform(null) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Clear Platform Filter",
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }

        if (state.isLanguageSheetOpen) {
            Play4UOptionGridBottomSheet(
                title = "Browse by Language",
                subtitle = "Filter Play4U titles by audio/language",
                options = state.availableLanguages,
                selectedOption = state.selectedLanguage,
                clearLabel = "Clear Language Filter",
                accent = accent,
                bottomInset = bottomInset,
                onSelect = { viewModel.selectLanguage(it) },
                onClear = { viewModel.selectLanguage(null) },
                onDismiss = { viewModel.closeLanguageSheet() }
            )
        }

        if (state.isGenreSheetOpen) {
            Play4UOptionGridBottomSheet(
                title = "Browse by Genre",
                subtitle = "Select a genre to filter Play4U catalog",
                options = state.availableGenres,
                selectedOption = state.selectedGenre,
                clearLabel = "Clear Genre Filter",
                accent = accent,
                bottomInset = bottomInset,
                onSelect = { viewModel.selectGenre(it) },
                onClear = { viewModel.selectGenre(null) },
                onDismiss = { viewModel.closeGenreSheet() }
            )
        }
    }
}

@Composable
private fun Play4UFilterTabChip(
    label: String,
    isSelected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isSelected) accent else CardDark)
            .border(
                BorderStroke(1.dp, if (isSelected) accent else CardElevated),
                CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            color = if (isSelected) accent.contrastInk else TextSecondary,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun Play4UDropdownChip(
    label: String,
    isSelected: Boolean,
    accent: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (isSelected) accent else CardDark)
            .border(
                BorderStroke(1.dp, if (isSelected) accent else CardElevated),
                CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = if (isSelected) accent.contrastInk else TextSecondary,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = contentDescription,
                tint = if (isSelected) accent.contrastInk else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun Play4UPlatformLogo(
    platform: Play4UPlatform,
    sizeDp: Int
) {
    if (!platform.logoUrl.isNullOrBlank()) {
        AsyncImage(
            model = platform.logoUrl,
            contentDescription = platform.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(6.dp))
                .border(BorderStroke(0.8.dp, BorderDark), RoundedCornerShape(6.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(platform.bgHex))
                .border(BorderStroke(0.8.dp, BorderDark), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = platform.badgeText ?: platform.name.take(3).uppercase(),
                color = Color(platform.fgHex),
                fontSize = (sizeDp * 0.34f).sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Play4UOptionGridBottomSheet(
    title: String,
    subtitle: String,
    options: List<ProviderCatalogGenre>,
    selectedOption: ProviderCatalogGenre?,
    clearLabel: String,
    accent: Color,
    bottomInset: Dp,
    onSelect: (ProviderCatalogGenre) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardDark,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = bottomInset + 24.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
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
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(options, key = { it.filterValue }) { option ->
                    val isCurrent = selectedOption?.filterValue == option.filterValue
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isCurrent) accent.copy(alpha = 0.16f) else CardElevated)
                            .border(
                                BorderStroke(1.dp, if (isCurrent) accent else BorderDark),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelect(option) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = option.name,
                                color = if (isCurrent) accent else TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (isCurrent) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected",
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (selectedOption != null) {
                Spacer(modifier = Modifier.height(14.dp))
                TextButton(
                    onClick = onClear,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = clearLabel,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
