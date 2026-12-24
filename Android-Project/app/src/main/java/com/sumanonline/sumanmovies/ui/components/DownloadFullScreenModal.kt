package com.sumanonline.sumanmovies.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.data.models.*
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import com.sumanonline.sumanmovies.data.remote.allmovieshub.DirectFileProbe
import com.sumanonline.sumanmovies.ui.theme.LocalAnimationSpeedScale
import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.Locale

private val yellow = Color(0xFFFFC000)
private val tagPattern = Regex("""(?i)\b(blu[ .-]?ray|web[ .-]?dl|web[ .-]?rip|bdrip|hdtv|dvdrip)\b""")
private val pixels = Regex("""(?i)\b(4320|2160|1440|1080|900|720|576|540|480|360|240|144)p?\b""")

private fun quality(source: StreamSource): String {
    val q = source.quality.trim()
    if (q.contains("4K", true)) return "2160p"
    val number = pixels.find(q) ?: pixels.find(source.title.orEmpty())
    return when {
        number != null -> number.groupValues[1] + "p"
        q.equals("FHD", true) -> "1080p"
        q.equals("HD", true) -> "720p"
        source.category.isNotBlank() && source.category != "1080p" -> source.category
        source.format.equals("HLS", true) -> "HLS"
        else -> q.ifBlank { "Other" }
    }
}

private fun groupedDownloads(streams: List<StreamSource>): Map<String, List<StreamSource>> {
    val base = ProviderDomainManager.getBaseUrl("4KHDHub").trimEnd('/')
    val host = ProviderDomainManager.getHost("4KHDHub")
    return streams.asSequence().filter { source ->
        val catalog = source.title?.trim().orEmpty()
        val fourK = source.url.contains("4khdhub", true) || (host.isNotEmpty() && source.url.contains(host, true))
        source.isOnline && !(fourK && source.url.trimEnd('/').equals(base, true)) &&
            !((fourK || source.provider.equals("hdhub4u", true)) &&
                (catalog.equals("4K Movies", true) || catalog.equals("4K Movie", true)))
    }.flatMap { source ->
        if (source.mirrors.isEmpty()) sequenceOf(source)
        else source.mirrors.asSequence().filter { it.isOnline }.map { mirror ->
            source.copy(url = mirror.url, mirrorName = mirror.name, isLockerUrl = mirror.isLocker,
                mirrors = listOf(mirror))
        }
    }.filter { it.url.isNotBlank() }
        .distinctBy { Triple(it.url, it.headers, it.quality) }
        .groupBy(::quality).entries.sortedByDescending { it.key.removeSuffix("p").toIntOrNull() ?: 0 }
        .associate { it.key to it.value }
}

private fun sourceName(source: StreamSource): String {
    val host = Uri.parse(source.url).host.orEmpty().lowercase()
    return when {
        host.endsWith(".r2.dev") || host.endsWith(".r2.cloudflarestorage.com") -> "R2"
        host.contains("pixeldrain") -> "PixelDirect"
        else -> source.mirrorName.orEmpty().substringBefore("•").trim().ifBlank {
            host.removePrefix("www.").ifBlank { source.provider }
        }
    }
}

private fun formatSize(bytes: Long): String {
    val unit = when {
        bytes >= 1L.shl(30) -> "GB"
        bytes >= 1L.shl(20) -> "MB"
        else -> "KB"
    }
    val divisor = when (unit) { "GB" -> 1073741824.0; "MB" -> 1048576.0; else -> 1024.0 }
    return String.format(Locale.US, "%.2f", bytes / divisor).trimEnd('0').trimEnd('.') + " " + unit
}

private data class DownloadFile(val name: String?, val size: String?)

// Scope resolved URLs and file headers to this provider session. Scrolling a row
// out of view and back in must not start another request for the same file.
private class DownloadFiles(
    private val scope: CoroutineScope,
    private val resolve: suspend (StreamSource) -> StreamSource?
) {
    private val slots = Semaphore(3)
    private val requests = mutableMapOf<StreamSource, Deferred<StreamSource?>>()
    private val metadata = mutableMapOf<StreamSource, Deferred<DownloadFile>>()

    // A tap waits for URL resolution, never for a slow filename/size probe.
    suspend fun direct(source: StreamSource): StreamSource? {
        val request = requests.getOrPut(source) {
            scope.async {
                try {
                    slots.withPermit { withTimeoutOrNull(30_000) { resolve(source) } }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
            }
        }
        val result = request.await()
        if (result == null && requests[source] === request) requests.remove(source)
        return result
    }

    suspend fun load(source: StreamSource): DownloadFile? {
        val direct = direct(source) ?: return null
        return metadata.getOrPut(source) {
            scope.async {
                val playlist = direct.format.equals("HLS", true) ||
                    direct.url.substringBefore('?').endsWith(".m3u8", true)
                val info = if (playlist) null else try {
                    DirectFileProbe.lookup(direct.url, direct.headers)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                val name = info?.name ?: DirectFileProbe.hint(direct.url)
                    ?: direct.title?.takeIf(String::isNotBlank)
                val bytes = info?.bytes ?: direct.sizeBytes?.takeIf { it > 0 }
                val size = bytes?.let(::formatSize) ?: direct.sizeFormatted?.takeIf(String::isNotBlank)
                DownloadFile(name, size)
            }
        }.await()
    }
}

private fun copyLink(context: Context, url: String) {
    val message = try {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Direct download link", url))
        "Direct link copied"
    } catch (_: Exception) {
        "Couldn’t copy the link"
    }
    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
}

@Immutable
private data class DownloadColors(
    val dark: Boolean,
    val ink: Color,
    val muted: Color,
    val border: Color,
    val card: Color,
    val track: Color
)

@Composable
fun DownloadFullScreenModal(
    server: StreamingServer,
    pageTitle: String,
    streams: List<StreamSource>,
    isLoading: Boolean,
    serverStates: Map<StreamingServer, ServerState> = emptyMap(),
    isAnime: Boolean = false,
    resolvingStreamUrl: String? = null,
    expandingMirrorUrls: Set<String> = emptySet(),
    onExpandStreamMirrors: ((StreamSource) -> Unit)? = null,
    onSelectServer: (StreamingServer) -> Unit,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onDownloadStream: (StreamSource, StreamMirror?) -> Unit,
    resolveDownload: suspend (StreamSource) -> StreamSource?
) {
    val dark = LocalThemeIsDark.current
    val scheme = MaterialTheme.colorScheme
    val colors = if (dark) DownloadColors(true, Color.White, Color(0xFFBABAC2), Color(0xFF48484D),
        Color(0xFF0D0D0E), Color(0xFF454546))
    else DownloadColors(false, scheme.onBackground, scheme.onSurfaceVariant, scheme.outline,
        scheme.surface, scheme.surfaceVariant)
    val groups = remember(streams) { groupedDownloads(streams) }
    val state = serverStates[server]
    val loading = isLoading
    val providers = remember(server, isAnime) {
        buildList {
            add(StreamingServer.HISTREAM)
            add(StreamingServer.FOURKHDHUB)
            add(StreamingServer.HDHUB4U)
            add(StreamingServer.PLAY4U)
            add(StreamingServer.MOVIEBOX)
            if (isAnime) add(StreamingServer.REANIME)
            add(StreamingServer.NXSHA)
            add(StreamingServer.ALLMOVIESHUB)
            if (!contains(server)) add(server)
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false
    )) {
        Surface(Modifier.fillMaxSize(), color = if (dark) Color.Black else scheme.background,
            contentColor = colors.ink) {
            Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                Column(Modifier.widthIn(max = 720.dp).fillMaxSize().padding(horizontal = 12.dp)) {
                    Row(Modifier.fillMaxWidth().height(68.dp).padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(R.drawable.sumanmovies_download_banner), "SumanMovies",
                            Modifier.fillMaxWidth(0.52f).aspectRatio(2140f / 542f))
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close downloads", Modifier.size(25.dp)) }
                    }
                    val listState = rememberLazyListState()
                    val scope = rememberCoroutineScope()
                    val context = LocalContext.current
                    val files = key(server, pageTitle, loading) {
                        val session = rememberCoroutineScope()
                        remember { DownloadFiles(session, resolveDownload) }
                    }
                    var processing by remember { mutableStateOf<String?>(null) }
                    val busy = processing ?: resolvingStreamUrl
                    LazyColumn(Modifier.weight(1f), state = listState,
                        contentPadding = PaddingValues(bottom = 22.dp)) {
                        item("provider") {
                            ProviderHeader(pageTitle, colors, server, providers, state, busy == null) { next ->
                                if (next == server) {
                                    if (!loading) onRefresh()
                                } else onSelectServer(next)
                            }
                        }
                        when {
                            loading -> item("loading") { DownloadSkeleton(colors) }
                            groups.isEmpty() -> item("empty") {
                                Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("No download links", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    Text(state?.errorMessage?.takeIf(String::isNotBlank) ?: "Try another provider or refresh the links.",
                                        Modifier.padding(vertical = 12.dp), color = colors.muted)
                                    Button(onClick = onRefresh, colors = ButtonDefaults.buttonColors(
                                        containerColor = yellow, contentColor = Color.Black)) { Text("Retry") }
                                }
                            }
                            else -> groups.forEach { (quality, rows) ->
                                item("${server.id}:$quality") {
                                    DownloadGroup(quality, rows, colors, busy, expandingMirrorUrls,
                                        if (server == StreamingServer.HDHUB4U) onExpandStreamMirrors else null,
                                        files, onAction = { source, share ->
                                            if (processing == null && resolvingStreamUrl == null) {
                                                processing = source.url
                                                scope.launch {
                                                    try {
                                                        val direct = files.direct(source)
                                                        ensureActive()
                                                        when {
                                                            direct == null -> Toast.makeText(context,
                                                                "Couldn’t get a direct link. Try another source.", Toast.LENGTH_SHORT).show()
                                                            share -> copyLink(context, direct.url)
                                                            else -> onDownloadStream(direct, null)
                                                        }
                                                    } finally {
                                                        processing = null
                                                    }
                                                }
                                            }
                                        })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProviderHeader(
    title: String, colors: DownloadColors, server: StreamingServer, providers: List<StreamingServer>,
    state: ServerState?, enabled: Boolean, select: (StreamingServer) -> Unit
) {
    val status = state?.status
    val context = LocalContext.current
    val connected = remember(server, status, context) {
        val network = context.getSystemService(ConnectivityManager::class.java)
        network?.getNetworkCapabilities(network.activeNetwork)
            ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    }
    val online = ((status == null || status == ServerAvailability.CHECKING) && connected) ||
        status == ServerAvailability.AVAILABLE || status == ServerAvailability.CONTENT_UNAVAILABLE ||
        status == ServerAvailability.NOT_FOUND
    val indicator = when {
        online -> if (colors.dark) Color(0xFF34D064) else Color(0xFF087338)
        status == ServerAvailability.OFFLINE || !connected -> if (colors.dark) Color(0xFFFF9090) else Color(0xFFAD2323)
        else -> colors.muted
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 5.dp)) {
        Text("Download links", Modifier.semantics { heading() }, fontSize = 27.sp, lineHeight = 32.sp,
            fontWeight = FontWeight.ExtraBold)
        Text(title, fontSize = 18.sp, lineHeight = 23.sp, color = colors.muted,
            fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Row(Modifier.fillMaxWidth().padding(top = 13.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("Provider", Modifier.weight(1f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Box(Modifier.size(7.dp).background(indicator, CircleShape))
            Spacer(Modifier.width(6.dp))
            Text(when {
                online -> "Online"
                status == ServerAvailability.OFFLINE || !connected -> "Offline"
                else -> "Checking"
            }, color = indicator, fontSize = 14.sp)
        }
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val width = ((maxWidth - 18.dp) / 3).coerceAtLeast(96.dp)
            val index = providers.indexOf(server).coerceAtLeast(0)
            val fitsThree = maxWidth >= 306.dp
            val target = if (index < 3 && fitsThree) 0 else index
            val scroll = rememberLazyListState(initialFirstVisibleItemIndex = target)
            LaunchedEffect(server) {
                val layout = scroll.layoutInfo
                if (layout.visibleItemsInfo.none { it.index == index && it.offset >= 0 &&
                        it.offset + it.size <= layout.viewportEndOffset }) {
                    scroll.animateScrollToItem(target)
                }
            }
            LazyRow(state = scroll, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                itemsIndexed(providers, key = { _, item -> item.id }) { _, provider ->
                    val active = provider == server
                    val shape = RoundedCornerShape(9.dp)
                    val label = when (provider) {
                        StreamingServer.FOURKHDHUB -> "4KHub4U"
                        StreamingServer.HDHUB4U -> "HDHub4U"
                        else -> provider.displayName
                    }
                    Box(Modifier.width(width).heightIn(min = 47.dp).semantics { selected = active }
                        .clickable(enabled = enabled, role = Role.Tab,
                            onClickLabel = if (active) "Refresh $label" else "Select $label") { select(provider) },
                        contentAlignment = Alignment.Center) {
                        Box(Modifier.fillMaxWidth().heightIn(min = 36.dp)
                            .background(if (active) yellow.copy(alpha = 0.17f) else colors.ink.copy(alpha = 0.08f), shape)
                            .border(if (active) 1.3.dp else 0.9.dp,
                                if (active) yellow else colors.muted.copy(alpha = 0.48f), shape)
                            .padding(horizontal = 3.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
                            Text(label, fontSize = 14.sp, lineHeight = 17.sp,
                                color = if (!active) colors.muted else if (colors.dark) Color(0xFFFFD04B) else Color(0xFF784700),
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                        }
                    }
                }
            }
        }
        HorizontalDivider(Modifier.padding(top = 11.dp, bottom = 18.dp),
            color = colors.muted.copy(alpha = 0.66f))
    }
}

@Composable
private fun QualityPanel(colors: DownloadColors, header: @Composable () -> Unit,
                         body: (@Composable ColumnScope.() -> Unit)?) {
    val outline = RoundedCornerShape(14.dp)
    val inset = RoundedCornerShape(10.dp)
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)
        .border(0.9.dp, colors.border, outline).padding(horizontal = 9.dp)) {
        header()
        if (body != null) {
            Column(Modifier.fillMaxWidth().clip(inset).background(colors.card)
                .border(0.9.dp, colors.border, inset), content = body)
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun DownloadGroup(
    quality: String, rows: List<StreamSource>, colors: DownloadColors, busy: String?,
    expanding: Set<String>, expand: ((StreamSource) -> Unit)?, files: DownloadFiles,
    onAction: (StreamSource, Boolean) -> Unit
) {
    var open by rememberSaveable { mutableStateOf(true) }
    val tag = remember(rows) {
        rows.map {
            tagPattern.find(it.title.orEmpty() + " " + it.label)?.value
                ?: it.sourceQualityTag?.trim()?.takeIf(String::isNotBlank)
        }.distinctBy { it?.lowercase() }.singleOrNull()
    }
    val rotation by animateFloatAsState(if (open) 180f else 0f,
        tween((180 * LocalAnimationSpeedScale.current).toInt().coerceAtLeast(0)), label = "Download group")
    QualityPanel(colors, header = {
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp)
            .semantics { heading(); stateDescription = if (open) "Expanded" else "Collapsed" }
            .clickable(role = Role.Button) { open = !open }.padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(quality, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp)
            Spacer(Modifier.width(9.dp))
            Text(tag.orEmpty(), Modifier.weight(1f), fontSize = 14.sp, color = colors.muted,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (rows.size == 1) "1 link" else "${rows.size} links", color = colors.muted, fontSize = 14.sp)
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(20.dp).rotate(rotation))
        }
    }, body = if (!open) null else {
        {
            rows.forEachIndexed { index, source ->
                if (index != 0) LinkDivider(colors)
                key(source.url, index) {
                    if (expand != null && source.mirrors.isEmpty() && source.isLockerUrl) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).clickable(
                            enabled = busy == null && source.url !in expanding, role = Role.Button
                        ) { expand(source) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(source.title ?: source.label, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(if (source.url in expanding) "Finding mirrors…" else "Show mirrors",
                                    fontSize = 13.sp, color = colors.muted)
                            }
                            Icon(Icons.Default.KeyboardArrowDown, null)
                        }
                    } else DownloadRow(source, files, colors, busy, onAction)
                }
            }
        }
    })
}

@Composable
private fun LinkDivider(colors: DownloadColors) {
    HorizontalDivider(Modifier.padding(horizontal = 6.dp), thickness = 0.8.dp,
        color = colors.muted.copy(alpha = 0.54f))
}

@Composable
private fun DownloadRow(
    source: StreamSource, files: DownloadFiles, colors: DownloadColors, busy: String?,
    onAction: (StreamSource, Boolean) -> Unit
) {
    var file by remember(source, files) { mutableStateOf<DownloadFile?>(null) }
    var pending by remember(source, files) { mutableStateOf(true) }
    LaunchedEffect(source, files) {
        file = files.load(source)
        pending = false
    }
    val name = file?.name ?: source.title?.takeIf(String::isNotBlank)
        ?: source.label.ifBlank { "${source.quality} ${source.format}" }
    val size = file?.size ?: source.sizeFormatted
    val host = remember(source) { sourceName(source) }
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(start = 12.dp, end = 1.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
            Text(name, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!size.isNullOrBlank()) {
                    Text(size, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp)
                    Text("  ·  ", color = colors.muted, fontSize = 13.sp)
                } else if (pending) {
                    Spacer(Modifier.padding(end = 6.dp).size(40.dp, 9.dp).background(colors.track, CircleShape))
                }
                Text(host, color = colors.muted, fontSize = 13.sp, lineHeight = 16.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(onClick = { onAction(source, false) }, enabled = busy == null, modifier = Modifier.size(42.dp)) {
            Box(Modifier.size(33.dp).background(yellow, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                if (busy == source.url) CircularProgressIndicator(Modifier.size(18.dp), color = Color.Black, strokeWidth = 2.dp)
                else Icon(Icons.Default.Download, "Download $name from $host", Modifier.size(23.dp), tint = Color.Black)
            }
        }
        IconButton(onClick = { onAction(source, true) }, enabled = busy == null, modifier = Modifier.size(41.dp)) {
            Icon(Icons.Default.Share, "Copy direct link for $name from $host", Modifier.size(21.dp),
                tint = if (busy == null) colors.ink else colors.muted)
        }
    }
}

@Composable
private fun DownloadSkeleton(colors: DownloadColors) {
    val speed = LocalAnimationSpeedScale.current
    val sweep = if (speed > 0f) rememberInfiniteTransition(label = "Download placeholders").animateFloat(
        initialValue = -0.6f, targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween((1150 * speed).toInt().coerceAtLeast(1), easing = LinearEasing)),
        label = "Loading download links"
    ) else null
    Column(Modifier.clearAndSetSemantics {
        contentDescription = "Loading download links"
        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
    }.drawWithContent {
        drawContent()
        if (sweep != null) {
            val x = size.width * sweep.value
            val radius = size.width * 0.28f
            drawRect(Brush.linearGradient(
                listOf(Color.Transparent, colors.ink.copy(alpha = 0.09f), Color.Transparent),
                Offset(x - radius, 0f), Offset(x + radius, radius)
            ))
        }
    }) {
        listOf(3, 1).forEach { count ->
            QualityPanel(colors, header = {
                Row(Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 5.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Spacer(Modifier.size(62.dp, 18.dp).background(colors.track, RoundedCornerShape(6.dp)))
                    Spacer(Modifier.padding(start = 8.dp).size(44.dp, 13.dp).background(colors.track, CircleShape))
                    Spacer(Modifier.weight(1f))
                    Spacer(Modifier.size(42.dp, 13.dp).background(colors.track, CircleShape))
                    Icon(Icons.Default.KeyboardArrowUp, null, Modifier.padding(start = 8.dp).size(20.dp), tint = colors.track)
                }
            }) {
                repeat(count) { index ->
                    if (index > 0) LinkDivider(colors)
                    Row(Modifier.fillMaxWidth().height(72.dp).padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.9f, 0.74f, 0.35f).forEach { fraction ->
                                Spacer(Modifier.fillMaxWidth(fraction).height(12.dp).background(colors.track, CircleShape))
                            }
                        }
                        repeat(2) {
                            Spacer(Modifier.padding(start = 9.dp).size(31.dp).background(colors.track, RoundedCornerShape(8.dp)))
                        }
                    }
                }
            }
        }
    }
}
