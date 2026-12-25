package com.sumanonline.sumanmovies.ui.screens.tracker

import com.sumanonline.sumanmovies.ui.theme.contrastInk
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.local.tracker.TrackerAiringScheduleEntity
import com.sumanonline.sumanmovies.data.local.tracker.TrackerEntryEntity
import com.sumanonline.sumanmovies.data.tracker.TrackerCategory
import com.sumanonline.sumanmovies.data.tracker.TrackerSearchItem
import com.sumanonline.sumanmovies.data.tracker.TrackerSort
import com.sumanonline.sumanmovies.data.tracker.TrackerStatus
import com.sumanonline.sumanmovies.data.tracker.TrackerSubTab
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackerScreen(
    viewModel: TrackerViewModel,
    onOpenSearch: (TrackerCategory) -> Unit,
    onOpenDetails: (String) -> Unit,
    onOpenStatistics: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = trackerColors()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val selectedCategory by viewModel.selectedCategory.collectAsState()
    val categoryStates by viewModel.categoryStates.collectAsState()
    val allEntries by viewModel.allEntries.collectAsState()
    val discoverFeeds by viewModel.discoverFeeds.collectAsState()
    val discoverLoading by viewModel.discoverLoading.collectAsState()
    val airingSchedule by viewModel.airingSchedule.collectAsState()
    val aniListAccount by viewModel.aniListAccount.collectAsState()
    val unmatchedCount by viewModel.unmatchedCount.collectAsState()
    val isSyncing by viewModel.isSyncing.collectAsState()
    val syncProgress by viewModel.syncProgress.collectAsState()

    var showOverflow by remember { mutableStateOf(false) }
    var showAddChooser by remember { mutableStateOf(false) }
    var quickAddItem by remember { mutableStateOf<TrackerSearchItem?>(null) }
    var ratingTarget by remember { mutableStateOf<TrackerEntryEntity?>(null) }
    var notesTarget by remember { mutableStateOf<TrackerEntryEntity?>(null) }

    val pagerState = rememberPagerState(
        initialPage = TrackerCategory.entries.indexOf(selectedCategory).coerceAtLeast(0),
        pageCount = { TrackerCategory.entries.size }
    )

    LaunchedEffect(Unit) {
        viewModel.refreshOnOpen()
    }

    LaunchedEffect(pagerState.currentPage) {
        viewModel.selectCategory(TrackerCategory.entries[pagerState.currentPage])
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        containerColor = colors.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddChooser = true },
                shape = CircleShape,
                containerColor = colors.accent,
                contentColor = colors.onAccent,
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(bottom = 6.dp)
            ) {
                Icon(Icons.Default.Add, "Add to Tracker", modifier = Modifier.size(28.dp))
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tracker",
                    color = colors.primary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onOpenSearch(selectedCategory) }) {
                    Icon(Icons.Default.Search, "Search", tint = colors.primary, modifier = Modifier.size(25.dp))
                }
                IconButton(onClick = onOpenStatistics) {
                    Icon(Icons.Default.BarChart, "Statistics", tint = colors.primary, modifier = Modifier.size(25.dp))
                }
                Box {
                    IconButton(onClick = { showOverflow = true }) {
                        Icon(
                            Icons.Default.MoreVert,
                            "More options",
                            tint = colors.primary,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(if (showOverflow) colors.elevated else Color.Transparent)
                                .padding(5.dp)
                        )
                    }
                    if (showOverflow) {
                        TrackerAnchoredMenu(colors = colors, dismiss = { showOverflow = false }, widthDp = 232) {
                            TrackerMenuAction("Sync now", Icons.Outlined.Sync, colors.primary) {
                                showOverflow = false
                                viewModel.syncNow()
                            }
                            TrackerMenuAction("Connected accounts", Icons.Outlined.Link, colors.primary) {
                                showOverflow = false
                                onOpenSettings()
                            }
                            TrackerMenuAction(
                                label = "Unmatched activity",
                                icon = Icons.Outlined.HelpOutline,
                                tint = colors.primary,
                                badgeCount = unmatchedCount,
                                badgeBg = colors.accent,
                                badgeFg = colors.onAccent
                            ) {
                                showOverflow = false
                                onOpenSettings()
                            }
                            TrackerMenuAction("Notifications", Icons.Outlined.Notifications, colors.primary) {
                                showOverflow = false
                                onOpenSettings()
                            }
                            HorizontalDivider(Modifier.padding(vertical = 4.dp, horizontal = 12.dp), color = colors.border)
                            TrackerMenuAction("Import & export", Icons.Outlined.Upload, colors.primary) {
                                showOverflow = false
                                onOpenSettings()
                            }
                            TrackerMenuAction("Tracker settings", Icons.Outlined.Settings, colors.primary) {
                                showOverflow = false
                                onOpenSettings()
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth()) {
                TrackerCategory.entries.forEachIndexed { idx, cat ->
                    val active = pagerState.currentPage == idx
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = cat.label,
                            color = if (active) colors.primary else colors.muted,
                            fontSize = 15.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .background(if (active) colors.accent else colors.border.copy(alpha = 0.4f))
                        )
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val category = TrackerCategory.entries[page]
                val catState = categoryStates[category] ?: com.sumanonline.sumanmovies.data.tracker.TrackerCategoryUiState()
                val categoryEntries = remember(allEntries, category) {
                    allEntries.filter { it.category == category.key }
                }
                val filteredEntries = remember(allEntries, category, catState) {
                    viewModel.filteredEntriesFor(category, allEntries, catState)
                }
                val watchingCount = remember(categoryEntries) {
                    categoryEntries.count { it.status == TrackerStatus.WATCHING.key || it.status == TrackerStatus.CAUGHT_UP.key }
                }
                val planningCount = remember(categoryEntries) {
                    categoryEntries.count { it.status == TrackerStatus.PLANNING.key }
                }
                val completedCount = remember(categoryEntries) {
                    categoryEntries.count { it.status == TrackerStatus.COMPLETED.key }
                }

                var sortExpanded by remember { mutableStateOf(false) }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(key = "summary") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surface)
                                .border(1.dp, colors.border.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                                .padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SummaryStat(watchingCount, "Watching", colors, Modifier.weight(1f)) {
                                viewModel.selectStatusFilter(category, TrackerStatus.WATCHING.key)
                            }
                            Box(Modifier.width(1.dp).height(34.dp).background(colors.border))
                            SummaryStat(planningCount, "Planning", colors, Modifier.weight(1f)) {
                                viewModel.selectStatusFilter(category, TrackerStatus.PLANNING.key)
                            }
                            Box(Modifier.width(1.dp).height(34.dp).background(colors.border))
                            SummaryStat(completedCount, "Completed", colors, Modifier.weight(1f)) {
                                viewModel.selectStatusFilter(category, TrackerStatus.COMPLETED.key)
                            }
                        }
                    }

                    item(key = "subtabs") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(22.dp),
                            modifier = Modifier.padding(top = 2.dp, start = 2.dp)
                        ) {
                            TrackerSubTab.entries.forEach { tab ->
                                val active = catState.selectedSubTab == tab
                                Column(
                                    modifier = Modifier.clickable { viewModel.selectSubTab(category, tab) },
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = tab.label,
                                        color = if (active) colors.primary else colors.muted,
                                        fontSize = 15.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .width(if (active) 54.dp else 0.dp)
                                            .height(2.5.dp)
                                            .background(if (active) colors.accent else Color.Transparent)
                                    )
                                }
                            }
                        }
                    }

                    when (catState.selectedSubTab) {
                        TrackerSubTab.MY_LIST -> {
                            item(key = "status_pills") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TrackerStatus.filterOptionsFor(category).forEach { key ->
                                        val active = catState.selectedStatusFilter == key
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(if (active) colors.accent else colors.elevated)
                                                .border(
                                                    1.dp,
                                                    if (active) colors.accent else colors.border,
                                                    CircleShape
                                                )
                                                .clickable { viewModel.selectStatusFilter(category, key) }
                                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = TrackerStatus.displayLabel(key),
                                                color = if (active) colors.onAccent else colors.primary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }

                            if (category == TrackerCategory.ANIME) {
                                item(key = "anilist_banner") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.surface)
                                            .border(1.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (aniListAccount.connected) viewModel.syncNow() else onOpenSettings()
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "AL",
                                            color = Color(0xFF4CA8FF),
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = if (aniListAccount.connected) {
                                                "AniList connected"
                                            } else {
                                                "Connect AniList"
                                            },
                                            color = colors.primary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (aniListAccount.connected) {
                                            if (isSyncing) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp,
                                                    color = colors.accent
                                                )
                                            } else {
                                                Icon(Icons.Default.CheckCircle, null, tint = colors.completed, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text(
                                                    text = aniListAccount.syncLabel,
                                                    color = colors.completed,
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        } else {
                                            Text("Tap to link", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            item(key = "sort_row") {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { sortExpanded = true }
                                                .padding(vertical = 4.dp, horizontal = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = catState.selectedSort.label,
                                                color = colors.primary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Icon(Icons.Default.KeyboardArrowDown, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                                        }
                                        DropdownMenu(
                                            expanded = sortExpanded,
                                            onDismissRequest = { sortExpanded = false },
                                            containerColor = colors.elevated
                                        ) {
                                            TrackerSort.entries.forEach { sort ->
                                                DropdownMenuItem(
                                                    text = { Text(sort.label, color = colors.primary) },
                                                    onClick = {
                                                        sortExpanded = false
                                                        viewModel.selectSort(category, sort)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                    IconButton(onClick = { viewModel.toggleGridView(category) }) {
                                        Icon(
                                            imageVector = if (catState.isGridView) Icons.Default.ViewAgenda else Icons.Default.GridView,
                                            contentDescription = "Toggle layout",
                                            tint = colors.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                            }

                            if (filteredEntries.isEmpty()) {
                                item(key = "empty") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 48.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "No ${category.label.lowercase()} tracked yet",
                                            color = colors.primary,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Tap + or search to add titles independently from streaming providers.",
                                            color = colors.secondary,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            } else if (catState.isGridView) {
                                items(filteredEntries.chunked(2), key = { row -> "grid_${row.joinToString("_") { it.id }}" }) { pair ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        pair.forEach { entry ->
                                            TrackerGridCard(
                                                entry = entry,
                                                colors = colors,
                                                modifier = Modifier.weight(1f),
                                                onOpen = { onOpenDetails(entry.id) },
                                                onRate = { ratingTarget = entry },
                                                onNote = { notesTarget = entry },
                                                onMarkWatched = { viewModel.updateStatus(entry.id, TrackerStatus.COMPLETED.key) },
                                                onToggleWatchlist = { viewModel.toggleWatchlist(entry.id) },
                                                onRemove = { viewModel.removeEntry(entry.id) }
                                            )
                                        }
                                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            } else {
                                items(filteredEntries, key = { it.id }) { entry ->
                                    TrackerListCard(
                                        entry = entry,
                                        colors = colors,
                                        onOpen = { onOpenDetails(entry.id) },
                                        onRate = { ratingTarget = entry },
                                        onNote = { notesTarget = entry },
                                        onMarkWatched = { viewModel.updateStatus(entry.id, TrackerStatus.COMPLETED.key) },
                                        onToggleWatchlist = { viewModel.toggleWatchlist(entry.id) },
                                        onRemove = { viewModel.removeEntry(entry.id) }
                                    )
                                }
                            }
                        }

                        TrackerSubTab.DISCOVER -> {
                            val feed = discoverFeeds[category].orEmpty()
                            val loading = discoverLoading.contains(category)
                            if (loading && feed.isEmpty()) {
                                item(key = "disc_loading") {
                                    Box(Modifier.fillMaxWidth().padding(48.dp), Alignment.Center) {
                                        CircularProgressIndicator(color = colors.accent)
                                    }
                                }
                            } else if (feed.isEmpty()) {
                                item(key = "disc_empty") {
                                    Box(Modifier.fillMaxWidth().padding(40.dp), Alignment.Center) {
                                        Text(
                                            text = "Tap to load ${category.label.lowercase()} discovery",
                                            color = colors.accent,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.clickable { viewModel.loadDiscover(category, force = true) }
                                        )
                                    }
                                }
                            } else {
                                feed.forEach { (sectionTitle, items) ->
                                    if (items.isNotEmpty()) {
                                        item(key = "sec_$sectionTitle") {
                                            Text(
                                                text = sectionTitle,
                                                color = colors.primary,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(top = 6.dp, bottom = 6.dp)
                                            )
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                items(items, key = { it.canonicalKey }) { discItem ->
                                                    DiscoverPosterCard(
                                                        item = discItem,
                                                        colors = colors,
                                                        onQuickAdd = { quickAddItem = discItem }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        TrackerSubTab.CALENDAR -> {
                            val filteredCal = airingSchedule.filter { it.category == category.key }
                            if (filteredCal.isEmpty()) {
                                item(key = "cal_empty") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 48.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text("No upcoming releases", color = colors.primary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = "Ongoing tracked ${category.label.lowercase()} with airing schedules will appear here.",
                                            color = colors.secondary,
                                            fontSize = 13.sp
                                        )
                                    }
                                }
                            } else {
                                items(filteredCal, key = { "${it.trackerId}_${it.seasonNumber}_${it.episodeNumber}" }) { cal ->
                                    CalendarRow(cal, colors) { onOpenDetails(cal.trackerId) }
                                }
                            }
                        }
                    }

                    item(key = "bottom_space") {
                        Spacer(Modifier.height(78.dp))
                    }
                }
            }
        }
    }

    LiveSyncStatusBanner(
        state = syncProgress,
        colors = colors,
        onDismiss = { viewModel.dismissSyncProgress() }
    )

    if (showAddChooser) {
        AddToTrackerChooserSheet(
            colors = colors,
            onDismiss = { showAddChooser = false },
            onPickCategory = { cat -> onOpenSearch(cat) },
            onImportWatchHistory = { viewModel.importWatchHistory() },
            onImportAniList = { viewModel.importAniListLibrary() }
        )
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

    ratingTarget?.let { target ->
        RatingDialog(
            title = target.title,
            currentRating = target.personalRating,
            colors = colors,
            onDismiss = { ratingTarget = null },
            onSave = { score -> viewModel.updateRating(target.id, score) }
        )
    }

    notesTarget?.let { target ->
        NotesDialog(
            title = target.title,
            currentNotes = target.notes,
            colors = colors,
            onDismiss = { notesTarget = null },
            onSave = { txt -> viewModel.updateNotes(target.id, txt) }
        )
    }
}

@Composable
private fun SummaryStat(
    count: Int,
    label: String,
    colors: TrackerColors,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(count.toString(), color = colors.primary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        Spacer(Modifier.height(2.dp))
        Text(label, color = colors.secondary, fontSize = 12.sp)
    }
}

@Composable
private fun TrackerListCard(
    entry: TrackerEntryEntity,
    colors: TrackerColors,
    onOpen: () -> Unit,
    onRate: () -> Unit,
    onNote: () -> Unit,
    onMarkWatched: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onRemove: () -> Unit
) {
    var menuOpen by remember(entry.id) { mutableStateOf(false) }
    val (statusIcon, statusColor, statusLabel) = statusVisual(entry.status, colors)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = entry.posterUrl ?: entry.backdropUrl,
            contentDescription = entry.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(78.dp)
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    text = entry.title,
                    color = colors.primary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box {
                    IconButton(
                        onClick = { menuOpen = true },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            Icons.Default.MoreVert,
                            "Options",
                            tint = colors.primary,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (menuOpen) colors.elevated else Color.Transparent)
                        )
                    }
                    if (menuOpen) {
                        TrackerItemPopupMenu(
                            entry = entry,
                            colors = colors,
                            dismiss = { menuOpen = false },
                            onOpen = onOpen,
                            onRate = onRate,
                            onNote = onNote,
                            onMarkWatched = onMarkWatched,
                            onToggleWatchlist = onToggleWatchlist,
                            onRemove = onRemove
                        )
                    }
                }
            }
            Text(
                text = entry.subtitleLine(),
                color = colors.secondary,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(statusIcon, null, tint = statusColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = statusLabel,
                    color = statusColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (entry.status == TrackerStatus.COMPLETED.key && entry.personalRating != null) {
                    Icon(Icons.Default.Star, null, tint = colors.accent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(formatScoreText(entry.personalRating), color = colors.primary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                } else if (entry.status == TrackerStatus.WATCHING.key || entry.status == TrackerStatus.REWATCHING.key) {
                    Text("${entry.progressPercent.roundToInt()}%", color = colors.accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            if (entry.status == TrackerStatus.WATCHING.key || entry.status == TrackerStatus.REWATCHING.key) {
                Spacer(Modifier.height(6.dp))
                TrackerProgressBar(
                    percent = entry.progressPercent,
                    color = colors.accent,
                    trackColor = colors.track,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun TrackerGridCard(
    entry: TrackerEntryEntity,
    colors: TrackerColors,
    modifier: Modifier,
    onOpen: () -> Unit,
    onRate: () -> Unit,
    onNote: () -> Unit,
    onMarkWatched: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onRemove: () -> Unit
) {
    var menuOpen by remember(entry.id) { mutableStateOf(false) }
    val (statusIcon, statusColor, statusLabel) = statusVisual(entry.status, colors)

    Column(
        modifier = modifier.clickable(onClick = onOpen)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surface)
        ) {
            AsyncImage(
                model = entry.posterUrl ?: entry.backdropUrl,
                contentDescription = entry.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            ) {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.62f))
                ) {
                    Icon(Icons.Default.MoreVert, "Options", tint = Color.White, modifier = Modifier.size(16.dp))
                }
                if (menuOpen) {
                    TrackerItemPopupMenu(
                        entry = entry,
                        colors = colors,
                        dismiss = { menuOpen = false },
                        onOpen = onOpen,
                        onRate = onRate,
                        onNote = onNote,
                        onMarkWatched = onMarkWatched,
                        onToggleWatchlist = onToggleWatchlist,
                        onRemove = onRemove
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.title,
            color = colors.primary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(3.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(statusIcon, null, tint = statusColor, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = statusLabel,
                color = statusColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            if (entry.status == TrackerStatus.COMPLETED.key && entry.personalRating != null) {
                Icon(Icons.Default.Star, null, tint = colors.accent, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(2.dp))
                Text(formatScoreText(entry.personalRating), color = colors.primary, fontSize = 11.5.sp)
            } else if (entry.status == TrackerStatus.WATCHING.key) {
                Text("${entry.progressPercent.roundToInt()}%", color = colors.accent, fontSize = 11.5.sp)
            }
        }
        if (entry.status == TrackerStatus.WATCHING.key) {
            Spacer(Modifier.height(4.dp))
            TrackerProgressBar(
                percent = entry.progressPercent,
                color = colors.accent,
                trackColor = colors.track,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TrackerItemPopupMenu(
    entry: TrackerEntryEntity,
    colors: TrackerColors,
    dismiss: () -> Unit,
    onOpen: () -> Unit,
    onRate: () -> Unit,
    onNote: () -> Unit,
    onMarkWatched: () -> Unit,
    onToggleWatchlist: () -> Unit,
    onRemove: () -> Unit
) {
    TrackerAnchoredMenu(colors = colors, dismiss = dismiss) {
        TrackerMenuAction("View details", Icons.Outlined.Info, colors.primary) {
            dismiss(); onOpen()
        }
        TrackerMenuAction("Edit tracking", Icons.Outlined.Edit, colors.primary) {
            dismiss(); onOpen()
        }
        TrackerMenuAction(
            if (entry.inWatchlist) "Remove from watchlist" else "Add to watchlist",
            Icons.Outlined.BookmarkBorder,
            colors.primary
        ) {
            dismiss(); onToggleWatchlist()
        }
        TrackerMenuAction("Mark as watched", Icons.Default.CheckCircle, colors.primary) {
            dismiss(); onMarkWatched()
        }
        TrackerMenuAction("Rate title", Icons.Outlined.StarOutline, colors.primary) {
            dismiss(); onRate()
        }
        TrackerMenuAction("Add note", Icons.Outlined.Edit, colors.primary) {
            dismiss(); onNote()
        }
        HorizontalDivider(Modifier.padding(vertical = 4.dp, horizontal = 12.dp), color = colors.border)
        TrackerMenuAction("Remove from Tracker", Icons.Outlined.DeleteOutline, colors.destructive) {
            dismiss(); onRemove()
        }
    }
}

@Composable
private fun DiscoverPosterCard(
    item: TrackerSearchItem,
    colors: TrackerColors,
    onQuickAdd: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(126.dp)
            .clickable(onClick = onQuickAdd)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.68f)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.surface)
        ) {
            AsyncImage(
                model = item.posterUrl ?: item.backdropUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(34.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))))
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(if (item.existingEntry != null) colors.completed else colors.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.existingEntry != null) Icons.Default.Check else Icons.Default.Add,
                    contentDescription = "Add",
                    tint = if (item.existingEntry != null) colors.completed.contrastInk else colors.onAccent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = item.title,
            color = colors.primary,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = item.existingEntry?.let { TrackerStatus.displayLabel(it.status) } ?: item.releaseYear.ifBlank { item.category.label },
            color = if (item.existingEntry != null) colors.completed else colors.muted,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun CalendarRow(
    item: TrackerAiringScheduleEntity,
    colors: TrackerColors,
    onClick: () -> Unit
) {
    val dateText = remember(item.airingAtMs) {
        SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault()).format(Date(item.airingAtMs))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AsyncImage(
            model = item.posterUrl,
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 50.dp, height = 70.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.elevated)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(item.title, color = colors.primary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("S${item.seasonNumber} · Episode ${item.episodeNumber}", color = colors.accent, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(dateText, color = colors.secondary, fontSize = 12.sp)
        }
    }
}
