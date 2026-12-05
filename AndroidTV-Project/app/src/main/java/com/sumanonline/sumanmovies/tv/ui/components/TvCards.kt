package com.sumanonline.sumanmovies.tv.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.sumanonline.sumanmovies.tv.data.models.MediaItem
import com.sumanonline.sumanmovies.tv.data.models.MediaType
import com.sumanonline.sumanmovies.tv.data.models.TvChannel
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvAccent
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.TvBgDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvBorderSubtle
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceElevated
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextMuted
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextSecondary
import com.sumanonline.sumanmovies.tv.ui.tv.tvFocusableSurface
import kotlinx.coroutines.delay

@Composable
fun TvPosterCard(
    item: MediaItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardWidth: Dp? = null,
    cardHeight: Dp? = null,
    onFocused: (() -> Unit)? = null
) {
    val tokens = LocalTvLayoutTokens.current
    val accent = LocalTvAccent.current.color
    val width = cardWidth ?: tokens.posterCardWidth
    val height = cardHeight ?: tokens.posterCardHeight

    Column(
        modifier = modifier.width(width),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(width)
                .height(height)
                .tvFocusableSurface(
                    onClick = onClick,
                    shape = RoundedCornerShape(14.dp),
                    focusedScale = 1.045f,
                    focusedBorderColor = accent,
                    onFocused = onFocused
                )
        ) {
            AsyncImage(
                model = item.posterUrl ?: item.backdropUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.2f),
                                Color.Black.copy(alpha = 0.72f)
                            )
                        )
                    )
            )

            val itemRating = item.rating ?: 0f
            if (itemRating > 0f) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = String.format("%.1f", itemRating),
                        color = TvTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            item.year?.takeIf { it.isNotBlank() }?.let { yr ->
                Text(
                    text = yr,
                    color = TvTextSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        }

        Text(
            text = item.title,
            color = TvTextPrimary,
            fontSize = tokens.bodyTextSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TvLandscapeCard(
    title: String,
    subtitle: String,
    imageUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    progressFraction: Float? = null,
    badge: String? = null,
    cardWidth: Dp? = null,
    cardHeight: Dp? = null,
    onFocused: (() -> Unit)? = null
) {
    val tokens = LocalTvLayoutTokens.current
    val accent = LocalTvAccent.current.color
    val width = cardWidth ?: tokens.landscapeCardWidth
    val height = cardHeight ?: tokens.landscapeCardHeight

    Column(
        modifier = modifier.width(width),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(width)
                .height(height)
                .tvFocusableSurface(
                    onClick = onClick,
                    shape = RoundedCornerShape(14.dp),
                    focusedScale = 1.045f,
                    focusedBorderColor = accent,
                    onFocused = onFocused
                )
        ) {
            AsyncImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )

            if (!badge.isNullOrBlank()) {
                Text(
                    text = badge,
                    color = Color.Black,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(accent)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            if (progressFraction != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(Color.White.copy(alpha = 0.25f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction.coerceIn(0f, 1f))
                            .height(4.dp)
                            .background(accent)
                    )
                }
            }
        }

        Text(
            text = title,
            color = TvTextPrimary,
            fontSize = tokens.bodyTextSize,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (subtitle.isNotBlank()) {
            Text(
                text = subtitle,
                color = TvTextMuted,
                fontSize = tokens.captionTextSize,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TvLiveChannelCard(
    channel: TvChannel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TvLandscapeCard(
        title = channel.name,
        subtitle = channel.groupTitle ?: "Live TV",
        imageUrl = channel.logoUrl,
        badge = "LIVE",
        onClick = onClick,
        modifier = modifier
    )
}

@Composable
fun TvActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false
) {
    val accent = LocalTvAccent.current.color
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val active = isFocused || isHovered

    val bg = when {
        active -> accent
        isPrimary -> accent.copy(alpha = 0.90f)
        else -> TvSurfaceElevated.copy(alpha = 0.85f)
    }
    val fg = if (active || isPrimary) Color.Black else TvTextPrimary

    Row(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(
                BorderStroke(
                    width = if (active) 2.5.dp else 1.dp,
                    color = if (active) Color.White else TvBorderSubtle
                ),
                RoundedCornerShape(12.dp)
            )
            .hoverable(interactionSource)
            .focusable(interactionSource = interactionSource)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.Enter || event.key == Key.DirectionCenter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            color = fg,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun TvPrimeHeroButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val active = isFocused || isHovered

    Row(
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) Color.White else Color.White.copy(alpha = 0.18f))
            .border(
                BorderStroke(
                    width = if (active) 2.dp else 1.dp,
                    color = if (active) Color.White else Color.White.copy(alpha = 0.18f)
                ),
                RoundedCornerShape(10.dp)
            )
            .hoverable(interactionSource)
            .focusable(interactionSource = interactionSource)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.Enter || event.key == Key.DirectionCenter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) Color.Black else Color.White,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            color = if (active) Color.Black else Color.White,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TvPrimeHeroCircleAction(
    icon: ImageVector,
    contentDescription: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val focused = isFocused || isHovered

    Box(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (focused) Color.White else Color.White.copy(alpha = 0.18f))
            .border(
                BorderStroke(
                    width = if (focused) 2.dp else 1.dp,
                    color = if (focused) Color.White else Color.White.copy(alpha = 0.18f)
                ),
                CircleShape
            )
            .hoverable(interactionSource)
            .focusable(interactionSource = interactionSource)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyUp &&
                    (event.key == Key.Enter || event.key == Key.DirectionCenter || event.key == Key.NumPadEnter)
                ) {
                    onClick()
                    true
                } else {
                    false
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (focused) Color.Black else if (isActive) Color(0xFF4BA3FF) else Color.White,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
fun TvHeroCarousel(
    items: List<MediaItem>,
    favoriteIds: Set<String>,
    firstFocusRequester: FocusRequester,
    railFocusRequester: FocusRequester,
    onPlayClick: (MediaItem) -> Unit,
    onDetailsClick: (MediaItem) -> Unit,
    onToggleFavorite: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val tokens = LocalTvLayoutTokens.current
    val heroItems = remember(items) { items.take(6) }
    var currentIndex by remember(heroItems) { mutableIntStateOf(0) }
    var isHeroFocused by remember { mutableStateOf(false) }

    LaunchedEffect(heroItems, isHeroFocused) {
        if (!isHeroFocused && heroItems.size > 1) {
            while (true) {
                delay(8_000L)
                currentIndex = (currentIndex + 1) % heroItems.size
            }
        }
    }

    val activeItem = heroItems[currentIndex.coerceIn(0, heroItems.lastIndex)]
    val isFav = favoriteIds.contains(activeItem.id)
    var logoLoadFailed by remember(activeItem.id, activeItem.logoUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(tokens.heroHeight)
    ) {
        AnimatedContent(
            targetState = activeItem,
            transitionSpec = {
                fadeIn(tween(500)) togetherWith fadeOut(tween(400))
            },
            label = "tvHeroCrossfade",
            modifier = Modifier.matchParentSize()
        ) { hero ->
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = hero.backdropUrl ?: hero.posterUrl,
                    contentDescription = hero.title,
                    contentScale = ContentScale.Crop,
                    alignment = BiasAlignment(0.22f, -0.22f),
                    modifier = Modifier.fillMaxSize()
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to TvBgDark,
                                0.26f to TvBgDark.copy(alpha = 0.96f),
                                0.45f to TvBgDark.copy(alpha = 0.72f),
                                0.68f to TvBgDark.copy(alpha = 0.16f),
                                1.0f to Color.Transparent
                            )
                        )
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to TvBgDark.copy(alpha = 0.45f),
                                0.15f to Color.Transparent,
                                0.62f to Color.Transparent,
                                0.86f to TvBgDark.copy(alpha = 0.80f),
                                1.0f to TvBgDark
                            )
                        )
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(
                    start = tokens.overscanHorizontal,
                    end = tokens.overscanHorizontal,
                    top = tokens.overscanVertical + 18.dp,
                    bottom = 32.dp
                )
                .fillMaxWidth(0.46f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "SumanMovies",
                color = Color(0xFF4BA3FF),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp
            )

            if (!activeItem.logoUrl.isNullOrBlank() && !logoLoadFailed) {
                AsyncImage(
                    model = activeItem.logoUrl,
                    contentDescription = activeItem.title,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart,
                    onError = { logoLoadFailed = true },
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .heightIn(max = 84.dp)
                )
            } else {
                Text(
                    text = activeItem.title,
                    color = TvTextPrimary,
                    style = TextStyle(
                        fontSize = tokens.heroTitleSize,
                        fontWeight = FontWeight.Black,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.75f),
                            offset = Offset(0f, 2f),
                            blurRadius = 8f
                        )
                    ),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val heroRating = activeItem.rating ?: 0f
            val yearText = activeItem.year?.takeIf { it.isNotBlank() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1CC7A8)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(10.dp)
                    )
                }
                val badgeText = buildList {
                    add("#${currentIndex + 1} Trending")
                    if (heroRating > 0f) add("${String.format("%.1f", heroRating)}")
                    if (yearText != null) add(yearText)
                }.joinToString(" • ")
                Text(
                    text = badgeText,
                    color = Color(0xFF5DE2C8),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            val heroOverview = activeItem.overview.orEmpty()
            if (heroOverview.isNotBlank()) {
                Text(
                    text = heroOverview,
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 13.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
            }

            Column(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .onFocusChanged { isHeroFocused = it.hasFocus },
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TvPrimeHeroButton(
                    label = if (activeItem.mediaType == MediaType.SERIES) "Episode 1 • Watch now" else "Watch now",
                    icon = Icons.Default.PlayArrow,
                    onClick = { onPlayClick(activeItem) },
                    modifier = Modifier
                        .width(204.dp)
                        .focusRequester(firstFocusRequester)
                        .focusProperties { left = railFocusRequester }
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvPrimeHeroButton(
                        label = "More details",
                        icon = Icons.Default.Info,
                        onClick = { onDetailsClick(activeItem) },
                        modifier = Modifier
                            .width(204.dp)
                            .focusProperties { left = railFocusRequester }
                    )
                    TvPrimeHeroCircleAction(
                        icon = if (isFav) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = if (isFav) "In My List" else "Add to My List",
                        isActive = isFav,
                        onClick = { onToggleFavorite(activeItem) }
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(15.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1A98FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                }
                Text(
                    text = "Included with SumanMovies",
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            heroItems.forEachIndexed { idx, _ ->
                val selected = idx == currentIndex
                Box(
                    modifier = Modifier
                        .size(if (selected) 7.dp else 6.dp)
                        .clip(CircleShape)
                        .background(if (selected) Color.White else Color.White.copy(alpha = 0.36f))
                )
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = tokens.overscanHorizontal, bottom = 14.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = "HD • ${activeItem.mediaType.name}",
                color = Color.White.copy(alpha = 0.92f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
