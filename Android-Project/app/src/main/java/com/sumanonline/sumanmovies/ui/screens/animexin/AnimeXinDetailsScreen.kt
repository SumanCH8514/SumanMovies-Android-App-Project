package com.sumanonline.sumanmovies.ui.screens.animexin

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.remote.animexin.AnimeXinDetails
import com.sumanonline.sumanmovies.data.remote.animexin.AnimeXinEpisodePreview
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.ui.components.rememberProviderShimmerBrush
import com.sumanonline.sumanmovies.ui.theme.*
import kotlinx.coroutines.CancellationException

@Composable
fun AnimeXinDetailsScreen(
    mediaId: String,
    repository: MediaRepository,
    onBack: () -> Unit,
    onPlay: (MediaItem, Int?) -> Unit
) {
    var attempt by remember(mediaId) { mutableIntStateOf(0) }
    var show by remember(mediaId) { mutableStateOf<AnimeXinDetails?>(null) }
    var failed by remember(mediaId) { mutableStateOf(false) }
    LaunchedEffect(mediaId, attempt) {
        try {
            show = repository.getAnimeXinDetails(mediaId)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            failed = true
        }
    }
    Box(Modifier.fillMaxSize().background(BgDark).windowInsetsPadding(
        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
    )) {
        val loaded = show
        when {
            loaded != null -> AnimeXinContent(loaded, repository, onPlay)
            failed -> Column(
                Modifier.align(Alignment.Center).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Couldn’t load AnimeXin details.", color = TextPrimary)
                Button(onClick = { failed = false; attempt++ }) { Text(appText(R.string.action_retry)) }
            }
            else -> {
                val brush = rememberProviderShimmerBrush()
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Box(Modifier.fillMaxWidth().height(290.dp).background(brush))
                    listOf(.72f, .45f, .92f, .83f, .64f, .93f).forEachIndexed { index, width ->
                        Box(Modifier.padding(start = 16.dp).fillMaxWidth(width)
                            .height(if (index == 5) 48.dp else if (index == 0) 26.dp else 14.dp)
                            .background(brush, RoundedCornerShape(8.dp)))
                    }
                }
            }
        }
        IconButton(
            onClick = onBack,
            modifier = Modifier.statusBarsPadding().padding(12.dp)
                .background(Color.Black.copy(alpha = .65f), CircleShape)
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
        }
    }
}

@Composable
private fun AnimeXinContent(
    show: AnimeXinDetails,
    repository: MediaRepository,
    onPlay: (MediaItem, Int?) -> Unit
) {
    val context = LocalContext.current
    val media = show.item
    val accent = LocalAppAccent.current.adaptive
    val isMovie = media.mediaType == MediaType.MOVIE
    val episodes = show.episodes
    var expanded by rememberSaveable(media.id) { mutableStateOf(false) }
    var selected by rememberSaveable(media.id) { mutableIntStateOf(show.initialEpisode ?: 1) }
    var descendingAll by rememberSaveable(media.id) { mutableStateOf(false) }
    var episodeQuery by rememberSaveable(media.id) { mutableStateOf("") }
    val previews = remember(show) { mutableStateMapOf<Int, AnimeXinEpisodePreview>() }
    var listMode by rememberSaveable(media.id) { mutableStateOf(false) }
    var download by rememberSaveable(media.id) { mutableStateOf<Int?>(null) }
    val sortedEpisodes = remember(episodes, descendingAll) {
        if (descendingAll) episodes.asReversed() else episodes
    }
    val groups = remember(sortedEpisodes) { sortedEpisodes.chunked(50) }
    var page by rememberSaveable(media.id) {
        mutableIntStateOf(groups.indexOfFirst { selected in it }.coerceAtLeast(0))
    }
    val filteredBySearch = remember(episodes, episodeQuery) {
        val q = episodeQuery.trim()
        if (q.isBlank()) null
        else episodes.filter { it.toString().contains(q) }
    }
    val current = remember(groups, page, filteredBySearch) {
        filteredBySearch ?: groups.getOrNull(page) ?: groups.firstOrNull().orEmpty()
    }
    LaunchedEffect(episodes) {
        if (selected !in episodes) selected = show.initialEpisode ?: episodes.firstOrNull() ?: 1
        if (page !in groups.indices) page = 0
    }
    val playNumber = selected.takeIf { it in episodes }
    val hero = BgDark
    var tmdbBackdrop by remember(media) { mutableStateOf<String?>(null) }
    var titleLogo by remember(media) { mutableStateOf(media.logoUrl?.takeIf { it.isNotBlank() }) }
    LaunchedEffect(media, repository) {
        try {
            val match = repository.matchAnimeXinArtwork(media) ?: return@LaunchedEffect
            tmdbBackdrop = match.backdropUrl?.takeIf { it.isNotBlank() }
            if (titleLogo == null) {
                titleLogo = repository.getHeroLogoUrl(match)?.takeIf { it.isNotBlank() }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }
    val fontScale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    val gridColumns = if (fontScale > 1.3f) 3 else 5
    val inset = Modifier.padding(horizontal = 16.dp)
    val share = {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, media.title + "\n" + show.pageUrl)
        }
        context.startActivity(Intent.createChooser(intent, media.title))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box {
                Box(Modifier.fillMaxWidth().height(290.dp).background(CardDark)) {
                    val original = media.backdropUrl?.takeIf { it.isNotBlank() } ?: media.posterUrl
                    AsyncImage(
                        model = original, contentDescription = null,
                        contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize()
                    )
                    tmdbBackdrop?.takeUnless { it == original }?.let { url ->
                        AsyncImage(
                            model = url, contentDescription = null,
                            contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize(),
                            onError = { tmdbBackdrop = null }
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(290.dp).background(
                    Brush.verticalGradient(0f to Color.Black.copy(alpha = .45f),
                        .35f to Color.Transparent, 1f to hero)
                ))
                Column(Modifier.statusBarsPadding().padding(top = 135.dp)) {
                    Row(inset.fillMaxWidth(), verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        val shape = RoundedCornerShape(14.dp)
                        AsyncImage(
                            model = media.posterUrl, contentDescription = media.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.width(108.dp).aspectRatio(.70f).clip(shape)
                                .background(CardElevated).border(1.dp, BorderDark, shape)
                        )
                        Column(Modifier.weight(1f).background(hero.copy(alpha = .94f), shape)
                            .padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text("AnimeXin", color = accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            AnimeXinTitle(media.title, titleLogo)
                            Text(listOfNotNull(if (isMovie) "Movie" else "Donghua", media.year,
                                media.rating?.let { "★ $it" }).joinToString(" · "),
                                color = TextSecondary, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
        val facts = listOfNotNull(show.status, show.studio, show.duration)
        if (facts.isNotEmpty()) item {
            Text(facts.joinToString("  •  "), modifier = inset, color = TextSecondary, fontSize = 14.sp)
        }
        if (media.genres.isNotEmpty()) item {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                media.genres.forEach { genre ->
                    Text(genre, color = accent, fontSize = 13.sp,
                        modifier = Modifier.background(accent.copy(alpha = .10f), CircleShape)
                            .padding(horizontal = 12.dp, vertical = 6.dp))
                }
            }
        }
        media.overview?.takeIf { it.isNotBlank() }?.let { overview ->
            item {
                Column(inset) {
                    var overflow by remember(overview) { mutableStateOf(false) }
                    Text(overview, color = TextSecondary, fontSize = 14.sp, lineHeight = 21.sp,
                        maxLines = if (expanded) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis,
                        onTextLayout = { if (!expanded) overflow = it.hasVisualOverflow })
                    if (overflow || expanded) TextButton(onClick = { expanded = !expanded }) {
                        Text(if (expanded) "Show less" else "Read more")
                    }
                }
            }
        }
        item {
            Row(inset.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { onPlay(media, playNumber) }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Icon(Icons.Default.PlayArrow, null)
                    Spacer(Modifier.width(4.dp))
                    Text(appText(R.string.action_play) + (playNumber?.let { " · Ep $it" } ?: ""),
                        fontWeight = FontWeight.Bold)
                }
                OutlinedIconButton(onClick = { download = playNumber ?: 1 }, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Download, appText(R.string.action_download), tint = TextPrimary)
                }
                OutlinedIconButton(onClick = share, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Default.Share, appText(R.string.action_share), tint = TextPrimary)
                }
            }
        }
        if (episodes.isNotEmpty() && !isMovie) {
            item {
                Row(inset.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(appText(R.string.action_episodes) + "  ·  " + episodes.size, color = TextPrimary,
                        fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        descendingAll = !descendingAll
                        page = 0
                    }) {
                        Icon(
                            if (descendingAll) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                            if (descendingAll) "Showing newest first" else "Showing oldest first",
                            tint = if (descendingAll) accent else TextSecondary
                        )
                    }
                    IconButton(onClick = { listMode = !listMode }) {
                        Icon(if (listMode) Icons.Default.GridView else Icons.Default.List,
                            if (listMode) "Episode grid" else "Episode list", tint = TextPrimary)
                    }
                }
            }
            if (episodes.size > 30) item {
                Row(
                    inset
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(CardDark)
                        .border(1.dp, BorderDark, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, null, tint = TextSecondary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Box(Modifier.weight(1f)) {
                        if (episodeQuery.isBlank()) {
                            Text("Jump to episode (e.g. 250)...", color = TextSecondary.copy(alpha = 0.7f), fontSize = 13.sp)
                        }
                        androidx.compose.foundation.text.BasicTextField(
                            value = episodeQuery,
                            onValueChange = { raw -> episodeQuery = raw.filter { it.isDigit() }.take(5) },
                            singleLine = true,
                            textStyle = androidx.compose.ui.text.TextStyle(color = TextPrimary, fontSize = 13.sp),
                            cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (episodeQuery.isNotBlank()) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Clear",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp).clickable { episodeQuery = "" }
                        )
                    }
                }
            }
            if (groups.size > 1 && filteredBySearch == null) item {
                val ranges = androidx.compose.foundation.lazy.rememberLazyListState()
                LaunchedEffect(page) { ranges.scrollToItem(page.coerceIn(groups.indices)) }
                LazyRow(state = ranges, contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(groups.size) { index ->
                        val range = groups[index]
                        FilterChip(selected = index == page, onClick = { page = index },
                            label = { Text("${range.first()} – ${range.last()}") })
                    }
                }
            }
            if (listMode) {
                items(current, key = { "episode-$it" }) { number ->
                    LaunchedEffect(show, number) {
                        if (number !in previews) {
                            kotlinx.coroutines.delay(180)
                            try {
                                repository.getAnimeXinEpisodePreview(show, number)?.let { previews[number] = it }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                            }
                        }
                    }
                    AnimeXinEpisodeRow(
                        media = media,
                        number = number,
                        preview = previews[number] ?: show.previews[number],
                        active = selected == number,
                        onPlay = {
                            selected = number
                            onPlay(media, number)
                        },
                        onDownload = { download = number }
                    )
                }
            } else {
                items(current.chunked(gridColumns)) { row ->
                    Row(inset.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { number ->
                            val active = selected == number
                            val shape = RoundedCornerShape(12.dp)
                            Box(Modifier.weight(1f).heightIn(min = 48.dp).clip(shape)
                                .background(if (active) accent else CardDark)
                                .border(1.dp, if (active) accent else BorderDark, shape)
                                .selectable(selected = active, onClick = {
                                    selected = number
                                    onPlay(media, number)
                                }), contentAlignment = Alignment.Center) {
                                Text(number.toString(), color = if (active) accent.contrastInk else TextPrimary,
                                    fontWeight = FontWeight.SemiBold)
                            }
                        }
                        repeat(gridColumns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
    download?.let { number ->
        AnimeXinDownloads(repository, media, number, onDismiss = { download = null })
    }
}

@Composable
private fun AnimeXinTitle(title: String, logoUrl: String?) {
    val fallback: @Composable () -> Unit = {
        Text(title, color = TextPrimary, fontSize = 21.sp,
            lineHeight = 25.sp, fontWeight = FontWeight.Bold)
    }
    if (logoUrl == null) {
        fallback()
        return
    }
    SubcomposeAsyncImage(
        model = logoUrl,
        contentDescription = title,
        modifier = Modifier.fillMaxWidth(),
        contentScale = ContentScale.Fit,
        alignment = Alignment.CenterStart,
        loading = { fallback() },
        error = { fallback() },
        success = {
            SubcomposeAsyncImageContent(
                modifier = Modifier.fillMaxWidth().height(64.dp)
            )
        }
    )
}

internal fun orderedEpisodeRange(groups: List<List<Int>>, page: Int, descending: Boolean): List<Int> {
    val range = groups.getOrNull(page) ?: groups.firstOrNull().orEmpty()
    return if (descending) range.asReversed() else range
}

@Composable
private fun AnimeXinEpisodeRow(
    media: MediaItem,
    number: Int,
    preview: AnimeXinEpisodePreview?,
    active: Boolean,
    onPlay: () -> Unit,
    onDownload: () -> Unit
) {
    val accent = LocalAppAccent.current.adaptive
    val shape = RoundedCornerShape(14.dp)
    val title = preview?.title?.takeUnless { it.toIntOrNull() != null } ?: "Episode $number"
    val description = preview?.description?.takeUnless { it == title }
        ?: media.overview?.let { "Series overview · $it" }
        ?: listOfNotNull(media.title, media.year).joinToString(" · ")
    var failedImage by remember(preview?.thumbnail) { mutableStateOf(false) }
    val fallback = media.backdropUrl ?: media.posterUrl
    Row(
        modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(shape)
            .background(CardDark).border(1.dp, if (active) accent else BorderDark, shape)
            .selectable(selected = active, onClick = onPlay).padding(start = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.fillMaxWidth(.32f).aspectRatio(1.5f).clip(RoundedCornerShape(9.dp))
            .background(CardElevated)) {
            AsyncImage(
                model = if (failedImage) fallback else preview?.thumbnail ?: fallback,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                onError = { failedImage = true },
                modifier = Modifier.fillMaxSize()
            )
            Icon(Icons.Default.PlayArrow, null, tint = Color.White,
                modifier = Modifier.align(Alignment.Center).size(28.dp)
                    .background(Color.Black.copy(alpha = .6f), CircleShape).padding(4.dp))
            Text("EP $number", color = Color.White, fontSize = 10.sp, lineHeight = 12.sp,
                fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.BottomStart)
                    .background(Color.Black.copy(alpha = .78f), RoundedCornerShape(topEnd = 6.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp))
        }
        Column(Modifier.weight(1f).padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = if (active) accent else TextPrimary, fontSize = 15.sp,
                fontWeight = FontWeight.Bold, lineHeight = 19.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (!preview?.releaseDate.isNullOrBlank() || !preview?.subStatus.isNullOrBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    preview?.subStatus?.takeIf { it.isNotBlank() }?.let { badge ->
                        Text(
                            text = badge.uppercase(),
                            color = accent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(accent.copy(alpha = 0.14f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    preview?.releaseDate?.takeIf { it.isNotBlank() }?.let { date ->
                        Text(date, color = TextSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Text(description, color = TextSecondary, fontSize = 12.sp, lineHeight = 16.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        IconButton(onClick = onDownload) {
            Icon(Icons.Default.Download, appText(R.string.action_download) + " · $number", tint = TextPrimary)
        }
    }
}
