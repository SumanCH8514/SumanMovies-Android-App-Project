package com.sumanonline.sumanmovies.ui.screens.details

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sumanonline.sumanmovies.data.models.*
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import com.sumanonline.sumanmovies.ui.components.rememberDirectFileInfo
import com.sumanonline.sumanmovies.ui.theme.LocalAnimationSpeedScale
import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle

private val gold = Color(0xFFFFB400)
private val resolution = Regex("""(?i)\b(4320|2160|1440|1080|900|720|576|540|480|360|240|144)p?\b""")
private val releaseTag = Regex("""(?i)\b(blu[ .-]?ray|web[ .-]?dl|web[ .-]?rip|bdrip|hdtv|dvdrip)\b""")

private val reportedSize = Regex("""(?i)\b\d+(?:[.,]\d+)?\s*(?:GiB|MiB|GB|MB)\b""")

private data class Link(val stream: StreamSource, val mirror: StreamMirror?) {
    val url = mirror?.url ?: stream.url
    private val domain = extractStreamHostLabel(url)
    val host = mirror?.name?.takeIf { it.isNotBlank() }
        ?: domain?.takeIf { it == "R2" || it == "PixelDirect" || it == "GoogleDirect" }
        ?: stream.mirrorName?.substringBefore("•")?.trim()?.takeIf { it.isNotBlank() }
        ?: domain ?: stream.provider.ifBlank { "Stream" }
}

private data class LinkGroup(val quality: String, val tag: String?, val links: List<Link>)

private fun groupLinks(server: StreamingServer, streams: List<StreamSource>): List<LinkGroup> {
    if (streams.isEmpty()) return emptyList()
    val base = ProviderDomainManager.getBaseUrl("4KHDHub").trimEnd('/')
    val host = ProviderDomainManager.getHost("4KHDHub")
    val links = mutableListOf<Link>()
    for (stream in streams) {
        if (!stream.isOnline || !stream.isStreamable) continue
        val catalog = stream.title?.trim().orEmpty()
        val fourK = stream.url.contains("4khdhub", true) || (host.isNotBlank() && stream.url.contains(host, true))
        if (fourK && stream.url.trimEnd('/').equals(base, true)) continue
        if ((fourK || stream.provider.equals("hdhub4u", true)) &&
            (catalog.equals("4K Movies", true) || catalog.equals("4K Movie", true))) continue
        if (stream.mirrors.isEmpty()) {
            if (stream.url.isNotBlank() && stream.canStream()) links.add(Link(stream, null))
        } else {
            for (mirror in stream.mirrors) {
                if (mirror.isOnline && mirror.url.isNotBlank() && stream.copy(url = mirror.url).canStream()) {
                    links.add(Link(stream, mirror))
                }
            }
        }
    }
    return links.distinctBy { Triple(it.url, it.stream.headers, it.stream.quality) }
        .groupBy { link ->
            val stream = link.stream
            val q = stream.quality.trim()
            val pixels = resolution.find(q)?.groupValues?.get(1)
            when {
                pixels != null -> "${pixels}p"
                q.equals("4K", true) -> "2160p"
                else -> stream.getDisplayCategory(server).ifBlank { "Other" }
            }
        }.map { (quality, rows) ->
            val tags = rows.map { link ->
                val stream = link.stream
                stream.sourceQualityTag?.trim()?.takeIf(String::isNotEmpty)
                    ?: releaseTag.find(stream.title.orEmpty())?.value
                    ?: "HLS".takeIf { stream.format.equals("HLS", true) }
            }.distinctBy { it?.lowercase() }
            LinkGroup(quality, tags.singleOrNull(), rows)
        }.sortedByDescending { group ->
            resolution.find(group.quality)?.groupValues?.get(1)?.toIntOrNull() ?: when (group.quality) {
                "4K" -> 2160
                "FHD" -> 1080
                "HD" -> 720
                "SD" -> 480
                else -> 0
            }
        }
}

@Composable
internal fun StreamLinksModal(
    server: StreamingServer,
    details: MediaDetails,
    streams: List<StreamSource>,
    serverState: ServerState?,
    fallbackServers: List<StreamingServer>,
    isLoading: Boolean,
    resolvingStreamUrl: String?,
    onDismiss: () -> Unit,
    onRefresh: () -> Unit,
    onSwitchServer: (StreamingServer) -> Unit,
    onPlayStream: (StreamSource, StreamMirror?) -> Unit
) {
    val groups = remember(server, streams) { groupLinks(server, streams) }
    val dark = LocalThemeIsDark.current
    val ink = if (dark) Color.White else MaterialTheme.colorScheme.onBackground
    val edge = if (dark) Color(0xFF464646) else MaterialTheme.colorScheme.outline
    val card = if (dark) Color(0xFF0D0D0D) else MaterialTheme.colorScheme.surface
    val year = details.year?.takeIf { it.isNotBlank() } ?: details.releaseDate?.take(4)
    val title = if (year.isNullOrBlank() || details.title.contains("($year)")) details.title else "${details.title} ($year)"
    val loading = isLoading
    val busy = resolvingStreamUrl != null
    val bg = if (dark) Color.Black else MaterialTheme.colorScheme.background
    val bgArgb = bg.toArgb()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(
        usePlatformDefaultWidth = false, decorFitsSystemWindows = false
    )) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.let { window ->
                window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                window.setBackgroundDrawable(ColorDrawable(bgArgb))
                window.setDimAmount(0f)
                WindowCompat.setDecorFitsSystemWindows(window, false)
                window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val lp = window.attributes
                    lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    window.attributes = lp
                }
                window.statusBarColor = android.graphics.Color.TRANSPARENT
                window.navigationBarColor = android.graphics.Color.TRANSPARENT
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
        Surface(
            Modifier.fillMaxSize(),
            color = bg,
            contentColor = ink
        ) {
            key(details.id, server) {
                var filter by rememberSaveable { mutableStateOf<String?>(null) }
                var collapsed by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
                val selected = filter?.takeIf { value -> groups.any { it.quality == value } }
                val list = rememberLazyListState()
                Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
                    Column(Modifier.widthIn(max = 720.dp).fillMaxSize().padding(horizontal = 13.dp)) {
                        Row(Modifier.fillMaxWidth().padding(start = 7.dp, top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Text("Stream Links", Modifier.weight(1f).semantics { heading() },
                                fontSize = 25.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
                            IconButton(onClick = onRefresh, enabled = !loading && !busy) {
                                Icon(Icons.Default.Refresh, "Refresh stream links", Modifier.size(25.dp))
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, "Close stream links", Modifier.size(24.dp))
                            }
                        }
                        LazyColumn(state = list, modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 24.dp)) {
                            item("info") {
                                Row(Modifier.padding(start = 7.dp, end = 6.dp, top = 2.dp, bottom = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    val providerColor = if (dark) gold else Color(0xFF875100)
                                    Text(buildAnnotatedString {
                                        append(title)
                                        append("  ·  ")
                                        withStyle(SpanStyle(color = providerColor, fontWeight = FontWeight.Bold)) {
                                            append(server.displayName)
                                        }
                                    }, Modifier.weight(1f), fontSize = 15.sp, lineHeight = 20.sp,
                                        maxLines = 3, overflow = TextOverflow.Ellipsis)
                                    val live = !loading && groups.isNotEmpty()
                                    Box(Modifier.padding(start = 8.dp).size(7.dp).background(
                                        if (live) Color(0xFF65C34C) else edge, CircleShape))
                                    Text(when {
                                        loading -> "  Loading"
                                        live -> "  Live"
                                        serverState?.status == ServerAvailability.OFFLINE -> "  Offline"
                                        else -> "  Unavailable"
                                    }, fontSize = 14.sp)
                                }
                                HorizontalDivider(Modifier.padding(horizontal = 4.dp), color = edge)
                            }
                            when {
                                loading -> item("skeleton") { StreamSkeleton(card, edge) }
                                groups.isEmpty() -> item("empty") {
                                    Column(Modifier.fillMaxWidth().padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("No playable links", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                        Text(serverState?.errorMessage?.takeIf(String::isNotBlank)
                                            ?: "Try refreshing or choose another provider.",
                                            Modifier.padding(vertical = 12.dp))
                                        Button(onClick = onRefresh, colors = ButtonDefaults.buttonColors(
                                            containerColor = gold, contentColor = Color.Black)) { Text("Retry") }
                                        fallbackServers.forEach { other ->
                                            TextButton(onClick = { onSwitchServer(other) }) {
                                                Text("Use ${other.displayName}", color = ink)
                                            }
                                        }
                                    }
                                }
                                else -> {
                                    item("filters") {
                                        Row(Modifier.horizontalScroll(rememberScrollState())
                                            .padding(horizontal = 4.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            QualityChip("All  ${groups.sumOf { it.links.size }}", selected == null, card, edge) {
                                                filter = null
                                                collapsed = arrayListOf()
                                            }
                                            groups.forEach { group ->
                                                QualityChip("${group.quality}  ${group.links.size}",
                                                    selected == group.quality, card, edge) {
                                                    filter = group.quality
                                                    collapsed = arrayListOf()
                                                }
                                            }
                                        }
                                    }
                                    groups.filter { selected == null || it.quality == selected }.forEach { group ->
                                        val expanded = group.quality !in collapsed
                                        item("heading:${group.quality}") {
                                            QualityHeader(group, expanded) {
                                                collapsed = ArrayList(if (expanded) collapsed + group.quality
                                                    else collapsed - group.quality)
                                            }
                                        }
                                        if (expanded) {
                                            itemsIndexed(group.links, key = { index, _ -> "link:${group.quality}:$index" }) { i, link ->
                                                LinkRow(link, title, card, edge, i == 0, i == group.links.lastIndex,
                                                    busy, resolvingStreamUrl == link.url) {
                                                    onPlayStream(link.stream, link.mirror)
                                                }
                                            }
                                        }
                                        item("gap:${group.quality}") { Spacer(Modifier.height(12.dp)) }
                                    }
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
private fun QualityChip(label: String, active: Boolean, card: Color, edge: Color, onClick: () -> Unit) {
    val shape = RoundedCornerShape(11.dp)
    Box(Modifier.heightIn(min = 44.dp).semantics { selected = active }
        .clickable(role = Role.Tab, onClick = onClick), contentAlignment = Alignment.Center) {
        Text(label, Modifier.background(if (active) gold else card, shape)
            .border(1.dp, if (active) gold else edge, shape).padding(horizontal = 15.dp, vertical = 7.dp),
            color = if (active) Color.Black else LocalContentColor.current, fontWeight = FontWeight.Bold,
            fontSize = 14.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun QualityHeader(group: LinkGroup, expanded: Boolean, toggle: () -> Unit) {
    val count = group.links.size
    val rotation by animateFloatAsState(if (expanded) 180f else 0f,
        tween((180 * LocalAnimationSpeedScale.current).toInt().coerceAtLeast(0)), label = "Quality expansion")
    Row(Modifier.fillMaxWidth().heightIn(min = 49.dp)
        .semantics { heading(); stateDescription = if (expanded) "Expanded" else "Collapsed" }
        .clickable(role = Role.Button, onClick = toggle).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(group.quality, fontWeight = FontWeight.Bold, fontSize = 21.sp)
        Spacer(Modifier.width(9.dp))
        Text(group.tag.orEmpty(), Modifier.weight(1f), fontSize = 14.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(if (count == 1) "1 source" else "$count sources", fontSize = 13.sp)
        Spacer(Modifier.width(9.dp))
        Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(20.dp).rotate(rotation))
    }
}

@Composable
private fun LinkFrame(first: Boolean, last: Boolean, card: Color, edge: Color,
                      content: @Composable RowScope.() -> Unit) {
    val top = if (first) 11.dp else 0.dp
    val bottom = if (last) 11.dp else 0.dp
    val shape = RoundedCornerShape(top, top, bottom, bottom)
    Box(Modifier.fillMaxWidth().clip(shape).background(edge)) {
        Row(Modifier.padding(start = 0.8.dp, end = 0.8.dp, top = if (first) 0.8.dp else 0.dp,
            bottom = if (last) 0.8.dp else 0.dp).fillMaxWidth().background(card, shape)
            .heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically, content = content)
        if (!last) HorizontalDivider(Modifier.align(Alignment.BottomCenter).padding(horizontal = 12.dp),
            thickness = 0.8.dp, color = edge)
    }
}

@Composable
private fun LinkRow(link: Link, title: String, card: Color, edge: Color, first: Boolean,
                    last: Boolean, busy: Boolean, resolving: Boolean, play: () -> Unit) {
    val stream = link.stream
    val info = rememberDirectFileInfo(stream)
    val filename = remember(stream, info?.name, title) {
        info?.name?.takeIf(String::isNotBlank) ?: cleanMediaFileName(stream.getDisplayTitle()).ifBlank {
            listOf(title, stream.quality, stream.format).filter(String::isNotBlank).joinToString(" ")
        }
    }
    val context = LocalContext.current
    val size = remember(stream, info?.size, context) {
        stream.sizeFormatted?.trim()?.takeIf(String::isNotBlank)
            ?: stream.sizeBytes?.takeIf { it > 0 }?.let { bytes ->
                android.text.format.Formatter.formatFileSize(context, bytes)
            } ?: reportedSize.find(listOfNotNull(stream.title, stream.label, stream.mirrorName).joinToString(" "))?.value
            ?: info?.size?.takeUnless { it == "Size unavailable" || it == "Checking…" }
    }
    LinkFrame(first, last, card, edge) {
        Row(Modifier.fillMaxWidth().clickable(enabled = !busy, role = Role.Button,
            onClickLabel = "Play ${link.host}", onClick = play)
            .padding(start = 16.dp, end = 9.dp, top = 6.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(link.host, Modifier.weight(1f), fontWeight = FontWeight.Bold,
                        fontSize = 16.sp, lineHeight = 19.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (!size.isNullOrBlank()) Text(size, Modifier.padding(start = 5.dp),
                        fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp)
                }
                Text(filename, fontSize = 13.5.sp, lineHeight = 16.sp,
                    maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(29.dp).background(gold, CircleShape), contentAlignment = Alignment.Center) {
                    if (resolving) CircularProgressIndicator(Modifier.size(16.dp), color = Color.Black, strokeWidth = 2.dp)
                    else Icon(Icons.Default.PlayArrow, null, Modifier.size(18.dp), tint = Color.Black)
                }
            }
        }
    }
}

@Composable
private fun StreamSkeleton(card: Color, edge: Color) {
    val speed = LocalAnimationSpeedScale.current
    val pulse = if (speed > 0f) {
        rememberInfiniteTransition(label = "Loading links").animateFloat(
            initialValue = 0.55f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween((800 * speed).toInt().coerceAtLeast(1)), RepeatMode.Reverse),
            label = "Link placeholder opacity"
        )
    } else null
    Column(Modifier.fillMaxWidth().clearAndSetSemantics {
        contentDescription = "Loading stream links"
        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
    }.graphicsLayer { alpha = pulse?.value ?: 1f }) {
        Row(Modifier.padding(horizontal = 4.dp, vertical = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(60, 84, 76).forEach { width ->
                Spacer(Modifier.size(width.dp, 32.dp).background(edge, RoundedCornerShape(11.dp)))
            }
        }
        repeat(2) { section ->
            Row(Modifier.height(49.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.size(108.dp, 18.dp).background(edge, CircleShape))
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.size(72.dp, 12.dp).background(edge, CircleShape))
            }
            val count = if (section == 0) 2 else 4
            repeat(count) { i ->
                LinkFrame(i == 0, i == count - 1, card, edge) {
                    Column(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Spacer(Modifier.fillMaxWidth(0.35f).height(13.dp).background(edge, CircleShape))
                        Spacer(Modifier.fillMaxWidth(0.9f).height(10.dp).background(edge, CircleShape))
                        Spacer(Modifier.fillMaxWidth(0.62f).height(10.dp).background(edge, CircleShape))
                    }
                    Spacer(Modifier.padding(end = 14.dp).size(29.dp).background(edge, CircleShape))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}


private fun extractStreamHostLabel(url: String): String? {
    val host = try {
        android.net.Uri.parse(url).host?.lowercase()?.trim()?.removePrefix("www.")
    } catch (_: Exception) {
        null
    } ?: return null
    if (host.isBlank()) return null
    return when {
        host == "r2.dev" || host.endsWith(".r2.dev") || host.endsWith(".r2.cloudflarestorage.com") -> "R2"
        host.contains("pixeldrain") -> "PixelDirect"
        host == "video-downloads.googleusercontent.com" || host.endsWith(".googleusercontent.com") || host == "drive.google.com" -> "GoogleDirect"
        host == "megaplay.buzz" || host.endsWith(".megaplay.buzz") -> "MegaPlay"
        host == "flixcloud.cc" || host.endsWith(".flixcloud.cc") -> "FlixCloud"
        host == "spacedl.top" || host.endsWith(".spacedl.top") -> "SpaceDL"
        host.endsWith(".workers.dev") -> "Cloudflare"
        else -> {
            val parts = host.split('.').filter { it.isNotBlank() }
            val name = if (parts.size >= 2) parts[parts.size - 2] else host
            name.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }
}
