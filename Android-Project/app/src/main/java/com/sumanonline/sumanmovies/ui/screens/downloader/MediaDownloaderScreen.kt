package com.sumanonline.sumanmovies.ui.screens.downloader

import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardDark

import com.sumanonline.sumanmovies.ui.components.BrandFooterWatermark
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.sumanonline.sumanmovies.R
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import kotlinx.coroutines.delay

private data class MediaDownloaderPlatform(
    val id: String,
    val name: String,
    val subtitle: String,
    val logoRes: Int,
    val categories: Set<String>,
    val searchKeywords: String,
    val iconVector: ImageVector? = null
)

@Composable
fun MediaDownloaderScreen(
    onBack: () -> Unit,
    onSelectPlatform: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accent = LocalAppAccent.current.adaptive
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val topInset = statusBarHeight + 8.dp
    val pullUpEase = remember { CubicBezierEasing(0.16f, 1f, 0.3f, 1f) }
    val uiEaseOut = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    val filterOptions = remember {
        listOf("All", "AI", "Video", "Audio", "Short Video", "Social")
    }
    var selectedFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var isSearchFocused by remember { mutableStateOf(false) }
    var revealed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(20L)
        revealed = true
    }

    val platforms = remember {
        listOf(
            MediaDownloaderPlatform(
                id = "ai_video_generator",
                name = "AIVideoGenerator",
                subtitle = "Text-to-Video & Image-to-Video with audio · LTX-2.5",
                logoRes = R.drawable.ic_brand_youtube,
                categories = setOf("AI", "Video"),
                searchKeywords = "ai video generator text to video image to video ltx hunyuan prompt generate",
                iconVector = Icons.Default.AutoAwesome
            ),
            MediaDownloaderPlatform(
                id = "spotify",
                name = "Spotify & YouTube Music",
                subtitle = "Download Spotify & YouTube Music locally in MP3 and play",
                logoRes = R.drawable.ic_brand_spotify,
                categories = setOf("Audio"),
                searchKeywords = "spotify youtube yt music song mp3 audio local download play search"
            ),
            MediaDownloaderPlatform(
                id = "youtube",
                name = "YouTube",
                subtitle = "1080p / 4K · Videos, audio & playlists",
                logoRes = R.drawable.ic_brand_youtube,
                categories = setOf("Video"),
                searchKeywords = "youtube yt video mp4 mp3 4k hd playlist"
            ),
            MediaDownloaderPlatform(
                id = "youtube_shorts",
                name = "YouTube Shorts",
                subtitle = "Vertical HD · Shorts & quick clips",
                logoRes = R.drawable.ic_brand_youtube_shorts,
                categories = setOf("Short Video", "Video"),
                searchKeywords = "youtube shorts vertical clip short video"
            ),
            MediaDownloaderPlatform(
                id = "instagram",
                name = "Instagram",
                subtitle = "Reels, stories, photos & videos",
                logoRes = R.drawable.ic_brand_instagram,
                categories = setOf("Social", "Short Video"),
                searchKeywords = "instagram ig reels story photo video"
            ),
            MediaDownloaderPlatform(
                id = "facebook",
                name = "Facebook",
                subtitle = "Reels, Watch & HD videos",
                logoRes = R.drawable.ic_brand_facebook,
                categories = setOf("Social", "Video"),
                searchKeywords = "facebook fb watch reels hd video"
            ),
            MediaDownloaderPlatform(
                id = "twitter",
                name = "Twitter / X",
                subtitle = "Videos, clips & animated GIFs",
                logoRes = R.drawable.ic_brand_x_twitter,
                categories = setOf("Social", "Short Video"),
                searchKeywords = "twitter x tweet gif clip video"
            ),
            MediaDownloaderPlatform(
                id = "whatsapp_status",
                name = "WhatsApp Status Downloader",
                subtitle = "Save WhatsApp & Business status videos & photos",
                logoRes = R.drawable.ic_brand_whatsapp,
                categories = setOf("Social", "Short Video", "Video"),
                searchKeywords = "whatsapp wa business status saver downloader video photo story"
            ),
            MediaDownloaderPlatform(
                id = "linkedin",
                name = "LinkedIn",
                subtitle = "Posts, HD videos & high-res images",
                logoRes = R.drawable.ic_brand_linkedin,
                categories = setOf("Social", "Video"),
                searchKeywords = "linkedin post video image photo feed professional"
            )
        )
    }

    val filteredCount = remember(platforms, selectedFilter, searchQuery) {
        val byCat = if (selectedFilter == "All") platforms else platforms.filter { selectedFilter in it.categories }
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) byCat.size else byCat.count {
            it.name.lowercase().contains(q) || it.subtitle.lowercase().contains(q) || it.searchKeywords.contains(q)
        }
    }

    val searchBorderColor by animateColorAsState(
        targetValue = if (isSearchFocused) accent.copy(alpha = 0.65f) else BorderDark,
        animationSpec = tween(180, easing = uiEaseOut),
        label = "dlSearchBorder"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(topInset))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TextPrimary
                    )
                }
                Text(
                    text = "Media Downloader",
                    color = TextPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 2.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Choose a platform",
                    color = TextSecondary,
                    fontSize = 13.5.sp
                )
                AnimatedContent(
                    targetState = filteredCount,
                    transitionSpec = {
                        (fadeIn(tween(180, easing = uiEaseOut)) +
                            slideInVertically(tween(200, easing = uiEaseOut)) { it / 2 }) togetherWith
                            fadeOut(tween(110, easing = uiEaseOut))
                    },
                    label = "dlCountAnim"
                ) { count ->
                    Text(
                        text = "$count available",
                        color = TextSecondary,
                        fontSize = 13.sp
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CardDark)
                    .border(BorderStroke(1.dp, searchBorderColor), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = if (isSearchFocused) accent else TextSecondary,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search platforms",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = TextPrimary, fontSize = 14.sp),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isSearchFocused = it.isFocused }
                    )
                }
                AnimatedVisibility(
                    visible = searchQuery.isNotEmpty(),
                    enter = fadeIn(tween(140)) + scaleIn(tween(160), initialScale = 0.7f),
                    exit = fadeOut(tween(110)) + scaleOut(tween(110), targetScale = 0.7f)
                ) {
                    IconButton(
                        onClick = { searchQuery = "" },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear search",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(filterOptions, key = { _, item -> item }) { _, filter ->
                    val isSelected = selectedFilter == filter
                    val chipBg by animateColorAsState(
                        targetValue = if (isSelected) accent.copy(alpha = 0.10f) else Color.Transparent,
                        animationSpec = tween(200, easing = uiEaseOut),
                        label = "dlChipBg"
                    )
                    val chipBorder by animateColorAsState(
                        targetValue = if (isSelected) accent.copy(alpha = 0.55f) else BorderDark,
                        animationSpec = tween(200, easing = uiEaseOut),
                        label = "dlChipBorder"
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(chipBg)
                            .border(BorderStroke(1.dp, chipBorder), RoundedCornerShape(50))
                            .clickable { selectedFilter = filter }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = filter,
                            color = if (isSelected) accent else TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = selectedFilter to searchQuery.trim().lowercase(),
                transitionSpec = {
                    (fadeIn(tween(220, easing = uiEaseOut)) +
                        slideInVertically(tween(260, easing = pullUpEase)) { (it * 0.06f).toInt() }) togetherWith
                        fadeOut(tween(120, easing = uiEaseOut))
                },
                label = "dlPlatformsListAnim",
                modifier = Modifier.weight(1f)
            ) { (activeFilter, activeQuery) ->
                val displayList = remember(platforms, activeFilter, activeQuery) {
                    val byCat = if (activeFilter == "All") platforms else platforms.filter { activeFilter in it.categories }
                    if (activeQuery.isBlank()) byCat else byCat.filter {
                        it.name.lowercase().contains(activeQuery) ||
                            it.subtitle.lowercase().contains(activeQuery) ||
                            it.searchKeywords.contains(activeQuery)
                    }
                }

                if (displayList.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "No platforms match",
                                color = TextMuted,
                                fontSize = 14.sp
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        itemsIndexed(displayList, key = { _, p -> p.id }) { index, platform ->
                            val itemAlpha by animateFloatAsState(
                                targetValue = if (revealed) 1f else 0f,
                                animationSpec = tween(280, delayMillis = index * 45, easing = pullUpEase),
                                label = "dlItemAlpha_$index"
                            )
                            val itemOffsetY by animateFloatAsState(
                                targetValue = if (revealed) 0f else 28f,
                                animationSpec = tween(320, delayMillis = index * 45, easing = pullUpEase),
                                label = "dlItemOffset_$index"
                            )
                            MediaDownloaderCard(
                                platform = platform,
                                onClick = {
                                    if (onSelectPlatform != null) {
                                        onSelectPlatform(platform.id)
                                    } else {
                                        Toast.makeText(context, "${platform.name} downloader ready soon", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                modifier = Modifier.graphicsLayer {
                                    alpha = itemAlpha
                                    translationY = itemOffsetY
                                }
                            )
                        }
                        item(key = "media_dl_brand_footer") {
                            BrandFooterWatermark(
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaDownloaderCard(
    platform: MediaDownloaderPlatform,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = tween(120),
        label = "dlCardScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(16.dp))
            .background(CardDark)
            .border(BorderStroke(1.dp, BorderDark), RoundedCornerShape(16.dp))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val accent = LocalAppAccent.current.adaptive
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (platform.iconVector != null) accent.copy(alpha = 0.16f) else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            if (platform.iconVector != null) {
                Icon(
                    imageVector = platform.iconVector,
                    contentDescription = platform.name,
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
            } else {
                Image(
                    painter = painterResource(id = platform.logoRes),
                    contentDescription = platform.name,
                    modifier = Modifier.size(44.dp)
                )
            }
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = platform.name,
                color = TextPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = platform.subtitle,
                color = TextSecondary,
                fontSize = 12.5.sp,
                maxLines = 1,
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(
                        iterations = Int.MAX_VALUE,
                        initialDelayMillis = 800
                    )
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF10B981))
                )
                Text(
                    text = "Available",
                    color = if (LocalThemeIsDark.current) Color(0xFF34D399) else Color(0xFF006747),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier.size(22.dp)
        )
    }
}
