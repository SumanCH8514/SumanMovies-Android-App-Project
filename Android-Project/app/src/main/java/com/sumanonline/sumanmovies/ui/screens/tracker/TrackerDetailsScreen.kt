package com.sumanonline.sumanmovies.ui.screens.tracker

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.tracker.TrackerCategory
import com.sumanonline.sumanmovies.data.tracker.TrackerSearchItem
import com.sumanonline.sumanmovies.data.tracker.TrackerStatus
import kotlin.math.roundToInt

@Composable
fun TrackerDetailsScreen(
    viewModel: TrackerViewModel,
    trackerId: String,
    onBack: () -> Unit
) {
    val colors = trackerColors()
    val bundle by viewModel.detailsBundle.collectAsState()
    val loading by viewModel.detailsLoading.collectAsState()
    val episodes by viewModel.detailsEpisodes.collectAsState()
    val allEntries by viewModel.allEntries.collectAsState()

    var showRating by remember { mutableStateOf(false) }
    var showNotes by remember { mutableStateOf(false) }
    var expandedSeason by remember { mutableIntStateOf(1) }
    var quickAddRec by remember { mutableStateOf<TrackerSearchItem?>(null) }

    LaunchedEffect(trackerId) {
        viewModel.loadDetails(trackerId)
    }

    val entry = allEntries.firstOrNull { it.id == trackerId } ?: bundle?.entry
    if (entry == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background),
            contentAlignment = Alignment.Center
        ) {
            if (loading) CircularProgressIndicator(color = colors.accent)
            else Text("Entry not found", color = colors.secondary)
        }
        return
    }

    val category = TrackerCategory.fromKey(entry.category)
    val statuses = remember(category) { TrackerStatus.selectableStatusesFor(category) }
    val seasons = remember(episodes) { episodes.groupBy { it.seasonNumber }.toSortedMap() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
            ) {
                AsyncImage(
                    model = entry.backdropUrl ?: entry.posterUrl,
                    contentDescription = entry.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.45f),
                                    Color.Transparent,
                                    colors.background
                                )
                            )
                        )
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(8.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    AsyncImage(
                        model = entry.posterUrl ?: entry.backdropUrl,
                        contentDescription = entry.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 86.dp, height = 124.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface)
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f).padding(bottom = 4.dp)) {
                        Text(entry.title, color = colors.primary, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(3.dp))
                        Text(entry.subtitleLine(), color = colors.secondary, fontSize = 12.5.sp)
                        if (entry.genresCsv.isNotBlank()) {
                            Spacer(Modifier.height(3.dp))
                            Text(entry.genresCsv, color = colors.muted, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item(key = "actions") {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    statuses.forEach { st ->
                        val active = entry.status == st.key
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) colors.accent else colors.elevated)
                                .border(1.dp, if (active) colors.accent else colors.border, CircleShape)
                                .clickable { viewModel.updateStatus(entry.id, st.key) }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = st.label,
                                color = if (active) colors.onAccent else colors.primary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { viewModel.toggleWatchlist(entry.id) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (entry.inWatchlist) colors.accent else colors.elevated,
                            contentColor = if (entry.inWatchlist) colors.onAccent else colors.primary
                        )
                    ) {
                        Icon(if (entry.inWatchlist) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (entry.inWatchlist) "Saved" else "Watchlist", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showRating = true },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Star, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(entry.personalRating?.let { formatScoreText(it) } ?: "Rate", color = colors.primary, fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = { viewModel.startRewatch(entry.id) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Replay, "Rewatch", tint = colors.primary, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (category == TrackerCategory.MOVIE) "Progress ${entry.progressPercent.roundToInt()}%"
                        else "${entry.watchedEpisodes}${if (entry.totalEpisodes > 0) " / ${entry.totalEpisodes}" else ""} episodes (${entry.progressPercent.roundToInt()}%)",
                        color = colors.primary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    if (entry.rewatchCount > 0) {
                        Text("Rewatches: ${entry.rewatchCount}", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(6.dp))
                TrackerProgressBar(entry.progressPercent, colors.accent, colors.track, Modifier.fillMaxWidth())

                if (category != TrackerCategory.MOVIE) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface)
                            .border(1.dp, colors.border, RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { viewModel.incrementEpisode(entry.id, -1) }) {
                            Icon(Icons.Default.Remove, "Decrement", tint = colors.primary)
                        }
                        Text("Update episode progress", color = colors.secondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        IconButton(onClick = { viewModel.incrementEpisode(entry.id, 1) }) {
                            Icon(Icons.Default.Add, "Increment", tint = colors.accent)
                        }
                    }
                }

                if (entry.overview.isNotBlank()) {
                    Spacer(Modifier.height(16.dp))
                    Text("Overview", color = colors.primary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(entry.overview, color = colors.secondary, fontSize = 13.sp, lineHeight = 19.sp)
                }

                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface)
                        .clickable { showNotes = true }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Edit, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Personal notes", color = colors.primary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = entry.notes.ifBlank { "Tap to add notes" },
                            color = colors.secondary,
                            fontSize = 12.5.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (seasons.isNotEmpty()) {
            item(key = "seasons_hdr") {
                Text(
                    text = "Seasons & episodes",
                    color = colors.primary,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
            seasons.forEach { (seasonNum, eps) ->
                val doneCount = eps.count { it.watched }
                val isExp = expandedSeason == seasonNum
                item(key = "s_$seasonNum") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surface)
                            .clickable { expandedSeason = if (isExp) -1 else seasonNum }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Season $seasonNum", color = colors.primary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("$doneCount / ${eps.size}", color = if (doneCount == eps.size) colors.completed else colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (doneCount == eps.size) "Unmark" else "Mark all",
                            color = colors.secondary,
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                viewModel.markSeasonWatched(entry.id, seasonNum, doneCount < eps.size)
                            }
                        )
                    }
                }
                if (isExp) {
                    items(eps, key = { "ep_${seasonNum}_${it.episodeNumber}" }) { ep ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleEpisodeWatched(entry.id, ep.seasonNumber, ep.episodeNumber) }
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (ep.watched) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (ep.watched) colors.completed else colors.muted,
                                modifier = Modifier.size(21.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "E${ep.episodeNumber} · ${ep.title}",
                                color = if (ep.watched) colors.primary else colors.secondary,
                                fontSize = 13.5.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        val recs = bundle?.recommendations.orEmpty()
        if (recs.isNotEmpty()) {
            item(key = "recs") {
                Column(modifier = Modifier.padding(top = 18.dp)) {
                    Text(
                        text = "Recommendations",
                        color = colors.primary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(recs, key = { it.canonicalKey }) { rec ->
                            Column(
                                modifier = Modifier
                                    .width(114.dp)
                                    .clickable { quickAddRec = rec }
                            ) {
                                AsyncImage(
                                    model = rec.posterUrl ?: rec.backdropUrl,
                                    contentDescription = rec.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(164.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.surface)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(rec.title, color = colors.primary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }

        item(key = "remove") {
            Spacer(Modifier.height(22.dp))
            OutlinedButton(
                onClick = {
                    viewModel.removeEntry(entry.id)
                    onBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Delete, null, tint = colors.destructive, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Remove from Tracker", color = colors.destructive, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showRating) {
        RatingDialog(
            title = entry.title,
            currentRating = entry.personalRating,
            colors = colors,
            onDismiss = { showRating = false },
            onSave = { viewModel.updateRating(entry.id, it) }
        )
    }

    if (showNotes) {
        NotesDialog(
            title = entry.title,
            currentNotes = entry.notes,
            colors = colors,
            onDismiss = { showNotes = false },
            onSave = { viewModel.updateNotes(entry.id, it) }
        )
    }

    quickAddRec?.let { target ->
        QuickAddTrackerSheet(
            item = target,
            colors = colors,
            onDismiss = { quickAddRec = null },
            onSave = { status, inWl, eps, rating, notes ->
                viewModel.addOrUpdateFromSearch(target, status, inWl, eps, rating, notes)
            }
        )
    }
}
