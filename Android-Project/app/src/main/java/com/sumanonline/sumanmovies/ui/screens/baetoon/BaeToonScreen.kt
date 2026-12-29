package com.sumanonline.sumanmovies.ui.screens.baetoon

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Mic
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.ui.screens.histream.HiStreamOptionGridBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.LocalAmoledBlack
import com.sumanonline.sumanmovies.ui.theme.LocalAnimationSpeedScale
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.LocalBlurGlassEnabled
import com.sumanonline.sumanmovies.ui.theme.LocalCard3DDepth
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import com.sumanonline.sumanmovies.ui.theme.contrastInk
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonCard
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonReadingProgress

private val BtBg: Color
    @Composable
    @ReadOnlyComposable
    get() = BgDark

private val BtCard: Color
    @Composable
    @ReadOnlyComposable
    get() = CardDark

private val BtBorder: Color
    @Composable
    @ReadOnlyComposable
    get() = BorderDark

private val BtAccent: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppAccent.current.adaptive

private val BtTextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = TextPrimary

private val BtTextSecondary: Color
    @Composable
    @ReadOnlyComposable
    get() = TextSecondary

private val BtMuted: Color
    @Composable
    @ReadOnlyComposable
    get() = TextMuted

@Composable
fun BaeToonScreen(
    viewModel: BaeToonViewModel,
    onBack: () -> Unit,
    onSeriesClick: (String) -> Unit,
    onResumeChapter: (BaeToonReadingProgress) -> Unit,
    providerLabel: String = "BaeToon",
    providerSubtitle: String = "SumanMovies · Manhwa & webtoons"
) {
    val state by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull { it.isNotBlank() }?.let {
                    viewModel.updateSearchQuery(it.trim())
                    viewModel.submitSearch()
                }
        }
    }
    val homeGrid = rememberLazyGridState()
    val resultsGrid = rememberLazyGridState()
    var trendingExpanded by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var genreSheetOpen by remember { mutableStateOf(false) }

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val isHomeMode = state.selectedFilter == BaeToonFilter.ALL &&
        state.selectedCustomTab == null &&
        state.selectedGenre == null &&
        !state.isSearchActive

    val gridState = if (isHomeMode) homeGrid else resultsGrid
    val shouldLoadMore by remember(isHomeMode, gridState) {
        derivedStateOf {
            if (isHomeMode || state.error != null || !state.hasMore || state.isLoading || state.isLoadingMore) return@derivedStateOf false
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = gridState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 6
        }
    }

    LaunchedEffect(shouldLoadMore, state.gridItems.size) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    LaunchedEffect(Unit) {
        viewModel.refreshContinueReading()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BtBg)
            .padding(top = topInset)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = BtTextPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = providerLabel,
                        color = BtTextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    )
                    Surface(
                        color = BtAccent.copy(alpha = 0.22f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, BtAccent.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Manga",
                            color = BtAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = providerSubtitle,
                    color = BtTextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { viewModel.refresh() }, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = BtTextPrimary
                )
            }
        }

        val searchBg = if (LocalBlurGlassEnabled.current) {
            BtCard.copy(alpha = if (LocalAmoledBlack.current) 0.78f else 0.72f)
        } else BtCard
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .height(48.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(searchBg)
                .border(1.dp, if (state.searchQuery.isNotBlank()) BtAccent.copy(alpha = 0.6f) else BtBorder, RoundedCornerShape(999.dp))
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = BtAccent,
                modifier = Modifier.size(21.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (state.searchQuery.isEmpty()) {
                    Text(
                        text = "Search manga, manhwa, webtoons…",
                        color = BtMuted,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = state.searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    singleLine = true,
                    textStyle = TextStyle(color = BtTextPrimary, fontSize = 13.sp),
                    cursorBrush = SolidColor(BtAccent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            focusManager.clearFocus()
                            viewModel.submitSearch()
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (state.searchQuery.isNotEmpty() || state.isSearchActive) {
                IconButton(onClick = {
                    focusManager.clearFocus()
                    viewModel.clearSearch()
                }) {
                    Icon(Icons.Default.Close, "Clear search", tint = BtTextSecondary)
                }
            } else {
                IconButton(onClick = {
                    focusManager.clearFocus()
                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    try {
                        speech.launch(intent)
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, "Voice search unavailable", Toast.LENGTH_SHORT).show()
                    } catch (_: SecurityException) {
                        Toast.makeText(context, "Voice search blocked", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Icon(Icons.Default.Mic, "Voice search", tint = BtTextPrimary)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.customTabs.isNotEmpty()) {
                item {
                    val selected = !state.isSearchActive && state.selectedGenre == null && state.selectedCustomTab == null && state.selectedFilter == BaeToonFilter.ALL
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) BtAccent else BtCard)
                            .border(
                                BorderStroke(1.dp, if (selected) BtAccent else BtBorder),
                                CircleShape
                            )
                            .clickable { viewModel.selectFilter(BaeToonFilter.ALL) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "All",
                            color = if (selected) BtAccent.contrastInk else BtTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
                items(state.customTabs, key = { it.slug }) { tab ->
                    val selected = !state.isSearchActive && state.selectedGenre == null && state.selectedCustomTab?.slug == tab.slug
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) BtAccent else BtCard)
                            .border(
                                BorderStroke(1.dp, if (selected) BtAccent else BtBorder),
                                CircleShape
                            )
                            .clickable { viewModel.selectCustomTab(tab) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = tab.name,
                            color = if (selected) BtAccent.contrastInk else BtTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            } else {
                items(BaeToonFilter.entries) { filter ->
                    val selected = !state.isSearchActive && state.selectedGenre == null && state.selectedFilter == filter
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) BtAccent else BtCard)
                            .border(
                                BorderStroke(1.dp, if (selected) BtAccent else BtBorder),
                                CircleShape
                            )
                            .clickable { viewModel.selectFilter(filter) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = filter.label,
                            color = if (selected) BtAccent.contrastInk else BtTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
            if (state.genres.isNotEmpty()) {
                item {
                    val activeGenre = state.selectedGenre
                    val isGenreSelected = activeGenre != null && !state.isSearchActive
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (isGenreSelected) BtAccent else BtCard)
                            .border(
                                BorderStroke(1.dp, if (isGenreSelected) BtAccent else BtBorder),
                                CircleShape
                            )
                            .clickable { genreSheetOpen = true }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = activeGenre?.name ?: "Genre",
                                color = if (isGenreSelected) BtAccent.contrastInk else BtTextSecondary,
                                fontSize = 12.sp,
                                fontWeight = if (isGenreSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Select Genre",
                                tint = if (isGenreSelected) BtAccent.contrastInk else BtTextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        when {
            state.isLoading -> {
                BaeToonSkeletonLoader(
                    isHomeMode = isHomeMode,
                    bottomInset = bottomInset
                )
            }

            state.error != null && (if (isHomeMode) state.homeFeed.trending.isEmpty() && state.homeFeed.latest.isEmpty() else state.gridItems.isEmpty()) -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoStories,
                        contentDescription = null,
                        tint = BtMuted,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = state.error ?: "Something went wrong",
                        color = BtTextSecondary,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { viewModel.refresh() },
                        colors = ButtonDefaults.buttonColors(containerColor = BtAccent, contentColor = BtAccent.contrastInk),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text("Retry", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            else -> androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                val contentWidth = maxWidth - 28.dp
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(minSize = 98.dp),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = 6.dp,
                        bottom = bottomInset + 24.dp
                    ),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (isHomeMode) {
                        if (state.continueReading.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Column {
                                    SectionHeader(title = "Continue Reading", actionLabel = null, onAction = null)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        val cardWidth = ((contentWidth - 10.dp) / 2).coerceIn(164.dp, 260.dp)
                                        items(state.continueReading, key = { it.seriesSlugPath }) { entry ->
                                            ContinueReadingCard(
                                                width = cardWidth,
                                                entry = entry,
                                                onClick = { onResumeChapter(entry) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (state.homeFeed.trending.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Column {
                                    SectionHeader(
                                        title = "Trending Now",
                                        actionLabel = if (trendingExpanded) "Show less" else "See all",
                                        onAction = { trendingExpanded = !trendingExpanded }
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    if (!trendingExpanded) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            val posterWidth = (contentWidth * 0.445f).coerceIn(136.dp, 216.dp)
                                            items(state.homeFeed.trending, key = { it.slugPath }) { card ->
                                                Box(modifier = Modifier.width(posterWidth)) {
                                                    MangaPosterCard(card, onClick = { onSeriesClick(card.slugPath) })
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (trendingExpanded) {
                                items(state.homeFeed.trending, key = { "trend:${it.slugPath}" }) { card ->
                                    MangaPosterCard(card, onClick = { onSeriesClick(card.slugPath) })
                                }
                            }
                        }

                        item(span = { GridItemSpan(maxLineSpan) }) {
                            SectionHeader(
                                title = "Latest Updates",
                                actionLabel = "See all",
                                onAction = { viewModel.selectFilter(BaeToonFilter.LATEST) }
                            )
                        }

                        items(state.homeFeed.latest, key = { it.slugPath }) { card ->
                            MangaPosterCard(card = card, onClick = { onSeriesClick(card.slugPath) })
                        }
                    } else {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            val title = when {
                                state.isSearchActive -> "Results for \"${state.searchQuery.trim()}\""
                                state.selectedGenre != null -> state.selectedGenre?.name ?: "Genre"
                                state.selectedCustomTab != null -> state.selectedCustomTab?.name ?: "Catalog"
                                else -> state.selectedFilter.label
                            }
                            SectionHeader(title = title, actionLabel = null, onAction = null)
                        }

                        items(state.gridItems, key = { it.slugPath }) { card ->
                            MangaPosterCard(card = card, onClick = { onSeriesClick(card.slugPath) })
                        }

                        if (state.error != null && !state.isLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(state.error.orEmpty(), color = BtTextSecondary)
                                    Button(
                                        onClick = { viewModel.refresh() },
                                        colors = ButtonDefaults.buttonColors(containerColor = BtAccent, contentColor = BtAccent.contrastInk)
                                    ) { Text("Retry") }
                                }
                            }
                        } else if (state.isLoadingMore) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        color = BtAccent,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (genreSheetOpen) {
        val options = remember(state.genres) {
            state.genres.map { ProviderCatalogGenre(name = it.name, filterValue = it.slug) }
        }
        val selectedOption = remember(state.selectedGenre) {
            state.selectedGenre?.let { ProviderCatalogGenre(name = it.name, filterValue = it.slug) }
        }
        HiStreamOptionGridBottomSheet(
            title = "Select Genre",
            subtitle = "Browse $providerLabel titles by genre",
            options = options,
            selectedOption = selectedOption,
            clearLabel = "Clear Genre",
            accent = BtAccent,
            bottomInset = bottomInset,
            onSelect = { option ->
                genreSheetOpen = false
                state.genres.firstOrNull { it.slug == option.filterValue }?.let {
                    viewModel.selectGenre(it)
                }
            },
            onClear = {
                genreSheetOpen = false
                viewModel.selectFilter(BaeToonFilter.ALL)
            },
            onDismiss = { genreSheetOpen = false }
        )
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String?,
    onAction: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            color = BtTextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp
        )
        if (!actionLabel.isNullOrBlank() && onAction != null) {
            Text(
                text = actionLabel,
                color = BtAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(onClick = onAction)
            )
        }
    }
}

@Composable
private fun ContinueReadingCard(
    width: androidx.compose.ui.unit.Dp,
    entry: BaeToonReadingProgress,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .width(width)
            .clip(RoundedCornerShape(12.dp))
            .background(BtCard)
            .border(1.dp, BtBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = entry.coverUrl,
            contentDescription = entry.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(50.dp)
                .aspectRatio(2f / 3f)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF1F1F2E))
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title,
                color = BtTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${entry.lastChapterLabel} • ${entry.percent}%",
                color = BtAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { (entry.percent / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape),
                color = BtAccent,
                trackColor = BtBorder
            )
        }
    }
}

@Composable
private fun MangaPosterCard(
    card: BaeToonCard,
    onClick: () -> Unit
) {
    val glass = LocalBlurGlassEnabled.current
    val depth = LocalCard3DDepth.current
    val cardBg = if (glass) BtCard.copy(alpha = if (LocalAmoledBlack.current) 0.78f else 0.76f) else BtCard
    val cardBorder = if (depth) BtAccent.copy(alpha = 0.28f) else BtBorder
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(cardBg)
            .border(if (depth) 1.2.dp else 1.dp, cardBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
        ) {
            AsyncImage(
                model = card.coverUrl,
                contentDescription = card.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (!card.latestChapter.isNullOrBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Text(
                        text = card.latestChapter,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        maxLines = 1
                    )
                }
            }
        }
        Text(
            text = card.title,
            modifier = Modifier.padding(8.dp),
            minLines = 2,
            color = BtTextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun rememberBaeToonShimmerBrush(): Brush {
    val animScale = LocalAnimationSpeedScale.current
    val progress = if (animScale > 0f) {
        val transition = rememberInfiniteTransition(label = "baetoon_skeleton_shimmer")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "baetoon_shimmer_offset"
        ).value
    } else 0.35f
    val startOffset = (progress * 1200f) - 400f
    val colors = listOf(
        BtCard,
        CardElevated,
        BtBorder.copy(alpha = 0.72f),
        CardElevated,
        BtCard
    )
    return Brush.linearGradient(
        colors = colors,
        start = Offset(startOffset, startOffset * 0.4f),
        end = Offset(startOffset + 420f, (startOffset + 420f) * 0.4f)
    )
}

@Composable
private fun BaeToonSkeletonLoader(
    isHomeMode: Boolean,
    bottomInset: androidx.compose.ui.unit.Dp
) {
    val brush = rememberBaeToonShimmerBrush()
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 6.dp,
            bottom = bottomInset + 24.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        userScrollEnabled = false
    ) {
        if (isHomeMode) {
            item(span = { GridItemSpan(3) }) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(126.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(brush)
                        )
                        Box(
                            modifier = Modifier
                                .width(48.dp)
                                .height(14.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(brush)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        repeat(3) {
                            BaeToonPosterSkeletonCard(
                                brush = brush,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }
            }
        }

        item(span = { GridItemSpan(3) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(138.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(brush)
                )
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(brush)
                )
            }
        }

        items(if (isHomeMode) 9 else 12) {
            BaeToonPosterSkeletonCard(brush = brush)
        }
    }
}

@Composable
private fun BaeToonPosterSkeletonCard(
    brush: Brush,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(BtCard)
            .border(1.dp, BtBorder.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .background(brush)
        )
        Column(modifier = Modifier.padding(8.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.9f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(brush)
            )
            Spacer(modifier = Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.55f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(brush)
            )
        }
    }
}
