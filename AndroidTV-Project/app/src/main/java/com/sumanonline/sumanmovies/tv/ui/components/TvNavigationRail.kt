package com.sumanonline.sumanmovies.tv.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.tv.R
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvAccent
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvLayoutTokens
import com.sumanonline.sumanmovies.tv.ui.tv.TvBgDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvBorderSubtle
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceElevated
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextMuted
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextSecondary

enum class TvRailDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    VOICE("tv_voice", "Voice Search", Icons.Default.Mic),
    SEARCH("tv_search", "Search", Icons.Default.Search),
    HOME("tv_home", "Home", Icons.Default.Home),
    MOVIES("tv_movies", "Movies", Icons.Default.Movie),
    SERIES("tv_series", "Series", Icons.Default.Tv),
    ANIME("tv_anime", "Anime", Icons.Default.SmartDisplay),
    LIVE_TV("tv_live_tv", "Live TV", Icons.Default.LiveTv),
    MY_LIST("tv_library", "My List", Icons.Default.Bookmark),
    PROVIDERS("tv_providers", "Providers", Icons.Default.Hub),
    SETTINGS("tv_settings", "Settings", Icons.Default.Settings)
}

@Composable
fun TvNavigationRail(
    selectedDestination: TvRailDestination,
    railFocusRequester: FocusRequester,
    contentFocusRequester: FocusRequester?,
    onSelectDestination: (TvRailDestination) -> Unit,
    onVoiceSearchClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalTvLayoutTokens.current
    val accent = LocalTvAccent.current.color
    var railHasFocus by remember { mutableStateOf(false) }

    val width by animateDpAsState(
        targetValue = if (railHasFocus) tokens.railExpandedWidth else tokens.railCollapsedWidth,
        animationSpec = tween(durationMillis = 180),
        label = "tvRailWidth"
    )

    Column(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        TvBgDark.copy(alpha = 0.98f),
                        TvSurfaceDark.copy(alpha = if (railHasFocus) 0.96f else 0.88f)
                    )
                )
            )
            .border(BorderStroke(1.dp, TvBorderSubtle.copy(alpha = 0.55f)))
            .onFocusChanged { railHasFocus = it.hasFocus }
            .padding(vertical = tokens.overscanVertical, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (railHasFocus) Arrangement.Start else Arrangement.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.sumanmovies_splash),
                contentDescription = "SumanMovies TV",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .border(BorderStroke(1.5.dp, accent.copy(alpha = 0.8f)), CircleShape)
            )
            AnimatedVisibility(
                visible = railHasFocus,
                enter = fadeIn(tween(140)),
                exit = fadeOut(tween(100))
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(
                                    SpanStyle(
                                        color = TvTextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontFamily = FontFamily.SansSerif
                                    )
                                ) {
                                    append("Suman")
                                }
                                withStyle(
                                    SpanStyle(
                                        color = accent,
                                        fontWeight = FontWeight.Black,
                                        fontFamily = FontFamily.SansSerif
                                    )
                                ) {
                                    append("Movies")
                                }
                            },
                            fontSize = 17.sp,
                            letterSpacing = (-0.4).sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(accent.copy(alpha = 0.18f))
                                    .border(BorderStroke(0.8.dp, accent.copy(alpha = 0.6f)), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "TV",
                                    color = accent,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                )
                            }
                            Text(
                                text = "STREAMING",
                                color = TvTextMuted,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 1.6.sp
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TvRailDestination.entries.forEach { dest ->
                val isSelected = dest == selectedDestination
                val itemModifier = Modifier
                    .then(
                        if (dest == selectedDestination) {
                            Modifier.focusRequester(railFocusRequester)
                        } else {
                            Modifier
                        }
                    )
                    .focusProperties {
                        if (contentFocusRequester != null) {
                            right = contentFocusRequester
                        }
                    }

                TvRailItem(
                    destination = dest,
                    isSelected = isSelected,
                    expanded = railHasFocus,
                    accent = accent,
                    onClick = {
                        if (dest == TvRailDestination.VOICE) {
                            onVoiceSearchClick()
                        } else {
                            onSelectDestination(dest)
                        }
                    },
                    modifier = itemModifier
                )
            }
        }
    }
}

@Composable
private fun TvRailItem(
    destination: TvRailDestination,
    isSelected: Boolean,
    expanded: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val highlighted = isFocused || isHovered

    val bgColor by animateColorAsState(
        targetValue = when {
            highlighted -> accent
            isSelected -> TvSurfaceElevated
            else -> Color.Transparent
        },
        animationSpec = tween(130),
        label = "railItemBg"
    )
    val contentColor = when {
        highlighted -> Color.Black
        isSelected -> accent
        else -> TvTextSecondary
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .then(
                if (isSelected && !highlighted) {
                    Modifier.border(BorderStroke(1.dp, accent.copy(alpha = 0.45f)), RoundedCornerShape(12.dp))
                } else {
                    Modifier
                }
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
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (expanded) Arrangement.Start else Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = destination.icon,
                contentDescription = destination.label,
                tint = contentColor,
                modifier = Modifier.size(21.dp)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(80))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = destination.label,
                    color = if (highlighted) Color.Black else if (isSelected) TvTextPrimary else TvTextSecondary,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected || highlighted) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isSelected && !highlighted) {
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                }
            }
        }
    }
}
