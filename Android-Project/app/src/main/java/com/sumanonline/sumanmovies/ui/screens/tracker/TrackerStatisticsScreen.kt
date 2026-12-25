package com.sumanonline.sumanmovies.ui.screens.tracker

import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.appText
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.data.tracker.TrackerCategory
import com.sumanonline.sumanmovies.data.tracker.TrackerStatsFilter
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun TrackerStatisticsScreen(
    viewModel: TrackerViewModel,
    onBack: () -> Unit
) {
    val colors = trackerColors()
    val stats by viewModel.statistics.collectAsState()
    val selectedCat by viewModel.statsCategory.collectAsState()
    val timeFilter by viewModel.statsTimeFilter.collectAsState()
    var filterExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshOnOpen()
    }

    val movieColor = colors.accent
    val seriesColor = Color(0xFFBFA8F7)
    val animeColor = Color(0xFF9DF0C8)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = colors.primary)
            }
            Text(
                text = "Statistics",
                color = colors.primary,
                fontSize = 23.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f)
            )
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { filterExpanded = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CalendarToday, null, tint = colors.primary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(timeFilter.label, color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Icon(Icons.Default.KeyboardArrowDown, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(
                    expanded = filterExpanded,
                    onDismissRequest = { filterExpanded = false },
                    containerColor = colors.elevated
                ) {
                    TrackerStatsFilter.entries.forEach { f ->
                        DropdownMenuItem(
                            text = { Text(f.label, color = colors.primary) },
                            onClick = {
                                filterExpanded = false
                                viewModel.setStatsTimeFilter(f)
                            }
                        )
                    }
                }
            }
        }

        val tabs: List<Pair<String, TrackerCategory?>> = listOf(
            "All" to null,
            "Movies" to TrackerCategory.MOVIE,
            "Series" to TrackerCategory.SERIES,
            "Anime" to TrackerCategory.ANIME
        )
        Row(modifier = Modifier.fillMaxWidth()) {
            tabs.forEach { (label, cat) ->
                val active = selectedCat == cat
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { viewModel.setStatsCategory(cat) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = label,
                        color = if (active) colors.primary else colors.muted,
                        fontSize = 14.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(if (active) colors.accent else colors.border.copy(alpha = 0.4f))
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "watch_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .border(3.dp, colors.accent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Schedule, null, tint = colors.accent, modifier = Modifier.size(26.dp))
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(
                                text = if (stats.isEstimatedWatchTime) "Total watch time (est.)" else "Total watch time",
                                color = colors.secondary,
                                fontSize = 13.sp
                            )
                            Text(
                                text = formatWatchTime(stats.totalWatchTimeMs),
                                color = colors.primary,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.border))
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Tv, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(stats.episodesWatched.toString(), color = colors.primary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(5.dp))
                            Text(appText(R.string.action_episodes), color = colors.secondary, fontSize = 13.sp)
                        }
                        Box(Modifier.width(1.dp).height(24.dp).background(colors.border))
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Star, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (stats.averageRating > 0f) String.format("%.1f", stats.averageRating) else "–",
                                color = colors.primary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(5.dp))
                            Text("Avg. rating", color = colors.secondary, fontSize = 13.sp)
                        }
                    }
                }
            }

            item(key = "donut") {
                Text("Completed titles", color = colors.primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val total = stats.totalCompleted.coerceAtLeast(0)
                    val segments = listOf(
                        stats.moviesCompleted to movieColor,
                        stats.seriesCompleted to seriesColor,
                        stats.animeCompleted to animeColor
                    )
                    Box(
                        modifier = Modifier.size(164.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 30.dp.toPx()
                            val pad = strokeW / 2f
                            val arcSize = Size(size.width - strokeW, size.height - strokeW)
                            if (total == 0) {
                                drawArc(
                                    color = colors.track,
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = arcSize,
                                    style = Stroke(strokeW)
                                )
                            } else {
                                var start = -90f
                                segments.forEach { (count, col) ->
                                    if (count > 0) {
                                        val sweep = (count.toFloat() / total.toFloat()) * 360f
                                        drawArc(
                                            color = col,
                                            startAngle = start,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            topLeft = Offset(pad, pad),
                                            size = arcSize,
                                            style = Stroke(strokeW, cap = StrokeCap.Butt)
                                        )
                                        start += sweep
                                    }
                                }
                            }
                        }
                        Text(
                            text = total.toString(),
                            color = colors.primary,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Spacer(Modifier.width(20.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LegendRow("Movies", stats.moviesCompleted, movieColor, colors)
                        LegendRow("Series", stats.seriesCompleted, seriesColor, colors)
                        LegendRow("Anime", stats.animeCompleted, animeColor, colors)
                    }
                }
            }

            item(key = "bars") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Watch time", color = colors.primary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("This week", color = colors.secondary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
                Spacer(Modifier.height(12.dp))
                val maxH = (stats.weeklyHours.maxOrNull() ?: 0f).coerceAtLeast(1f)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(152.dp)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    stats.weeklyHours.forEachIndexed { idx, hours ->
                        val ratio = (hours / maxH).coerceIn(0f, 1f)
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height((ratio * 114f).coerceAtLeast(if (hours > 0f) 6f else 2f).dp)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(if (hours > 0f) colors.accent else colors.track)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(stats.weeklyLabels.getOrElse(idx) { "" }, color = colors.secondary, fontSize = 11.5.sp)
                        }
                    }
                }
            }

            item(key = "streaks") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.surface)
                        .border(1.dp, colors.border.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.LocalFireDepartment, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${stats.currentStreakDays}", color = colors.primary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(5.dp))
                        Text("day streak", color = colors.secondary, fontSize = 13.sp)
                    }
                    Box(Modifier.width(1.dp).height(26.dp).background(colors.border))
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.WorkspacePremium, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${stats.bestStreakDays}", color = colors.primary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.width(5.dp))
                        Text("day best", color = colors.secondary, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendRow(label: String, count: Int, dotColor: Color, colors: TrackerColors) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(11.dp).clip(CircleShape).background(dotColor))
        Spacer(Modifier.width(10.dp))
        Text(label, color = colors.secondary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(count.toString(), color = colors.primary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
    }
}

private fun formatWatchTime(ms: Long): String {
    val totalMinutes = (ms / 60_000L).toInt().coerceAtLeast(0)
    val days = totalMinutes / (24 * 60)
    val hours = (totalMinutes % (24 * 60)) / 60
    val mins = totalMinutes % 60
    return when {
        days > 0 -> "${days}d ${hours}h ${mins}m"
        hours > 0 -> "${hours}h ${mins}m"
        else -> "${mins}m"
    }
}
