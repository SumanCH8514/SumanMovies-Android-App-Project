package com.sumanonline.sumanmovies.ui.screens.home

import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.posterDepth
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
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
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.cast.CastDevicePickerDialog
import com.sumanonline.sumanmovies.cast.CastManager
import com.sumanonline.sumanmovies.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.ui.components.HeroBannerCarousel
import com.sumanonline.sumanmovies.ui.components.homeGold
import com.sumanonline.sumanmovies.ui.screens.customization.HomeTabsStyle
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary

private val homeAction: Color @Composable get() = MaterialTheme.colorScheme.primary

@Composable
internal fun HomeFeature(
    state: HomeUiState, viewModel: HomeViewModel, style: HomeTabsStyle,
    play: (MediaItem) -> Unit, details: (MediaItem) -> Unit, search: () -> Unit
) {
    val featured = state.heroItems.ifEmpty { listOfNotNull(state.heroItem) }
    val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    BoxWithConstraints(Modifier.fillMaxWidth().background(Color.Black)) {
        val height = maxWidth.coerceIn(320.dp, 530.dp) + (inset - 24.dp).coerceAtLeast(0.dp) +
            100.dp * (LocalDensity.current.fontScale - 1f).coerceAtLeast(0f)
        Box(Modifier.fillMaxWidth().height(height)) {
            when {
                featured.isNotEmpty() -> key(state.selectedCategory) {
                    HeroBannerCarousel(featured, { it.id in state.bookmarkedIds },
                        play, viewModel::toggleBookmark, details, Modifier.fillMaxSize())
                }
                state.isLoading -> {
                    val brush = rememberHomeShimmerBrush()
                    Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Spacer(Modifier.fillMaxWidth(0.65f).height(34.dp).background(brush, RoundedCornerShape(6.dp)))
                        Spacer(Modifier.fillMaxWidth(0.49f).height(11.dp).background(brush, CircleShape))
                        Spacer(Modifier.fillMaxWidth(0.72f).height(33.dp).background(brush, RoundedCornerShape(6.dp)))
                    }
                }
                else -> TextButton({ viewModel.selectCategory(state.selectedCategory) }, Modifier.align(Alignment.Center)) {
                    Text("Reload featured titles", color = homeGold)
                }
            }
            Column(Modifier.fillMaxWidth().statusBarsPadding().windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .background(if (style == HomeTabsStyle.TOP_GLASS) Color.Black.copy(alpha = 0.15f) else Color.Transparent)) {
                Row(Modifier.fillMaxWidth().padding(start = 13.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    FilmMark()
                    Text("SumanMovies", Modifier.weight(1f).padding(start = 6.dp), color = Color.White,
                        fontSize = 15.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.ExtraBold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                    HomeCast()
                    IconButton(search, Modifier.size(38.dp)) {
                        Icon(Icons.Default.Search, appText(R.string.ui_search), Modifier.size(23.dp), tint = Color.White)
                    }
                }
                Row(Modifier.fillMaxWidth().selectableGroup().padding(horizontal = 21.dp)) {
                    viewModel.categories.forEach { category ->
                        val active = state.selectedCategory == category
                        Box(Modifier.weight(1f).heightIn(min = 31.dp).selectable(active, role = Role.Tab) {
                            if (!active) viewModel.selectCategory(category)
                        }, contentAlignment = Alignment.Center) {
                            Column(Modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(when (category) {
                                    "Movies" -> appText(R.string.ui_movies)
                                    "Series" -> appText(R.string.ui_series)
                                    "Anime" -> appText(R.string.ui_anime)
                                    "Drama" -> appText(R.string.ui_drama)
                                    else -> category
                                }, color = Color.White, fontSize = 12.5.sp, lineHeight = 16.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium)
                                Spacer(Modifier.padding(top = 3.dp).fillMaxWidth().height(2.5.dp)
                                    .background(if (active) homeGold else Color.Transparent, CircleShape))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilmMark() {
    val logoColor = homeGold
    Canvas(Modifier.size(29.dp, 23.dp)) {
        val w = size.width
        val h = size.height
        fun x(f: Float, y: Float) = w * (0.88f * f + 0.12f * (1f - y))
        val frame = Path().apply {
            moveTo(x(0.04f, 0.05f), h * 0.05f)
            lineTo(x(0.96f, 0.05f), h * 0.05f)
            lineTo(x(0.96f, 0.95f), h * 0.95f)
            lineTo(x(0.04f, 0.95f), h * 0.95f)
            close()
        }
        drawPath(frame, logoColor, style = androidx.compose.ui.graphics.drawscope.Stroke(
            width = h * 0.10f, join = StrokeJoin.Round))
        listOf(0.11f, 0.89f).forEach { y ->
            repeat(7) { n ->
                drawLine(logoColor, Offset(x(0.05f + n * 0.15f, y), h * (y - 0.07f)),
                    Offset(x(0.03f + n * 0.15f, y), h * (y + 0.07f)), w * 0.055f)
            }
        }
        drawPath(Path().apply {
            moveTo(w * 0.42f, h * 0.28f)
            lineTo(w * 0.69f, h * 0.5f)
            lineTo(w * 0.37f, h * 0.72f)
            close()
        }, logoColor)
    }
}

@Composable
private fun HomeCast() {
    val context = LocalContext.current
    val manager = remember(context) { CastManager.getInstance(context) }
    var open by rememberSaveable { mutableStateOf(false) }
    val state by manager.castState.collectAsState()
    IconButton({ open = true }, Modifier.size(38.dp)) {
        Icon(if (state.isCasting) Icons.Default.CastConnected else Icons.Default.Cast,
            "Cast to a device", Modifier.size(21.dp), tint = if (state.isCasting) homeGold else Color.White)
    }
    if (open) {
        DisposableEffect(manager) {
            manager.startDiscovery()
            onDispose { manager.stopDiscovery() }
        }
        CastDevicePickerDialog(state, homeGold, manager::selectDevice, manager::disconnect,
            manager::setVolume, onDismiss = { open = false })
    }
}

@Composable
private fun ShelfTitle(title: String, seeAll: () -> Unit, count: Int? = null, clear: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = 33.dp).padding(start = 12.dp, end = 9.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f, fill = false).semantics { heading() },
                fontWeight = FontWeight.ExtraBold, color = TextPrimary, fontSize = 14.5.sp, lineHeight = 17.sp)
            if (count != null) Text("  $count", color = TextSecondary, fontSize = 10.sp)
        }
        if (clear != null) Text(appText(R.string.ui_clear), Modifier.clickable(role = Role.Button, onClick = clear)
            .padding(horizontal = 7.dp, vertical = 7.dp), fontSize = 10.5.sp, color = homeAction,
            fontWeight = FontWeight.SemiBold)
        Row(Modifier.clickable(role = Role.Button, onClick = seeAll).padding(start = 4.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(appText(R.string.ui_see), fontSize = 11.sp, color = homeAction, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Default.ChevronRight, null, Modifier.size(13.dp), tint = homeAction)
        }
    }
}

@Composable
internal fun ContinueShelf(
    history: List<WatchHistoryEntity>, seeAll: () -> Unit, clear: () -> Unit,
    play: (WatchHistoryEntity) -> Unit, more: (WatchHistoryEntity) -> Unit
) {
    ShelfTitle(appText(R.string.ui_continue), seeAll, history.size, clear)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = ((maxWidth - 23.dp) / 2).coerceAtMost(268.dp)
        LazyRow(contentPadding = PaddingValues(horizontal = 8.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            items(history, key = { it.id }) { item ->
                val episodic = item.mediaType.uppercase() in setOf("SERIES", "ANIME", "DRAMA")
                val title = remember(item.title, episodic) {
                    if (episodic) item.title.replace(episodeSuffix, "").trim().ifBlank { item.title } else item.title
                }
                val meta = when {
                    episodic -> "S${item.seasonNumber} · E${item.episodeNumber}"
                    item.mediaType == "TV_CHANNEL" -> "Live TV"
                    else -> "Movie"
                }
                Column(Modifier.width(width).clickable(onClickLabel = "Resume $title") { play(item) }) {
                    Box(Modifier.fillMaxWidth().aspectRatio(1.75f).posterDepth(RoundedCornerShape(7.dp)).clip(RoundedCornerShape(7.dp)).background(Color(0xFF1C1C22))) {
                        HomeArt(listOf(item.stillUrl, item.backdropUrl, item.posterUrl))
                        Spacer(Modifier.matchParentSize().background(Brush.verticalGradient(
                            0.55f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.66f))))
                        Icon(Icons.Default.PlayArrow, null, Modifier.align(Alignment.Center).size(25.dp)
                            .background(Color.Black.copy(alpha = 0.58f), CircleShape)
                            .border(0.9.dp, Color.White, CircleShape).padding(5.dp), tint = Color.White)
                        if (item.durationMs > 0) {
                            val position = item.positionMs.coerceIn(0L, item.durationMs)
                            val left = item.durationMs - position
                            val minutes = left / 60000 + if (left % 60000 == 0L) 0 else 1
                            Text("${minutes}m left", Modifier.align(Alignment.BottomEnd).padding(end = 5.dp, bottom = 13.dp)
                                .background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 4.dp, vertical = 2.dp), color = Color.White,
                                fontSize = 9.sp, lineHeight = 11.sp, fontWeight = FontWeight.Medium)
                            Box(Modifier.align(Alignment.BottomCenter).padding(horizontal = 5.dp, vertical = 4.dp)
                                .fillMaxWidth().height(3.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.38f))) {
                                Spacer(Modifier.fillMaxWidth(position.toFloat() / item.durationMs)
                                    .fillMaxHeight().background(homeGold, CircleShape))
                            }
                        }
                    }
                    Row(Modifier.padding(start = 4.dp, top = 4.dp), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(title, color = TextPrimary, fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp, lineHeight = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(meta, color = TextSecondary, fontSize = 9.5.sp, lineHeight = 12.sp)
                        }
                        IconButton({ more(item) }, Modifier.size(24.dp)) {
                            Icon(Icons.Default.MoreVert, "Options for $title", Modifier.size(15.dp), tint = TextPrimary)
                        }
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
}

private val episodeSuffix = Regex("""(?i)\s*(?:-\s*)?(?:S\d+E\d+|Season\s*\d+).*$""")

@Composable
private fun BoxScope.HomeArt(urls: List<String?>) {
    val images = remember(urls) { urls.filterNotNull().filter(String::isNotBlank).distinct() }
    var index by remember(images) { mutableIntStateOf(0) }
    if (index < images.size) AsyncImage(images[index], null, Modifier.matchParentSize(),
        contentScale = ContentScale.Crop, onError = { index++ })
}

@Composable
internal fun TrendingMoviesShelf(
    movies: List<MediaItem>, featured: List<MediaItem>, details: (MediaItem) -> Unit,
    seeAll: (String, String) -> Unit
) {
    val title = appText(R.string.ui_top)
    val logos = remember(featured) { featured.associate { it.id to it.logoUrl } }
    val ranked = remember(movies) { movies.distinctBy { it.id }.take(10) }
    ShelfTitle(title, { seeAll("top_10_trending_movies", title) })
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val width = (maxWidth * 0.286f).coerceAtMost(196.dp)
        LazyRow(contentPadding = PaddingValues(horizontal = 11.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            itemsIndexed(ranked, key = { _, item -> item.id }) { index, item ->
                val rank = index + 1
                val logo = logos[item.id] ?: item.logoUrl
                var failed by remember(logo) { mutableStateOf(false) }
                val useLogo = !failed && !logo.isNullOrBlank() && !item.backdropUrl.isNullOrBlank()
                Box(Modifier.width(width + 6.dp).height(width * 1.5f)
                    .semantics { contentDescription = "Number $rank, ${item.title}" }
                    .clickable(role = Role.Button) { details(item) }) {
                    Box(Modifier.padding(start = 6.dp).fillMaxSize().posterDepth(RoundedCornerShape(6.dp)).clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF16161C))) {
                        if (useLogo) {
                            HomeArt(listOf(item.backdropUrl, item.posterUrl))
                            Spacer(Modifier.matchParentSize().background(Brush.verticalGradient(
                                0.44f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.86f))))
                            AsyncImage(logo, null, Modifier.align(Alignment.BottomEnd)
                                .padding(end = 5.dp, bottom = 10.dp).fillMaxWidth(if (rank == 10) 0.54f else 0.68f)
                                .fillMaxHeight(0.27f), contentScale = ContentScale.Fit, onError = { failed = true })
                        } else {
                            HomeArt(listOf(item.posterUrl, item.backdropUrl))
                            if (item.posterUrl.isNullOrBlank()) Text(item.title,
                                Modifier.align(Alignment.BottomEnd).padding(start = 30.dp, end = 4.dp, bottom = 8.dp),
                                color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.sp, lineHeight = 12.sp)
                        }
                    }
                    RankNumber(rank)
                }
            }
        }
    }
    Spacer(Modifier.height(24.dp))
}

@Composable
private fun RankNumber(rank: Int) {
    val number = rank.toString()
    val paint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create("sans-serif-black", Typeface.ITALIC)
            strokeJoin = Paint.Join.ROUND
        }
    }
    val outline = homeGold.toArgb()
    Canvas(Modifier.fillMaxSize()) {
        paint.textSize = size.height * if (rank == 10) 0.28f else 0.34f
        val x = 0.9.dp.toPx()
        val baseline = size.height - 1.5.dp.toPx()
        val canvas = drawContext.canvas.nativeCanvas
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1.8.dp.toPx()
        paint.color = outline
        canvas.drawText(number, x, baseline, paint)
        paint.style = Paint.Style.FILL
        paint.color = android.graphics.Color.BLACK
        canvas.drawText(number, x, baseline, paint)
    }
}
