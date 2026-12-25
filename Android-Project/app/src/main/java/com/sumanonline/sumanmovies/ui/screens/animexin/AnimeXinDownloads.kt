package com.sumanonline.sumanmovies.ui.screens.animexin

import android.text.format.Formatter
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.ui.components.rememberProviderShimmerBrush
import com.sumanonline.sumanmovies.ui.theme.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val StreamSource.serverLabel: String
    get() = mirrorName?.trim()?.takeIf { it.isNotEmpty() }
        ?: label.substringBefore(" (").trim().ifEmpty { "AnimeXin" }

private val StreamSource.audioLabel: String?
    get() = audioLangs?.trim()?.takeIf { it.isNotEmpty() && !it.equals("unknown", true) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AnimeXinDownloads(
    repository: MediaRepository,
    media: MediaItem,
    number: Int,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var attempt by remember { mutableIntStateOf(0) }
    var links by remember(media.id, number, attempt) { mutableStateOf<List<StreamSource>?>(null) }
    var failed by remember(media.id, number, attempt) { mutableStateOf(false) }
    var pending by remember { mutableStateOf<StreamSource?>(null) }
    var failedSource by remember { mutableStateOf<StreamSource?>(null) }
    val sheet = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || pending == null }
    )
    val episode = if (media.mediaType == MediaType.MOVIE) null else
        Episode("${media.id}_s1e$number", number, 1, "Episode $number")

    LaunchedEffect(media.id, number, attempt) {
        try {
            links = repository.getAnimeXinDownloads(media, number)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }

    fun enqueue(source: StreamSource) {
        if (pending != null) return
        pending = source
        failedSource = null
        scope.launch {
            try {
                repository.startDownload(media, source, episode)
                Toast.makeText(context, "Added to downloads", Toast.LENGTH_SHORT).show()
                onDismiss()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                failedSource = source
            } finally {
                pending = null
            }
        }
    }

    val options = links
    val byAudio = options.orEmpty().any { it.audioLabel != null }
    val filters = remember(options) {
        options.orEmpty().mapNotNull { if (byAudio) it.audioLabel else it.serverLabel }.distinct()
    }
    var selected by rememberSaveable(media.id, number) { mutableStateOf<String?>(null) }
    val choice = selected?.takeIf { it in filters }
    val visible = remember(options, choice) {
        options.orEmpty().filter {
            choice == null || choice == (if (byAudio) it.audioLabel else it.serverLabel)
        }
    }
    val dark = LocalThemeIsDark.current
    val surface = if (dark) amoledSurface(Color(0xFF101018)) else SurfaceDark
    val card = if (dark) Color(0xFF191923) else BgDark
    val outline = TextMuted.copy(alpha = .25f)

    ModalBottomSheet(
        sheetState = sheet,
        onDismissRequest = { if (pending == null) onDismiss() },
        containerColor = surface,
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(38.dp, 4.dp)
                .background(TextMuted.copy(alpha = .44f), CircleShape))
        }
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AsyncImage(
                        model = media.posterUrl ?: media.backdropUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(54.dp, 70.dp).clip(RoundedCornerShape(10.dp)).background(card)
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(episode?.title ?: media.title, color = TextPrimary, fontWeight = FontWeight.Bold,
                            fontSize = 17.sp, lineHeight = 21.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(if (episode == null) listOfNotNull("AnimeXin", media.year).joinToString(" · ")
                            else "S${episode.seasonNumber} E$number · ${media.title}",
                            color = TextSecondary, fontSize = 13.sp, lineHeight = 17.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = onDismiss, enabled = pending == null,
                        modifier = Modifier.size(48.dp).background(card, CircleShape)) {
                        Icon(Icons.Default.Close, "Close", modifier = Modifier.size(20.dp))
                    }
                }
                HorizontalDivider(Modifier.padding(top = 14.dp, bottom = 4.dp), color = outline)
            }
            when {
                failed || options?.isEmpty() == true -> item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (failed) "Couldn’t load download links." else "No direct downloads available.",
                            color = TextSecondary)
                        TextButton(onClick = { attempt++ }) { Text(appText(R.string.action_retry)) }
                    }
                }
                options == null -> item { DownloadPlaceholders() }
                else -> {
                    if (filters.size > 1) item {
                        Text(if (byAudio) appText(R.string.action_audio) else "Server",
                            color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        LazyRow(Modifier.fillMaxWidth().selectableGroup(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            items(filters.size + 1) { index ->
                                val filter = filters.getOrNull(index - 1)
                                val active = choice == filter
                                val accent = LocalAppAccent.current.adaptive
                                Box(Modifier.heightIn(min = 48.dp).clip(CircleShape)
                                    .selectable(active, enabled = pending == null, role = Role.RadioButton,
                                        onClick = { selected = filter })
                                    .padding(vertical = 6.dp)
                                    .background(if (active) accent else card, CircleShape)
                                    .border(1.dp, if (active) accent else outline, CircleShape)
                                    .padding(horizontal = 15.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center) {
                                    Text(filter ?: "All", color = if (active) accent.contrastInk else TextPrimary,
                                        fontSize = 13.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                                }
                            }
                        }
                    }
                    item {
                        Text(if (visible.distinctBy { it.quality }.size > 1) "Select quality" else "Download options",
                            color = TextSecondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    }
                    items(visible, key = { it.url }) { source ->
                        Column {
                            DownloadOption(source, card, outline, pending, onDownload = { enqueue(source) })
                            if (failedSource == source) {
                                Text("Couldn’t queue download. Try again or choose another server.",
                                    modifier = Modifier.padding(top = 6.dp), color = MaterialTheme.colorScheme.error,
                                    fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadOption(
    source: StreamSource,
    card: Color,
    outline: Color,
    pending: StreamSource?,
    onDownload: () -> Unit
) {
    val context = LocalContext.current
    val size = source.sizeFormatted?.takeIf { it.isNotBlank() }
        ?: source.sizeBytes?.takeIf { it > 0 }?.let { Formatter.formatShortFileSize(context, it) }
    val accent = LocalAppAccent.current.adaptive
    val shape = RoundedCornerShape(14.dp)
    val details: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(source.quality.ifBlank { source.format.uppercase().ifBlank { "Video" } },
                color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(listOfNotNull(size, source.audioLabel, source.serverLabel).joinToString(" · "),
                color = TextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
        }
    }
    val action: @Composable (Modifier) -> Unit = { modifier ->
        Button(onClick = onDownload, enabled = pending == null,
            modifier = modifier.heightIn(min = 44.dp),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = accent.contrastInk)) {
            if (source == pending) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = TextPrimary)
            } else {
                Icon(Icons.Default.Download, null, Modifier.size(16.dp))
            }
            Spacer(Modifier.width(6.dp))
            Text(appText(R.string.action_download), fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().background(card, shape)
        .border(1.dp, outline, shape).padding(horizontal = 14.dp, vertical = 10.dp)) {
        if (maxWidth < 248.dp * LocalDensity.current.fontScale) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                details(Modifier.fillMaxWidth())
                action(Modifier.fillMaxWidth())
            }
        } else {
            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                details(Modifier.weight(1f))
                action(Modifier)
            }
        }
    }
}

@Composable
private fun DownloadPlaceholders() {
    val brush = rememberProviderShimmerBrush()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.width(80.dp).height(14.dp).background(brush, CircleShape))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) { Box(Modifier.weight(1f).height(36.dp).background(brush, CircleShape)) }
        }
        Box(Modifier.width(120.dp).height(14.dp).background(brush, CircleShape))
        repeat(3) {
            Box(Modifier.fillMaxWidth().height(72.dp).background(brush, RoundedCornerShape(14.dp)))
        }
    }
}