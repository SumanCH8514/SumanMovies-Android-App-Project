package com.sumanonline.sumanmovies.ui.components

import com.sumanonline.sumanmovies.ui.theme.GlassHeader
import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.R
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.ui.theme.LocalAnimationSpeedScale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

internal val homeGold: Color @Composable get() = com.sumanonline.sumanmovies.ui.theme.LocalAppAccent.current.onDark

@Composable
internal fun HeroBannerCarousel(
    items: List<MediaItem>,
    isBookmarked: (MediaItem) -> Boolean,
    onPlayClick: (MediaItem) -> Unit,
    onBookmarkClick: (MediaItem) -> Unit,
    onInfoClick: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return
    val pager = rememberPagerState(pageCount = { items.size })
    val scope = rememberCoroutineScope()
    val dragging by pager.interactionSource.collectIsDraggedAsState()
    val motion = LocalAnimationSpeedScale.current
    val duration = (500 * motion).toInt().coerceAtLeast(0)

    // Logo enrichment can replace the items without changing the current page.
    LaunchedEffect(pager.settledPage, dragging, items.size, motion) {
        if (items.size > 1 && !dragging && motion > 0f) {
            delay(6000)
            if (!pager.isScrollInProgress) {
                pager.animateScrollToPage((pager.currentPage + 1) % items.size, animationSpec = tween(duration))
            }
        }
    }
    Box(modifier.background(Color.Black)) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(),
            key = { index -> items[index].id }) { index ->
            val item = items[index]
            HeroSlide(item, isBookmarked(item), { onPlayClick(item) },
                { onBookmarkClick(item) }, { onInfoClick(item) })
        }
        if (items.size > 1) {
            Row(Modifier.align(Alignment.BottomCenter).height(25.dp),
                verticalAlignment = Alignment.CenterVertically) {
                items.indices.forEach { index ->
                    val selectedPage = pager.currentPage == index
                    val width by animateDpAsState(if (selectedPage) 14.dp else 4.dp,
                        tween((200 * motion).toInt().coerceAtLeast(0)), label = "Featured page")
                    Box(Modifier.fillMaxHeight().semantics {
                        selected = selectedPage
                        contentDescription = items[index].title
                    }.clickable {
                        scope.launch { pager.animateScrollToPage(index, animationSpec = tween(duration)) }
                    }.padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
                        Spacer(Modifier.size(width, 4.dp).background(
                            if (selectedPage) homeGold else Color.White.copy(alpha = 0.54f), CircleShape))
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroSlide(item: MediaItem, saved: Boolean, play: () -> Unit, save: () -> Unit, details: () -> Unit) {
    var fallback by remember(item.backdropUrl, item.posterUrl) { mutableStateOf(false) }
    var logoLoaded by remember(item.logoUrl) { mutableStateOf(false) }
    val art = item.backdropUrl?.takeIf { !fallback && it.isNotBlank() } ?: item.posterUrl
    val rating = item.rating?.takeIf { it > 0f && it.isFinite() }
    val info = remember(item.year, item.genres) {
        (listOfNotNull(item.year?.takeIf { it.isNotBlank() }) +
            item.genres.filter(String::isNotBlank).distinct().take(2).map {
                it.replace("Science Fiction", "Sci-Fi")
            }).joinToString("   ·   ")
    }
    Box(Modifier.fillMaxSize().clickable(onClickLabel = "View details", onClick = details)) {
        AsyncImage(art, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop,
            onError = { fallback = true })
        GlassHeader(art)
        Spacer(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0xCF000000), 0.22f to Color(0x40000000),
            0.42f to Color.Transparent, 0.61f to Color(0x24000000),
            0.78f to Color(0xB0000000), 0.96f to Color.Black)))
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth(0.79f).heightIn(min = 33.dp, max = 61.dp),
                contentAlignment = Alignment.BottomCenter) {
                if (!logoLoaded) {
                    Text(item.title, color = Color.White, fontSize = 25.sp, lineHeight = 29.sp,
                        fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                if (!item.logoUrl.isNullOrBlank()) {
                    AsyncImage(item.logoUrl, item.title, Modifier.fillMaxWidth().height(58.dp),
                        alignment = Alignment.BottomCenter, contentScale = ContentScale.Fit,
                        onSuccess = { logoLoaded = true }, onError = { logoLoaded = false })
                }
            }
            Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (rating != null) {
                    Icon(Icons.Default.Star, "Rating", Modifier.size(14.dp), tint = homeGold)
                    Text(" " + String.format(Locale.US, "%.1f", rating), color = Color.White,
                        fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    if (info.isNotEmpty()) Text("   ·   ", color = Color.White, fontSize = 11.sp)
                }
                Text(info, color = Color.White, fontSize = 11.sp, lineHeight = 15.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            val large = LocalDensity.current.fontScale > 1.16f
            Row(Modifier.widthIn(max = 420.dp).fillMaxWidth(if (large) 0.96f else 0.72f),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val shape = RoundedCornerShape(6.dp)
                Row(Modifier.weight(1.25f).heightIn(min = 33.dp).clip(shape)
                    .background(Brush.verticalGradient(listOf(homeGold, homeGold.copy(alpha = .95f))))
                    .clickable(role = Role.Button, onClick = play).padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(Icons.Default.PlayArrow, null, Modifier.size(18.dp), tint = Color.Black)
                    Text(" " + appText(R.string.ui_play), color = Color.Black, fontSize = 12.5.sp, lineHeight = 15.sp,
                        fontWeight = FontWeight.ExtraBold)
                }
                Row(Modifier.weight(1f).heightIn(min = 33.dp).clip(shape)
                    .background(Color(0xE5232326)).border(0.6.dp, Color.White.copy(alpha = 0.16f), shape)
                    .semantics { stateDescription = if (saved) "Saved" else "Not saved" }
                    .clickable(role = Role.Button, onClick = save).padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                    Icon(if (saved) Icons.Default.Check else Icons.Default.Add, null, Modifier.size(17.dp), tint = Color.White)
                    Text(" " + appText(R.string.ui_list), color = Color.White, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold)
                }
                IconButton(details, Modifier.size(29.dp)) {
                    Icon(Icons.Outlined.Info, "Details for ${item.title}", Modifier.size(26.dp), tint = Color.White)
                }
            }
        }
    }
}
