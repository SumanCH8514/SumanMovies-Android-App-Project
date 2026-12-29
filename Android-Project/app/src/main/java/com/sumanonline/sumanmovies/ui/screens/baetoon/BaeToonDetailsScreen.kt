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
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.LocalAmoledBlack
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.LocalBlurGlassEnabled
import com.sumanonline.sumanmovies.ui.theme.LocalCard3DDepth
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import com.sumanonline.sumanmovies.ui.theme.contrastInk

internal val Lilac: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalAppAccent.current.adaptive

internal val MutedInk: Color
    @Composable
    @ReadOnlyComposable
    get() = TextSecondary

internal val ReaderLine: Color
    @Composable
    @ReadOnlyComposable
    get() = BorderDark

internal val PurpleFill: Brush
    @Composable
    @ReadOnlyComposable
    get() {
        val accent = LocalAppAccent.current.adaptive
        return Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0.84f)))
    }

internal fun chapterOrder(chapters: List<BaeToonChapter>, newest: Boolean) =
    if (newest) chapters.sortedByDescending { it.number } else chapters.sortedBy { it.number }

@Composable
internal fun PageLine(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(7.dp).clip(CircleShape).background(ReaderLine)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(Lilac))
    }
}

@Composable
internal fun ReaderBookmark(selected: Boolean, toggle: () -> Unit) {
    val accent = Lilac
    IconButton(onClick = toggle) {
        Icon(if (selected) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
            if (selected) "Remove bookmark" else "Bookmark series", tint = if (selected) accent else TextPrimary)
    }
}

@Composable
fun BaeToonDetailsScreen(
    slugPath: String,
    viewModel: BaeToonViewModel,
    onBack: () -> Unit,
    onOpenChapter: (chapterId: String, seriesSlugPath: String, seriesTitle: String, coverUrl: String?, label: String) -> Unit,
    onGenreClick: (BaeToonGenre) -> Unit,
    providerLabel: String = "BaeToon"
) {
    val state by viewModel.detailsState.collectAsState()
    var newest by rememberSaveable(slugPath) { mutableStateOf(true) }
    var gridView by rememberSaveable(slugPath) { mutableStateOf(false) }
    var expanded by rememberSaveable(slugPath) { mutableStateOf(false) }
    LaunchedEffect(slugPath) {
        if (state.details?.slugPath != slugPath || state.details?.status == "Offline") viewModel.loadSeriesDetails(slugPath)
    }
    val book = state.details?.takeIf { it.slugPath == slugPath || it.slugPath == "/$slugPath" }
    val resume = state.resumeProgress
    val accent = Lilac
    val accentInk = accent.contrastInk
    val bg = BgDark
    val onBg = TextPrimary
    val glass = LocalBlurGlassEnabled.current
    val depth = LocalCard3DDepth.current
    val amoled = LocalAmoledBlack.current
    CompositionLocalProvider(LocalContentColor provides onBg, LocalTextStyle provides LocalTextStyle.current.copy(lineHeight = 17.sp)) {
        Box(Modifier.fillMaxSize().background(bg)) {
            if (book == null) {
                if (state.error == null) CircularProgressIndicator(Modifier.align(Alignment.Center), color = accent)
                else Button({ viewModel.loadSeriesDetails(slugPath) }, Modifier.align(Alignment.Center),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = accentInk)) {
                    Text("Failed to load series · Retry")
                }
            } else {
                val chapters = remember(book, newest) { chapterOrder(book.chapters, newest) }
                val target = remember(book, resume) {
                    book.chapters.find { it.id == resume?.lastChapterId } ?: book.chapters.minByOrNull { it.number }
                }
                fun open(ch: BaeToonChapter) = onOpenChapter(ch.id, book.slugPath, book.title, book.coverUrl, ch.label)
                LazyColumn(contentPadding = PaddingValues(bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 20.dp)) {
                    item {
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val w = maxWidth.coerceAtMost(520.dp)
                            Box(Modifier.fillMaxWidth().height(w * .77f)) {
                                AsyncImage(book.coverUrl, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter)
                                Box(Modifier.matchParentSize().background(Brush.verticalGradient(
                                    0f to bg.copy(alpha = .5f), .42f to Color.Transparent, .94f to bg)))
                            }
                            Row(Modifier.padding(start = 16.dp, end = 12.dp, top = w * .55f),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                AsyncImage(book.coverUrl, book.title, Modifier.width(w * .295f).aspectRatio(.73f)
                                    .clip(RoundedCornerShape(10.dp)).border(1.5.dp, accent, RoundedCornerShape(10.dp)),
                                    contentScale = ContentScale.Crop)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    book.status?.let {
                                        Text("●  $it", color = if (it.equals("Ongoing",true)) Color(0xFF52F76E) else accent,
                                            fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Text(book.title, color = onBg, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 27.sp)
                                    Text("Manhwa  ·  ${chapters.size} chapters", color = MutedInk, fontSize = 13.sp)
                                    if (book.genres.isNotEmpty()) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(book.genres) { g ->
                                                val chipBg = if (glass) CardDark.copy(alpha = if (amoled) 0.72f else 0.7f) else CardDark
                                                Text(g.name, Modifier.clip(CircleShape).background(chipBg).border(1.dp, ReaderLine, CircleShape)
                                                    .clickable { onGenreClick(g) }.padding(horizontal = 10.dp, vertical = 3.dp),
                                                    color = onBg, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 15.sp)
                                            }
                                        }
                                    }
                                    if (target != null) {
                                        Row(Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(10.dp))
                                            .background(PurpleFill).clickable { open(target) }.heightIn(min = 42.dp).padding(horizontal = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.MenuBook, null, Modifier.size(21.dp), tint = accentInk)
                                            Text(if (resume?.lastChapterId == target.id) "Continue reading" else "Start reading",
                                                Modifier.weight(1f).padding(horizontal = 6.dp), color = accentInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            Icon(Icons.Default.ArrowForward, null, Modifier.size(18.dp), tint = accentInk)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            if (resume != null) {
                                Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(resume.lastChapterLabel, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                    Text("${resume.percent}%", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                                PageLine(resume.percent / 100f)
                            }
                            if (book.synopsis.isNotBlank()) {
                                Text("Synopsis", Modifier.padding(top = 14.dp, bottom = 4.dp), fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.Bold)
                                var overflow by remember(book.synopsis) { mutableStateOf(false) }
                                Text(book.synopsis, color = MutedInk, fontSize = 14.sp, lineHeight = 18.sp,
                                    maxLines = if (expanded) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis,
                                    onTextLayout = { if (!expanded) overflow = it.hasVisualOverflow })
                                if (expanded || overflow) Text(if (expanded) "Less" else "More",
                                    Modifier.clickable { expanded = !expanded }.padding(vertical = 3.dp), color = Lilac, fontWeight = FontWeight.Bold)
                            }
                            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Chapters", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Text("  ${chapters.size}", Modifier.weight(1f), color = MutedInk, fontWeight = FontWeight.Bold)
                                IconButton(
                                    onClick = { gridView = !gridView },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (gridView) Icons.Default.ViewList else Icons.Default.GridView,
                                        contentDescription = if (gridView) "List view" else "Grid view",
                                        tint = Lilac,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                TextButton({ newest = !newest }) {
                                    Icon(Icons.Default.Sort, null, tint = Lilac)
                                    Text(if (newest) "  Newest first" else "  Oldest first", color = Lilac, fontSize = 12.sp)
                                }
                            }
                            if (chapters.isEmpty()) Text("No chapters available", color = MutedInk)
                        }
                    }
                    if (gridView) {
                        val rows = chapters.chunked(3)
                        items(rows, key = { row -> row.joinToString("_") { it.id } }) { row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { ch ->
                                    ChapterGridTile(
                                        ch = ch,
                                        cover = book.coverUrl,
                                        read = ch.id in state.readChapterIds,
                                        progress = resume?.takeIf { it.lastChapterId == ch.id && it.percent < 100 },
                                        modifier = Modifier.weight(1f),
                                        open = { open(ch) }
                                    )
                                }
                                repeat(3 - row.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    } else {
                        items(chapters, key = { it.id }) { ch ->
                            ChapterTile(ch, book.coverUrl, ch.id in state.readChapterIds,
                                resume?.takeIf { it.lastChapterId == ch.id && it.percent < 100 }, { open(ch) })
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(bg.copy(alpha = .78f), Color.Transparent)))
                .statusBarsPadding().padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = onBg) }
                Text(providerLabel, Modifier.weight(1f), color = onBg, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                if (book != null) Box(Modifier.background(CardDark.copy(alpha = if (glass) 0.7f else 0.85f), CircleShape)
                    .border(if (depth) 1.dp else 0.dp, accent.copy(alpha = 0.25f), CircleShape)) {
                    ReaderBookmark(state.isBookmarked) { viewModel.toggleBookmark(book.slugPath) }
                }
            }
        }
    }
}

@Composable
internal fun ChapterTile(ch: BaeToonChapter, cover: String?, read: Boolean, progress: BaeToonReadingProgress?,
                        open: () -> Unit, download: (() -> Unit)? = null, downloadState: String? = null) {
    val sheet = download != null
    val shape = RoundedCornerShape(10.dp)
    val highlight = if (progress == null) Modifier else Modifier.background(Lilac.copy(alpha = .14f), shape)
        .border(1.dp, Lilac.copy(alpha = .7f), shape)
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).clip(shape).then(highlight)
        .clickable(onClick = open).padding(horizontal = 8.dp, vertical = if (sheet) 6.dp else 5.dp),
        verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(ch.thumbnail ?: cover, null, Modifier.fillMaxWidth(if (sheet) .27f else .36f)
            .aspectRatio(if (sheet) 1.85f else 2.75f).clip(RoundedCornerShape(8.dp)).background(ReaderLine),
            contentScale = ContentScale.Crop)
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(ch.label, Modifier.weight(1f, fill = false), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                if (!read && progress == null && (ch.date.equals("Today", true) || Regex("(?i)^[0-9]+ (min|hour)").containsMatchIn(ch.date))) {
                    Text("NEW", Modifier.padding(start = 6.dp).background(PurpleFill, CircleShape)
                        .padding(horizontal = 5.dp), fontSize = 9.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
            val subtitle = when {
                downloadState == "failed" -> "Download failed · Retry"
                progress != null && sheet -> "Page ${progress.lastPageIndex + 1} of ${progress.totalPages} · ${progress.percent}%"
                progress != null -> "In progress · ${progress.percent}%"
                read -> "Read"
                else -> listOf(ch.date, ch.source).filter { it.isNotBlank() }.joinToString(" · ")
            }
            if (subtitle.isNotEmpty()) Text(subtitle, color = MutedInk, fontSize = 12.sp)
            if (sheet && progress != null) PageLine(progress.percent / 100f, Modifier.padding(top = 5.dp).height(4.dp))
        }
        when {
            progress != null -> Icon(Icons.Default.MenuBook, "Reading", tint = Lilac)
            read -> Icon(Icons.Default.Check, "Read", tint = Lilac)
            download == null -> Icon(Icons.Default.ChevronRight, null)
            downloadState == "busy" -> CircularProgressIndicator(Modifier.size(22.dp), color = Lilac, strokeWidth = 2.dp)
            downloadState == "saved" -> Icon(Icons.Default.OfflinePin, "Available offline", tint = Lilac)
            else -> IconButton(download) { Icon(Icons.Default.Download, "Download ${ch.label}") }
        }
    }
    if (progress == null) HorizontalDivider(Modifier.padding(horizontal = 16.dp), .5.dp, ReaderLine)
}

@Composable
private fun ChapterGridTile(
    ch: BaeToonChapter,
    cover: String?,
    read: Boolean,
    progress: BaeToonReadingProgress?,
    modifier: Modifier = Modifier,
    open: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    val accent = Lilac
    val glass = LocalBlurGlassEnabled.current
    val depth = LocalCard3DDepth.current
    val borderColor = when {
        progress != null -> accent
        read -> ReaderLine.copy(alpha = 0.6f)
        depth -> accent.copy(alpha = 0.25f)
        else -> ReaderLine
    }
    val baseCard = if (glass) CardDark.copy(alpha = 0.74f) else CardDark
    val bgColor = when {
        progress != null -> accent.copy(alpha = 0.14f)
        read -> CardElevated
        else -> baseCard
    }
    Column(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(if (depth && progress == null) 1.2.dp else 1.dp, borderColor, shape)
            .clickable(onClick = open)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.4f)
                .background(ReaderLine)
        ) {
            AsyncImage(
                model = ch.thumbnail ?: cover,
                contentDescription = ch.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
            )
            if (progress != null || read) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.78f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (progress != null) Icons.Default.MenuBook else Icons.Default.Check,
                        contentDescription = if (progress != null) "Reading" else "Read",
                        tint = Lilac,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            if (progress != null) {
                PageLine(
                    fraction = progress.percent / 100f,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 6.dp, vertical = 5.dp)
                        .height(3.dp)
                )
            }
        }
        Column(modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp)) {
            Text(
                text = ch.label,
                color = if (read && progress == null) MutedInk else TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val meta = when {
                progress != null -> "${progress.percent}%"
                read -> "Read"
                else -> ch.date.ifBlank { ch.source }
            }
            if (meta.isNotBlank()) {
                Text(
                    text = meta,
                    color = if (progress != null) Lilac else MutedInk,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
