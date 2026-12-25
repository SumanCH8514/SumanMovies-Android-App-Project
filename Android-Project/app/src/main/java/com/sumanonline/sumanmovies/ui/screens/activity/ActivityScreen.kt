package com.sumanonline.sumanmovies.ui.screens.activity

import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.R
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.ui.theme.LocalAmoledBlack
import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark
import java.time.LocalDate
import java.time.format.*
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Immutable
private data class HistoryColors(
    val background: Color,
    val surface: Color,
    val field: Color,
    val fieldBorder: Color,
    val primary: Color,
    val secondary: Color,
    val control: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val track: Color,
    val destructive: Color
)

@Composable
private fun historyColors(): HistoryColors {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalThemeIsDark.current
    val amoled = LocalAmoledBlack.current
    return remember(scheme, dark, amoled) {
        if (dark) HistoryColors(
            background = if (amoled) Color.Black else Color(0xFF08080B),
            surface = if (amoled) Color.Black else Color(0xFF1C1C24),
            field = if (amoled) Color.Black else Color(0xFF131319),
            fieldBorder = Color(0xFF3E3E48),
            primary = Color.White,
            secondary = Color(0xFFBDBDC7),
            control = Color(0xFFE2E2EB),
            line = Color(0xFF35353F),
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            track = Color(0xFF414149),
            destructive = Color(0xFFFF5757)
        ) else HistoryColors(
            background = scheme.background,
            surface = scheme.surface,
            field = scheme.surface,
            fieldBorder = Color(0xFF95A5B7),
            primary = scheme.onBackground,
            secondary = scheme.onSurfaceVariant,
            control = scheme.onSurface,
            line = scheme.outline,
            accent = scheme.primary,
            onAccent = scheme.onPrimary,
            track = Color(0xFFCBD8D7),
            destructive = scheme.error
        )
    }
}

private val episodeSuffix = Regex("""(?i)\s*(?:-\s*)?(?:S\d+E\d+|Season\s*\d+).*$""")

@Composable
fun ActivityScreen(
    viewModel: ActivityViewModel,
    onResumeMedia: (item: MediaItem, season: Int, episode: Int) -> Unit,
    onPlayFromStart: (MediaItem, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
    onNavigateDetails: ((MediaItem) -> Unit)? = null,
    onOpenTracker: (() -> Unit)? = null
) {
    val colors = historyColors()
    val state by viewModel.uiState.collectAsState()
    val filters by viewModel.filters.collectAsState()
    var clear by rememberSaveable { mutableStateOf(false) }
    var removeId by rememberSaveable { mutableStateOf<String?>(null) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    val context = LocalContext.current
    LaunchedEffect(viewModel) {
        viewModel.messages.collect { android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_SHORT).show() }
    }
    LaunchedEffect(viewModel) {
        while (true) {
            viewModel.refreshZone()
            today = LocalDate.now()
            delay(60_000)
        }
    }
    val groups = state.groups
    val lastDay = remember(groups) { groups.keys.lastOrNull() }
    val focus = LocalFocusManager.current
    val scroll = rememberLazyListState()
    val dateFormat = remember(LocalConfiguration.current.locales) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    }
    val selectionColors = remember(colors.accent) {
        TextSelectionColors(colors.accent, colors.accent.copy(alpha = 0.25f))
    }
    CompositionLocalProvider(
        LocalContentColor provides colors.primary,
        LocalTextSelectionColors provides selectionColors
    ) {
        LazyColumn(
            modifier.fillMaxSize().background(colors.background).statusBarsPadding().imePadding(),
            state = scroll,
            contentPadding = PaddingValues(horizontal = 15.dp, vertical = 8.dp)
        ) {
            item(key = "controls") {
                HistoryControls(colors, state, filters, viewModel::setFilterQuery, viewModel::setTab,
                    onSort = viewModel::reverseOrder, onClear = { clear = true }, onOpenTracker = onOpenTracker)
            }
            when {
                state.loading -> item { Box(Modifier.fillParentMaxWidth().padding(36.dp), Alignment.Center) {
                    CircularProgressIndicator(color = colors.accent)
                } }
                state.failed -> item { TextButton(onClick = viewModel::reload) {
                    Text("Couldn’t load watch history. Retry", color = colors.accent)
                } }
                groups.isEmpty() -> item {
                    Box(Modifier.fillParentMaxWidth().padding(vertical = 56.dp), Alignment.Center) {
                        Text(when {
                            state.total == 0 -> "No watch history yet"
                            filters.query.isNotBlank() -> "No matching history"
                            filters.tab == ActivityFilterTab.COMPLETED -> "No completed titles"
                            else -> "No titles in progress"
                        }, color = colors.secondary)
                    }
                }
                else -> groups.forEach { (date, entries) ->
                    item(key = "day:$date", contentType = "day") {
                        Text(when (date) {
                            today -> "Today"
                            today.minusDays(1) -> "Yesterday"
                            else -> date.format(dateFormat)
                        }, Modifier.padding(top = if (date == groups.keys.first()) 15.dp else 8.dp, bottom = 4.dp)
                            .semantics { heading() }, fontSize = 18.sp, lineHeight = 23.sp, fontWeight = FontWeight.Bold)
                    }
                    items(entries, key = { "record:${it.id}" }, contentType = { "history" }) { entry ->
                        HistoryItem(colors, entry, viewModel, onResumeMedia, onPlayFromStart, onNavigateDetails) {
                            focus.clearFocus()
                            removeId = entry.id
                        }
                        if (entry !== entries.last() || date != lastDay) HorizontalDivider(color = colors.line, thickness = 0.8.dp)
                    }
                }
            }
        }
    }
    if (clear || removeId != null) {
        val dismiss = { clear = false; removeId = null }
        AlertDialog(
            onDismissRequest = dismiss, containerColor = colors.surface,
            title = { Text(if (clear) "Clear watch history?" else "Remove from history?", color = colors.primary) },
            text = { Text(if (clear) "This deletes all watch history and saved progress, including titles hidden by filters."
                else "This deletes the saved progress for this entry.", color = colors.secondary) },
            confirmButton = { TextButton(onClick = {
                if (clear) viewModel.clearAllHistory() else removeId?.let(viewModel::removeHistoryItem)
                dismiss()
            }) { Text(if (clear) "Clear all" else "Remove", color = colors.destructive) } },
            dismissButton = { TextButton(onClick = dismiss) { Text(appText(R.string.action_cancel), color = colors.accent) } }
        )
    }
}

@Composable
private fun HistoryControls(
    colors: HistoryColors,
    state: ActivityUiState, filters: HistoryFilters, onQuery: (String) -> Unit,
    onTab: (ActivityFilterTab) -> Unit, onSort: () -> Unit, onClear: () -> Unit,
    onOpenTracker: (() -> Unit)? = null
) {
    val focus = LocalFocusManager.current
    Row(Modifier.fillMaxWidth().padding(start = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(appText(R.string.ui_history), Modifier.widthIn(max = 214.dp), fontWeight = FontWeight.Bold,
            fontSize = 23.sp, lineHeight = 27.sp, letterSpacing = (-0.4).sp)
        Text("  ${state.total}", color = colors.secondary, fontSize = 15.sp)
        Spacer(Modifier.weight(1f))
        if (onOpenTracker != null) {
            Row(
                Modifier.clip(CircleShape).background(colors.surface)
                    .border(0.8.dp, colors.accent.copy(alpha = 0.5f), CircleShape)
                    .clickable(onClick = onOpenTracker)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.BarChart, null, Modifier.size(15.dp), tint = colors.accent)
                Spacer(Modifier.width(4.dp))
                Text("Tracker", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(4.dp))
        }
        IconButton(onClick = onClear, enabled = state.total > 0) {
            Icon(Icons.Outlined.DeleteOutline, "Clear watch history", Modifier.offset(x = 10.dp).size(24.dp),
                tint = if (state.total == 0) colors.primary.copy(alpha = 0.38f) else colors.control)
        }
    }
    val searchInteraction = remember { MutableInteractionSource() }
    val searchFocused by searchInteraction.collectIsFocusedAsState()
    Spacer(Modifier.height(5.dp))
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(colors.field)
        .border(1.dp, if (searchFocused) colors.accent else colors.fieldBorder, RoundedCornerShape(10.dp)).padding(start = 12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Search, null, Modifier.size(21.dp), tint = colors.accent)
        BasicTextField(
            value = filters.query, onValueChange = onQuery, interactionSource = searchInteraction,
            modifier = Modifier.weight(1f).padding(start = 6.dp).semantics { contentDescription = "Search watch history" },
            singleLine = true, cursorBrush = SolidColor(colors.accent),
            textStyle = TextStyle(color = colors.primary, fontSize = 14.sp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
            decorationBox = { input ->
                Box(Modifier.heightIn(min = 39.dp), contentAlignment = Alignment.CenterStart) {
                    if (filters.query.isEmpty()) Text("Search watch history", color = colors.secondary,
                        fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    input()
                }
            }
        )
        if (filters.query.isNotEmpty()) IconButton({ onQuery("") }, Modifier.size(38.dp)) {
            Icon(Icons.Default.Close, "Clear search", Modifier.size(18.dp))
        }
        VerticalDivider(Modifier.height(23.dp), color = colors.line)
        IconButton(onClick = onSort, modifier = Modifier.size(width = 44.dp, height = 39.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Sort, null, Modifier.size(18.dp))
                Icon(if (filters.newest) Icons.Default.ArrowDownward else Icons.Default.ArrowUpward,
                    if (filters.newest) "Newest first. Sort oldest first" else "Oldest first. Sort newest first",
                    Modifier.offset(x = (-5).dp).size(16.dp))
            }
        }
    }
    Spacer(Modifier.height(13.dp))
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val counts = listOf(state.total, state.watching, state.total - state.watching)
        val wide = maxWidth < 324.dp || LocalDensity.current.fontScale > 1.08f || counts.first() > 999
        Row(if (wide) Modifier.horizontalScroll(rememberScrollState()) else Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActivityFilterTab.entries.forEachIndexed { i, tab ->
                val label = tab.label
                val active = tab == filters.tab
                val width = if (wide) Modifier else Modifier.weight(if (i == 0) 0.65f else 1f)
                Row(width.heightIn(min = 34.dp).clip(CircleShape).background(if (active) colors.accent else colors.surface)
                    .border(0.8.dp, if (active) colors.accent else colors.line, CircleShape)
                    .semantics { selected = active }.clickable(role = Role.Tab) { focus.clearFocus(); onTab(tab) }
                    .padding(horizontal = if (wide) 16.dp else 2.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = if (active) colors.onAccent else colors.control,
                        fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
                    Text("  ${counts[i]}", color = if (active) colors.onAccent else colors.secondary,
                        fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun HistoryAction(
    label: String, icon: ImageVector, tint: Color, enabled: Boolean = true, onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, Modifier.size(20.dp), tint = tint)
        Spacer(Modifier.width(12.dp))
        Text(label, color = tint, fontSize = 14.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun HistoryMenu(colors: HistoryColors, dismiss: () -> Unit, actions: @Composable ColumnScope.() -> Unit) {
    val margin = with(LocalDensity.current) { 8.dp.roundToPx() }
    var above by remember { mutableStateOf(false) }
    var pointerX by remember { mutableIntStateOf(0) }
    val position = remember(margin) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(0)
                val maxY = (windowSize.height - popupContentSize.height - margin).coerceAtLeast(0)
                val x = if (layoutDirection == LayoutDirection.Ltr) {
                    anchorBounds.right - popupContentSize.width
                } else anchorBounds.left
                val left = x.coerceIn(minOf(margin, maxX), maxX)
                val below = anchorBounds.bottom - margin
                above = below > maxY && anchorBounds.center.y > windowSize.height / 2
                val y = if (above) anchorBounds.top + margin - popupContentSize.height else below
                pointerX = anchorBounds.center.x - left
                return IntOffset(left, y.coerceIn(minOf(margin, maxY), maxY))
            }
        }
    }
    Popup(popupPositionProvider = position, onDismissRequest = dismiss,
        properties = PopupProperties(focusable = true)) {
        Column(Modifier.width(218.dp).heightIn(max = (LocalConfiguration.current.screenHeightDp - 48).coerceAtLeast(96).dp)
            .drawBehind {
                val tip = 12.dp.toPx()
                val radius = 14.dp.toPx()
                val top = if (above) 0f else tip
                val bottom = if (above) size.height - tip else size.height
                val x = pointerX.toFloat().coerceIn(radius + tip / 2, (size.width - radius - tip / 2).coerceAtLeast(radius + tip / 2))
                val path = Path().apply {
                    moveTo(radius, top)
                    if (!above) {
                        lineTo(x - tip / 2, top)
                        lineTo(x, 0f)
                        lineTo(x + tip / 2, top)
                    }
                    lineTo(size.width - radius, top)
                    quadraticBezierTo(size.width, top, size.width, top + radius)
                    lineTo(size.width, bottom - radius)
                    quadraticBezierTo(size.width, bottom, size.width - radius, bottom)
                    if (above) {
                        lineTo(x + tip / 2, bottom)
                        lineTo(x, size.height)
                        lineTo(x - tip / 2, bottom)
                    }
                    lineTo(radius, bottom)
                    quadraticBezierTo(0f, bottom, 0f, bottom - radius)
                    lineTo(0f, top + radius)
                    quadraticBezierTo(0f, top, radius, top)
                    close()
                }
                drawPath(path, colors.surface)
                drawPath(path, colors.fieldBorder, style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()))
            }
            .padding(top = if (above) 6.dp else 18.dp, bottom = if (above) 18.dp else 6.dp)
            .verticalScroll(rememberScrollState()), content = actions)
    }
}

@Composable
private fun HistoryItem(
    colors: HistoryColors,
    entry: WatchHistoryEntity, viewModel: ActivityViewModel,
    resume: (MediaItem, Int, Int) -> Unit,
    restart: (MediaItem, Int, Int) -> Unit,
    details: ((MediaItem) -> Unit)?, remove: () -> Unit
) {
    var menu by remember(entry.id) { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val type = MediaType.entries.firstOrNull { it.name.equals(entry.mediaType, true) } ?: MediaType.MOVIE
    val label = when (type) {
        MediaType.MOVIE -> "Movie"
        MediaType.TV_CHANNEL -> "Live TV"
        else -> "S${entry.seasonNumber} E${entry.episodeNumber}"
    }
    val title = remember(entry) {
        if (type == MediaType.MOVIE || type == MediaType.TV_CHANNEL) entry.title
        else entry.title.replace(episodeSuffix, "").trim().ifBlank { entry.title }
    }
    val media = MediaItem(id = entry.mediaId, title = entry.title, posterUrl = entry.posterUrl,
        backdropUrl = entry.backdropUrl, mediaType = type)
    val play = { resume(media, entry.seasonNumber, entry.episodeNumber) }
    Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Play", onClick = play).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.widthIn(max = 540.dp).fillMaxWidth(0.407f).aspectRatio(1.95f)
            .clip(RoundedCornerShape(9.dp)).background(colors.surface), contentAlignment = Alignment.Center) {
            val images = remember(entry) {
                listOf(entry.stillUrl, entry.backdropUrl, entry.posterUrl).filterNotNull().filter(String::isNotBlank).distinct()
            }
            var index by remember(images) { mutableIntStateOf(0) }
            if (index < images.size) AsyncImage(
                model = images[index], contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(), onError = { index++ }
            )
            Icon(Icons.Default.PlayArrow, null, Modifier.size(27.dp).background(Color.Black.copy(alpha = 0.72f),
                CircleShape).padding(5.dp), tint = Color.White)
        }
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            Column(Modifier.fillMaxWidth().heightIn(min = 69.dp)) {
                Text(title, Modifier.padding(end = 19.dp), fontWeight = FontWeight.Bold, fontSize = 15.sp,
                    lineHeight = 20.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(label + entry.timeLabel(), Modifier.padding(top = 3.dp), color = colors.secondary,
                    fontSize = 12.sp, lineHeight = 16.sp)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    when {
                        entry.isCompleted -> {
                            Icon(Icons.Default.CheckCircle, null, Modifier.size(17.dp), tint = colors.accent)
                            Text("  Completed", color = colors.accent, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 17.sp)
                        }
                        entry.durationMs > 0 -> {
                            val progress = (entry.positionMs.toFloat() / entry.durationMs).coerceIn(0f, 1f)
                            Box(Modifier.fillMaxWidth(0.72f).height(5.dp).clip(CircleShape).background(colors.track)) {
                                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(colors.accent, CircleShape))
                            }
                            Text("${(progress * 100).roundToInt()}%", Modifier.padding(start = 8.dp),
                                fontSize = 12.sp, lineHeight = 17.sp, color = colors.control)
                        }
                        else -> Text("In progress", color = colors.accent, fontSize = 12.sp)
                    }
                }
            }
            Box(Modifier.align(Alignment.TopEnd).offset(x = 12.dp, y = (-11).dp)) {
                IconButton(onClick = {
                    focus.clearFocus()
                    keyboard?.hide()
                    menu = true
                }) {
                    Icon(Icons.Default.MoreVert, "Options for $title", Modifier.size(28.dp)
                        .background(if (menu) colors.surface else Color.Transparent, CircleShape).padding(5.dp),
                        tint = colors.primary)
                }
                if (menu) {
                    val favorite by remember(viewModel, media.id) {
                        viewModel.isFavorite(media.id)
                    }.collectAsState(initial = null)
                    val item = media.copy(title = title)
                    HistoryMenu(colors, dismiss = { menu = false }) {
                        HistoryAction("Play from start", Icons.Outlined.Replay, colors.primary) {
                            menu = false
                            restart(media, entry.seasonNumber, entry.episodeNumber)
                        }
                        if (details != null) HistoryAction("View details", Icons.Outlined.Info, colors.primary) {
                            menu = false
                            details(item)
                        }
                        HistoryAction(
                            if (favorite == true) "Remove from favorites" else "Add to favorites",
                            if (favorite == true) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            colors.primary, enabled = favorite != null
                        ) {
                            menu = false
                            viewModel.toggleFavorite(item)
                        }
                        HistoryAction(
                            if (entry.isCompleted) "Mark as unwatched" else "Mark as watched",
                            if (entry.isCompleted) Icons.Outlined.RadioButtonUnchecked else Icons.Outlined.CheckCircle,
                            colors.primary
                        ) {
                            menu = false
                            viewModel.setWatched(entry.id, !entry.isCompleted)
                        }
                        HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = colors.fieldBorder)
                        HistoryAction("Remove from history", Icons.Outlined.DeleteOutline, colors.destructive) {
                            menu = false
                            remove()
                        }
                    }
                }
            }
        }
    }
}
