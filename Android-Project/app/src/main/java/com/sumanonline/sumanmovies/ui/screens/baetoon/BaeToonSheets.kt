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
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.SurfaceDark
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import com.sumanonline.sumanmovies.ui.theme.contrastInk

import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import android.app.Activity
import android.content.ContextWrapper
import android.content.SharedPreferences
import android.view.WindowManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.roundToInt

internal data class ReaderOptions(
    val paged: Boolean = false,
    val fit: Int = 0,
    val brightness: Int = 75,
    val customBrightness: Boolean = false,
    val background: Int = 0,
    val gaps: Boolean = false,
    val progress: Boolean = true,
    val awake: Boolean = true
) {
    val color get() = papers[background]
    fun save(prefs: SharedPreferences) {
        prefs.edit().putBoolean("paged", paged).putInt("fit", fit).putInt("brightness", brightness)
            .putBoolean("customBrightness", customBrightness)
            .putInt("background", background).putBoolean("gaps", gaps).putBoolean("progress", progress)
            .putBoolean("awake", awake).apply()
    }

    companion object {
        val papers = listOf(Color.Black, Color.Gray, Color.White)
        fun load(prefs: SharedPreferences) = ReaderOptions(
            prefs.getBoolean("paged", false), prefs.getInt("fit", 0).coerceIn(0, 2),
            prefs.getInt("brightness", 75).coerceIn(1, 100), prefs.getBoolean("customBrightness", false),
            prefs.getInt("background", 0).coerceIn(0, 2),
            prefs.getBoolean("gaps", false), prefs.getBoolean("progress", true), prefs.getBoolean("awake", true)
        )
    }
}

@Composable
internal fun ReaderDisplay(options: ReaderOptions) {
    val view = LocalView.current
    DisposableEffect(view, options.awake, options.customBrightness, options.brightness) {
        val activity = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>().firstOrNull()
        val window = activity?.window
        val keep = view.keepScreenOn
        view.keepScreenOn = options.awake
        if (window != null) {
            window.attributes = window.attributes.apply {
                screenBrightness = if (options.customBrightness) {
                    (options.brightness / 100f).coerceIn(0.01f, 1.0f)
                } else {
                    WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        }
        onDispose {
            view.keepScreenOn = keep
            if (window != null && options.customBrightness) {
                window.attributes = window.attributes.apply {
                    screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReaderSheet(title: String, close: () -> Unit, count: Int? = null, body: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), containerColor = SurfaceDark,
        contentColor = TextPrimary, scrimColor = Color.Black.copy(alpha = .48f),
        dragHandle = { Box(Modifier.padding(vertical = 10.dp).size(42.dp, 4.dp).background(TextMuted.copy(alpha = 0.6f), CircleShape)) }) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.73f).padding(bottom = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 21.sp)
                if (count != null) Text("  $count", color = MutedInk, fontSize = 17.sp)
                Spacer(Modifier.weight(1f))
                IconButton(close) { Icon(Icons.Default.Close, "Close", tint = TextPrimary) }
            }
            body()
        }
    }
}

@Composable
internal fun ChapterSheet(
    chapters: List<BaeToonChapter>, state: BaeToonDetailsUiState, cover: String?,
    downloads: Map<String, String>, download: (String) -> Unit, retry: () -> Unit,
    close: () -> Unit, open: (String) -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var newest by rememberSaveable { mutableStateOf(true) }
    val results = remember(chapters, query, newest) {
        chapterOrder(chapters.filter { it.label.contains(query.trim(), ignoreCase = true) }, newest)
    }
    ReaderSheet("Chapters", close, chapters.size) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(query, { query = it }, Modifier.weight(1f), singleLine = true,
                placeholder = { Text("Search chapters", color = MutedInk) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = TextPrimary) },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary,
                    focusedBorderColor = Lilac, unfocusedBorderColor = ReaderLine, cursorColor = Lilac,
                    focusedContainerColor = CardDark, unfocusedContainerColor = CardDark))
            OutlinedIconButton({ newest = !newest }, Modifier.size(48.dp), shape = RoundedCornerShape(12.dp)) {
                Icon(if (newest) Icons.Default.South else Icons.Default.North, if (newest) "Show oldest first" else "Show newest first", tint = TextPrimary)
            }
        }
        when {
            state.isLoading -> CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally), color = Lilac)
            state.error != null -> TextButton(retry) { Text("Couldn’t load chapters · Retry", color = Lilac) }
            results.isEmpty() -> Text("No matching chapters", Modifier.padding(16.dp), color = MutedInk)
            else -> key(query, newest) {
                LazyColumn {
                    items(results, key = { it.id }) { ch ->
                        ChapterTile(ch, cover, ch.id in state.readChapterIds,
                            state.resumeProgress?.takeIf { it.lastChapterId == ch.id }, { open(ch.id) },
                            { download(ch.id) }, downloads[ch.id])
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingsSheet(initial: ReaderOptions, close: () -> Unit, commit: (ReaderOptions) -> Unit) {
    var draft by remember { mutableStateOf(initial) }
    ReaderSheet("Reader settings", close) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            SettingTitle("Reading mode")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice("Vertical", !draft.paged, Icons.Default.ViewDay) { draft = draft.copy(paged = false) }
                Choice("Paged", draft.paged, Icons.Default.Article) { draft = draft.copy(paged = true) }
            }
            SettingTitle("Page fit")
            Row(Modifier.clip(RoundedCornerShape(10.dp)).border(1.dp, ReaderLine, RoundedCornerShape(10.dp))) {
                listOf("Fit width", "Fit screen", "Original").forEachIndexed { index, text ->
                    Choice(text, draft.fit == index) { draft = draft.copy(fit = index) }
                }
            }
            Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LightMode, null)
                Text("  Brightness", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                if (draft.customBrightness) {
                    TextButton(onClick = { draft = draft.copy(customBrightness = false) }) {
                        Text("Use system", color = Lilac, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(if (draft.customBrightness) "${draft.brightness}%" else "System")
            }
            Slider(draft.brightness.toFloat(), { draft = draft.copy(brightness = it.roundToInt(), customBrightness = true) },
                Modifier.semantics { contentDescription = "Reader brightness" }, valueRange = 1f..100f,
                colors = SliderDefaults.colors(thumbColor = Lilac, activeTrackColor = Lilac, inactiveTrackColor = ReaderLine))
            HorizontalDivider(color = ReaderLine)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Background", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                ReaderOptions.papers.forEachIndexed { i, color ->
                    val name = listOf("Black", "Gray", "White")[i]
                    IconToggleButton(draft.background == i, { draft = draft.copy(background = i) },
                        Modifier.semantics { contentDescription = name }) {
                        Box(Modifier.size(34.dp).background(color, CircleShape)
                            .border(2.dp, if (draft.background == i) Lilac else Color.Gray, CircleShape), Alignment.Center) {
                            if (draft.background == i) Icon(Icons.Default.Check, null, tint = if (i == 2) Color.Black else Color.White)
                        }
                    }
                }
            }
            SettingSwitch("Page gaps", draft.gaps) { draft = draft.copy(gaps = it) }
            SettingSwitch("Show progress", draft.progress) { draft = draft.copy(progress = it) }
            SettingSwitch("Keep screen on", draft.awake) { draft = draft.copy(awake = it) }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton({ draft = ReaderOptions() }, Modifier.weight(.8f)) { Text("Reset", color = Lilac, fontWeight = FontWeight.Bold) }
            Box(Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(PurpleFill)
                .clickable { commit(draft) }.height(46.dp), Alignment.Center) {
                Text("Done", color = Lilac.contrastInk, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            }
        }
    }
}

@Composable
private fun SettingTitle(label: String) {
    Text(label, Modifier.padding(vertical = 7.dp), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
}

@Composable
private fun RowScope.Choice(label: String, selected: Boolean, icon: ImageVector? = null, select: () -> Unit) {
    val accent = Lilac
    val ink = if (selected) accent.contrastInk else TextPrimary
    val shape = RoundedCornerShape(if (icon != null) 10.dp else 5.dp)
    Row(Modifier.weight(1f).clip(shape).background(if (selected) accent else CardElevated)
        .border(if (icon != null) 1.dp else 0.dp, if (selected) accent else ReaderLine, shape)
        .selectable(selected, onClick = select).heightIn(min = if (icon != null) 48.dp else 38.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) Icon(icon, null, Modifier.padding(end = 8.dp), tint = ink)
        Text(label, color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun SettingSwitch(label: String, value: Boolean, change: (Boolean) -> Unit) {
    val accent = Lilac
    HorizontalDivider(color = ReaderLine)
    Row(Modifier.fillMaxWidth().toggleable(value, onValueChange = change).heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), color = TextPrimary, fontWeight = FontWeight.SemiBold)
        Switch(value, null, colors = SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor = accent.contrastInk,
            uncheckedThumbColor = TextSecondary, uncheckedTrackColor = CardElevated, uncheckedBorderColor = ReaderLine))
    }
}
