package com.sumanonline.sumanmovies.ui.screens.library

import com.sumanonline.sumanmovies.ui.theme.contrastInk
import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.R
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.DocumentsContract
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.download.ApkInstaller
import com.sumanonline.sumanmovies.data.local.entities.DownloadEntity
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.ui.theme.*
import org.json.JSONObject

private val inactiveTabColor: Color @Composable get() = TextSecondary
internal val libraryRed = Color(0xFFFF514B)

@Composable
fun LibraryScreen(
    viewModel: LibraryViewModel,
    onMediaClick: (MediaItem) -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onMangaClick: (com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonBookmark) -> Unit = {},
    onPlayDownload: (MediaItem, StreamSource, Int, Int) -> Unit = { _, _, _, _ -> }
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(state.selectedTab) {
        if (state.selectedTab == LibraryTab.FAVORITES) viewModel.refreshMangaBookmarks()
    }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val accent = LocalAppAccent.current.adaptive
    val favoritesScroll = rememberLazyListState()
    val downloadsScroll = rememberLazyListState()
    fun closeSearch() {
        searching = false
        query = ""
    }
    var playlistId by rememberSaveable { mutableStateOf<String?>(null) }
    val playlist = state.playlists.firstOrNull { it.id == playlistId }
    val owner = state.playlistOwner
    val container = modifier.fillMaxSize().background(BgDark)
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    LaunchedEffect(owner, playlistId, playlist?.id, state.selectedTab) {
        if (state.selectedTab != LibraryTab.FAVORITES || (owner != null && playlist == null)) playlistId = null
    }
    if (playlist != null && owner != null && state.selectedTab == LibraryTab.FAVORITES) {
        key(owner, playlist.id) {
            PlaylistPage(playlist, owner, state, viewModel, container, { playlistId = null }, onMediaClick)
        }
        return
    }
    BackHandler(searching) { closeSearch() }
    Column(container.padding(horizontal = 13.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (searching) {
                OutlinedTextField(query, { query = it }, Modifier.weight(1f), singleLine = true,
                    placeholder = { Text("Search library") },
                    trailingIcon = { IconButton(onClick = ::closeSearch) { Icon(Icons.Default.Close, "Close search") } })
            } else {
                Text(appText(R.string.ui_library), Modifier.weight(1f).padding(start = 6.dp), color = TextPrimary,
                    fontWeight = FontWeight.Bold, fontSize = 29.sp)
                IconButton(onClick = { searching = true }) { Icon(Icons.Default.Search, "Search library", tint = TextPrimary) }
            }
            IconButton(onClick = onSettings) { Icon(Icons.Outlined.Settings, appText(R.string.ui_settings), tint = TextPrimary) }
        }
        Row {
            LibraryTab.entries.forEach { tab ->
                val selected = state.selectedTab == tab
                Tab(selected, onClick = { viewModel.selectTab(tab) }, modifier = Modifier.weight(1f)) {
                    Text(if (tab == LibraryTab.FAVORITES) appText(R.string.ui_favorites) else appText(R.string.ui_downloads),
                        Modifier.padding(vertical = 12.dp), fontSize = 17.sp, fontWeight = FontWeight.Bold,
                        color = if (selected) TextPrimary else inactiveTabColor)
                    Box(Modifier.fillMaxWidth().height(2.dp).background(if (selected) accent else Color.Transparent))
                }
            }
        }
        if (state.selectedTab == LibraryTab.DOWNLOADS) {
            DownloadList(state, query.trim(), downloadsScroll, viewModel, onPlayDownload)
        } else {
            FavoriteList(state, query.trim(), favoritesScroll, viewModel, onMediaClick, onMangaClick) { playlistId = it }
        }
    }
}

@Composable
internal fun LibraryHeading(title: String, count: Int? = null, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        if (count != null) Text("  $count", color = TextMuted, fontSize = 16.sp)
        Spacer(Modifier.weight(1f))
        action?.invoke()
    }
}


private enum class SortOrder(val label: String) { NEWEST("Newest first"), TITLE("Title"), SIZE("Largest first") }

private data class DownloadRow(val file: DownloadEntity, val status: String, val bytes: Long,
    val total: Long, val speed: Long, val fraction: Float?, val audio: Boolean, val format: String,
    val downloadedSegments: Int, val totalSegments: Int, val failureReason: String?)

@Composable
private fun DownloadList(
    state: LibraryUiState, query: String, scroll: LazyListState, viewModel: LibraryViewModel,
    play: (MediaItem, StreamSource, Int, Int) -> Unit
) {
    val accent = LocalAppAccent.current.adaptive
    var filter by rememberSaveable { mutableStateOf("All") }
    var sort by rememberSaveable { mutableStateOf(SortOrder.NEWEST) }
    var menu by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<DownloadEntity?>(null) }
    val fileInfo = remember(state.downloads) {
        state.downloads.associate { file ->
            file.id to (isAudioDownload(file.headersJson, file.localFilePath, file.streamUrl) to
                extractDownloadFormat(file.headersJson, file.streamUrl, file.localFilePath))
        }
    }
    val rows = remember(state.downloads, state.progressMap) {
        state.downloads.map { file ->
            val (audio, format) = fileInfo.getValue(file.id)
            val live = state.progressMap[file.id]
            val status = live?.status ?: file.status
            val total = live?.totalBytes?.takeIf { it > 0 } ?: file.fileSizeBytes
            val bytes = if (status == "COMPLETED" && total > 0) total else live?.downloadedBytes ?: file.downloadedBytes
            val fraction = when {
                status == "FETCHING_PLAYLIST" || status == "MERGING" -> null
                live != null && live.totalSegments > 0 -> live.downloadedSegments.toFloat() / live.totalSegments
                total > 0 -> bytes.toFloat() / total
                else -> null
            }
            DownloadRow(file, status, bytes.coerceAtLeast(0), total, live?.speedBytesPerSec ?: 0,
                fraction?.coerceIn(0f, 1f), audio, format,
                live?.downloadedSegments ?: 0, live?.totalSegments ?: 0, live?.failureReason ?: file.failureReason)
        }
    }
    val visible = rows.filter { row ->
        row.file.title.contains(query, true) && when (filter) {
            "Video" -> !row.audio && row.file.mediaType != "APP_UPDATE"
            "Audio" -> row.audio
            else -> true
        }
    }.sortedWith(when (sort) {
        SortOrder.NEWEST -> compareByDescending<DownloadRow> { it.file.createdAt }
        SortOrder.TITLE -> compareBy<DownloadRow> { it.file.title.lowercase() }
        SortOrder.SIZE -> compareByDescending<DownloadRow> { maxOf(it.total, it.bytes) }
    })
    val (saved, active) = visible.partition { it.status == "COMPLETED" }
    LazyColumn(state = scroll, contentPadding = PaddingValues(vertical = 14.dp)) {
        item(key = "storage") { StorageCard(rows.sumOf { it.bytes }) }
        item(key = "filters") {
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All", "Video", "Audio").forEach { name ->
                        val selected = name == filter
                        Box(Modifier.heightIn(min = 48.dp).clickable { filter = name }, contentAlignment = Alignment.Center) {
                            Text(name, Modifier.clip(CircleShape).background(if (selected) accent else CardElevated)
                                .padding(horizontal = 18.dp, vertical = 7.dp),
                                color = if (selected) accent.contrastInk else TextSecondary, fontSize = 14.sp)
                        }
                    }
                }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.Sort, "Sort downloads", tint = TextPrimary) }
                    DropdownMenu(menu, { menu = false }) {
                        SortOrder.entries.forEach { order ->
                            DropdownMenuItem(text = { Text(order.label, color = if (sort == order) accent else TextPrimary) },
                                onClick = { sort = order; menu = false })
                        }
                    }
                }
            }
        }
        if (visible.isEmpty()) item {
            Text(if (rows.isEmpty()) "No downloads yet" else "No matching downloads",
                Modifier.padding(vertical = 24.dp), color = TextSecondary)
        }
        if (active.isNotEmpty()) item { LibraryHeading("Downloading", active.size) }
        items(active, key = { "active-" + it.file.id }) { row ->
            ActiveDownloadItem(row, viewModel) { deleting = row.file }
        }
        if (saved.isNotEmpty()) item { LibraryHeading("Saved", saved.size) }
        itemsIndexed(saved, key = { _, row -> "saved-" + row.file.id }) { index, row ->
            SavedDownloadItem(row, play) { deleting = row.file }
            if (index < saved.lastIndex) HorizontalDivider(color = BorderDark)
        }
    }
    deleting?.let { file ->
        AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete download?") },
            text = { Text("Remove “" + file.title + "” from this device?") },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text(appText(R.string.action_cancel)) } },
            confirmButton = { TextButton(onClick = { viewModel.deleteDownload(file); deleting = null }) {
                Text(appText(R.string.action_delete), color = libraryRed)
            } })
    }
}

@Composable
private fun StorageCard(used: Long) {
    val context = LocalContext.current
    val prefs = SumanMoviesApp.get().preferencesManager
    val autoDelete by prefs.autoDeleteWatchedDownloads.collectAsState()
    val accent = LocalAppAccent.current.adaptive
    val free by produceState<Long?>(null, context) {
        while (true) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching { android.os.StatFs((context.getExternalFilesDir(null) ?: context.filesDir).path).availableBytes }.getOrNull()
            }
            kotlinx.coroutines.delay(3000)
        }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardDark)
        .border(1.dp, BorderDark, RoundedCornerShape(12.dp)).padding(horizontal = 16.dp)) {
        Row(Modifier.padding(top = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Storage, null, tint = TextPrimary)
            Text(formatBytes(used) + " used", Modifier.weight(1f).padding(start = 10.dp),
                color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(free?.let { formatBytes(it) + " free" } ?: "—", color = TextSecondary, fontSize = 14.sp)
        }
        val fraction = free?.let { used.toFloat() / (used + it).coerceAtLeast(1) } ?: 0f
        Box(Modifier.padding(vertical = 14.dp).fillMaxWidth().height(8.dp).clip(CircleShape).background(TextMuted.copy(alpha = .4f))) {
            Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(accent))
        }
        HorizontalDivider(color = BorderDark)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Auto-delete watched episodes", Modifier.weight(1f), color = TextPrimary, fontSize = 14.sp)
            Switch(checked = autoDelete, onCheckedChange = prefs::setAutoDeleteWatchedDownloads,
                colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = accent.contrastInk))
        }
    }
}

@Composable
private fun ActiveDownloadItem(row: DownloadRow, vm: LibraryViewModel, delete: () -> Unit) {
    val file = row.file
    val accent = LocalAppAccent.current.adaptive
    val processing = row.status == "FETCHING_PLAYLIST" || row.status == "MERGING"
    val pause = processing || row.status == "DOWNLOADING"
    val description = remember(file, row.audio, row.format, processing, row.totalSegments > 0) {
        val hls = processing || row.totalSegments > 0 || row.format.equals("HLS", true)
        when {
            file.mediaType == "APP_UPDATE" -> "APK"
            row.audio -> row.format
            else -> {
                val quality = extractDisplayQuality(file.quality)
                val format = if (hls) "HLS" else row.format
                val provider = extractDownloadProvider(file.headersJson, file.mediaId, file.streamUrl)
                listOf(quality, format.takeUnless { quality.contains(it, ignoreCase = true) }, provider)
                    .filterNotNull().filter { it.isNotBlank() }.joinToString(" · ")
            }
        }
    }
    val shape = RoundedCornerShape(12.dp)
    val border = TextMuted.copy(alpha = .55f)
    val tint = when (row.status) {
        "PAUSED" -> TextSecondary
        "FAILED" -> libraryRed
        else -> accent
    }
    Column(
        Modifier.fillMaxWidth().padding(vertical = 5.dp)
            .background(SurfaceDark, shape).border(1.dp, border, shape)
            .padding(vertical = 12.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.width(if (row.audio) 58.dp else 72.dp).height(58.dp)
                    .clip(RoundedCornerShape(9.dp)).background(CardDark),
                contentAlignment = Alignment.Center
            ) {
                Icon(if (row.audio) Icons.Default.MusicNote else Icons.Default.FileDownload, null, tint = TextMuted)
                AsyncImage(file.posterUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            }
            Column(Modifier.weight(1f).padding(start = 11.dp)) {
                Text(file.title, color = TextPrimary, fontWeight = FontWeight.Bold,
                    fontSize = 16.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(description, Modifier.padding(top = 3.dp), color = TextSecondary,
                    fontSize = 12.sp, lineHeight = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            if (pause || row.status == "PAUSED" || row.status == "FAILED") {
                IconButton(onClick = { if (pause) vm.pauseDownload(file) else vm.resumeDownload(file) }) {
                    Icon(if (pause) Icons.Outlined.PauseCircle else Icons.Outlined.PlayCircle,
                        if (pause) "Pause" else "Resume", Modifier.size(32.dp), tint = accent)
                }
            }
            LibraryMenu(onDelete = delete)
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            val fraction = row.fraction
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically) {
                val size = formatBytes(row.bytes) + if (row.total > 0) " of " + formatBytes(row.total) else ""
                Text(size, Modifier.weight(1f), fontSize = 14.sp, lineHeight = 18.sp, color = TextPrimary)
                if (fraction != null) {
                    Text((fraction * 100).toInt().toString() + "%", color = tint,
                        fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 18.sp)
                }
            }
            val bar = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
            val track = TextMuted.copy(alpha = .42f)
            when {
                fraction != null -> Box(bar.background(track).progressSemantics(fraction)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(tint, CircleShape))
                }
                pause -> LinearProgressIndicator(modifier = bar, color = tint, trackColor = track)
                else -> Box(bar.background(track))
            }
            TransferDetails(row, tint)
        }
    }
}

@Composable
private fun TransferMetric(icon: ImageVector, text: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, Modifier.size(17.dp), tint = tint)
        Text(text, Modifier.padding(start = 6.dp), color = TextPrimary, fontSize = 12.sp, lineHeight = 17.sp)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransferDetails(row: DownloadRow, tint: Color) {
    val downloading = row.status == "DOWNLOADING"
    val showSpeed = downloading && row.speed > 0L
    if (showSpeed) {
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            TransferMetric(Icons.Default.ArrowDownward, formatSpeed(row.speed), tint)
            val seconds = (row.total - row.bytes) / row.speed
            if (seconds > 0) {
                val eta = when {
                    seconds >= 3600 -> (seconds / 3600).toString() + "h " + (seconds / 60 % 60) + "m"
                    seconds >= 60 -> (seconds / 60).toString() + "m " + (seconds % 60) + "s"
                    else -> seconds.toString() + "s"
                }
                TransferMetric(Icons.Outlined.Schedule, "$eta left", TextSecondary)
            }
        }
    }

    if (row.totalSegments == 0 && showSpeed) return
    HorizontalDivider(Modifier.padding(top = 12.dp, bottom = 9.dp), color = TextMuted.copy(alpha = .5f))
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (row.totalSegments > 0) {
            val segmentLabel = remember(row.downloadedSegments, row.totalSegments) {
                val numbers = java.text.NumberFormat.getIntegerInstance()
                numbers.format(row.downloadedSegments) + " of " + numbers.format(row.totalSegments) + " segments"
            }
            TransferMetric(Icons.Outlined.Layers, segmentLabel, TextSecondary)
        }
        val status = when (row.status) {
            "FETCHING_PLAYLIST" -> "Loading HLS playlist…"
            "MERGING" -> "Remuxing segments into MP4…"
            "FAILED" -> row.failureReason?.takeIf { it.isNotBlank() }?.let { "Failed: $it" } ?: "Failed"
            else -> row.status.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
        }
        val icon = when (row.status) {
            "PAUSED" -> Icons.Default.Pause
            "FAILED" -> Icons.Outlined.ErrorOutline
            "MERGING" -> Icons.Default.Sync
            "FETCHING_PLAYLIST" -> Icons.Default.FileDownload
            else -> Icons.Default.SignalCellularAlt
        }
        TransferMetric(icon, status, tint)
    }
}

@Composable
private fun SavedDownloadItem(row: DownloadRow,
    play: (MediaItem, StreamSource, Int, Int) -> Unit, delete: () -> Unit) {
    val file = row.file
    val context = LocalContext.current
    val apk = file.mediaType == "APP_UPDATE"
    val provider = remember(file.headersJson, file.mediaId, file.streamUrl) {
        extractDownloadProvider(file.headersJson, file.mediaId, file.streamUrl)
    }
    val format = if (!row.audio && !apk) savedVideoFormat(file.localFilePath, row.format) else row.format
    val quality = when {
        apk -> "APK"
        row.audio -> row.format
        else -> extractDisplayQuality(file.quality)
    }
    fun open() {
        if (apk) {
            ApkInstaller.installApk(context, file.localFilePath)
            return
        }
        val path = file.localFilePath
        if (path.isNullOrBlank()) {
            Toast.makeText(context, "Local file unavailable", Toast.LENGTH_SHORT).show()
            return
        }
        play(MediaItem(id = file.mediaId, title = file.title, posterUrl = file.posterUrl,
            mediaType = runCatching { MediaType.valueOf(file.mediaType) }.getOrDefault(MediaType.MOVIE)),
            StreamSource(quality = file.quality, format = format, url = path, label = file.quality, provider = "offline"),
            file.seasonNumber, file.episodeNumber)
    }
    Row(Modifier.fillMaxWidth().clickable(onClickLabel = if (apk) "Install" else "Play", onClick = ::open)
        .padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.fillMaxWidth(.27f).aspectRatio(1.28f)
            .clip(RoundedCornerShape(9.dp)).background(CardElevated), contentAlignment = Alignment.Center) {
            Icon(if (row.audio) Icons.Default.MusicNote else Icons.Default.FileDownload, null, tint = TextMuted)
            AsyncImage(model = file.posterUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            Icon(if (apk) Icons.Default.SystemUpdate else Icons.Default.PlayArrow, null,
                Modifier.size(26.dp).background(Color.Black.copy(alpha = .6f), CircleShape).padding(4.dp), tint = Color.White)
        }
        Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(file.title, fontWeight = FontWeight.Bold, color = TextPrimary, fontSize = 15.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, "Saved", Modifier.padding(end = 6.dp).size(15.dp), tint = Color(0xFF00DCA5))
                Text("$quality · ${formatBytes(row.bytes)}", color = TextSecondary, fontSize = 12.sp)
            }
            if (!apk && !row.audio) {
                val info = listOf(provider, format).filter { it.isNotBlank() && it != quality }
                if (info.isNotEmpty()) Text(info.joinToString(" · "), color = TextSecondary, fontSize = 12.sp)
            }
        }
        LibraryMenu(onDelete = delete) { close ->
            if (!apk) LibraryAction("Open in external player", Icons.AutoMirrored.Filled.OpenInNew) {
                close()
                openWithExternalPlayer(context, file.localFilePath)
            }
            LibraryAction("Open inside file manager", Icons.Outlined.FolderOpen) {
                close()
                openInFileManager(context, file.localFilePath)
            }
            if (apk) LibraryAction("Install", Icons.Default.SystemUpdate) { close(); open() }
        }
    }
}

private fun openInFileManager(context: Context, filePath: String?) {
    if (filePath.isNullOrBlank()) {
        Toast.makeText(context, "No local file available yet", Toast.LENGTH_SHORT).show()
        return
    }
    val file = java.io.File(filePath)
    val folder = file.parentFile ?: run {
        Toast.makeText(context, "Folder not found", Toast.LENGTH_SHORT).show()
        return
    }
    if (!folder.exists()) {
        Toast.makeText(context, "Folder not found on device", Toast.LENGTH_SHORT).show()
        return
    }

    val extRoot = Environment.getExternalStorageDirectory().absolutePath.trimEnd('/')
    val folderPath = folder.absolutePath.trimEnd('/')
    val relPath = if (folderPath.startsWith(extRoot)) {
        folderPath.removePrefix(extRoot).trimStart('/')
    } else {
        ""
    }

    val intents = buildList {
        if (relPath.isNotBlank()) {
            val docUri = DocumentsContract.buildDocumentUri(
                "com.android.externalstorage.documents",
                "primary:$relPath"
            )
            add(
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(docUri, DocumentsContract.Document.MIME_TYPE_DIR)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            )
            add(
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(docUri, "resource/folder")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            )
        }
        try {
            val fpUri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", folder)
            add(
                Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(fpUri, "resource/folder")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            )
        } catch (_: Exception) {}
        add(
            Intent(android.app.DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        )
    }

    for (intent in intents) {
        try {
            context.startActivity(intent)
            return
        } catch (_: Exception) {}
    }
    Toast.makeText(context, "No file manager app found", Toast.LENGTH_SHORT).show()
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 B"
    val kb = bytes / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format(java.util.Locale.US, "%.1f GB", gb)
        mb >= 1.0 -> String.format(java.util.Locale.US, "%.1f MB", mb)
        kb >= 1.0 -> String.format(java.util.Locale.US, "%.1f KB", kb)
        else -> "$bytes B"
    }
}

private fun formatSpeed(bytesPerSec: Long): String {
    if (bytesPerSec <= 0L) return ""
    val mb = bytesPerSec / (1024.0 * 1024.0)
    return if (mb >= 0.1) {
        String.format(java.util.Locale.US, "%.1f MB/s", mb)
    } else {
        val kb = bytesPerSec / 1024.0
        String.format(java.util.Locale.US, "%.0f KB/s", kb)
    }
}

private fun openWithExternalPlayer(context: Context, filePath: String?) {
    if (filePath.isNullOrBlank()) {
        Toast.makeText(context, "No local file available yet", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        val file = java.io.File(filePath)
        if (!file.exists()) {
            Toast.makeText(context, "Downloaded file not found on device", Toast.LENGTH_SHORT).show()
            return
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            val mime = when {
                filePath.endsWith(".mp3", ignoreCase = true) -> "audio/mpeg"
                filePath.endsWith(".m4a", ignoreCase = true) -> "audio/mp4"
                filePath.endsWith(".wav", ignoreCase = true) -> "audio/wav"
                filePath.endsWith(".flac", ignoreCase = true) -> "audio/flac"
                filePath.endsWith(".ogg", ignoreCase = true) || filePath.endsWith(".opus", ignoreCase = true) -> "audio/ogg"
                filePath.endsWith(".aac", ignoreCase = true) -> "audio/aac"
                filePath.endsWith(".mkv", ignoreCase = true) -> "video/x-matroska"
                else -> "video/*"
            }
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Play with External Player")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    } catch (e: Exception) {
        Toast.makeText(context, "Error opening player: ${e.message}", Toast.LENGTH_SHORT).show()
    }
}

private fun extractDisplayQuality(rawQuality: String): String {
    val q = rawQuality.trim()
    val match = Regex("""(4K|2160p?|1080p?|720p?|480p?|360p?)""", RegexOption.IGNORE_CASE).find(q)
    return when {
        match != null -> {
            val matched = match.value.lowercase()
            when {
                matched.startsWith("4k") || matched.startsWith("2160") -> "4K"
                matched.startsWith("1080") -> "1080p"
                matched.startsWith("720") -> "720p"
                matched.startsWith("480") -> "480p"
                matched.startsWith("360") -> "360p"
                else -> match.value.uppercase()
            }
        }
        q.contains("fhd", ignoreCase = true) -> "1080p"
        q.contains("hd", ignoreCase = true) -> "720p"
        q.isNotBlank() -> q
        else -> "HD"
    }
}

internal fun savedVideoFormat(path: String?, sourceFormat: String): String {
    val extension = path.orEmpty().substringBefore('?').substringBefore('#').substringAfterLast('.', "").uppercase()
    return when (extension) {
        "MP4", "MKV", "WEBM", "TS", "M4V", "MOV" -> extension
        else -> sourceFormat
    }
}

private fun extractDownloadProvider(headersJson: String?, mediaId: String, streamUrl: String): String {
    if (!headersJson.isNullOrBlank()) {
        try {
            val json = JSONObject(headersJson)
            val p = json.optString("__stream_provider", "").trim()
            if (p.isNotBlank()) {
                return normalizeProviderName(p)
            }
        } catch (_: Exception) {}
    }

    if (mediaId.contains(":")) {
        val p = mediaId.substringBefore(":").trim()
        if (p.isNotBlank() && !p.equals("tmdb", ignoreCase = true) && !p.equals("imdb", ignoreCase = true)) {
            return normalizeProviderName(p)
        }
    }

    val lowerUrl = streamUrl.lowercase()
    return when {
        lowerUrl.contains("play4u") || lowerUrl.contains("p4u") -> "Play4U"
        lowerUrl.contains("4khdhub") || lowerUrl.contains("hubcloud") || lowerUrl.contains("streamwish") -> "4KHDHub"
        lowerUrl.contains("hdhub4u") -> "HDHub4u"
        lowerUrl.contains("dramachi") -> "Dramachi"
        lowerUrl.contains("histream") -> "HiStream"
        lowerUrl.contains("vegamoviez") -> "VegaMoviez"
        lowerUrl.contains("moviebox") || lowerUrl.contains("mbcdn") || lowerUrl.contains("fshvd") -> "MovieBox"
        else -> ""
    }
}

private fun normalizeProviderName(raw: String): String {
    val lower = raw.trim().lowercase()
    return when {
        lower == "moviebox" || lower.contains("moviebox") -> "MovieBox"
        lower == "play4u" || lower.contains("play4u") -> "Play4U"
        lower == "fourkhdhub" || lower == "4khdhub" || lower.contains("4khd") -> "4KHDHub"
        lower == "hdhub4u" || lower.contains("hdhub") -> "HDHub4u"
        lower == "dramachi" || lower.contains("dramachi") -> "Dramachi"
        lower == "histream" || lower.contains("histream") -> "HiStream"
        lower == "vegamoviez" || lower.contains("vegamoviez") -> "VegaMoviez"
        lower == "tv" -> "Live TV"
        lower == "offline" -> "Offline"
        else -> raw.trim().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
    }
}

private fun extractDownloadFormat(headersJson: String?, streamUrl: String, localFilePath: String?): String {
    val lowerUrl = streamUrl.lowercase()
    val lowerPath = localFilePath?.lowercase() ?: ""

    if (!headersJson.isNullOrBlank()) {
        try {
            val json = JSONObject(headersJson)
            val f = json.optString("__stream_format", "").trim()
            if (f.isNotBlank()) {
                val upper = f.uppercase()
                return when {
                    upper.contains("APK") -> "APK"
                    upper.contains("MP3") -> "MP3"
                    upper.contains("M4A") -> "M4A"
                    upper.contains("FLAC") -> "FLAC"
                    upper.contains("WAV") -> "WAV"
                    upper.contains("OGG") -> "OGG"
                    upper.contains("OPUS") -> "OPUS"
                    upper.contains("AAC") -> "AAC"
                    upper.contains("WEBM") -> "WEBM"
                    upper.contains("MKV") -> "MKV"
                    upper.contains("HLS") || upper.contains("M3U8") -> "HLS"
                    upper.contains("DASH") || upper.contains("MPD") -> "DASH"
                    upper.contains("MP4") -> "MP4"
                    upper.contains("DIRECT") -> if (lowerPath.endsWith(".mkv") || lowerUrl.contains(".mkv")) "MKV" else "MP4"
                    else -> upper
                }
            }
        } catch (_: Exception) {}
    }

    return when {
        lowerUrl.contains(".m3u8") || lowerUrl.contains("/hls/") -> "HLS"
        lowerUrl.contains(".mpd") || lowerUrl.contains("/dash/") -> "DASH"
        lowerPath.endsWith(".apk") || lowerUrl.endsWith(".apk") -> "APK"
        lowerPath.endsWith(".mp3") || lowerUrl.contains(".mp3") -> "MP3"
        lowerPath.endsWith(".m4a") || lowerUrl.contains(".m4a") -> "M4A"
        lowerPath.endsWith(".flac") || lowerUrl.contains(".flac") -> "FLAC"
        lowerPath.endsWith(".wav") || lowerUrl.contains(".wav") -> "WAV"
        lowerPath.endsWith(".ogg") || lowerUrl.contains(".ogg") -> "OGG"
        lowerPath.endsWith(".opus") || lowerUrl.contains(".opus") -> "OPUS"
        lowerPath.endsWith(".aac") || lowerUrl.contains(".aac") -> "AAC"
        lowerPath.endsWith(".webm") || lowerUrl.contains(".webm") -> "WEBM"
        lowerPath.endsWith(".mkv") || lowerUrl.contains(".mkv") -> "MKV"
        lowerPath.endsWith(".mp4") || lowerUrl.contains(".mp4") -> "MP4"
        else -> "MP4"
    }
}

private fun isAudioDownload(headersJson: String?, localFilePath: String?, streamUrl: String): Boolean {
    val lp = localFilePath.orEmpty().lowercase()
    val lu = streamUrl.lowercase()
    val audioExts = listOf(".mp3", ".m4a", ".wav", ".flac", ".ogg", ".opus", ".aac")
    if (audioExts.any { lp.endsWith(it) || lu.contains(it) }) return true
    if (!headersJson.isNullOrBlank()) {
        try {
            val json = JSONObject(headersJson)
            if (json.optString("__music_tag", "") == "1") return true
            if (json.optString("__ytdl_media_kind", "").equals("Audio", ignoreCase = true)) return true
            val fmt = json.optString("__stream_format", "").uppercase()
            if (fmt in setOf("MP3", "M4A", "WAV", "FLAC", "OGG", "OPUS", "AAC")) return true
        } catch (_: Exception) {}
    }
    return false
}

