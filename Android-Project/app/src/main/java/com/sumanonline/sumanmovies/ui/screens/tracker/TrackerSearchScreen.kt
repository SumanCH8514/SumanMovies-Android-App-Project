package com.sumanonline.sumanmovies.ui.screens.tracker

import com.sumanonline.sumanmovies.ui.theme.contrastInk
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.sumanonline.sumanmovies.data.tracker.TrackerCategory
import com.sumanonline.sumanmovies.data.tracker.TrackerSearchItem
import com.sumanonline.sumanmovies.data.tracker.TrackerStatus

@Composable
fun TrackerSearchScreen(
    viewModel: TrackerViewModel,
    initialCategory: TrackerCategory,
    onBack: () -> Unit,
    onOpenDetails: (String) -> Unit
) {
    val colors = trackerColors()
    val focus = LocalFocusManager.current
    var activeCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    val query by viewModel.searchQuery.collectAsState()
    val localOnly by viewModel.searchLocalOnly.collectAsState()
    val results by viewModel.searchResults.collectAsState()
    val loading by viewModel.searchLoading.collectAsState()
    val error by viewModel.searchError.collectAsState()
    var quickAddItem by remember { mutableStateOf<TrackerSearchItem?>(null) }

    LaunchedEffect(activeCategory) {
        viewModel.selectCategory(activeCategory)
        if (query.isNotBlank()) viewModel.triggerSearch(query, activeCategory)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = colors.primary)
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { viewModel.onSearchQueryChanged(it, activeCategory) },
                    singleLine = true,
                    cursorBrush = SolidColor(colors.accent),
                    textStyle = TextStyle(color = colors.primary, fontSize = 14.5.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = {
                        focus.clearFocus()
                        viewModel.triggerSearch(query, activeCategory)
                    }),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(
                                text = when (activeCategory) {
                                    TrackerCategory.MOVIE -> "Search TMDB movies..."
                                    TrackerCategory.SERIES -> "Search TMDB series..."
                                    TrackerCategory.ANIME -> "Search AniList anime..."
                                },
                                color = colors.muted,
                                fontSize = 14.sp
                            )
                        }
                        inner()
                    }
                )
                if (query.isNotEmpty()) {
                    Icon(
                        Icons.Default.Close,
                        "Clear",
                        tint = colors.muted,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { viewModel.onSearchQueryChanged("", activeCategory) }
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TrackerCategory.entries.forEach { cat ->
                val active = activeCategory == cat
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) colors.accent else colors.elevated)
                        .clickable { activeCategory = cat }
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = cat.label,
                        color = if (active) colors.onAccent else colors.primary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (localOnly) colors.accent.copy(alpha = 0.2f) else colors.surface)
                    .border(1.dp, if (localOnly) colors.accent else colors.border, CircleShape)
                    .clickable { viewModel.setSearchLocalOnly(!localOnly) }
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = if (localOnly) "My list" else "Catalog",
                    color = if (localOnly) colors.accent else colors.secondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        when {
            loading -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                CircularProgressIndicator(color = colors.accent)
            }
            error != null -> Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(error.orEmpty(), color = colors.destructive, fontSize = 14.sp)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        appText(R.string.action_retry),
                        color = colors.accent,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { viewModel.triggerSearch(query, activeCategory) }
                    )
                }
            }
            query.isBlank() -> Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) {
                Text(
                    text = if (localOnly) "Search titles already in your Tracker"
                    else "Search the full ${if (activeCategory == TrackerCategory.ANIME) "AniList" else "TMDB"} catalog independently of streaming providers.",
                    color = colors.secondary,
                    fontSize = 13.5.sp
                )
            }
            results.isEmpty() -> Box(Modifier.fillMaxSize(), Alignment.Center) {
                Text("No matching results", color = colors.secondary, fontSize = 14.sp)
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(results, key = { it.canonicalKey }) { item ->
                    SearchResultRow(
                        item = item,
                        colors = colors,
                        onRowClick = {
                            val existingId = item.existingEntry?.id
                            if (existingId != null) onOpenDetails(existingId) else quickAddItem = item
                        },
                        onQuickAdd = { quickAddItem = item }
                    )
                }
            }
        }
    }

    quickAddItem?.let { target ->
        QuickAddTrackerSheet(
            item = target,
            colors = colors,
            onDismiss = { quickAddItem = null },
            onSave = { status, inWl, eps, rating, notes ->
                viewModel.addOrUpdateFromSearch(target, status, inWl, eps, rating, notes)
            }
        )
    }
}

@Composable
private fun SearchResultRow(
    item: TrackerSearchItem,
    colors: TrackerColors,
    onRowClick: () -> Unit,
    onQuickAdd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .clickable(onClick = onRowClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = item.posterUrl ?: item.backdropUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 58.dp, height = 84.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.elevated)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                color = colors.primary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (item.originalTitle.isNotBlank() && !item.originalTitle.equals(item.title, ignoreCase = true)) {
                Text(item.originalTitle, color = colors.muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(4.dp))
            val meta = buildList {
                if (item.releaseYear.isNotBlank()) add(item.releaseYear)
                add(item.mediaFormat.ifBlank { item.category.label })
                if (item.runtimeMinutes > 0 && item.category == TrackerCategory.MOVIE) add(formatRuntime(item.runtimeMinutes))
                if (item.totalEpisodes > 0 && item.category != TrackerCategory.MOVIE) add("${item.totalEpisodes} eps")
            }.joinToString(" · ")
            Text(meta, color = colors.secondary, fontSize = 12.sp)
            if (item.communityRating > 0f || item.existingEntry != null) {
                Spacer(Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.communityRating > 0f) {
                        Icon(Icons.Default.Star, null, tint = colors.accent, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(String.format("%.1f", item.communityRating), color = colors.primary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    if (item.existingEntry != null) {
                        if (item.communityRating > 0f) Spacer(Modifier.width(10.dp))
                        Text(
                            text = TrackerStatus.displayLabel(item.existingEntry.status),
                            color = colors.completed,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(if (item.existingEntry != null) colors.completed else colors.accent)
                .clickable(onClick = onQuickAdd),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (item.existingEntry != null) Icons.Default.Check else Icons.Default.Add,
                contentDescription = "Add",
                tint = if (item.existingEntry != null) colors.completed.contrastInk else colors.onAccent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
