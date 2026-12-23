package com.sumanonline.sumanmovies.ui.components

import com.sumanonline.sumanmovies.ui.theme.amoledSurface

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.LocalMovies
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.sumanonline.sumanmovies.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary

@Composable
fun SectionHeader(
    title: String,
    onSeeAllClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold
        )

        if (onSeeAllClick != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onSeeAllClick() }
                    .padding(4.dp)
            ) {
                Text(
                    text = "See All",
                    color = TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = "See All",
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun buildSafeImageModel(url: String?): Any? {
    if (url.isNullOrBlank()) return null
    val context = LocalContext.current
    val animeXinHost = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getHost("AnimeXin")
    return remember(url, animeXinHost) {
        if ((animeXinHost.isNotBlank() && url.contains(animeXinHost, ignoreCase = true)) || url.contains("animexin", ignoreCase = true)) {
            ImageRequest.Builder(context)
                .data(url)
                .addHeader("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                .apply {
                    val ref = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("AnimeXin", keepTrailingSlash = true)
                    if (ref.isNotBlank()) addHeader("Referer", ref)
                }
                .crossfade(true)
                .build()
        } else {
            url
        }
    }
}

@Composable
fun VerticalPosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    rank: Int? = null,
    accentColor: Color = LocalAppAccent.current.color,
    showProviderBadge: Boolean = true
) {
    val accent = accentColor
    val card3DDepth = com.sumanonline.sumanmovies.ui.theme.LocalCard3DDepth.current
    val showLabels = com.sumanonline.sumanmovies.ui.theme.LocalShowLabels.current
    val posterModifier = if (card3DDepth) {
        Modifier
            .width(115.dp)
            .height(165.dp)
            .shadow(
                elevation = 12.dp,
                shape = RoundedCornerShape(12.dp),
                ambientColor = accent.copy(alpha = 0.55f),
                spotColor = accent.copy(alpha = 0.55f)
            )
            .clip(RoundedCornerShape(12.dp))
            .background(CardDark)
            .border(
                BorderStroke(
                    1.2.dp,
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.32f),
                            BorderDark.copy(alpha = 0.5f),
                            accent.copy(alpha = 0.25f)
                        )
                    )
                ),
                RoundedCornerShape(12.dp)
            )
    } else {
        Modifier
            .width(115.dp)
            .height(165.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(CardDark)
            .border(
                BorderStroke(1.dp, BorderDark.copy(alpha = 0.5f)),
                RoundedCornerShape(12.dp)
            )
    }
    Column(
        modifier = modifier
            .width(115.dp)
            .clickable { onClick() }
    ) {
        Box(modifier = posterModifier) {
            if (!item.posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = buildSafeImageModel(item.posterUrl),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.65f))
                    .align(Alignment.TopStart),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (item.mediaType) {
                        MediaType.SERIES, MediaType.ANIME, MediaType.DRAMA -> Icons.Default.Tv
                        MediaType.TV_CHANNEL -> Icons.Default.LiveTv
                        else -> Icons.Default.LocalMovies
                    },
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(14.dp)
                )
            }

            if (rank != null) {
                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    accent,
                                    accent.copy(alpha = 0.8f)
                                )
                            )
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .align(Alignment.TopEnd),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "#$rank",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        if (showLabels) {
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = item.title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            val meta = buildString {
                if (!item.year.isNullOrBlank()) append("${item.year} • ")
                append(
                    when (item.mediaType) {
                        MediaType.MOVIE -> "Movie"
                        MediaType.ANIME -> "Anime"
                        MediaType.DRAMA -> "Drama"
                        else -> "Series"
                    }
                )
            }

            Text(
                text = meta,
                color = TextMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ContinueWatchingCard(
    item: WatchHistoryEntity,
    onResumeClick: () -> Unit,
    onInfoClick: () -> Unit,
    onMarkWatchedClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onRestartClick: () -> Unit = {},
    onDownloadClick: () -> Unit = {},
    onMoreClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val accent = LocalAppAccent.current.color
    var menuExpanded by remember { mutableStateOf(false) }

    val progress = if (item.durationMs > 0) {
        (item.positionMs.toFloat() / item.durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }

    val remainingMs = (item.durationMs - item.positionMs).coerceAtLeast(0L)
    val remMin = (remainingMs / 1000) / 60
    val remHours = remMin / 60
    val remainingFormatted = if (item.durationMs > 0) {
        if (remHours > 0) "${remHours}h ${remMin % 60}m left" else "${remMin}m left"
    } else {
        val pct = (progress * 100).toInt()
        if (pct > 0) "$pct% watched" else "In progress"
    }

    val isSeries = item.mediaType.equals("SERIES", ignoreCase = true) ||
            item.mediaType.equals("ANIME", ignoreCase = true) ||
            item.mediaType.equals("DRAMA", ignoreCase = true)

    val cleanBaseTitle = item.title
        .replace(Regex("""(?i)\s*-\s*s\d+e\d+.*$"""), "")
        .replace(Regex("""(?i)\s*s\d+e\d+.*$"""), "")
        .replace(Regex("""(?i)\s*-\s*season\s*\d+.*$"""), "")
        .trim()
        .ifBlank { item.title }

    val displayTitle = if (isSeries) {
        "$cleanBaseTitle - S${item.seasonNumber}E${item.episodeNumber}"
    } else {
        item.title
    }

    val subtitleText = if (isSeries) {
        "S${item.seasonNumber} • E${item.episodeNumber} • $remainingFormatted"
    } else {
        "Movie • $remainingFormatted"
    }

    Column(
        modifier = modifier
            .width(225.dp)
            .clickable { onResumeClick() }
    ) {
        Box(
            modifier = Modifier
                .width(225.dp)
                .height(128.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CardDark)
                .border(
                    BorderStroke(1.dp, BorderDark),
                    RoundedCornerShape(12.dp)
                )
        ) {
            val displayImage = if (isSeries) {
                item.stillUrl?.takeIf { it.isNotBlank() }
                    ?: item.backdropUrl?.takeIf { it.isNotBlank() }
                    ?: item.posterUrl
            } else {
                item.backdropUrl?.takeIf { it.isNotBlank() }
                    ?: item.posterUrl
            }

            if (!displayImage.isNullOrBlank()) {
                AsyncImage(
                    model = buildSafeImageModel(displayImage),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.35f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.75f)
                            )
                        )
                    )
            )

            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .align(Alignment.Center),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Resume",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.72f))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), CircleShape)
                        .clickable {
                            if (onMoreClick != null) {
                                onMoreClick()
                            } else {
                                menuExpanded = true
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Options",
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            if (item.durationMs > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp, bottom = 10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.75f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = remainingFormatted,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.5.dp)
                        .align(Alignment.BottomCenter),
                    color = accent,
                    trackColor = Color.White.copy(alpha = 0.22f)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitleText,
                    color = TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    if (menuExpanded && onMoreClick == null) {
        ContinueWatchingOptionsSheet(
            item = item,
            onDismiss = { menuExpanded = false },
            onResumeClick = {
                menuExpanded = false
                onResumeClick()
            },
            onRestartClick = {
                menuExpanded = false
                onRestartClick()
            },
            onDownloadClick = {
                menuExpanded = false
                onDownloadClick()
            },
            onInfoClick = {
                menuExpanded = false
                onInfoClick()
            },
            onMarkWatchedClick = {
                menuExpanded = false
                onMarkWatchedClick()
            },
            onDeleteClick = {
                menuExpanded = false
                onDeleteClick()
            }
        )
    }
}

private fun formatPlaybackClock(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hours = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hours > 0L) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, mins, secs)
    } else {
        String.format(java.util.Locale.US, "%d:%02d", mins, secs)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContinueWatchingOptionsSheet(
    item: WatchHistoryEntity,
    onDismiss: () -> Unit,
    onResumeClick: () -> Unit,
    onRestartClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onInfoClick: () -> Unit,
    onMarkWatchedClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val accent = LocalAppAccent.current.color
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val isSeries = item.mediaType.equals("SERIES", ignoreCase = true) ||
        item.mediaType.equals("ANIME", ignoreCase = true) ||
        item.mediaType.equals("DRAMA", ignoreCase = true)

    val cleanBaseTitle = item.title
        .replace(Regex("""(?i)\s*-\s*s\d+e\d+.*$"""), "")
        .replace(Regex("""(?i)\s*s\d+e\d+.*$"""), "")
        .replace(Regex("""(?i)\s*-\s*season\s*\d+.*$"""), "")
        .trim()
        .ifBlank { item.title }

    val previewImage = if (isSeries) {
        item.stillUrl?.takeIf { it.isNotBlank() }
            ?: item.backdropUrl?.takeIf { it.isNotBlank() }
            ?: item.posterUrl
    } else {
        item.backdropUrl?.takeIf { it.isNotBlank() }
            ?: item.posterUrl
    }

    val progress = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }

    val remainingMs = (item.durationMs - item.positionMs).coerceAtLeast(0L)
    val remMin = (remainingMs / 1000L) / 60L
    val remHours = remMin / 60L
    val remainingLabel = if (item.durationMs > 0L) {
        if (remHours > 0L) "${remHours}h ${remMin % 60L}m left" else "${remMin}m left"
    } else {
        "In progress"
    }

    val metaSubtitle = if (isSeries) {
        "Season ${item.seasonNumber} • Episode ${item.episodeNumber}"
    } else {
        "Movie"
    }

    val progressSubtitle = if (item.durationMs > 0L) {
        "$remainingLabel • ${(progress * 100).toInt()}% watched"
    } else {
        remainingLabel
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = amoledSurface(Color(0xFF141619)),
        contentColor = TextPrimary,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 8.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF525761))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 18.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(110.dp)
                        .height(62.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CardDark)
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)), RoundedCornerShape(10.dp))
                ) {
                    if (!previewImage.isNullOrBlank()) {
                        AsyncImage(
                            model = buildSafeImageModel(previewImage),
                            contentDescription = cleanBaseTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    if (item.durationMs > 0L) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .align(Alignment.BottomCenter),
                            color = accent,
                            trackColor = Color.White.copy(alpha = 0.24f)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = cleanBaseTitle,
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = metaSubtitle,
                        color = Color(0xFFB3B8C2),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = progressSubtitle,
                        color = Color(0xFF8C919C),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF282B32))
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color(0xFFE2E5EB),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ContinueWatchingSheetActionRow(
                    icon = Icons.Default.PlayArrow,
                    title = "Resume",
                    subtitle = if (item.positionMs > 0L) {
                        "Continue from ${formatPlaybackClock(item.positionMs)}"
                    } else {
                        "Continue watching"
                    },
                    iconTint = Color.White,
                    iconContainerColor = Color(0xFF14855F),
                    rowBackgroundColor = Color(0xFF0E4131),
                    rowBorderColor = Color(0xFF1A624B),
                    subtitleColor = Color(0xFFC2D6CE),
                    chevronTint = Color(0xFFD6E3DE),
                    onClick = onResumeClick
                )

                ContinueWatchingSheetActionRow(
                    icon = Icons.Default.Replay,
                    title = "Play from Beginning",
                    subtitle = "Restart playback from 0:00",
                    iconTint = Color.White,
                    iconContainerColor = Color(0xFF343740),
                    rowBackgroundColor = amoledSurface(Color(0xFF1F2126)),
                    rowBorderColor = Color.White.copy(alpha = 0.06f),
                    onClick = onRestartClick
                )

                ContinueWatchingSheetActionRow(
                    icon = Icons.Default.FileDownload,
                    title = "Download",
                    subtitle = if (isSeries) {
                        "Save S${item.seasonNumber} E${item.episodeNumber} for offline viewing"
                    } else {
                        "Save for offline viewing"
                    },
                    iconTint = Color.White,
                    iconContainerColor = Color(0xFF343740),
                    rowBackgroundColor = amoledSurface(Color(0xFF1F2126)),
                    rowBorderColor = Color.White.copy(alpha = 0.06f),
                    onClick = onDownloadClick
                )

                ContinueWatchingSheetActionRow(
                    icon = Icons.Outlined.Info,
                    title = "Details & Info",
                    subtitle = if (isSeries) {
                        "Episodes, synopsis, cast & servers"
                    } else {
                        "Synopsis, cast & servers"
                    },
                    iconTint = Color.White,
                    iconContainerColor = Color(0xFF343740),
                    rowBackgroundColor = amoledSurface(Color(0xFF1F2126)),
                    rowBorderColor = Color.White.copy(alpha = 0.06f),
                    onClick = onInfoClick
                )

                ContinueWatchingSheetActionRow(
                    icon = Icons.Default.Check,
                    title = "Mark as Watched",
                    subtitle = "Move to completed watch history",
                    iconTint = Color(0xFF28D196),
                    iconContainerColor = Color(0xFF10523E),
                    rowBackgroundColor = amoledSurface(Color(0xFF1F2126)),
                    rowBorderColor = Color.White.copy(alpha = 0.06f),
                    onClick = onMarkWatchedClick
                )
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.08f),
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            ) {
                ContinueWatchingSheetActionRow(
                    icon = Icons.Default.DeleteOutline,
                    title = "Remove from List",
                    subtitle = "Clear from Continue Watching row",
                    titleColor = Color(0xFFF05454),
                    iconTint = Color(0xFFF05454),
                    iconContainerColor = Color(0xFF3D1F22),
                    rowBackgroundColor = Color.Transparent,
                    rowBorderColor = null,
                    onClick = onDeleteClick
                )
            }
        }
    }
}

@Composable
private fun ContinueWatchingSheetActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color,
    iconContainerColor: Color,
    onClick: () -> Unit,
    titleColor: Color = Color.White,
    subtitleColor: Color = Color(0xFF9196A1),
    rowBackgroundColor: Color = amoledSurface(Color(0xFF1F2126)),
    rowBorderColor: Color? = Color.White.copy(alpha = 0.06f),
    chevronTint: Color = Color(0xFFA0A5B0)
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(rowBackgroundColor)
            .then(
                if (rowBorderColor != null) {
                    Modifier.border(BorderStroke(1.dp, rowBorderColor), RoundedCornerShape(14.dp))
                } else {
                    Modifier
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(iconContainerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subtitle,
                color = subtitleColor,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = chevronTint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun ContinueWatchingCard(
    item: WatchHistoryEntity,
    onResumeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ContinueWatchingCard(
        item = item,
        onResumeClick = onResumeClick,
        onInfoClick = onResumeClick,
        onMarkWatchedClick = {},
        onDeleteClick = {},
        modifier = modifier
    )
}

@Composable
fun LandscapeCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(220.dp)
            .clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .width(220.dp)
                .height(124.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CardDark)
                .border(
                    BorderStroke(1.dp, BorderDark.copy(alpha = 0.5f)),
                    RoundedCornerShape(12.dp)
                )
        ) {
            val img = item.backdropUrl ?: item.posterUrl
            if (!img.isNullOrBlank()) {
                AsyncImage(
                    model = buildSafeImageModel(img),
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = item.title,
            color = TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(2.dp))

        val meta = buildString {
            if (!item.year.isNullOrBlank()) append("${item.year} • ")
            append(
                when (item.mediaType) {
                    MediaType.MOVIE -> "Movie"
                    MediaType.ANIME -> "Anime"
                    MediaType.DRAMA -> "Drama"
                    else -> "Series"
                }
            )
        }

        Text(
            text = meta,
            color = TextMuted,
            fontSize = 11.sp,
            maxLines = 1
        )
    }
}

@Composable
fun GenreCard(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(CardElevated)
            .border(
                BorderStroke(1.dp, BorderDark),
                RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = name,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

