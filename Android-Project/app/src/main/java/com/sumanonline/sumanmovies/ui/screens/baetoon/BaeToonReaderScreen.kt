package com.sumanonline.sumanmovies.ui.screens.baetoon

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.remote.baetoon.*

import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import coil.request.ImageRequest
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.SurfaceDark
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.contrastInk
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun BaeToonReaderScreen(
    chapterId: String,
    seriesSlugPath: String,
    seriesTitle: String,
    coverUrl: String?,
    chapterLabel: String,
    viewModel: BaeToonViewModel,
    onBack: () -> Unit,
    onOpenAdjacentChapter: (String) -> Unit,
    providerLabel: String = "BaeToon",
    domainKey: String = "BaeToon"
) {
    val id = chapterId.substringBefore('?').trimEnd('/').substringAfterLast('/')
    val state by viewModel.readerState.collectAsState()
    val details by viewModel.detailsState.collectAsState()
    val data = state.data?.takeIf { state.requestedId == id }
    val slug = seriesSlugPath.ifBlank { data?.seriesSlugPath.orEmpty() }
    val book = details.details?.takeIf { it.slugPath == slug }
    val chapters = remember(book) { book?.chapters.orEmpty().sortedBy { it.number } }
    val index = remember(chapters, id) { chapters.indexOfFirst { it.id == id } }
    val title = seriesTitle.ifBlank { book?.title ?: providerLabel }
    val label = chapters.getOrNull(index)?.label ?: chapterLabel.ifBlank { data?.chapterTitle.orEmpty() }
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("baetoon_display", 0) }
    var options by remember { mutableStateOf(ReaderOptions.load(prefs)) }
    var sheet by rememberSaveable(id) { mutableStateOf("") }
    var menu by remember { mutableStateOf(false) }
    var visible by rememberSaveable(id) { mutableStateOf(true) }
    ReaderDisplay(options)
    LaunchedEffect(id) { viewModel.loadChapterPages(chapterId) }
    LaunchedEffect(slug) {
        if (slug.isNotBlank() && book == null) viewModel.loadSeriesDetails(slug)
    }
    val accent = Lilac
    val accentInk = accent.contrastInk
    val chromeBg = BgDark
    val onChrome = TextPrimary
    val menuBg = SurfaceDark
    CompositionLocalProvider(LocalContentColor provides onChrome) {
        Column(Modifier.fillMaxSize().background(chromeBg).systemBarsPadding()) {
            if (visible || data == null) {
                Row(Modifier.fillMaxWidth().heightIn(min = 50.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = onChrome) }
                    Column(Modifier.weight(1f)) {
                        Text(title, color = onChrome, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(label, fontSize = 12.sp, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (slug.isNotBlank()) ReaderBookmark(details.isBookmarked) { viewModel.toggleBookmark(slug) }
                    Box {
                        IconButton({ menu = true }) { Icon(Icons.Default.MoreVert, "More options", tint = onChrome) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = menuBg) {
                            DropdownMenuItem(text = { Text("Reload chapter", color = onChrome) },
                                onClick = { menu = false; viewModel.loadChapterPages(chapterId) })
                            DropdownMenuItem(text = { Text("Reader settings", color = onChrome) },
                                onClick = { menu = false; sheet = "settings" })
                        }
                    }
                }
            }
            if (data == null || data.pages.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (state.requestedId != id || state.error == null) CircularProgressIndicator(color = accent)
                    else Button({ viewModel.loadChapterPages(chapterId) },
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = accentInk)) {
                        Text("Chapter unavailable · Retry")
                    }
                }
            } else key(id) {
                val pages = data.pages
                var page by rememberSaveable { mutableIntStateOf(state.initialPage.coerceIn(pages.indices)) }
                var dragging by remember { mutableStateOf<Float?>(null) }
                val loadedPages = remember(pages) { mutableStateMapOf<Int, Boolean>() }
                val pageRatios = remember(id) { mutableStateMapOf<String, Float>() }
                val scope = rememberCoroutineScope()
                val list = rememberLazyListState(page)
                val pager = rememberPagerState(initialPage = page) { pages.size }
                var lastPagedMode by remember { mutableStateOf(options.paged) }
                val previous = chapters.getOrNull(index - 1)?.id ?: data.prevChapterUrl
                val next = (if (index >= 0) chapters.getOrNull(index + 1)?.id else null) ?: data.nextChapterUrl
                val gap = if (options.gaps) 10.dp else 0.dp
                val canvas = Modifier.weight(1f).fillMaxWidth().background(options.color)
                    .clickable(remember { MutableInteractionSource() }, indication = null) { visible = !visible }
                if (options.paged) {
                    HorizontalPager(
                        state = pager,
                        modifier = canvas,
                        pageSpacing = gap,
                        key = { i -> "${i}_${pages[i]}" }
                    ) { i ->
                        ComicPage(
                            url = pages[i],
                            index = i,
                            options = options,
                            domainKey = domainKey,
                            knownRatio = pageRatios[pages[i]],
                            onRatioResolved = { r -> pageRatios[pages[i]] = r },
                            onLoaded = { loadedPages[i] = true }
                        )
                    }
                } else {
                    LazyColumn(canvas, state = list, verticalArrangement = Arrangement.spacedBy(gap)) {
                        itemsIndexed(pages, key = { i, url -> "${i}_$url" }) { i, url ->
                            ComicPage(
                                url = url,
                                index = i,
                                options = options,
                                domainKey = domainKey,
                                knownRatio = pageRatios[url],
                                onRatioResolved = { r -> pageRatios[url] = r },
                                onLoaded = { loadedPages[i] = true }
                            )
                        }
                    }
                }
                LaunchedEffect(options.paged) {
                    val modeChanged = lastPagedMode != options.paged
                    lastPagedMode = options.paged
                    if (options.paged) {
                        if (modeChanged) pager.scrollToPage(page)
                        snapshotFlow { pager.settledPage }.collect { page = it }
                    } else {
                        if (modeChanged) list.scrollToItem(page)
                        snapshotFlow {
                            if (!list.canScrollForward && list.canScrollBackward) pages.lastIndex
                            else list.firstVisibleItemIndex
                        }.collect { page = it.coerceIn(pages.indices) }
                    }
                }
                LaunchedEffect(page, slug, label, loadedPages[page]) {
                    if (loadedPages[page] != true) return@LaunchedEffect
                    viewModel.saveReadingProgress(slug, title, coverUrl ?: book?.coverUrl, id, label, page, pages.size)
                }
                if (visible) {
                    if (options.progress) {
                        val selected = dragging?.roundToInt() ?: page
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Page ${selected + 1} of ${pages.size}", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            Text("${((selected + 1) * 100f / pages.size).roundToInt()}%", color = Lilac,
                                fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                        if (pages.size > 1) Slider(value = dragging ?: page.toFloat(), onValueChange = { dragging = it },
                            modifier = Modifier.padding(horizontal = 12.dp).height(32.dp).semantics { contentDescription = "Page" },
                            valueRange = 0f..pages.lastIndex.toFloat(), onValueChangeFinished = {
                                val target = dragging?.roundToInt() ?: page
                                dragging = null
                                scope.launch {
                                    if (options.paged) pager.scrollToPage(target) else list.scrollToItem(target)
                                }
                            }, colors = SliderDefaults.colors(thumbColor = Lilac, activeTrackColor = Lilac, inactiveTrackColor = ReaderLine))
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        ReaderAction("Previous", Icons.Default.SkipPrevious, previous != null) { previous?.let(onOpenAdjacentChapter) }
                        ReaderAction("Chapters", Icons.Default.FormatListBulleted) { sheet = "chapters" }
                        ReaderAction("Settings", Icons.Default.Tune) { sheet = "settings" }
                        ReaderAction("Next", Icons.Default.SkipNext, next != null) { next?.let(onOpenAdjacentChapter) }
                    }
                }
                if (sheet == "chapters") {
                    val downloads by viewModel.downloads.collectAsState()
                    ChapterSheet(chapters, details, coverUrl ?: book?.coverUrl, downloads, viewModel::downloadChapter,
                        { viewModel.loadSeriesDetails(slug) }, { sheet = "" }) {
                        sheet = ""
                        if (id != it) onOpenAdjacentChapter(it)
                    }
                }
            }
        }
        if (sheet == "settings") SettingsSheet(options, { sheet = "" }) {
            options = it
            it.save(prefs)
            sheet = ""
        }
    }
}

@Composable
private fun RowScope.ReaderAction(label: String, icon: ImageVector, enabled: Boolean = true, click: () -> Unit) {
    Column(Modifier.weight(1f).clickable(enabled = enabled, onClick = click).heightIn(min = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val tint = if (enabled) TextPrimary else TextMuted.copy(alpha = 0.55f)
        Icon(icon, null, tint = tint)
        Text(label, fontSize = 12.sp, color = tint)
    }
}

@Composable
private fun ComicPage(
    url: String,
    index: Int,
    options: ReaderOptions,
    domainKey: String,
    knownRatio: Float?,
    onRatioResolved: (Float) -> Unit,
    onLoaded: () -> Unit
) {
    val context = LocalContext.current
    var retry by remember(url) { mutableIntStateOf(0) }
    var error by remember(url, retry) { mutableStateOf(false) }
    var loading by remember(url, retry) { mutableStateOf(knownRatio == null) }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val width = constraints.maxWidth
        val origin = remember(url, retry, domainKey) {
            if (domainKey.equals("BaeToon", ignoreCase = true)) {
                ProviderDomainManager.getBaseUrl(domainKey).trimEnd('/')
            } else ""
        }
        val request = remember(url, width, retry, options.fit, origin) {
            ImageRequest.Builder(context).data(url)
                .apply {
                    if (origin.isNotBlank()) {
                        addHeader("Referer", "$origin/")
                        addHeader("Origin", origin)
                    }
                    addHeader(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
                    )
                }
                .size(if (options.fit == 2) 2048 else width, 8192)
                .scale(coil.size.Scale.FIT)
                .precision(coil.size.Precision.INEXACT)
                .memoryCacheKey("bt:$width:${options.fit}:$url")
                .placeholderMemoryCacheKey("bt:$width:${options.fit}:$url")
                .crossfade(false)
                .build()
        }
        val sizing = when {
            options.paged -> Modifier.fillMaxSize()
            options.fit == 0 && knownRatio != null && knownRatio > 0f -> Modifier.fillMaxWidth().aspectRatio(knownRatio)
            loading || error -> Modifier.fillMaxWidth().heightIn(min = 420.dp)
            else -> Modifier.fillMaxWidth()
        }
        Box(sizing, contentAlignment = Alignment.Center) {
            if (error) {
                Button({ retry++ }) { Text("Retry page ${index + 1}") }
            } else {
                val screenHeight = with(androidx.compose.ui.platform.LocalDensity.current) {
                    LocalView.current.height.coerceAtLeast(1).toDp()
                }
                val layout = when (options.fit) {
                    1 -> if (options.paged) Modifier.fillMaxSize() else Modifier.fillMaxWidth().heightIn(max = screenHeight)
                    2 -> (if (options.paged) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                        .horizontalScroll(rememberScrollState())
                    else -> (if (options.paged) Modifier.verticalScroll(rememberScrollState()) else Modifier).fillMaxWidth()
                }
                AsyncImage(
                    model = request,
                    contentDescription = "Page ${index + 1}",
                    modifier = layout,
                    contentScale = when (options.fit) {
                        1 -> ContentScale.Fit
                        2 -> ContentScale.None
                        else -> ContentScale.FillWidth
                    },
                    onSuccess = { state ->
                        val size = state.painter.intrinsicSize
                        if (size.width > 0f && size.height > 0f) {
                            onRatioResolved(size.width / size.height)
                        }
                        loading = false
                        onLoaded()
                    },
                    onError = {
                        error = true
                        loading = false
                    }
                )
                if (loading) CircularProgressIndicator(Modifier.size(24.dp), color = Lilac, strokeWidth = 2.dp)
            }
        }
    }
}
