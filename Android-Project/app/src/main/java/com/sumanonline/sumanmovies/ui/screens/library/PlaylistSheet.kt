package com.sumanonline.sumanmovies.ui.screens.library

import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.ui.theme.*
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlaylistSheet(
    playlist: LibraryPlaylist?,
    favorites: List<MediaItem>,
    playlists: List<LibraryPlaylist>,
    dismiss: () -> Unit,
    save: (LibraryPlaylist) -> Unit
) {
    val creating = playlist == null
    var name by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf(!creating) }
    var search by rememberSaveable { mutableStateOf("") }
    var selection by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var attempted by rememberSaveable { mutableStateOf(false) }
    val available = remember(favorites, playlist) {
        val existing = playlist?.titles.orEmpty().mapTo(hashSetOf()) { it.id }
        favorites.filterNot { it.id in existing }.associateBy { it.id }
    }
    val chosen = remember(selection, available) { selection.mapNotNull { available[it] } }
    val checkedIds = remember(selection) { selection.toHashSet() }
    val visible = remember(available, expanded, search) {
        if (expanded) available.values.filter { it.title.contains(search.trim(), ignoreCase = true) }
        else available.values.take(3)
    }
    val error = when {
        !creating -> null
        attempted && name.isBlank() -> "Enter a playlist name"
        name.length > 80 -> "Use 80 characters or fewer"
        playlists.any { it.name.equals(name.trim(), ignoreCase = true) } -> "Name already in use"
        else -> null
    }
    val dark = LocalThemeIsDark.current
    val accent = if (dark && LocalAppAccent.current == AppAccent.SUNSET_GOLD) Color(0xFFFFCC00)
        else LocalAppAccent.current.adaptive
    val surface = if (dark) amoledSurface(Color(0xFF0B0C11)) else SurfaceDark
    val secondary = if (dark) Color(0xFFAAAAB8) else TextSecondary
    ModalBottomSheet(
        onDismissRequest = dismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = surface,
        contentColor = TextPrimary,
        scrimColor = Color.Black.copy(alpha = .55f),
        dragHandle = null
    ) {
        val focus = LocalFocusManager.current
        Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 19.dp)) {
            Box(Modifier.padding(top = 10.dp).align(Alignment.CenterHorizontally)
                .size(32.dp, 4.dp).background(secondary.copy(alpha = .5f), CircleShape))
            LazyColumn(Modifier.fillMaxWidth().weight(1f, fill = false)) {
                item(key = "header") {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (creating) "New playlist" else "Add titles", Modifier.weight(1f),
                            fontSize = 21.sp, fontWeight = FontWeight.Bold)
                        IconButton(onClick = dismiss) {
                            Icon(Icons.Default.Close, "Close", Modifier.size(24.dp))
                        }
                    }
                    if (creating) {
                        var focused by remember { mutableStateOf(false) }
                        val outline = when {
                            error != null -> MaterialTheme.colorScheme.error
                            focused -> accent
                            else -> secondary
                        }
                        Box(Modifier.fillMaxWidth()) {
                            BasicTextField(
                                value = name, onValueChange = { name = it }, singleLine = true,
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                                    .onFocusChanged { focused = it.isFocused }
                                    .semantics { contentDescription = "Playlist name" },
                                textStyle = LocalTextStyle.current.copy(color = TextPrimary, fontSize = 14.sp),
                                cursorBrush = SolidColor(accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                                decorationBox = { input ->
                                    Box(Modifier.fillMaxWidth().heightIn(min = 42.dp)
                                        .border(if (focused) 2.dp else 1.dp, outline, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 15.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.CenterStart) {
                                        if (name.isEmpty()) Text("Enter playlist name", color = TextMuted, fontSize = 14.sp)
                                        input()
                                    }
                                }
                            )
                            Text("Playlist name", Modifier.padding(start = 12.dp).background(surface)
                                .padding(horizontal = 4.dp), fontSize = 12.sp, lineHeight = 16.sp)
                        }
                        if (error != null) Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                        Spacer(Modifier.height(14.dp))
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Add from favorites", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(if (chosen.isEmpty() && creating) "Optional" else "${chosen.size} selected",
                            color = secondary, fontSize = 12.sp)
                    }
                    if (expanded && available.size > 3) {
                        OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            placeholder = { Text("Search favorites") }, singleLine = true,
                            leadingIcon = { Icon(Icons.Default.Search, null) },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }))
                    }
                }
                if (visible.isEmpty()) item {
                    Text(when {
                        available.isNotEmpty() -> "No matching favorites"
                        creating -> "You can add titles later from your favorites."
                        else -> "No more favorites to add."
                    }, Modifier.padding(vertical = 12.dp), color = secondary)
                }
                items(visible, key = { "favorite:${it.id}" }) { item ->
                    val checked = item.id in checkedIds
                    PlaylistChoice(item, checked, secondary) { selected ->
                        selection = ArrayList(selection).apply {
                            if (selected) add(item.id) else remove(item.id)
                        }
                    }
                }
                if (creating && available.size > 3) item {
                    Row(Modifier.fillMaxWidth().clickable {
                        focus.clearFocus()
                        search = ""
                        expanded = !expanded
                    }.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (expanded) "Show less" else "See all ${available.size} favorites",
                            color = accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ChevronRight, null, tint = accent)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(onClick = dismiss, modifier = Modifier.weight(.85f)) {
                    Text(appText(R.string.action_cancel), color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
                Button(
                    onClick = {
                        attempted = true
                        if (playlist != null) save(playlist.copy(titles = playlist.titles + chosen))
                        else if (error == null && name.isNotBlank()) {
                            save(LibraryPlaylist(UUID.randomUUID().toString(), name.trim(), chosen))
                        }
                    },
                    enabled = creating || chosen.isNotEmpty(),
                    modifier = Modifier.weight(1f).heightIn(min = 40.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent,
                        contentColor = if (accent.luminance() > .18f) Color.Black else Color.White)
                ) {
                    Text(if (creating) "Create playlist" else "Add titles", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
private fun PlaylistChoice(item: MediaItem, selected: Boolean, secondary: Color, toggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(selected, role = Role.Checkbox, onValueChange = toggle)
        .heightIn(min = 48.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(84.dp, 39.dp).clip(RoundedCornerShape(7.dp)).background(CardElevated),
            contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Movie, null, tint = TextMuted)
            AsyncImage(item.backdropUrl ?: item.posterUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.Bold,
                fontSize = 14.sp, lineHeight = 18.sp)
            Text(listOfNotNull(item.year?.takeIf { it.isNotBlank() },
                item.mediaType.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }).joinToString(" · "),
                color = secondary, fontSize = 12.sp, lineHeight = 16.sp)
        }
        Icon(if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            null, Modifier.size(20.dp), tint = if (selected) LocalAppAccent.current.adaptive else secondary)
    }
}
