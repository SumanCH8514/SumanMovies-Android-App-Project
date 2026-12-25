package com.sumanonline.sumanmovies.ui.screens.home

import com.sumanonline.sumanmovies.ui.theme.posterDepth
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.LocalShowLabels
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import java.util.Locale

private data class AnimeQuickChip(val label: String, val categoryKey: String)

private data class AnimeRankedCollectionCard(
    val badge: String,
    val title: String,
    val subtitle: String,
    val categoryKey: String,
    val imageUrl: String?,
    val badgeColor: Color,
    val isMovieCollection: Boolean = false
)

private data class AnimeHubCardData(
    val title: String,
    val subtitle: String,
    val footerLabel: String,
    val categoryKey: String,
    val posters: List<String?>
)

fun LazyListScope.animeHomeSections(
    state: HomeUiState,
    onMediaClick: (MediaItem) -> Unit,
    onSeeAllCategory: (String, String) -> Unit
) {
    item {
        val quickChips = listOf(
            AnimeQuickChip("Trending", "trending_anime"),
            AnimeQuickChip("Top Rated", "hall_of_fame_anime"),
            AnimeQuickChip("Shonen", "shonen_anime"),
            AnimeQuickChip("Isekai", "isekai_anime"),
            AnimeQuickChip("Romance", "romance_anime"),
            AnimeQuickChip("Action", "action_anime"),
            AnimeQuickChip("Fantasy", "fantasy_anime"),
            AnimeQuickChip("Comedy", "comedy_anime"),
            AnimeQuickChip("Mystery", "mystery_anime")
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp, bottom = 14.dp)
        ) {
            items(quickChips, key = { it.categoryKey }) { chip ->
                Text(
                    text = chip.label,
                    color = TextSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSeeAllCategory(chip.categoryKey, chip.label) }
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                )
            }
        }
    }

    if (state.newSeasonAnime.isNotEmpty()) {
        item {
            AnimeSectionHeader(
                title = "Latest Released Anime",
                actionLabel = "All",
                onActionClick = { onSeeAllCategory("latest_released_anime", "Latest Released Anime") }
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.newSeasonAnime.take(12), key = { "latest_${it.id}" }) { item ->
                    AnimePosterCard(
                        item = item,
                        topLeftBadge = item.provider?.takeIf { it.startsWith("EP ") } ?: "NEW",
                        onClick = { onMediaClick(item) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (state.trendingAnime.isNotEmpty()) {
        item {
            AnimeSectionHeader(
                title = "Top 10 Anime Trending",
                actionLabel = "All",
                onActionClick = { onSeeAllCategory("trending_anime", "Top 10 Anime Trending") }
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                itemsIndexed(state.trendingAnime.take(10), key = { idx, item -> "top10_${idx}_${item.id}" }) { index, item ->
                    AnimeTop10Card(
                        rank = index + 1,
                        item = item,
                        onClick = { onMediaClick(item) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (state.hallOfFameAnime.isNotEmpty()) {
        item {
            AnimeSectionHeader(
                title = "👑 Hall of Fame",
                actionLabel = "All",
                onActionClick = { onSeeAllCategory("hall_of_fame_anime", "Hall of Fame") }
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.hallOfFameAnime.take(12), key = { "hof_${it.id}" }) { item ->
                    AnimePosterCard(item = item, onClick = { onMediaClick(item) })
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (state.actionAnime.isNotEmpty()) {
        item {
            AnimeSectionHeader(
                title = "⚡ Action Pulse",
                actionLabel = "All",
                onActionClick = { onSeeAllCategory("action_anime", "Action Pulse") }
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.actionAnime.take(12), key = { "action_${it.id}" }) { item ->
                    AnimePosterCard(item = item, onClick = { onMediaClick(item) })
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    item {
        val loveCards = listOf(
            AnimeRankedCollectionCard(
                badge = "HAREM RANK",
                title = "Harem : Girlfriends!",
                subtitle = "",
                categoryKey = "harem_anime",
                imageUrl = state.romanceAnime.getOrNull(0)?.backdropUrl ?: state.romanceAnime.getOrNull(0)?.posterUrl,
                badgeColor = Color(0xFFEC4899)
            ),
            AnimeRankedCollectionCard(
                badge = "ROMANCE RANK",
                title = "Love Stories",
                subtitle = "",
                categoryKey = "romance_anime",
                imageUrl = state.romanceAnime.getOrNull(1)?.backdropUrl ?: state.romanceAnime.getOrNull(1)?.posterUrl,
                badgeColor = Color(0xFFEC4899)
            )
        )
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = "Sweet Love 💕",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Harem, romance & heartfelt relationship sagas",
                color = TextMuted,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(loveCards, key = { it.categoryKey }) { card ->
                AnimeWideHighlightCard(
                    card = card,
                    onClick = { onSeeAllCategory(card.categoryKey, card.title) }
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    if (state.fantasyAnime.isNotEmpty()) {
        item {
            AnimeSectionHeader(
                title = "⚔️ Fantasy Realm",
                actionLabel = "All",
                onActionClick = { onSeeAllCategory("fantasy_anime", "Fantasy Realm") }
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.fantasyAnime.take(12), key = { "fantasy_${it.id}" }) { item ->
                    AnimePosterCard(item = item, onClick = { onMediaClick(item) })
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    item {
        val fallbackPosters = (state.trendingAnime + state.actionAnime)
            .mapNotNull { it.posterUrl }
            .distinct()
        val studios = listOf(
            AnimeHubCardData(
                "MAPPA",
                "STUDIO",
                "STUDIO HUB",
                "studio_mappa",
                state.studioPosters["MAPPA"]?.takeIf { it.isNotEmpty() } ?: fallbackPosters.take(3)
            ),
            AnimeHubCardData(
                "Ufotable",
                "STUDIO",
                "STUDIO HUB",
                "studio_ufotable",
                state.studioPosters["Ufotable"]?.takeIf { it.isNotEmpty() } ?: fallbackPosters.drop(2).take(3)
            ),
            AnimeHubCardData(
                "Kyoto Animation",
                "STUDIO",
                "STUDIO HUB",
                "studio_kyoto",
                state.studioPosters["Kyoto Animation"]?.takeIf { it.isNotEmpty() } ?: fallbackPosters.drop(4).take(3)
            ),
            AnimeHubCardData(
                "Madhouse",
                "STUDIO",
                "STUDIO HUB",
                "studio_madhouse",
                state.studioPosters["Madhouse"]?.takeIf { it.isNotEmpty() } ?: fallbackPosters.drop(6).take(3)
            )
        )
        Text(
            text = "Studio Spotlight ⚡",
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(studios, key = { it.title }) { hub ->
                AnimeStackedHubCard(
                    data = hub,
                    onClick = { onSeeAllCategory(hub.categoryKey, hub.title) }
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    if (state.romanceAnime.isNotEmpty()) {
        item {
            AnimeSectionHeader(
                title = "🌸 Pure Romance",
                actionLabel = "All",
                onActionClick = { onSeeAllCategory("romance_anime", "Pure Romance") }
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.romanceAnime.take(12), key = { "romance_${it.id}" }) { item ->
                    AnimePosterCard(item = item, onClick = { onMediaClick(item) })
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    item {
        val fallbackSeasonPosters = (state.newSeasonAnime + state.trendingAnime)
            .mapNotNull { it.posterUrl }
            .distinct()
        val seasons = listOf(
            AnimeHubCardData(
                "Winter",
                "2025",
                "HOT LIST",
                "season_winter_2025",
                state.seasonPosters["Winter 2025"]?.takeIf { it.isNotEmpty() } ?: fallbackSeasonPosters.take(3)
            ),
            AnimeHubCardData(
                "Fall",
                "2024",
                "HOT LIST",
                "season_fall_2024",
                state.seasonPosters["Fall 2024"]?.takeIf { it.isNotEmpty() } ?: fallbackSeasonPosters.drop(2).take(3)
            ),
            AnimeHubCardData(
                "Summer",
                "2024",
                "HOT LIST",
                "season_summer_2024",
                state.seasonPosters["Summer 2024"]?.takeIf { it.isNotEmpty() } ?: fallbackSeasonPosters.drop(4).take(3)
            ),
            AnimeHubCardData(
                "Spring",
                "2024",
                "HOT LIST",
                "season_spring_2024",
                state.seasonPosters["Spring 2024"]?.takeIf { it.isNotEmpty() } ?: fallbackSeasonPosters.drop(6).take(3)
            )
        )
        Text(
            text = "Seasonal Anime ✨",
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(seasons, key = { "${it.title}_${it.subtitle}" }) { hub ->
                AnimeStackedHubCard(
                    data = hub,
                    onClick = { onSeeAllCategory(hub.categoryKey, "${hub.title} ${hub.subtitle}") }
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    if (state.darkMysteryAnime.isNotEmpty()) {
        item {
            AnimeSectionHeader(
                title = "👻 Dark Thrills",
                actionLabel = "All",
                onActionClick = { onSeeAllCategory("dark_thrills_anime", "Dark Thrills") }
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.darkMysteryAnime.take(12), key = { "dark_${it.id}" }) { item ->
                    AnimePosterCard(item = item, onClick = { onMediaClick(item) })
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (state.comedyAnime.isNotEmpty()) {
        item {
            AnimeSectionHeader(
                title = "😂 Comedy Zone",
                actionLabel = "All",
                onActionClick = { onSeeAllCategory("comedy_anime", "Comedy Zone") }
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.comedyAnime.take(12), key = { "comedy_${it.id}" }) { item ->
                    AnimePosterCard(item = item, onClick = { onMediaClick(item) })
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    item {
        val movieCollections = listOf(
            AnimeRankedCollectionCard(
                badge = "67 MOVIES",
                title = "Action Battles",
                subtitle = "67 Ranked Anime Movies",
                categoryKey = "action_anime_movies",
                imageUrl = state.actionAnimeMovies.getOrNull(0)?.backdropUrl ?: state.actionAnimeMovies.getOrNull(0)?.posterUrl,
                badgeColor = Color(0xFFDC2626),
                isMovieCollection = true
            ),
            AnimeRankedCollectionCard(
                badge = "125 MOVIES",
                title = "Fantasy & Magic",
                subtitle = "125 Ranked Anime Movies",
                categoryKey = "fantasy_anime_movies",
                imageUrl = state.fantasyAnimeMovies.getOrNull(0)?.backdropUrl ?: state.fantasyAnimeMovies.getOrNull(0)?.posterUrl,
                badgeColor = Color(0xFFDC2626),
                isMovieCollection = true
            )
        )
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Text(
                text = "Movie Collections & Universes 🎬",
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tap any genre to explore ranked movies",
                color = TextMuted,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(movieCollections, key = { it.categoryKey }) { card ->
                AnimeWideHighlightCard(
                    card = card,
                    onClick = { onSeeAllCategory(card.categoryKey, card.title) }
                )
            }
        }
        Spacer(modifier = Modifier.height(24.dp))
    }

    val catalogPool = state.exploreAnimeCatalog.ifEmpty {
        (
            state.trendingAnime +
                state.popularAnime +
                state.newSeasonAnime +
                state.hallOfFameAnime +
                state.actionAnime +
                state.fantasyAnime
            ).distinctBy { it.id }
    }

    if (catalogPool.isNotEmpty()) {
        val displayTotal = if (state.exploreAnimeTotalCount > 0) state.exploreAnimeTotalCount else catalogPool.size
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(LocalAppAccent.current.adaptive)
                )
                Text(
                    text = "Explore Anime Catalog 🎌",
                    color = TextPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(CardDark)
                        .border(1.dp, BorderDark, CircleShape)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "$displayTotal Titles",
                        color = TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        val rows = catalogPool.chunked(3)
        items(rows.size, key = { idx -> "anime_grid_row_$idx" }) { rowIdx ->
            val rowItems = rows[rowIdx]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    AnimeCatalogGridCard(
                        item = item,
                        onClick = { onMediaClick(item) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        if (state.isLoadingMoreAnimeCatalog) {
            item(key = "anime_catalog_loading_more") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator(
                        color = LocalAppAccent.current.adaptive,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(24.dp)) }
    }
}

@Composable
private fun AnimeSectionHeader(
    title: String,
    actionLabel: String,
    onActionClick: () -> Unit
) {
    val accent = LocalAppAccent.current.adaptive
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                color = TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable(onClick = onActionClick)
                .padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Text(
                text = actionLabel,
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = actionLabel,
                tint = TextSecondary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun AnimeTop10Card(
    rank: Int,
    item: MediaItem,
    onClick: () -> Unit
) {
    val showLabels = LocalShowLabels.current
    Column(
        modifier = Modifier
            .width(146.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .width(146.dp)
                .height(172.dp)
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = rank.toString(),
                    style = TextStyle(
                        fontSize = 78.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF6B7280).copy(alpha = 0.72f),
                        drawStyle = Stroke(width = 4.5f, join = StrokeJoin.Round)
                    )
                )
                Text(
                    text = rank.toString(),
                    style = TextStyle(
                        fontSize = 78.sp,
                        fontWeight = FontWeight.Black,
                        color = BgDark
                    )
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(114.dp)
                    .height(166.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardDark)
                    .border(BorderStroke(1.dp, BorderDark.copy(alpha = 0.65f)), RoundedCornerShape(12.dp))
            ) {
                if (!item.posterUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.posterUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                item.rating?.takeIf { it > 0.0 }?.let { r ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.76f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .align(Alignment.BottomEnd)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = String.format(Locale.US, "%.1f", r),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        if (showLabels) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.title,
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 32.dp)
            )
            val meta = buildString {
                if (!item.year.isNullOrBlank()) append("${item.year} • ")
                append(if (item.mediaType == MediaType.MOVIE) "Movie" else "Series")
            }
            Text(
                text = meta,
                color = TextMuted,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 32.dp)
            )
        }
    }
}

@Composable
private fun AnimePosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    topLeftBadge: String? = null
) {
    val showLabels = LocalShowLabels.current
    Column(
        modifier = Modifier
            .width(114.dp)
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .width(114.dp)
                .height(162.dp)
                .posterDepth(RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(CardDark)
                .border(BorderStroke(1.dp, BorderDark.copy(alpha = 0.55f)), RoundedCornerShape(12.dp))
        ) {
            if (!item.posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (!topLeftBadge.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .align(Alignment.TopStart)
                ) {
                    Text(
                        text = topLeftBadge,
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            item.rating?.takeIf { it > 0.0 }?.let { r ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                        .align(Alignment.BottomStart)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", r),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        if (showLabels) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.title,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AnimeWideHighlightCard(
    card: AnimeRankedCollectionCard,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(232.dp)
            .height(132.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CardDark)
            .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        if (!card.imageUrl.isNullOrBlank()) {
            AsyncImage(
                model = card.imageUrl,
                contentDescription = card.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.15f),
                            Color.Black.copy(alpha = 0.88f)
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .padding(10.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(card.badgeColor)
                .padding(horizontal = 7.dp, vertical = 3.dp)
                .align(Alignment.TopEnd)
        ) {
            Text(
                text = card.badge,
                color = Color.White,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp)
        ) {
            Text(
                text = card.title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (card.subtitle.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = card.subtitle,
                        color = Color(0xFFD1D5DB),
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (card.isMovieCollection) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Ranked",
                                color = Color(0xFFEF4444),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = Color(0xFFEF4444),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimeStackedHubCard(
    data: AnimeHubCardData,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .width(210.dp)
            .height(92.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(CardElevated)
            .border(1.dp, BorderDark, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(74.dp)
                .height(72.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            data.posters.take(3).reversed().forEachIndexed { revIdx, url ->
                val idx = (data.posters.take(3).size - 1) - revIdx
                Box(
                    modifier = Modifier
                        .offset(x = (idx * 10).dp)
                        .size(width = 48.dp, height = 68.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(CardDark)
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
                ) {
                    if (!url.isNullOrBlank()) {
                        AsyncImage(
                            model = url,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = data.title,
                color = TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = data.subtitle,
                color = TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = data.footerLabel,
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

@Composable
private fun AnimeCatalogGridCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val showLabels = LocalShowLabels.current
    Column(modifier = modifier.clickable(onClick = onClick)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(158.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CardDark)
                .border(1.dp, BorderDark.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
        ) {
            if (!item.posterUrl.isNullOrBlank()) {
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            item.rating?.takeIf { it > 0.0 }?.let { r ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                        .align(Alignment.TopStart)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color(0xFFFBBF24),
                        modifier = Modifier.size(10.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = String.format(Locale.US, "%.1f", r),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .padding(6.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
                    .align(Alignment.BottomStart)
            ) {
                Text(
                    text = if (item.mediaType == MediaType.MOVIE) "MOVIE" else "SERIES",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        if (showLabels) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = item.title,
                color = TextPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
