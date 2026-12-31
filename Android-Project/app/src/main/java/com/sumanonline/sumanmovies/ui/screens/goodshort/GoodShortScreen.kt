package com.sumanonline.sumanmovies.ui.screens.goodshort

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.remote.goodshort.GoodShortItem
import com.sumanonline.sumanmovies.ui.screens.histream.HiStreamOptionGridBottomSheet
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

@Composable
fun GoodShortScreen(
    viewModel: GoodShortViewModel,
    onBack: () -> Unit,
    onPlayDrama: (MediaItem, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current
    val gridState = rememberLazyGridState()
    var categorySheetOpen by remember { mutableStateOf(false) }

    val accent = LocalAppAccent.current.adaptive
    val accentInk = accent.contrastInk
    val glass = LocalBlurGlassEnabled.current
    val depth = LocalCard3DDepth.current
    val cardBg = if (glass) CardDark.copy(alpha = if (LocalAmoledBlack.current) 0.78f else 0.75f) else CardDark
    val cardBorder = if (depth) accent.copy(alpha = 0.25f) else BorderDark

    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val isHomeMode = state.selectedTab == GoodShortTab.ALL &&
        state.selectedCategory == null &&
        state.activeSection == null &&
        !state.isSearchActive

    BackHandler(enabled = !isHomeMode) {
        when {
            state.activeSection != null -> viewModel.closeSection()
            state.isSearchActive -> viewModel.clearSearch()
            else -> viewModel.selectTab(GoodShortTab.ALL)
        }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            if (isHomeMode || !state.hasMore || state.isLoading || state.isLoadingMore) return@derivedStateOf false
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = gridState.layoutInfo.totalItemsCount
            total > 0 && lastVisible >= total - 6
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) viewModel.loadMore()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshContinueWatching()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshContinueWatching()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
            .padding(top = topInset)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (state.activeSection != null) viewModel.closeSection() else onBack()
                },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = state.activeSection?.title ?: "GoodShort",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = accent.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "Short Drama",
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "SumanMovies · Vertical dramas & HD HLS",
                    color = TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = { viewModel.refresh() }, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh",
                    tint = TextPrimary
                )
            }
        }

        if (state.activeSection == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(cardBg)
                    .border(
                        1.dp,
                        if (state.searchQuery.isNotBlank()) accent.copy(alpha = 0.6f) else cardBorder,
                        RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (state.searchQuery.isEmpty()) {
                        Text(
                            text = "Search short dramas...",
                            color = TextMuted,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = state.searchQuery,
                        onValueChange = { viewModel.updateSearchQuery(it) },
                        singleLine = true,
                        textStyle = TextStyle(color = TextPrimary, fontSize = 13.sp),
                        cursorBrush = SolidColor(accent),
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
                        Icon(Icons.Default.Close, "Clear search", tint = TextSecondary)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(GoodShortTab.entries) { tab ->
                    val selected = !state.isSearchActive && state.selectedCategory == null && state.selectedTab == tab
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (selected) accent else CardDark)
                            .border(BorderStroke(1.dp, if (selected) accent else BorderDark), CircleShape)
                            .clickable { viewModel.selectTab(tab) }
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = tab.label,
                            color = if (selected) accentInk else TextSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
                if (state.categories.isNotEmpty()) {
                    item {
                        val activeCat = state.selectedCategory
                        val selected = activeCat != null && !state.isSearchActive
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selected) accent else CardDark)
                                .border(BorderStroke(1.dp, if (selected) accent else BorderDark), CircleShape)
                                .clickable { categorySheetOpen = true }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = activeCat?.name ?: "Category",
                                    color = if (selected) accentInk else TextSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Select Category",
                                    tint = if (selected) accentInk else TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        when {
            state.isLoading -> {
                GoodShortSkeletonLoader(
                    isHomeMode = isHomeMode,
                    showContinueSkeleton = state.continueWatching.isNotEmpty(),
                    bottomInset = bottomInset
                )
            }

            state.error != null && (if (isHomeMode) state.sections.isEmpty() else state.gridItems.isEmpty()) -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(state.error.orEmpty(), color = TextSecondary, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { viewModel.refresh() },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = accentInk),
                        shape = RoundedCornerShape(999.dp)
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
                        if (state.continueWatching.isNotEmpty()) {
                            item(span = { GridItemSpan(3) }) {
                                Column {
                                    GoodShortSectionHeader(
                                        title = "Continue Watching",
                                        accent = accent,
                                        onSeeAll = null
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(state.continueWatching, key = { it.dramaSlug }) { entry ->
                                            Box(
                                                modifier = Modifier
                                                    .width(236.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(cardBg)
                                                    .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        val item = GoodShortItem(
                                                            id = entry.dramaSlug.substringBefore("-"),
                                                            dramaSlug = entry.dramaSlug,
                                                            episodePath = "",
                                                            title = entry.title,
                                                            coverUrl = entry.coverUrl
                                                        )
                                                        viewModel.recordWatched(item, entry.episode)
                                                        onPlayDrama(item.toMediaItem(entry.episode), entry.episode)
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(start = 8.dp, top = 8.dp, bottom = 8.dp, end = 28.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    AsyncImage(
                                                        model = entry.coverUrl,
                                                        contentDescription = entry.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier
                                                            .width(48.dp)
                                                            .aspectRatio(2f / 3f)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(CardElevated)
                                                    )
                                                    Spacer(modifier = Modifier.width(10.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = entry.title,
                                                            color = TextPrimary,
                                                            fontSize = 13.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis,
                                                            lineHeight = 16.sp
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(
                                                                imageVector = Icons.Default.PlayArrow,
                                                                contentDescription = null,
                                                                tint = accent,
                                                                modifier = Modifier.size(14.dp)
                                                            )
                                                            Text(
                                                                text = "Episode ${entry.episode}",
                                                                color = accent,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                        if (entry.progressFraction > 0f) {
                                                            Spacer(modifier = Modifier.height(6.dp))
                                                            LinearProgressIndicator(
                                                                progress = { entry.progressFraction.coerceIn(0f, 1f) },
                                                                modifier = Modifier
                                                                    .fillMaxWidth()
                                                                    .height(3.dp)
                                                                    .clip(CircleShape),
                                                                color = accent,
                                                                trackColor = BorderDark
                                                            )
                                                        }
                                                    }
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(6.dp)
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .background(CardElevated)
                                                        .clickable { viewModel.removeContinueWatching(entry.dramaSlug) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Remove from Continue Watching",
                                                        tint = TextSecondary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                            }
                        }

                        state.sections.forEach { section ->
                            item(key = "sec_${section.id}", span = { GridItemSpan(3) }) {
                                Column {
                                    GoodShortSectionHeader(
                                        title = section.title,
                                        accent = accent,
                                        onSeeAll = { viewModel.openSection(section) }
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(section.items, key = { "${section.id}_${it.dramaSlug}" }) { item ->
                                            Box(modifier = Modifier.width(120.dp)) {
                                                GoodShortPosterCard(
                                                    item = item,
                                                    cardBg = cardBg,
                                                    cardBorder = cardBorder,
                                                    onClick = {
                                                        viewModel.recordWatched(item, 1)
                                                        onPlayDrama(item.toMediaItem(1), 1)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                }
                            }
                        }
                    } else {
                        if (state.activeSection == null) {
                            item(span = { GridItemSpan(3) }) {
                                val heading = when {
                                    state.isSearchActive -> "Results for \"${state.searchQuery.trim()}\""
                                    state.selectedCategory != null -> state.selectedCategory?.name ?: "Category"
                                    else -> state.selectedTab.label
                                }
                                GoodShortSectionHeader(title = heading, accent = accent, onSeeAll = null)
                            }
                        }

                        items(state.gridItems, key = { it.dramaSlug }) { item ->
                            GoodShortPosterCard(
                                item = item,
                                cardBg = cardBg,
                                cardBorder = cardBorder,
                                onClick = {
                                    viewModel.recordWatched(item, 1)
                                    onPlayDrama(item.toMediaItem(1), 1)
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
                                    CircularProgressIndicator(
                                        color = accent,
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

    if (categorySheetOpen) {
        HiStreamOptionGridBottomSheet(
            title = "Select Category",
            subtitle = "Browse GoodShort dramas by category",
            options = state.categories,
            selectedOption = state.selectedCategory,
            clearLabel = "Clear Category",
            accent = accent,
            bottomInset = bottomInset,
            onSelect = { option ->
                categorySheetOpen = false
                viewModel.selectCategory(option)
            },
            onClear = {
                categorySheetOpen = false
                viewModel.selectTab(GoodShortTab.ALL)
            },
            onDismiss = { categorySheetOpen = false }
        )
    }
}

@Composable
private fun GoodShortSectionHeader(
    title: String,
    accent: Color,
    onSeeAll: (() -> Unit)?
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.2).sp
        )
        if (onSeeAll != null) {
            Text(
                text = "See All",
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(onClick = onSeeAll)
            )
        }
    }
}

@Composable
private fun GoodShortPosterCard(
    item: GoodShortItem,
    cardBg: Color,
    cardBorder: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(cardBg)
            .border(1.dp, cardBorder, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
    ) {
        AsyncImage(
            model = item.coverUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .background(CardElevated)
        )
        Text(
            text = item.title,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            lineHeight = 15.sp,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun GoodShortSkeletonLoader(
    isHomeMode: Boolean,
    showContinueSkeleton: Boolean,
    bottomInset: androidx.compose.ui.unit.Dp
) {
    val animScale = LocalAnimationSpeedScale.current
    val progress = if (animScale > 0f) {
        val transition = rememberInfiniteTransition(label = "goodshort_shimmer")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "goodshort_shimmer_offset"
        ).value
    } else 0.35f
    val startOffset = (progress * 1100f) - 360f
    val base = CardDark
    val hi = CardElevated
    val mid = BorderDark.copy(alpha = 0.68f)
    val brush = remember(startOffset, base, hi, mid) {
        Brush.linearGradient(
            colors = listOf(base, hi, mid, hi, base),
            start = Offset(startOffset, startOffset * 0.35f),
            end = Offset(startOffset + 380f, (startOffset + 380f) * 0.35f)
        )
    }
    val cardBorder = BorderDark.copy(alpha = 0.55f)
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = bottomInset + 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        userScrollEnabled = false
    ) {
        if (isHomeMode) {
            if (showContinueSkeleton) {
                item(span = { GridItemSpan(3) }) {
                    Column {
                        GoodShortSkeletonHeader(brush = brush, width = 142.dp, showAction = false)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            repeat(2) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(CardDark)
                                        .border(1.dp, cardBorder, RoundedCornerShape(12.dp))
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(44.dp)
                                            .aspectRatio(2f / 3f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(brush)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.9f)
                                                .height(11.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(brush)
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.55f)
                                                .height(9.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(brush)
                                        )
                                        Spacer(modifier = Modifier.height(7.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .clip(CircleShape)
                                                .background(brush)
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
            repeat(3) { sectionIdx ->
                item(key = "gs_sk_sec_$sectionIdx", span = { GridItemSpan(3) }) {
                    Column {
                        GoodShortSkeletonHeader(
                            brush = brush,
                            width = if (sectionIdx == 0) 128.dp else if (sectionIdx == 1) 154.dp else 112.dp,
                            showAction = true
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            repeat(3) {
                                GoodShortSkeletonPosterCard(
                                    brush = brush,
                                    border = cardBorder,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        } else {
            item(span = { GridItemSpan(3) }) {
                GoodShortSkeletonHeader(brush = brush, width = 136.dp, showAction = false)
            }
            items(12, key = { "gs_sk_grid_$it" }) {
                GoodShortSkeletonPosterCard(brush = brush, border = cardBorder)
            }
        }
    }
}

@Composable
private fun GoodShortSkeletonHeader(
    brush: Brush,
    width: androidx.compose.ui.unit.Dp,
    showAction: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(width)
                .height(17.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(brush)
        )
        if (showAction) {
            Box(
                modifier = Modifier
                    .width(46.dp)
                    .height(13.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(brush)
            )
        }
    }
}

@Composable
private fun GoodShortSkeletonPosterCard(
    brush: Brush,
    border: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(CardDark)
            .border(1.dp, border, RoundedCornerShape(11.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(2f / 3f)
                .background(brush)
        )
        Column(modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .height(11.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(brush)
            )
            Spacer(modifier = Modifier.height(5.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.58f)
                    .height(10.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(brush)
            )
        }
    }
}
