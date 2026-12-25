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
import com.sumanonline.sumanmovies.ui.theme.*

internal enum class PlaylistAction { CREATE, RENAME, ADD, REORDER, DELETE }

internal fun FavoriteEntity.media() = MediaItem(
    id = id, title = title, posterUrl = posterUrl, year = year, rating = rating,
    mediaType = runCatching { MediaType.valueOf(mediaType) }.getOrDefault(MediaType.MOVIE)
)

@Composable
internal fun FavoriteList(state: LibraryUiState, query: String, scroll: LazyListState,
    vm: LibraryViewModel, open: (MediaItem) -> Unit, openPlaylist: (String) -> Unit) {
    val accent = LocalAppAccent.current.adaptive
    val owner = state.playlistOwner
    val favorites = remember(state.favorites) { state.favorites.map { it.media() } }
    val matches = remember(favorites, query) { favorites.filter { it.title.contains(query, true) } }
    val lists = state.playlists
    var expanded by rememberSaveable { mutableStateOf(false) }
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
        item {
            LibraryHeading("Favorite titles", matches.size) {
                if (matches.isNotEmpty()) TextButton(onClick = { expanded = true }) {
                    Text(appText(R.string.ui_see), color = accent)
                    Icon(Icons.Default.ChevronRight, null, tint = accent)
                }
            }
        }
        item {
            if (matches.isEmpty()) Text(if (query.isEmpty()) "Tap the heart on a title to save it here." else "No matching titles",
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
    if (expanded) {
        AlertDialog(onDismissRequest = { expanded = false }, title = { Text("Favorite titles") },
            text = { LazyColumn { items(matches, key = { it.id }) { item ->
                TitleRow(item, { expanded = false; open(item) }) {
                    IconButton(onClick = { vm.toggleFavorite(item) }) {
                        Icon(Icons.Default.Favorite, "Remove from favorites", tint = accent)
                    }
                }
            } } }, confirmButton = { TextButton(onClick = { expanded = false }) { Text(appText(R.string.action_done)) } })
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
