package com.sumanonline.sumanmovies.ui.screens.library

import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.local.entities.FavoriteEntity
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonBookmark
import com.sumanonline.sumanmovies.ui.theme.*

internal enum class PlaylistAction { CREATE, RENAME, ADD, REORDER, DELETE }
private enum class FavoriteFilter(val label: String) { ALL("All"), ANIME("Anime"), MANGA("Manga") }

private fun MediaItem.isAnimeFavorite(): Boolean =
    mediaType == MediaType.ANIME ||
        id.startsWith("reanime:", ignoreCase = true) ||
        id.startsWith("animexin:", ignoreCase = true) ||
        id.startsWith("xanime:", ignoreCase = true) ||
        id.startsWith("hentaimama:", ignoreCase = true)

internal fun FavoriteEntity.media() = MediaItem(
    id = id, title = title, posterUrl = posterUrl, year = year, rating = rating,
    mediaType = runCatching { MediaType.valueOf(mediaType) }.getOrDefault(MediaType.MOVIE)
)

@Composable
internal fun FavoriteList(state: LibraryUiState, query: String, scroll: LazyListState,
    vm: LibraryViewModel, open: (MediaItem) -> Unit, openManga: (BaeToonBookmark) -> Unit, openPlaylist: (String) -> Unit) {
    val accent = LocalAppAccent.current.adaptive
    val owner = state.playlistOwner
    var favoriteFilter by rememberSaveable { mutableStateOf(FavoriteFilter.ALL) }
    val favorites = remember(state.favorites) { state.favorites.map { it.media() } }
    val matches = remember(favorites, query, favoriteFilter) {
        favorites.filter { item ->
            item.title.contains(query, true) && when (favoriteFilter) {
                FavoriteFilter.ANIME -> item.isAnimeFavorite()
                else -> true
            }
        }
    }
    val mangaMatches = remember(state.mangaBookmarks, query) {
        state.mangaBookmarks.filter { it.title.contains(query, true) }
    }
    val lists = state.playlists
    var expanded by rememberSaveable { mutableStateOf(false) }
    var mangaExpanded by rememberSaveable { mutableStateOf(false) }
    var action by rememberSaveable(owner) { mutableStateOf<PlaylistAction?>(null) }
    var selectedId by rememberSaveable(owner) { mutableStateOf<String?>(null) }
    val selected = lists.find { it.id == selectedId }
    val filtered = remember(lists, query) {
        lists.filter { it.name.contains(query, true) || it.titles.any { title -> title.title.contains(query, true) } }
    }
    fun edit(list: LibraryPlaylist, mode: PlaylistAction) {
        selectedId = list.id
        action = mode
    }
    LazyColumn(state = scroll, contentPadding = PaddingValues(bottom = 20.dp)) {
        item(key = "favorite_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FavoriteFilter.entries.forEach { option ->
                    val selectedOption = option == favoriteFilter
                    Box(
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clickable { favoriteFilter = option },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (selectedOption) accent else CardElevated)
                                .padding(horizontal = 18.dp, vertical = 7.dp),
                            color = if (selectedOption) accent.contrastInk else TextSecondary,
                            fontSize = 14.sp,
                            fontWeight = if (selectedOption) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }
        if (favoriteFilter != FavoriteFilter.MANGA) {
            item {
                LibraryHeading(
                    if (favoriteFilter == FavoriteFilter.ANIME) "Favorite anime" else "Favorite titles",
                    matches.size
                ) {
                    if (matches.isNotEmpty()) TextButton(onClick = { expanded = true }) {
                        Text(appText(R.string.ui_see), color = accent)
                        Icon(Icons.Default.ChevronRight, null, tint = accent)
                    }
                }
            }
            item {
                if (matches.isEmpty()) Text(
                    when {
                        query.isNotEmpty() -> "No matching titles"
                        favoriteFilter == FavoriteFilter.ANIME -> "No favorite anime yet. Tap the heart on an anime to save it here."
                        else -> "Tap the heart on a title to save it here."
                    },
                    color = TextSecondary, modifier = Modifier.padding(vertical = 20.dp))
                else BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val width = (maxWidth * .39f).coerceIn(115.dp, 174.dp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(matches, key = { it.id }) { item ->
                            Column(Modifier.width(width).clickable { open(item) }) {
                                Box(Modifier.fillMaxWidth().aspectRatio(.65f).clip(RoundedCornerShape(11.dp)).background(CardElevated)) {
                                    AsyncImage(item.posterUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    IconButton(onClick = { vm.toggleFavorite(item) }, modifier = Modifier.align(Alignment.TopEnd)) {
                                        Icon(Icons.Default.Favorite, "Remove " + item.title + " from favorites",
                                            Modifier.size(30.dp).background(Color.Black.copy(alpha = .72f), CircleShape).padding(6.dp), tint = accent)
                                    }
                                }
                                Text(item.title, Modifier.padding(top = 6.dp), color = TextPrimary, fontWeight = FontWeight.Bold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                                Text(listOfNotNull(item.year?.takeIf { it.isNotBlank() },
                                    item.mediaType.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }).joinToString(" · "),
                                    color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
        if (favoriteFilter == FavoriteFilter.MANGA || (favoriteFilter == FavoriteFilter.ALL && mangaMatches.isNotEmpty())) {
            item {
                LibraryHeading("Bookmarked manga", mangaMatches.size) {
                    if (mangaMatches.isNotEmpty()) TextButton(onClick = { mangaExpanded = true }) {
                        Text(appText(R.string.ui_see), color = accent)
                        Icon(Icons.Default.ChevronRight, null, tint = accent)
                    }
                }
            }
            item {
                if (mangaMatches.isEmpty()) Text(
                    if (query.isEmpty()) "Bookmark a manga on BaeToon to save it here." else "No matching manga",
                    color = TextSecondary, modifier = Modifier.padding(vertical = 20.dp))
                else BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val width = (maxWidth * .39f).coerceIn(115.dp, 174.dp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(mangaMatches, key = { "${it.provider}:${it.seriesSlugPath}" }) { manga ->
                            Column(Modifier.width(width).clickable { openManga(manga) }) {
                                Box(Modifier.fillMaxWidth().aspectRatio(2f / 3f).clip(RoundedCornerShape(11.dp)).background(CardElevated)) {
                                    AsyncImage(manga.coverUrl, manga.title, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                                    IconButton(onClick = { vm.removeMangaBookmark(manga.seriesSlugPath, manga.provider) }, modifier = Modifier.align(Alignment.TopEnd)) {
                                        Icon(Icons.Default.Bookmark, "Remove " + manga.title + " from manga bookmarks",
                                            Modifier.size(30.dp).background(Color.Black.copy(alpha = .72f), CircleShape).padding(6.dp), tint = accent)
                                    }
                                }
                                Text(manga.title, Modifier.padding(top = 6.dp), color = TextPrimary, fontWeight = FontWeight.Bold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                                val srcLabel = when (manga.provider) {
                                    "mangadex" -> "MangaDex"
                                    "comicland" -> "ComicLand"
                                    else -> "BaeToon"
                                }
                                Text(listOfNotNull(manga.status?.takeIf { it.isNotBlank() }, srcLabel).joinToString(" · "),
                                    color = TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
        if (favoriteFilter == FavoriteFilter.ALL) {
            item {
                LibraryHeading("My playlists") {
                    TextButton(enabled = owner != null, onClick = { selectedId = null; action = PlaylistAction.CREATE }) {
                        Icon(Icons.Default.Add, null, tint = accent)
                        Text("New playlist", color = accent)
                    }
                }
            }
            if (filtered.isEmpty()) item {
                Text(if (query.isEmpty()) "Create a playlist to organize your favorites." else "No matching playlists",
                    color = TextSecondary, modifier = Modifier.padding(vertical = 12.dp))
            }
            itemsIndexed(filtered, key = { _, list -> list.id }) { index, list ->
                if (index > 0) HorizontalDivider(color = BorderDark)
                Row(Modifier.fillMaxWidth().clickable { openPlaylist(list.id) }.padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    val covers = list.titles.mapNotNull { it.posterUrl }.take(3)
                    Box(Modifier.size(108.dp, 76.dp), contentAlignment = Alignment.CenterStart) {
                        if (covers.isEmpty()) Box(Modifier.size(84.dp, 72.dp).background(CardElevated, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center) { Icon(Icons.Default.Collections, null, tint = TextMuted) }
                        covers.asReversed().forEachIndexed { i, cover ->
                            val depth = covers.lastIndex - i
                            AsyncImage(cover, null, Modifier.offset(x = (i * 11).dp).size(85.dp, (76 - depth * 8).dp)
                                .clip(RoundedCornerShape(10.dp)).background(CardElevated)
                                .border(1.dp, BgDark, RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
                        }
                    }
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(list.name, fontSize = 16.sp, color = TextPrimary, fontWeight = FontWeight.Bold,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(if (list.titles.size == 1) "1 title" else list.titles.size.toString() + " titles",
                            color = TextSecondary, fontSize = 14.sp)
                    }
                    PlaylistMenu { edit(list, it) }
                }
            }
        }
    }
    if (expanded) {
        AlertDialog(onDismissRequest = { expanded = false }, title = { Text(if (favoriteFilter == FavoriteFilter.ANIME) "Favorite anime" else "Favorite titles") },
            text = { LazyColumn { items(matches, key = { it.id }) { item ->
                TitleRow(item, { expanded = false; open(item) }) {
                    IconButton(onClick = { vm.toggleFavorite(item) }) {
                        Icon(Icons.Default.Favorite, "Remove from favorites", tint = accent)
                    }
                }
            } } }, confirmButton = { TextButton(onClick = { expanded = false }) { Text(appText(R.string.action_done)) } })
    }
    if (mangaExpanded) {
        AlertDialog(onDismissRequest = { mangaExpanded = false }, title = { Text("Bookmarked manga") },
            text = { LazyColumn { items(mangaMatches, key = { "${it.provider}:${it.seriesSlugPath}" }) { manga ->
                MangaRow(manga, { mangaExpanded = false; openManga(manga) }) {
                    IconButton(onClick = { vm.removeMangaBookmark(manga.seriesSlugPath, manga.provider) }) {
                        Icon(Icons.Default.Bookmark, "Remove from bookmarks", tint = accent)
                    }
                }
            } } }, confirmButton = { TextButton(onClick = { mangaExpanded = false }) { Text(appText(R.string.action_done)) } })
    }
    val mode = action ?: return
    if (owner == null || (mode != PlaylistAction.CREATE && selected == null)) return
    fun save(changed: LibraryPlaylist?) {
        if (action != mode) return
        vm.updatePlaylist(owner, selectedId, changed)
        action = null
    }
    key(owner, mode, selectedId) {
        if (mode == PlaylistAction.CREATE || mode == PlaylistAction.ADD) {
            PlaylistSheet(selected, favorites, lists, { action = null }, ::save)
        } else if (selected != null) {
            PlaylistDialog(mode, selected, lists, { action = null }, { item ->
                action = null
                open(item)
            }, ::save)
        }
    }
}

@Composable
private fun TitleRow(item: MediaItem, click: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = click).padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(item.posterUrl, null, Modifier.size(36.dp, 50.dp).clip(RoundedCornerShape(5.dp)), contentScale = ContentScale.Crop)
        Text(item.title, Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
        actions()
    }
}

@Composable
private fun MangaRow(manga: BaeToonBookmark, click: () -> Unit, actions: @Composable RowScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = click).padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(manga.coverUrl, manga.title, Modifier.size(36.dp, 50.dp).clip(RoundedCornerShape(5.dp)).background(CardElevated), contentScale = ContentScale.Crop)
        Text(manga.title, Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 2, overflow = TextOverflow.Ellipsis)
        actions()
    }
}

@Composable
internal fun PlaylistDialog(mode: PlaylistAction, list: LibraryPlaylist,
    lists: List<LibraryPlaylist>, close: () -> Unit, open: (MediaItem) -> Unit, save: (LibraryPlaylist?) -> Unit) {
    var name by rememberSaveable { mutableStateOf(list.name) }
    var ids by rememberSaveable { mutableStateOf(ArrayList(list.titles.map { it.id })) }
    val byId = remember(list) { list.titles.associateBy { it.id } }
    val titles = ids.mapNotNull { byId[it] }
    val naming = mode == PlaylistAction.RENAME
    val duplicate = lists.any { it.id != list.id && it.name.equals(name.trim(), true) }
    val heading = when (mode) {
        PlaylistAction.RENAME -> "Rename playlist"
        PlaylistAction.REORDER -> "Reorder titles"
        PlaylistAction.DELETE -> "Delete playlist?"
        else -> list.name
    }
    fun move(from: Int, to: Int) {
        if (from in titles.indices && to in titles.indices) {
            ids = ArrayList(ids).apply { add(to, removeAt(from)) }
        }
    }
    AlertDialog(onDismissRequest = close, title = { Text(heading) }, text = {
        when {
            naming -> OutlinedTextField(name, { if (it.length <= 80) name = it }, singleLine = true,
                label = { Text(if (duplicate) "Name already in use" else "Playlist name") }, isError = duplicate)
            mode == PlaylistAction.DELETE -> Text("Delete “$name”? Your favorites and downloads will stay in your library.")
            else -> {
                if (titles.isEmpty()) Text("Use Add titles to choose from your favorites.")
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    itemsIndexed(titles, key = { _, item -> item.id }) { index, item ->
                        TitleRow(item, { open(item) }) {
                            IconButton(enabled = index > 0, onClick = { move(index, index - 1) }) {
                                Icon(Icons.Default.KeyboardArrowUp, "Move up")
                            }
                            IconButton(enabled = index < titles.lastIndex, onClick = { move(index, index + 1) }) {
                                Icon(Icons.Default.KeyboardArrowDown, "Move down")
                            }
                        }
                    }
                }
            }
        }
    }, dismissButton = { TextButton(onClick = close) { Text(appText(R.string.action_cancel)) } }, confirmButton = {
        TextButton(enabled = !naming || (name.isNotBlank() && !duplicate), onClick = {
            if (mode == PlaylistAction.DELETE) save(null)
            else save(list.copy(name = name.trim(), titles = titles))
        }) {
            if (mode == PlaylistAction.DELETE) Text(appText(R.string.action_delete), color = libraryRed) else Text(appText(R.string.action_save))
        }
    })
}
