package com.sumanonline.sumanmovies.ui.screens.mmsbunny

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyActor
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyModelFilter
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyModelSort
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyScopeType
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyTab
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyTaxonomy
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyVideoCard
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyVideoSort
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import com.sumanonline.sumanmovies.ui.theme.contrastInk

@Composable
fun MMSBunnyScreen(
    viewModel: MMSBunnyViewModel,
    onBack: () -> Unit,
    onVideoClick: (MMSBunnyVideoCard) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val accent = LocalAppAccent.current.adaptive
    val onAccent = accent.contrastInk
    var showVideosMenu by rememberSaveable { mutableStateOf(false) }
    var showModelsMenu by rememberSaveable { mutableStateOf(false) }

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "SumanMovies",
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(CardDark)
                            .border(1.dp, BorderDark, RoundedCornerShape(6.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "MMSBunny",
                            color = TextPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFDC2626).copy(alpha = 0.2f))
                            .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "18+",
                            color = Color(0xFFFCA5A5),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Text(
                    text = "HD Videos, Models & Exclusive · MP4",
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

        OutlinedTextField(
            value = state.searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            },
            placeholder = {
                Text(
                    "Search MMSBunny videos, models...",
                    color = TextMuted,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
            trailingIcon = {
                if (state.searchQuery.isNotBlank()) {
                    IconButton(onClick = {
                        viewModel.updateSearchQuery("")
                        viewModel.submitSearch()
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear", tint = TextSecondary)
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = accent,
                unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = Color(0xFF141418),
                unfocusedContainerColor = Color(0xFF141418),
                cursorColor = accent
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        )

        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            item(key = "tab_home") {
                MMSBunnyChip(
                    label = "Home",
                    selected = state.selectedTab == MMSBunnyTab.HOME,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = { viewModel.selectTab(MMSBunnyTab.HOME) }
                )
            }

            item(key = "tab_videos") {
                val isSelected = state.selectedTab == MMSBunnyTab.VIDEOS
                val videoLabel = when {
                    isSelected && state.activeScope == null && state.videoSort != MMSBunnyVideoSort.MOST_RECENT ->
                        state.videoSort.label
                    else -> "Videos"
                }
                Box {
                    MMSBunnyDropdownChip(
                        label = videoLabel,
                        selected = isSelected,
                        accent = accent,
                        onAccent = onAccent,
                        onClick = {
                            if (isSelected) {
                                showVideosMenu = true
                            } else {
                                viewModel.selectTab(MMSBunnyTab.VIDEOS)
                                showVideosMenu = true
                            }
                        }
                    )
                    DropdownMenu(
                        expanded = showVideosMenu,
                        onDismissRequest = { showVideosMenu = false },
                        modifier = Modifier.background(Color(0xFF16161B))
                    ) {
                        MMSBunnyVideoSort.entries.forEach { sort ->
                            if (state.activeScope != null && sort == MMSBunnyVideoSort.EXCLUSIVE) return@forEach
                            val checked = isSelected && state.videoSort == sort
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = sort.label,
                                        color = if (checked) accent else TextPrimary,
                                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                },
                                trailingIcon = if (checked) {
                                    {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    viewModel.selectVideoSort(sort)
                                    showVideosMenu = false
                                }
                            )
                        }
                    }
                }
            }

            item(key = "tab_models") {
                val isSelected = state.selectedTab == MMSBunnyTab.MODELS
                val modelLabel = when {
                    isSelected && state.modelFilter != MMSBunnyModelFilter.ALL -> state.modelFilter.label
                    isSelected && state.modelSort == MMSBunnyModelSort.MOST_VIEWED -> "Models: Viewed"
                    else -> "Models"
                }
                Box {
                    MMSBunnyDropdownChip(
                        label = modelLabel,
                        selected = isSelected,
                        accent = accent,
                        onAccent = onAccent,
                        onClick = {
                            if (isSelected) {
                                showModelsMenu = true
                            } else {
                                viewModel.selectTab(MMSBunnyTab.MODELS)
                                showModelsMenu = true
                            }
                        }
                    )
                    DropdownMenu(
                        expanded = showModelsMenu,
                        onDismissRequest = { showModelsMenu = false },
                        modifier = Modifier.background(Color(0xFF16161B))
                    ) {
                        MMSBunnyModelFilter.entries.forEach { mf ->
                            val checked = isSelected && state.modelFilter == mf
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = mf.label,
                                        color = if (checked) accent else TextPrimary,
                                        fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 13.sp
                                    )
                                },
                                trailingIcon = if (checked) {
                                    {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                } else null,
                                onClick = {
                                    viewModel.selectModelFilter(mf)
                                    showModelsMenu = false
                                }
                            )
                        }
                        HorizontalDivider(color = BorderDark)
                        val viewedChecked = isSelected && state.modelSort == MMSBunnyModelSort.MOST_VIEWED
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Sort: Most Viewed",
                                    color = if (viewedChecked) accent else TextPrimary,
                                    fontWeight = if (viewedChecked) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 13.sp
                                )
                            },
                            trailingIcon = if (viewedChecked) {
                                {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            onClick = {
                                viewModel.selectModelSort(
                                    if (viewedChecked) MMSBunnyModelSort.DEFAULT else MMSBunnyModelSort.MOST_VIEWED
                                )
                                showModelsMenu = false
                            }
                        )
                    }
                }
            }

            item(key = "tab_categories") {
                MMSBunnyChip(
                    label = "Categories",
                    selected = state.selectedTab == MMSBunnyTab.CATEGORIES,
                    accent = accent,
                    onAccent = onAccent,
                    onClick = { viewModel.selectTab(MMSBunnyTab.CATEGORIES) }
                )
            }

            state.activeScope?.let { scope ->
                item(key = "active_scope") {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(18.dp))
                            .background(accent.copy(alpha = 0.2f))
                            .border(1.dp, accent, RoundedCornerShape(18.dp))
                            .clickable { viewModel.clearScope() }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${scope.type.label}: ${scope.label}",
                            color = accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear filter",
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accent)
                    }
                }

                state.error != null &&
                    ((state.selectedTab == MMSBunnyTab.HOME && state.homeFeed.latest.isEmpty()) ||
                        (state.selectedTab == MMSBunnyTab.VIDEOS && state.videos.isEmpty()) ||
                        (state.selectedTab == MMSBunnyTab.MODELS && state.models.isEmpty()) ||
                        (state.selectedTab == MMSBunnyTab.CATEGORIES && state.categories.isEmpty())) -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(state.error ?: "Nothing found", color = TextSecondary)
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = { viewModel.refresh() },
                                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent)
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }

                state.selectedTab == MMSBunnyTab.HOME -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        if (state.homeFeed.popularModels.isNotEmpty()) {
                            item {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Popular Models",
                                        color = TextPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "See all",
                                        color = accent,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.clickable { viewModel.selectTab(MMSBunnyTab.MODELS) }
                                    )
                                }
                            }
                            item {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(state.homeFeed.popularModels, key = { it.url }) { model ->
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            modifier = Modifier
                                                .width(72.dp)
                                                .clickable {
                                                    viewModel.openScope(MMSBunnyScopeType.MODEL, model.name, model.url)
                                                }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(64.dp)
                                                    .clip(CircleShape)
                                                    .background(CardDark)
                                                    .border(1.dp, BorderDark, CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (!model.avatarUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = model.avatarUrl,
                                                        contentDescription = model.name,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize()
                                                    )
                                                } else {
                                                    Icon(Icons.Default.Person, contentDescription = null, tint = TextMuted)
                                                }
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = model.name,
                                                color = TextSecondary,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Latest Videos",
                                    color = TextPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "See all",
                                    color = accent,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.clickable { viewModel.selectTab(MMSBunnyTab.VIDEOS) }
                                )
                            }
                        }

                        val rows = state.homeFeed.latest.chunked(2)
                        items(rows, key = { row -> row.joinToString(",") { it.url } }) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { video ->
                                    MMSBunnyVideoCardItem(
                                        video = video,
                                        onClick = { onVideoClick(video) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                state.selectedTab == MMSBunnyTab.VIDEOS -> {
                    val rows = state.videos.chunked(2)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(rows, key = { row -> row.joinToString(",") { it.url } }) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { video ->
                                    MMSBunnyVideoCardItem(
                                        video = video,
                                        onClick = { onVideoClick(video) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }

                        if (state.hasMore) {
                            item {
                                LaunchedEffect(state.page, state.videos.size) {
                                    viewModel.loadMore()
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = accent, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                }

                state.selectedTab == MMSBunnyTab.MODELS -> {
                    val rows = state.models.chunked(3)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        items(rows, key = { row -> row.joinToString(",") { it.url } }) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { model ->
                                    MMSBunnyModelCard(
                                        model = model,
                                        onClick = {
                                            viewModel.openScope(MMSBunnyScopeType.MODEL, model.name, model.url)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }

                        if (state.hasMore) {
                            item {
                                LaunchedEffect(state.page, state.models.size) {
                                    viewModel.loadMore()
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(color = accent, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                    }
                }

                state.selectedTab == MMSBunnyTab.CATEGORIES -> {
                    val rows = state.categories.chunked(2)
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(rows, key = { row -> row.joinToString(",") { it.slug } }) { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                row.forEach { cat ->
                                    MMSBunnyCategoryCard(
                                        category = cat,
                                        accent = accent,
                                        onClick = {
                                            viewModel.openScope(MMSBunnyScopeType.CATEGORY, cat.name, cat.url)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MMSBunnyDropdownChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) accent else CardDark)
            .border(1.dp, if (selected) accent else BorderDark, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(start = 13.dp, end = 7.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            color = if (selected) onAccent else TextSecondary,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
        Icon(
            imageVector = Icons.Default.ArrowDropDown,
            contentDescription = null,
            tint = if (selected) onAccent else TextSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun MMSBunnyChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onAccent: Color,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) accent else CardDark)
            .border(1.dp, if (selected) accent else BorderDark, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (compact) 11.dp else 14.dp,
                vertical = if (compact) 6.dp else 7.dp
            )
    ) {
        Text(
            text = label,
            color = if (selected) onAccent else TextSecondary,
            fontSize = if (compact) 11.5.sp else 12.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
fun MMSBunnyVideoCardItem(
    video: MMSBunnyVideoCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CardDark)
            .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFF141418))
        ) {
            AsyncImage(
                model = video.thumbnailUrl,
                contentDescription = video.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            video.duration?.takeIf { it.isNotBlank() }?.let { dur ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.78f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(dur, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
            Text(
                text = video.title,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 15.sp
            )
            if (video.modelNames.isNotEmpty()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = video.modelNames.joinToString(", "),
                    color = TextMuted,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MMSBunnyModelCard(
    model: MMSBunnyActor,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CardDark)
            .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.78f)
                .background(Color(0xFF141418)),
            contentAlignment = Alignment.Center
        ) {
            if (!model.avatarUrl.isNullOrBlank()) {
                AsyncImage(
                    model = model.avatarUrl,
                    contentDescription = model.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Icon(Icons.Default.Person, contentDescription = null, tint = TextMuted, modifier = Modifier.size(32.dp))
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                    .padding(horizontal = 6.dp, vertical = 6.dp)
            ) {
                Text(
                    text = model.name,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MMSBunnyCategoryCard(
    category: MMSBunnyTaxonomy,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(CardDark)
            .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        if (!category.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = category.imageUrl,
                contentDescription = category.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.58f))
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = category.name,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            category.videoCount?.takeIf { it.isNotBlank() }?.let { cnt ->
                Text(
                    text = cnt,
                    color = accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
