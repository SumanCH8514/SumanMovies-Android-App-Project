package com.sumanonline.sumanmovies.ui.screens.library

import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.ui.theme.*
import kotlinx.coroutines.launch

@Composable
internal fun PlaylistMenu(edit: (PlaylistAction) -> Unit) {
    LibraryMenu(onDelete = { edit(PlaylistAction.DELETE) }, deleteLabel = "Delete playlist") { close ->
        LibraryAction("Rename playlist", Icons.Outlined.Edit) { close(); edit(PlaylistAction.RENAME) }
        LibraryAction("Add titles", Icons.Default.Add) { close(); edit(PlaylistAction.ADD) }
        LibraryAction("Reorder titles", Icons.Default.Reorder) { close(); edit(PlaylistAction.REORDER) }
    }
}

@Composable
internal fun PlaylistPage(
    playlist: LibraryPlaylist, owner: String, state: LibraryUiState, vm: LibraryViewModel,
    modifier: Modifier, back: () -> Unit, open: (MediaItem) -> Unit
) {
    var search by rememberSaveable { mutableStateOf<String?>(null) }
    var action by rememberSaveable { mutableStateOf<PlaylistAction?>(null) }
    var removing by rememberSaveable { mutableStateOf<String?>(null) }
    val scroll = rememberLazyListState()
    val resultsScroll = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val entries = remember(playlist, search) {
        val term = search.orEmpty().trim()
        if (term.isEmpty()) playlist.titles else playlist.titles.filter { it.title.contains(term, true) }
    }
    val favorites = remember(state.favorites) { state.favorites.map { it.media() } }
    val favoriteIds = remember(favorites) { favorites.mapTo(hashSetOf()) { it.id } }
    val cover = remember(playlist) { playlist.titles.firstOrNull { !vm.playlistArtwork(it).isNullOrBlank() } }
    fun navigateBack() {
        if (search != null) search = null else back()
    }
    fun save(updated: LibraryPlaylist?) {
        vm.updatePlaylist(owner, playlist.id, updated)
        action = null
        if (updated == null) back()
    }
    BackHandler { navigateBack() }
    Column(modifier) {
        Row(Modifier.fillMaxWidth().heightIn(min = 58.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = ::navigateBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = TextPrimary)
            }
            if (search == null) {
                Text("Playlist", Modifier.weight(1f).padding(start = 5.dp), fontSize = 19.sp,
                    fontWeight = FontWeight.Bold, color = TextPrimary)
                IconButton(onClick = { search = "" }) {
                    Icon(Icons.Default.Search, "Search playlist", tint = TextPrimary)
                }
            } else {
                val focus = remember { FocusRequester() }
                LaunchedEffect(focus) { focus.requestFocus() }
                OutlinedTextField(search.orEmpty(), { search = it },
                    Modifier.weight(1f).focusRequester(focus), singleLine = true,
                    placeholder = { Text("Search playlist") },
                    trailingIcon = { IconButton(onClick = { search = null }) {
                        Icon(Icons.Default.Close, "Close search")
                    } })
            }
            PlaylistMenu { action = it }
        }
        LazyColumn(state = if (search == null) scroll else resultsScroll,
            contentPadding = PaddingValues(bottom = 12.dp)) {
            if (search == null) item(key = "header") {
                PlaylistHeader(playlist, cover, cover?.let(vm::playlistArtwork)) { action = it }
            }
            if (entries.isEmpty()) item {
                Text(if (search != null) "No matching titles" else "Add titles from your favorites to get started.",
                    Modifier.padding(20.dp), color = TextSecondary)
            }
            itemsIndexed(entries, key = { _, item -> "title:${item.id}" }) { index, item ->
                if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 13.dp), color = BorderDark)
                Row(Modifier.fillMaxWidth().clickable { open(item) }.padding(start = 13.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    PlaylistArtwork(item, vm.playlistArtwork(item),
                        Modifier.fillMaxWidth(.365f).wrapContentWidth().widthIn(max = 190.dp).aspectRatio(2.16f).clip(RoundedCornerShape(10.dp)))
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(item.title, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                            maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 20.sp)
                        Text(listOfNotNull(item.year?.takeIf { it.isNotBlank() },
                            item.mediaType.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() })
                            .joinToString(" · "), Modifier.padding(top = 3.dp), color = TextSecondary, fontSize = 13.sp)
                    }
                    LibraryMenu(onDelete = { removing = item.id }, deleteLabel = "Remove from playlist") { close ->
                        LibraryAction("View details", Icons.Outlined.Info) { close(); open(item) }
                        val favorite = item.id in favoriteIds
                        LibraryAction(if (favorite) "Remove from favorites" else "Add to favorites",
                            if (favorite) Icons.Default.Favorite else Icons.Outlined.FavoriteBorder) {
                            close()
                            vm.toggleFavorite(item)
                        }
                        if (playlist.titles.firstOrNull()?.id != item.id) {
                            LibraryAction("Move to top", Icons.Default.VerticalAlignTop) {
                                close()
                                save(playlist.copy(titles = listOf(item) + playlist.titles.filterNot { it.id == item.id }))
                                scope.launch { (if (search == null) scroll else resultsScroll).scrollToItem(0) }
                            }
                        }
                    }
                }
            }
        }
    }
    playlist.titles.find { it.id == removing }?.let { item ->
        AlertDialog(onDismissRequest = { removing = null },
            title = { Text("Remove from playlist?") },
            text = { Text("Remove “${item.title}” from “${playlist.name}”? Your favorites and downloads will stay unchanged.") },
            confirmButton = {
                TextButton(onClick = {
                    removing = null
                    save(playlist.copy(titles = playlist.titles.filterNot { it.id == item.id }))
                }) { Text(appText(R.string.action_remove), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(appText(R.string.action_cancel)) } })
    }
    val mode = action ?: return
    key(mode) {
        if (mode == PlaylistAction.ADD) {
            PlaylistSheet(playlist, favorites, state.playlists, { action = null }, ::save)
        } else {
            PlaylistDialog(mode, playlist, state.playlists, { action = null }, { action = null; open(it) }, ::save)
        }
    }
}

@Composable
private fun PlaylistArtwork(item: MediaItem?, url: String?, modifier: Modifier) {
    var failed by remember(url) { mutableStateOf(false) }
    Box(modifier.background(CardElevated), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.Collections, null, tint = TextMuted)
        AsyncImage(if (failed) item?.posterUrl else url, null, Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop, onError = { failed = true })
    }
}

@Composable
private fun PlaylistHeader(playlist: LibraryPlaylist, cover: MediaItem?, artwork: String?, edit: (PlaylistAction) -> Unit) {
    val bg = BgDark
    val accent = if (LocalThemeIsDark.current && LocalAppAccent.current == AppAccent.SUNSET_GOLD)
        Color(0xFFFFCC00) else LocalAppAccent.current.adaptive
    val count = playlist.titles.size
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomStart) {
        PlaylistArtwork(cover, artwork, Modifier.fillMaxWidth().heightIn(max = 300.dp).aspectRatio(1.74f))
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color.Transparent, .58f to Color.Transparent, .89f to bg, 1f to bg)))
        Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, bg, bg)))
            .padding(start = 14.dp, end = 14.dp, top = 24.dp)) {
            Text(playlist.name, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 28.sp,
                lineHeight = 32.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(if (count == 1) "1 title" else "$count titles", color = TextSecondary, fontSize = 15.sp)
        }
    }
    Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = { edit(PlaylistAction.ADD) }, modifier = Modifier.weight(1.16f),
            colors = ButtonDefaults.buttonColors(containerColor = accent,
                contentColor = if (accent.luminance() > .18f) Color.Black else Color.White),
            shape = CircleShape, contentPadding = PaddingValues(8.dp)) {
            Icon(Icons.Default.Add, null)
            Spacer(Modifier.width(7.dp))
            Text("Add titles", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        OutlinedButton(onClick = { edit(PlaylistAction.REORDER) }, enabled = count > 1,
            modifier = Modifier.weight(1f), shape = CircleShape, border = BorderStroke(1.dp, TextMuted),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = TextPrimary),
            contentPadding = PaddingValues(8.dp)) {
            Icon(Icons.Default.Reorder, null)
            Spacer(Modifier.width(7.dp))
            Text("Reorder", fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
    }
}
