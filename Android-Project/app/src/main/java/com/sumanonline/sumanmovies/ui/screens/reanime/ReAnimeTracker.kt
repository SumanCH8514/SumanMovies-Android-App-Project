package com.sumanonline.sumanmovies.ui.screens.reanime

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.local.tracker.TrackerEntryEntity
import com.sumanonline.sumanmovies.data.models.ReAnimeAnimeDetails
import com.sumanonline.sumanmovies.data.tracker.*
import com.sumanonline.sumanmovies.ui.screens.tracker.QuickAddTrackerSheet
import com.sumanonline.sumanmovies.ui.screens.tracker.trackerColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private data class TrackerLookup(val entry: TrackerEntryEntity?)

internal class AnimeTracking(
    val status: String?,
    val watched: Set<Int>,
    val edit: (() -> Unit)?
)

@Composable
internal fun rememberAnimeTracking(details: ReAnimeAnimeDetails): AnimeTracking {
    val app = SumanMoviesApp.get()
    val repo = app.trackerRepository
    val user by app.googleAuthManager.currentUser.collectAsState()
    val owner = user?.uid?.takeIf { it.isNotBlank() } ?: "guest"
    val id = details.anilistId?.takeIf { it > 0 }
    val slug = details.slug.ifBlank { details.id }
    val canonical = id?.let { "anilist:$it" } ?: "local_reanime:$slug"
    return key(owner, canonical) {
        // Distinguish the initial Room load from a confirmed missing entry.
        val result by remember { repo.observeAnime(owner, canonical).map { TrackerLookup(it) } }
            .collectAsState(initial = null)
        val entry = result?.entry
        val episodes = entry?.let { row ->
            key(row.id) {
                val rows by remember { repo.observeEpisodes(row.id) }.collectAsState(initial = null)
                rows
            }
        }
        val total = remember(details.episodes, details.episodesTotal, entry?.totalEpisodes) {
            maxOf(details.episodesTotal, details.episodes.size, entry?.totalEpisodes ?: 0)
        }
        val available = remember(details.episodes, details.episodesTotal) {
            details.episodes.map { it.episodeNumber }.ifEmpty { (1..details.episodesTotal).toList() }
        }
        val watched = remember(entry?.status, entry?.watchedEpisodes, available, episodes) {
            if (entry == null || episodes == null) emptySet() else TrackerProgressEngine.animeWatchedNumbers(
                entry.status, entry.watchedEpisodes, available, episodes
            )
        }
        var editing by remember { mutableStateOf<TrackerSearchItem?>(null) }
        var saving by remember { mutableStateOf(false) }
        val scope = rememberCoroutineScope()
        val context = LocalContext.current
        editing?.let { item ->
            QuickAddTrackerSheet(item, trackerColors(), onDismiss = { editing = null }) {
                status, watchlist, count, rating, notes ->
                saving = true
                scope.launch {
                    try {
                        repo.addOrUpdateFromSearch(item, status, watchlist, count, rating, notes,
                            expectedOwner = owner)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        Toast.makeText(context, "Couldn’t save to Tracker. Please try again.", Toast.LENGTH_SHORT).show()
                    } finally {
                        saving = false
                    }
                }
            }
        }
        val edit: () -> Unit = {
            // Freeze the editor input while the player continues to report progress.
            editing = TrackerSearchItem(
                canonicalKey = canonical, category = TrackerCategory.ANIME, anilistId = id,
                title = entry?.title ?: details.displayTitle,
                originalTitle = entry?.originalTitle?.ifBlank { null } ?: details.titleRomaji,
                posterUrl = entry?.posterUrl ?: details.posterUrl,
                backdropUrl = entry?.backdropUrl ?: details.bannerUrl,
                overview = entry?.overview?.ifBlank { null } ?: details.description.orEmpty(),
                genres = if (entry?.genresCsv.isNullOrBlank()) details.genres else emptyList(),
                releaseYear = details.year.orEmpty(),
                airingStatus = entry?.airingStatus?.ifBlank { null } ?: details.status,
                mediaFormat = details.format, totalEpisodes = total,
                releasedEpisodes = details.episodes.size, existingEntry = entry
            )
        }
        val enabled = result != null && !saving && (id != null || slug.isNotBlank())
        AnimeTracking(entry?.status, watched, if (enabled) edit else null)
    }
}

@Composable
internal fun AnimeTrackerBadge(tracking: AnimeTracking, accent: Color) {
    val label = tracking.status?.let { TrackerStatus.displayLabel(it) } ?: "Add to Tracker"
    Row(
        Modifier.clip(CircleShape)
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.4f), CircleShape)
            .clickable(enabled = tracking.edit != null, role = Role.Button, onClickLabel = "Edit Tracker status") {
                tracking.edit?.invoke()
            }
            .heightIn(min = 28.dp).padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(if (tracking.status == null) Icons.Default.Add else Icons.Default.Check,
            null, Modifier.size(14.dp), tint = accent)
        Text(label, color = accent, fontSize = 11.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
    }
}
