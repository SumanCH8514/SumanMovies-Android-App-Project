package com.sumanonline.sumanmovies.ui.screens.tracker

import com.sumanonline.sumanmovies.ui.theme.contrastInk
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.local.tracker.TrackerEntryEntity
import com.sumanonline.sumanmovies.data.tracker.TrackerCategory
import com.sumanonline.sumanmovies.data.tracker.TrackerSearchItem
import com.sumanonline.sumanmovies.data.tracker.TrackerStatus
import com.sumanonline.sumanmovies.ui.theme.LocalAmoledBlack
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark
import kotlin.math.roundToInt

@Immutable
data class TrackerColors(
    val background: Color,
    val surface: Color,
    val elevated: Color,
    val border: Color,
    val primary: Color,
    val secondary: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val watching: Color,
    val completed: Color,
    val planning: Color,
    val paused: Color,
    val destructive: Color,
    val track: Color
)

@Composable
fun trackerColors(): TrackerColors {
    val isDark = LocalThemeIsDark.current
    val amoled = LocalAmoledBlack.current
    val appAccent = LocalAppAccent.current.adaptive
    val scheme = MaterialTheme.colorScheme
    return remember(isDark, amoled, appAccent, scheme) {
        if (isDark) {
            TrackerColors(
                background = if (amoled) Color.Black else Color(0xFF0A0A0D),
                surface = if (amoled) Color(0xFF141418) else Color(0xFF15151B),
                elevated = Color(0xFF1D1D24),
                border = Color(0xFF2D2D36),
                primary = Color.White,
                secondary = Color(0xFFB8B8C4),
                muted = Color(0xFF9696A5),
                accent = appAccent,
                onAccent = appAccent.contrastInk,
                watching = appAccent,
                completed = Color(0xFF69DBA6),
                planning = Color(0xFFB9A6F5),
                paused = Color(0xFFF5B759),
                destructive = Color(0xFFFF5E5E),
                track = Color(0xFF2C2C34)
            )
        } else {
            TrackerColors(
                background = scheme.background,
                surface = scheme.surface,
                elevated = scheme.surfaceVariant,
                border = scheme.outline.copy(alpha = 0.55f),
                primary = scheme.onBackground,
                secondary = scheme.onSurfaceVariant,
                muted = scheme.onSurfaceVariant,
                accent = appAccent,
                onAccent = appAccent.contrastInk,
                watching = appAccent,
                completed = Color(0xFF168A5C),
                planning = Color(0xFF6348B8),
                paused = Color(0xFFB86C00),
                destructive = scheme.error,
                track = Color(0xFFD6DAE0)
            )
        }
    }
}

fun statusVisual(statusKey: String, colors: TrackerColors): Triple<ImageVector, Color, String> {
    return when (TrackerStatus.fromKey(statusKey)) {
        TrackerStatus.WATCHING -> Triple(Icons.Default.PlayArrow, colors.watching, "Watching")
        TrackerStatus.COMPLETED -> Triple(Icons.Default.CheckCircle, colors.completed, "Completed")
        TrackerStatus.CAUGHT_UP -> Triple(Icons.Default.CheckCircle, colors.completed, "Caught up")
        TrackerStatus.PLANNING -> Triple(Icons.Default.Schedule, colors.planning, "Planning")
        TrackerStatus.WATCHLIST -> Triple(Icons.Default.Schedule, colors.planning, "Watchlist")
        TrackerStatus.ON_HOLD -> Triple(Icons.Default.PauseCircle, colors.paused, "On hold")
        TrackerStatus.PAUSED -> Triple(Icons.Default.PauseCircle, colors.paused, "Paused")
        TrackerStatus.DROPPED -> Triple(Icons.Outlined.Cancel, colors.destructive, "Dropped")
        TrackerStatus.REWATCHING -> Triple(Icons.Default.Replay, colors.accent, "Rewatching")
    }
}

fun formatRuntime(minutes: Int): String {
    if (minutes <= 0) return ""
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}

fun formatScoreText(score: Float): String {
    return if (score % 1f == 0f) "${score.toInt()}/10" else "${String.format("%.1f", score)}/10"
}

@Composable
fun TrackerProgressBar(
    percent: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val clamped = (percent / 100f).coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .height(5.dp)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

@Composable
fun TrackerAnchoredMenu(
    colors: TrackerColors,
    dismiss: () -> Unit,
    widthDp: Int = 224,
    content: @Composable ColumnScope.() -> Unit
) {
    val margin = with(LocalDensity.current) { 8.dp.roundToPx() }
    var above by remember { mutableStateOf(false) }
    var pointerX by remember { mutableIntStateOf(0) }
    val position = remember(margin) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(0)
                val maxY = (windowSize.height - popupContentSize.height - margin).coerceAtLeast(0)
                val x = if (layoutDirection == LayoutDirection.Ltr) {
                    anchorBounds.right - popupContentSize.width
                } else {
                    anchorBounds.left
                }
                val left = x.coerceIn(minOf(margin, maxX), maxX)
                val below = anchorBounds.bottom - margin
                above = below > maxY && anchorBounds.center.y > windowSize.height / 2
                val y = if (above) anchorBounds.top + margin - popupContentSize.height else below
                pointerX = anchorBounds.center.x - left
                return IntOffset(left, y.coerceIn(minOf(margin, maxY), maxY))
            }
        }
    }
    Popup(
        popupPositionProvider = position,
        onDismissRequest = dismiss,
        properties = PopupProperties(focusable = true)
    ) {
        Column(
            modifier = Modifier
                .width(widthDp.dp)
                .heightIn(max = (LocalConfiguration.current.screenHeightDp - 48).coerceAtLeast(96).dp)
                .drawBehind {
                    val tip = 10.dp.toPx()
                    val radius = 14.dp.toPx()
                    val top = if (above) 0f else tip
                    val bottom = if (above) size.height - tip else size.height
                    val x = pointerX.toFloat().coerceIn(
                        radius + tip / 2f,
                        (size.width - radius - tip / 2f).coerceAtLeast(radius + tip / 2f)
                    )
                    val path = Path().apply {
                        moveTo(radius, top)
                        if (!above) {
                            lineTo(x - tip / 2f, top)
                            lineTo(x, 0f)
                            lineTo(x + tip / 2f, top)
                        }
                        lineTo(size.width - radius, top)
                        quadraticBezierTo(size.width, top, size.width, top + radius)
                        lineTo(size.width, bottom - radius)
                        quadraticBezierTo(size.width, bottom, size.width - radius, bottom)
                        if (above) {
                            lineTo(x + tip / 2f, bottom)
                            lineTo(x, size.height)
                            lineTo(x - tip / 2f, bottom)
                        }
                        lineTo(radius, bottom)
                        quadraticBezierTo(0f, bottom, 0f, bottom - radius)
                        lineTo(0f, top + radius)
                        quadraticBezierTo(0f, top, radius, top)
                        close()
                    }
                    drawPath(path, colors.elevated)
                    drawPath(path, colors.border, style = Stroke(1.dp.toPx()))
                }
                .padding(top = if (above) 6.dp else 16.dp, bottom = if (above) 16.dp else 6.dp)
                .verticalScroll(rememberScrollState()),
            content = content
        )
    }
}

@Composable
fun TrackerMenuAction(
    label: String,
    icon: ImageVector,
    tint: Color,
    badgeCount: Int = 0,
    badgeBg: Color = Color.Transparent,
    badgeFg: Color = Color.Black,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 46.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, modifier = Modifier.size(19.dp), tint = tint)
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (badgeCount > 0) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(badgeBg)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeCount.toString(),
                    color = badgeFg,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToTrackerChooserSheet(
    colors: TrackerColors,
    onDismiss: () -> Unit,
    onPickCategory: (TrackerCategory) -> Unit,
    onImportWatchHistory: () -> Unit,
    onImportAniList: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.primary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(42.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.border)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Add to Tracker",
                    color = colors.primary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, "Close", tint = colors.primary)
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.elevated)
                    .clickable {
                        onDismiss()
                        onPickCategory(TrackerCategory.MOVIE)
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Search, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Search for a title", color = colors.muted, fontSize = 14.sp)
            }
            Spacer(Modifier.height(14.dp))
            ChooserRow(Icons.Default.Movie, "Movie", "Search TMDB movies", colors) {
                onDismiss()
                onPickCategory(TrackerCategory.MOVIE)
            }
            ChooserRow(Icons.Default.Tv, "Series", "Search TV and web series", colors) {
                onDismiss()
                onPickCategory(TrackerCategory.SERIES)
            }
            ChooserRow(Icons.Outlined.AutoAwesome, "Anime", "Search AniList", colors) {
                onDismiss()
                onPickCategory(TrackerCategory.ANIME)
            }
            HorizontalDivider(Modifier.padding(vertical = 12.dp), color = colors.border)
            Text(
                text = "Import from",
                color = colors.primary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            ImportRow(
                icon = Icons.Outlined.History,
                badgeText = null,
                label = "Watch history",
                colors = colors
            ) {
                onDismiss()
                onImportWatchHistory()
            }
            ImportRow(
                icon = null,
                badgeText = "AL",
                label = "AniList library",
                colors = colors
            ) {
                onDismiss()
                onImportAniList()
            }
        }
    }
}

@Composable
private fun ChooserRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    colors: TrackerColors,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.elevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = colors.accent, modifier = Modifier.size(21.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.primary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = colors.secondary, fontSize = 12.5.sp)
        }
        Icon(Icons.Default.ChevronRight, null, tint = colors.muted)
    }
}

@Composable
private fun ImportRow(
    icon: ImageVector?,
    badgeText: String?,
    label: String,
    colors: TrackerColors,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(28.dp),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                Icon(icon, null, tint = colors.primary, modifier = Modifier.size(20.dp))
            } else if (badgeText != null) {
                Text(badgeText, color = colors.primary, fontSize = 15.sp, fontWeight = FontWeight.Black)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = colors.primary,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Icon(Icons.Default.ChevronRight, null, tint = colors.muted)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddTrackerSheet(
    item: TrackerSearchItem,
    colors: TrackerColors,
    onDismiss: () -> Unit,
    onSave: (status: String, inWatchlist: Boolean, watchedEps: Int, rating: Float?, notes: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedStatus by remember(item) {
        mutableStateOf(item.existingEntry?.status ?: TrackerStatus.PLANNING.key)
    }
    var inWatchlist by remember(item) {
        mutableStateOf(item.existingEntry?.inWatchlist ?: false)
    }
    var watchedEps by remember(item) {
        mutableIntStateOf(item.existingEntry?.watchedEpisodes ?: 0)
    }
    var rating by remember(item) {
        mutableStateOf(item.existingEntry?.personalRating)
    }
    var notes by remember(item) {
        mutableStateOf(item.existingEntry?.notes.orEmpty())
    }
    val statuses = remember(item.category) { TrackerStatus.selectableStatusesFor(item.category) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.primary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = item.posterUrl ?: item.backdropUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 56.dp, height = 80.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.elevated)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = colors.primary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    val meta = buildList {
                        if (item.releaseYear.isNotBlank()) add(item.releaseYear)
                        add(item.category.label.removeSuffix("s").ifBlank { item.category.label })
                        if (item.runtimeMinutes > 0 && item.category == TrackerCategory.MOVIE) add(formatRuntime(item.runtimeMinutes))
                        if (item.totalEpisodes > 0 && item.category != TrackerCategory.MOVIE) add("${item.totalEpisodes} eps")
                    }.joinToString(" · ")
                    Text(meta, color = colors.secondary, fontSize = 12.5.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("Tracking status", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                statuses.chunked(3).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { st ->
                            val active = selectedStatus == st.key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (active) colors.accent else colors.elevated)
                                    .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(10.dp))
                                    .clickable { selectedStatus = st.key }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = st.label,
                                    color = if (active) colors.onAccent else colors.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                        repeat(3 - row.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.elevated)
                    .clickable { inWatchlist = !inWatchlist }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (inWatchlist) Icons.Default.CheckCircle else Icons.Default.Add,
                    contentDescription = null,
                    tint = if (inWatchlist) colors.accent else colors.secondary,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (inWatchlist) "Saved in Watchlist" else "Also save to Watchlist",
                    color = colors.primary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            if (item.category != TrackerCategory.MOVIE) {
                Spacer(Modifier.height(16.dp))
                Text("Episode progress", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.elevated)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { if (watchedEps > 0) watchedEps-- }) {
                        Icon(Icons.Default.Remove, "Decrease", tint = colors.primary)
                    }
                    Text(
                        text = if (item.totalEpisodes > 0) "$watchedEps / ${item.totalEpisodes}" else "$watchedEps watched",
                        color = colors.primary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = {
                        if (item.totalEpisodes <= 0 || watchedEps < item.totalEpisodes) watchedEps++
                    }) {
                        Icon(Icons.Default.Add, "Increase", tint = colors.accent)
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Personal rating", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    text = rating?.let { formatScoreText(it) } ?: "Optional",
                    color = if (rating != null) colors.accent else colors.muted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (star in 1..10) {
                    val filled = (rating ?: 0f) >= star
                    Icon(
                        imageVector = if (filled) Icons.Default.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Rate $star",
                        tint = if (filled) colors.accent else colors.muted,
                        modifier = Modifier
                            .size(28.dp)
                            .clickable {
                                rating = if (rating == star.toFloat()) null else star.toFloat()
                            }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Personal notes (optional)") },
                modifier = Modifier.fillMaxWidth(),
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.primary,
                    unfocusedTextColor = colors.primary,
                    focusedLabelColor = colors.accent,
                    unfocusedLabelColor = colors.muted
                )
            )
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(appText(R.string.action_cancel), color = colors.secondary)
                }
                Button(
                    onClick = {
                        onSave(selectedStatus, inWatchlist, watchedEps, rating, notes)
                        onDismiss()
                    },
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
                ) {
                    Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (item.existingEntry != null) "Update" else "Add to Tracker", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun RatingDialog(
    title: String,
    currentRating: Float?,
    colors: TrackerColors,
    onDismiss: () -> Unit,
    onSave: (Float?) -> Unit
) {
    var selected by remember(currentRating) { mutableStateOf(currentRating) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevated,
        title = { Text("Rate $title", color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = selected?.let { formatScoreText(it) } ?: "Tap a star to rate",
                    color = colors.accent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    for (i in 1..10) {
                        val filled = (selected ?: 0f) >= i
                        Icon(
                            imageVector = if (filled) Icons.Default.Star else Icons.Outlined.StarOutline,
                            contentDescription = "Rate $i",
                            tint = if (filled) colors.accent else colors.muted,
                            modifier = Modifier
                                .size(24.dp)
                                .clickable { selected = i.toFloat() }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(selected)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text(appText(R.string.action_save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = {
                onSave(null)
                onDismiss()
            }) {
                Text("Clear", color = colors.secondary)
            }
        }
    )
}

@Composable
fun NotesDialog(
    title: String,
    currentNotes: String,
    colors: TrackerColors,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember(currentNotes) { mutableStateOf(currentNotes) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.elevated,
        title = { Text("Notes for $title", color = colors.primary, fontWeight = FontWeight.Bold, fontSize = 17.sp) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 6,
                placeholder = { Text("Add thoughts, episode reminders...") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.border,
                    focusedTextColor = colors.primary,
                    unfocusedTextColor = colors.primary
                )
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(text)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent)
            ) {
                Text(appText(R.string.action_save), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text(appText(R.string.action_cancel), color = colors.secondary)
            }
        }
    )
}

@Composable
fun LiveSyncStatusBanner(
    state: TrackerSyncProgress,
    colors: TrackerColors,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!state.active) return
    val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = state.progress.coerceIn(0f, 1f),
        animationSpec = androidx.compose.animation.core.tween(420),
        label = "sync_progress"
    )
    val spinTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "sync_spin")
    val rotation by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(950, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "sync_rot"
    )
    val statusColor = when {
        state.isError -> colors.destructive
        state.isDone -> colors.completed
        else -> colors.accent
    }
    androidx.compose.ui.window.Dialog(
        onDismissRequest = { if (state.isDone || state.isError) onDismiss() },
        properties = androidx.compose.ui.window.DialogProperties(
            dismissOnBackPress = state.isDone || state.isError,
            dismissOnClickOutside = state.isDone || state.isError
        )
    ) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(colors.elevated)
                .border(1.dp, statusColor.copy(alpha = 0.55f), RoundedCornerShape(22.dp))
                .padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(statusColor.copy(alpha = 0.14f))
                    .border(2.dp, statusColor.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.animation.AnimatedContent(
                    targetState = Pair(state.isDone, state.isError),
                    label = "sync_icon"
                ) { (done, err) ->
                    when {
                        err -> Icon(Icons.Outlined.Cancel, null, tint = colors.destructive, modifier = Modifier.size(32.dp))
                        done -> Icon(Icons.Default.CheckCircle, null, tint = colors.completed, modifier = Modifier.size(32.dp))
                        else -> Icon(
                            Icons.Default.Replay,
                            null,
                            tint = colors.accent,
                            modifier = Modifier
                                .size(30.dp)
                                .graphicsLayer { rotationZ = rotation }
                        )
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = state.phase,
                color = colors.primary,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (state.detail.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = state.detail,
                    color = colors.secondary,
                    fontSize = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TrackerProgressBar(
                    percent = animatedProgress * 100f,
                    color = statusColor,
                    trackColor = colors.track,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${(animatedProgress * 100).roundToInt()}%",
                    color = statusColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            if (state.isDone || state.isError) {
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = statusColor,
                        contentColor = statusColor.contrastInk
                    )
                ) {
                    Text(if (state.isError) "Close" else "Done", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

fun TrackerEntryEntity.subtitleLine(): String {
    return when (TrackerCategory.fromKey(category)) {
        TrackerCategory.MOVIE -> buildList {
            if (releaseYear.isNotBlank()) add(releaseYear)
            if (runtimeMinutes > 0) add(formatRuntime(runtimeMinutes))
        }.joinToString(" · ").ifBlank { "Movie" }
        TrackerCategory.SERIES -> when {
            status == TrackerStatus.COMPLETED.key && totalSeasons > 0 -> "$totalSeasons seasons · ${if (totalEpisodes > 0) "$totalEpisodes episodes" else "Completed"}"
            totalEpisodes > 0 -> "S${currentSeason.coerceAtLeast(1)} E${watchedEpisodes.coerceAtLeast(1)} · $watchedEpisodes/$totalEpisodes episodes"
            watchedEpisodes > 0 -> "S${currentSeason.coerceAtLeast(1)} · $watchedEpisodes episodes"
            else -> "Series"
        }
        TrackerCategory.ANIME -> when {
            mediaFormat.equals("MOVIE", ignoreCase = true) -> buildList {
                if (releaseYear.isNotBlank()) add(releaseYear)
                add("Movie")
            }.joinToString(" · ")
            totalEpisodes > 0 -> "$watchedEpisodes/$totalEpisodes episodes"
            watchedEpisodes > 0 -> "$watchedEpisodes episodes"
            else -> "Anime"
        }
    }
}
