package com.sumanonline.sumanmovies.ui.screens.catalog

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.ui.theme.LocalAnimationSpeedScale
import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark
import java.time.Year
import java.util.Locale

private val gold = Color(0xFFFFBA00)
private val rounded = RoundedCornerShape(10.dp)
private val accent: Color @Composable get() = if (LocalThemeIsDark.current) gold else Color(0xFF875300)
private val edge: Color @Composable get() = if (LocalThemeIsDark.current) Color(0xFF48494F) else MaterialTheme.colorScheme.outline
private val muted: Color @Composable get() = if (LocalThemeIsDark.current) Color(0xFFC2C2C9) else MaterialTheme.colorScheme.onSurfaceVariant
private val panel: Color @Composable get() = if (LocalThemeIsDark.current) Color(0xFF0C0C0E) else MaterialTheme.colorScheme.surface

@Composable
fun CatalogScreen(
    viewModel: CatalogViewModel,
    onMediaClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onGenreClick: ((String) -> Unit)? = null
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(viewModel) { viewModel.open() }
    var sheet by rememberSaveable { mutableStateOf(false) }
    var allGenres by rememberSaveable { mutableStateOf(false) }
    var allTrending by rememberSaveable { mutableStateOf(false) }
    val active = state.filters != SearchFilters()
    val browse = state.query.isBlank() && !active
    val focus = LocalFocusManager.current
    val dark = LocalThemeIsDark.current
    val list = rememberLazyListState()
    LaunchedEffect(state.query, state.filters) {
        if (list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 0) list.scrollToItem(0)
    }
    Surface(modifier.fillMaxSize(), color = if (dark) Color.Black else MaterialTheme.colorScheme.background,
        contentColor = if (dark) Color.White else MaterialTheme.colorScheme.onBackground) {
        Box(Modifier.fillMaxSize().statusBarsPadding().imePadding(), contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = 680.dp).fillMaxSize().padding(horizontal = 15.dp)) {
                Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onBack?.invoke() }, modifier = Modifier.size(34.dp).offset(x = (-7).dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                    }
                    Text("Search", fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.semantics { heading() })
                }
                SearchBarField(state.query, active || sheet, viewModel::query) {
                    focus.clearFocus()
                    sheet = true
                }
                LazyColumn(state = list, modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 28.dp)) {
                    if (browse) {
                        if (state.history.isNotEmpty()) {
                            item("recent") {
                                Section("Recent searches", "Clear all", action = viewModel::clearHistory)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(state.history.distinct(), key = { it }) { term ->
                                        Row(Modifier.clip(RoundedCornerShape(7.dp)).background(panel)
                                            .border(1.dp, edge, RoundedCornerShape(7.dp))
                                            .clickable { focus.clearFocus(); viewModel.query(term, true) }
                                            .padding(start = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.History, null, Modifier.size(14.dp), tint = muted)
                                            Text(term, Modifier.padding(start = 6.dp).widthIn(max = 160.dp), fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            IconButton({ viewModel.remove(term) }, Modifier.size(30.dp)) {
                                                Icon(Icons.Default.Close, "Remove $term", Modifier.size(14.dp), tint = muted)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item("genres") {
                            Section("Browse by genre", if (allGenres) "Show less" else "See all", arrow = !allGenres) {
                                allGenres = !allGenres
                            }
                            GenreGrid(allGenres) { genre ->
                                focus.clearFocus()
                                if (onGenreClick != null) onGenreClick(genre)
                                else viewModel.apply(SearchFilters(genre = genre))
                            }
                        }
                        item("trending") {
                            Section("Trending now", if (allTrending) "Show less" else "See all", trending = true) {
                                allTrending = !allTrending
                            }
                        }
                    } else item("results") {
                        Section("Search results", if (active) "Reset filters" else "") { viewModel.apply(SearchFilters()) }
                    }
                    when {
                        state.loading -> item("loading") { Skeleton() }
                        state.rows.isEmpty() -> item("empty") {
                            Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (state.failed) "Couldn’t load titles" else "No matching titles", color = muted)
                                TextButton(onClick = { viewModel.refresh() }) { Text("Try again", color = accent) }
                            }
                        }
                        else -> items(if (browse && !allTrending) state.rows.take(3) else state.rows,
                            key = { "media:${it.item.mediaType}:${it.item.id}" }) { row ->
                            Result(row) { focus.clearFocus(); onMediaClick(row.item) }
                        }
                    }
                }
            }
        }
    }
    if (sheet) Filters(state.filters, state.rows, { sheet = false }) {
        sheet = false
        viewModel.apply(it)
    }
}

@Composable
private fun SearchBarField(query: String, active: Boolean, change: (String, Boolean) -> Unit, filters: () -> Unit) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val voice = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) result.data
            ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull { it.isNotBlank() }
            ?.let { change(it, true) }
    }
    val ink = LocalContentColor.current
    Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        BasicTextField(query, { change(it, false) }, Modifier.weight(1f).heightIn(min = 41.dp)
            .background(panel, rounded).border(1.dp, edge, rounded).semantics { contentDescription = "Search titles and directors" },
            singleLine = true, textStyle = TextStyle(color = ink, fontSize = 14.sp), cursorBrush = SolidColor(accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { focus.clearFocus(); change(query, true) }),
            decorationBox = { input ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Search, null, Modifier.padding(horizontal = 12.dp).size(21.dp), tint = accent)
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text("Movies, series, directors...", color = muted, fontSize = 14.sp,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                        input()
                    }
                    if (query.isEmpty()) {
                        IconButton(onClick = {
                            focus.clearFocus()
                            try {
                                voice.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM))
                            } catch (_: android.content.ActivityNotFoundException) {
                                Toast.makeText(context, "Voice search is unavailable on this device", Toast.LENGTH_SHORT).show()
                            }
                        }, modifier = Modifier.size(38.dp)) { Icon(Icons.Default.Mic, "Voice search", tint = accent) }
                    } else IconButton({ change("", false) }, Modifier.size(38.dp)) {
                        Icon(Icons.Default.Close, "Clear search", Modifier.size(19.dp))
                    }
                }
            })
        IconButton(filters, Modifier.size(43.dp, 41.dp).background(if (active) gold else panel, rounded)
            .border(1.dp, if (active) gold else edge, rounded)) {
            Icon(Icons.Default.Tune, "Search filters", tint = if (active) Color.Black else ink)
        }
    }
}

@Composable
private fun Section(title: String, label: String, arrow: Boolean = false, trending: Boolean = false, action: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = if (trending) 49.dp else 43.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (trending) Icon(Icons.Default.TrendingUp, null, Modifier.padding(end = 7.dp).size(22.dp), tint = accent)
        Text(title, Modifier.weight(1f).semantics { heading() }, fontWeight = FontWeight.Bold, fontSize = 15.5.sp)
        if (label.isNotEmpty()) Row(Modifier.clickable(role = Role.Button, onClick = action).padding(vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            if (arrow) Icon(Icons.Default.ChevronRight, null, Modifier.size(16.dp), tint = accent)
        }
    }
}

@Composable
private fun GenreGrid(all: Boolean, click: (String) -> Unit) {
    val art = ImageBitmap.imageResource(R.drawable.search_genres)
    val w = art.width / 2
    val h = art.height / 2
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        (if (all) genres else genres.take(4)).chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                pair.forEachIndexed { column, name ->
                    val index = row * 2 + column
                    Box(Modifier.weight(1f).aspectRatio(2.4f).clip(rounded).background(panel)
                        .border(0.8.dp, edge, rounded).clickable { click(name) }, contentAlignment = Alignment.CenterStart) {
                        if (index < 4) Canvas(Modifier.matchParentSize()) {
                            drawImage(art, srcOffset = IntOffset(column * w, row * h), srcSize = IntSize(w, h),
                                dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                            drawRect(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = 0.46f), Color.Transparent)))
                        }
                        Text(name, Modifier.padding(horizontal = 11.dp), color = if (index < 4) Color.White else LocalContentColor.current,
                            fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 18.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun Result(row: SearchRow, click: () -> Unit) {
    val item = row.item
    var fallback by remember(item.backdropUrl, item.posterUrl) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().clickable(onClick = click).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        AsyncImage(model = item.backdropUrl?.takeIf { !fallback && it.isNotBlank() } ?: item.posterUrl,
            onError = { fallback = true },
            contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth(0.35f).aspectRatio(1.58f)
                .clip(rounded).background(panel))
        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
            Text(item.title, fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(listOfNotNull(item.year?.takeIf(String::isNotBlank), row.kind).joinToString(" · "),
                color = muted, fontSize = 13.sp, lineHeight = 19.sp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (row.sources.isNotEmpty()) Spacer(Modifier.padding(end = 6.dp).size(7.dp)
                    .background(Color(0xFF30CB55), CircleShape))
                val info = row.sources.ifEmpty { item.genres.take(2) }.joinToString(" · ")
                Text(info.ifBlank { item.provider.uppercase() }, fontSize = 12.sp, lineHeight = 17.sp,
                    color = muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Icon(Icons.Default.ChevronRight, null, Modifier.size(18.dp), tint = muted)
    }
    HorizontalDivider(color = edge, thickness = 0.7.dp)
}

@Composable
private fun Skeleton() {
    val speed = LocalAnimationSpeedScale.current
    val sweep = if (speed > 0f) rememberInfiniteTransition(label = "Search loading").animateFloat(
        -0.5f, 1.5f, infiniteRepeatable(tween((1150 * speed).toInt().coerceAtLeast(1), easing = LinearEasing)),
        label = "Search shimmer") else null
    val base = if (LocalThemeIsDark.current) Color(0xFF303135) else Color(0xFFDCE1E8)
    fun Modifier.shimmer() = clip(rounded).drawWithContent {
        drawRect(base)
        if (sweep != null) {
            val width = size.width
            val x = sweep.value * width
            drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.23f), Color.Transparent),
                Offset(x - width * 0.4f, 0f), Offset(x + width * 0.4f, size.height)))
        }
    }
    Column(Modifier.clearAndSetSemantics {
        contentDescription = "Loading titles"
        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
    }) {
        repeat(3) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.fillMaxWidth(0.25f).aspectRatio(1.14f).shimmer())
                Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.fillMaxWidth(0.78f).height(14.dp).shimmer())
                    Spacer(Modifier.fillMaxWidth(0.57f).height(11.dp).shimmer())
                    Spacer(Modifier.fillMaxWidth(0.42f).height(10.dp).shimmer())
                }
                Icon(Icons.Default.ChevronRight, null, Modifier.size(18.dp), tint = muted)
            }
            HorizontalDivider(color = edge, thickness = 0.7.dp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Filters(current: SearchFilters, rows: List<SearchRow>, dismiss: () -> Unit, apply: (SearchFilters) -> Unit) {
    var draft by rememberSaveable { mutableStateOf(current) }
    var more by rememberSaveable { mutableStateOf(false) }
    val years = remember { (Year.now().value + 2 downTo 1888).map { it.toString() } }
    val languages = remember(rows, current) {
        (listOf("en", "hi", "ja", "ko", "zh", "bn", "ta", "te", "tr", "es", "fr", "de", "it", "pt", "ar") +
            rows.mapNotNull { it.item.originalLanguage } + listOfNotNull(current.language)).distinct()
            .associateBy { Locale.forLanguageTag(it).getDisplayLanguage(Locale.ENGLISH) }.toSortedMap()
    }
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        containerColor = if (LocalThemeIsDark.current) Color(0xFF131416) else MaterialTheme.colorScheme.surface,
        contentColor = if (LocalThemeIsDark.current) Color.White else MaterialTheme.colorScheme.onSurface,
        dragHandle = { Spacer(Modifier.padding(vertical = 10.dp).size(39.dp, 4.dp).background(muted, CircleShape)) }) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Search filters", Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 21.sp)
                IconButton(dismiss, Modifier.size(34.dp)) { Icon(Icons.Default.Close, "Close filters") }
            }
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(bottom = 18.dp)) {
                FilterTitle("Type")
                Options(listOf("All", "Movies", "Series", "Anime"), draft.type) { draft = draft.copy(type = it) }
                FilterTitle("Genre")
                val initial = listOf("Action", "Adventure", "Comedy")
                val choices = if (more) genres else (initial + listOfNotNull(draft.genre)).distinct() + "+ More"
                Options(choices, draft.genre) {
                    if (it == "+ More") more = true else draft = draft.copy(genre = it.takeUnless { it == draft.genre })
                }
                FilterTitle("Release year")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Picker("From year", draft.from?.toString(), years.filter { it.toInt() <= (draft.to ?: Int.MAX_VALUE) },
                        Modifier.weight(1f)) { draft = draft.copy(from = it?.toInt()) }
                    Picker("To year", draft.to?.toString(), years.filter { it.toInt() >= (draft.from ?: 0) },
                        Modifier.weight(1f)) { draft = draft.copy(to = it?.toInt()) }
                }
                FilterTitle("Language")
                Picker("All languages", languages.entries.firstOrNull { it.value == draft.language }?.key,
                    languages.keys.toList()) { draft = draft.copy(language = it?.let(languages::get)) }
                FilterTitle("Provider")
                Options(listOf("All") + providers.map { it.displayName }, draft.provider?.displayName ?: "All", scroll = true) { name ->
                    draft = draft.copy(provider = providers.find { it.displayName == name })
                }
                FilterTitle("Sort by")
                Picker("Relevance", draft.sort, sorts.drop(1)) { draft = draft.copy(sort = it ?: sorts.first()) }
            }
            HorizontalDivider(color = edge)
            Row(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton({ draft = SearchFilters(); more = false }) {
                    Text("Reset", color = if (LocalThemeIsDark.current) Color.White else Color.Black, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                Button({ apply(draft) }, Modifier.fillMaxWidth(0.57f), shape = RoundedCornerShape(13.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = gold, contentColor = Color.Black)) {
                    Text("Apply filters", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun FilterTitle(text: String) {
    Text(text, Modifier.padding(top = 8.dp, bottom = 4.dp), fontWeight = FontWeight.Bold, fontSize = 14.sp)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Options(values: List<String>, chosen: String?, scroll: Boolean = false, choose: (String) -> Unit) {
    FlowRow(modifier = if (scroll) Modifier.horizontalScroll(rememberScrollState()) else Modifier,
        horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        values.forEach { label ->
            val active = chosen == label
            val shape = RoundedCornerShape(9.dp)
            Text(label, Modifier.clip(shape).background(if (active) gold else Color.Transparent)
                .border(0.8.dp, if (active) gold else muted, shape)
                .semantics { selected = active }.clickable(role = Role.Button) { choose(label) }
                .padding(horizontal = if (values.size > 4 || values.contains("+ More")) 9.dp else 13.dp, vertical = 6.dp),
                color = if (active) Color.Black else LocalContentColor.current,
                fontSize = 12.5.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun Picker(label: String, selectedValue: String?, options: List<String>,
                   modifier: Modifier = Modifier, select: (String?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(Modifier.fillMaxWidth().clip(rounded).border(0.8.dp, muted, rounded)
            .clickable(role = Role.Button) { open = true }.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text(selectedValue ?: label, Modifier.weight(1f), fontSize = 13.sp, lineHeight = 16.sp)
            Icon(Icons.Default.KeyboardArrowDown, null, Modifier.size(18.dp))
        }
        DropdownMenu(open, { open = false }, modifier = Modifier.heightIn(max = 310.dp)) {
            DropdownMenuItem(text = { Text(label) }, onClick = { open = false; select(null) })
            options.forEach { option ->
                DropdownMenuItem(text = { Text(option) }, onClick = { open = false; select(option) })
            }
        }
    }
}
