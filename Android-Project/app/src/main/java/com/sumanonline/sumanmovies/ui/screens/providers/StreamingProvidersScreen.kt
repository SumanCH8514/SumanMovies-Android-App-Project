package com.sumanonline.sumanmovies.ui.screens.providers

import com.sumanonline.sumanmovies.ui.theme.LocalThemeIsDark
import com.sumanonline.sumanmovies.ui.theme.BorderDark
import com.sumanonline.sumanmovies.ui.theme.CardElevated
import com.sumanonline.sumanmovies.ui.theme.CardDark
import com.sumanonline.sumanmovies.ui.theme.appText
import com.sumanonline.sumanmovies.R

import com.sumanonline.sumanmovies.ui.components.BrandFooterWatermark
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.sumanonline.sumanmovies.ui.theme.BgDark
import com.sumanonline.sumanmovies.ui.theme.LocalAppAccent
import com.sumanonline.sumanmovies.ui.theme.TextMuted
import com.sumanonline.sumanmovies.ui.theme.TextPrimary
import com.sumanonline.sumanmovies.ui.theme.TextSecondary
import kotlinx.coroutines.delay

private data class ProviderInfo(
    val id: String,
    val name: String,
    val subtitle: String,
    val statusText: String = "Online",
    val statusColor: Color = Color(0xFF4ADE80),
    val tagBadge: String? = null,
    val icon: ImageVector,
    val categories: Set<String>,
    val searchKeywords: String,
    val isExplicit: Boolean = false,
    val onAction: () -> Unit
)

@Composable
fun StreamingProvidersScreen(
    onBack: () -> Unit,
    onNavigateToVegaMovies9: () -> Unit,
    onNavigateToAllMoviesHub: () -> Unit,
    onNavigateToPlay4U: () -> Unit,
    onNavigateToMovieBox: () -> Unit,
    onNavigateToLiveTv: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToKMDL: (() -> Unit)? = null,
    onNavigateToAnimeXin: (() -> Unit)? = null,
    onNavigateToXanime: (() -> Unit)? = null,
    onNavigateToGoojaM: (() -> Unit)? = null,
    onNavigateToReAnime: (() -> Unit)? = null,
    onNavigateToHDHub4u: (() -> Unit)? = null,
    onNavigateToFourKHdHub: (() -> Unit)? = null,
    onNavigateToDramachi: (() -> Unit)? = null,
    onNavigateToHiStream: (() -> Unit)? = null,
    onNavigateToXPrimeHub: (() -> Unit)? = null,
    onNavigateToJapanJav: (() -> Unit)? = null,
    onNavigateToKissJav: (() -> Unit)? = null,
    onNavigateToXmela: (() -> Unit)? = null,
    onNavigateToKantotero: (() -> Unit)? = null,
    onNavigateToHentaiMama: (() -> Unit)? = null,
    onNavigateToMMSBunny: (() -> Unit)? = null,
    onNavigateToBaeToon: (() -> Unit)? = null,
    onNavigateToMangaDex: (() -> Unit)? = null,
    onNavigateToComicLand: (() -> Unit)? = null,
    onNavigateToVegaMoviez: (() -> Unit)? = null,
    onNavigateToMicroTv: (() -> Unit)? = null,
    onNavigateToGoodShort: (() -> Unit)? = null,
    onNavigateToYoTurkish: (() -> Unit)? = null,
    showExplicitContent: Boolean = false,
    openExplicitFilter: Boolean = false,
    onExplicitFilterConsumed: () -> Unit = {},
    showBackButton: Boolean = true,
    onNavigateToCategory: ((String, String) -> Unit)? = null
) {
    val context = LocalContext.current
    val usage = remember(context) { ProviderUsage(context.applicationContext) }
    val reduceMotion = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
    }
    val accent = LocalAppAccent.current.adaptive
    val topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val uiEaseOut = remember { CubicBezierEasing(0.23f, 1f, 0.32f, 1f) }
    val pullUpEase = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }

    var headerEntered by remember { mutableStateOf(reduceMotion) }
    var searchEntered by remember { mutableStateOf(reduceMotion) }
    var tabsEntered by remember { mutableStateOf(reduceMotion) }
    var isSearchFocused by remember { mutableStateOf(false) }

    LaunchedEffect(reduceMotion) {
        if (!reduceMotion) {
            headerEntered = true
            delay(65)
            searchEntered = true
            delay(65)
            tabsEntered = true
        }
    }

    val headerAlpha by animateFloatAsState(
        targetValue = if (headerEntered) 1f else 0f,
        animationSpec = tween(260, easing = uiEaseOut),
        label = "headerAlpha"
    )
    val headerOffsetY by animateFloatAsState(
        targetValue = if (headerEntered) 0f else 24f,
        animationSpec = tween(320, easing = pullUpEase),
        label = "headerOffsetY"
    )
    val searchAlpha by animateFloatAsState(
        targetValue = if (searchEntered) 1f else 0f,
        animationSpec = tween(260, easing = uiEaseOut),
        label = "searchAlpha"
    )
    val searchOffsetY by animateFloatAsState(
        targetValue = if (searchEntered) 0f else 26f,
        animationSpec = tween(320, easing = pullUpEase),
        label = "searchOffsetY"
    )
    val tabsAlpha by animateFloatAsState(
        targetValue = if (tabsEntered) 1f else 0f,
        animationSpec = tween(260, easing = uiEaseOut),
        label = "tabsAlpha"
    )
    val tabsOffsetY by animateFloatAsState(
        targetValue = if (tabsEntered) 0f else 22f,
        animationSpec = tween(300, easing = pullUpEase),
        label = "tabsOffsetY"
    )

    val statusPulseTransition = rememberInfiniteTransition(label = "providerStatusPulse")
    val statusDotAlpha by statusPulseTransition.animateFloat(
        initialValue = if (reduceMotion) 1f else 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "statusDotAlpha"
    )
    val statusDotScale by statusPulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (reduceMotion) 1f else 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "statusDotScale"
    )

    val filterOptions = remember(showExplicitContent) {
        buildList {
            add("All")
            add("Movies")
            add("Web Series")
            add("Anime")
            add("Manga")
            add("TV")
            add("K-Drama")
            if (showExplicitContent) add("18+")
        }
    }
    var selectedFilter by rememberSaveable { mutableStateOf("All") }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(showExplicitContent, openExplicitFilter) {
        if (openExplicitFilter && showExplicitContent) {
            selectedFilter = "18+"
            onExplicitFilterConsumed()
        } else if (!showExplicitContent && selectedFilter == "18+") {
            selectedFilter = "All"
        }
    }

    val providers = remember(showExplicitContent, usage) {
        buildList {
            addAll(
                listOf(
                    ProviderInfo(
                        id = "play4u",
                        name = "Play4U",
                        subtitle = "1080p HLS · Multi-audio",
                        icon = Icons.Default.PlayArrow,
                        categories = setOf("Movies", "Web Series"),
                        searchKeywords = "play4u hls multi audio movies series lossless",
                        onAction = onNavigateToPlay4U
                    ),
                    ProviderInfo(
                        id = "reanime",
                        name = "SumanAnime",
                        subtitle = "Anime · Sub & dub",
                        icon = Icons.Default.AutoAwesome,
                        categories = setOf("Anime"),
                        searchKeywords = "sumananime reanime anime donghua sub dub episodes",
                        onAction = { onNavigateToReAnime?.invoke() ?: onNavigateToPlay4U() }
                    ),
                    ProviderInfo(
                        id = "moviebox",
                        name = "MovieBox",
                        subtitle = "1080p DASH · Localized audio",
                        icon = Icons.Default.Movie,
                        categories = setOf("Movies", "Web Series", "Anime", "K-Drama"),
                        searchKeywords = "moviebox dash default movies series anime drama dub",
                        onAction = onNavigateToMovieBox
                    ),
                    ProviderInfo(
                        id = "kmdl",
                        name = "Korean Drama/Movies Watch",
                        subtitle = "Cloud MKV",
                        icon = Icons.Default.Cloud,
                        categories = setOf("Movies", "Web Series", "K-Drama"),
                        searchKeywords = "kmdl cloud mkv google drive kdrama movies series",
                        onAction = { onNavigateToKMDL?.invoke() ?: onNavigateToPlay4U() }
                    ),
                    ProviderInfo(
                        id = "animexin",
                        name = "AnimeXin",
                        subtitle = "Donghua & anime",
                        icon = Icons.Default.AutoAwesome,
                        categories = setOf("Anime"),
                        searchKeywords = "animexin donghua chinese 3d anime mediafire gofile",
                        onAction = { onNavigateToAnimeXin?.invoke() ?: onNavigateToPlay4U() }
                    ),
                    ProviderInfo(
                        id = "goojam",
                        name = "GoojaM",
                        subtitle = "Wootly Direct MP4 · Movies & Series",
                        icon = Icons.Default.Movie,
                        categories = setOf("Movies", "Web Series"),
                        searchKeywords = "goojam goojara wootly movies series popular genre year mp4",
                        onAction = { onNavigateToGoojaM?.invoke() ?: onNavigateToPlay4U() }
                    ),
                    ProviderInfo(
                        id = "xanime",
                        name = "Xanime",
                        subtitle = "1080p HLS · Sub & Dub Anime",
                        icon = Icons.Default.AutoAwesome,
                        categories = setOf("Anime"),
                        searchKeywords = "xanime anime hls 1080p 720p ecchi sub dub",
                        onAction = { onNavigateToXanime?.invoke() ?: onNavigateToPlay4U() }
                    ),
                    ProviderInfo(
                        id = "hdhub4u",
                        name = "HDHub4u",
                        subtitle = "1080p / 4K · Bollywood & dual audio",
                        icon = Icons.Default.CloudDownload,
                        categories = setOf("Movies", "Web Series"),
                        searchKeywords = "hdhub4u bollywood hollywood south dubbed 4k 1080p",
                        onAction = {
                            onNavigateToHDHub4u?.invoke()
                                ?: onNavigateToCategory?.invoke("indian_cinema", "HDHub4u - Bollywood & Dual Audio")
                                ?: onNavigateToPlay4U()
                        }
                    ),
                    ProviderInfo(
                        id = "fourkhdhub",
                        name = "4KHDHub",
                        subtitle = "4K Ultra HD",
                        icon = Icons.Default.HighQuality,
                        categories = setOf("Movies", "Web Series"),
                        searchKeywords = "4khdhub 4k uhd 2160p ultra hd dual audio",
                        onAction = {
                            onNavigateToFourKHdHub?.invoke()
                                ?: onNavigateToCategory?.invoke("top_rated", "4KHDHub - Ultra HD Cinema")
                                ?: onNavigateToPlay4U()
                        }
                    ),
                    ProviderInfo(
                        id = "dramachi",
                        name = "Dramachi",
                        subtitle = "K-Drama · C-Drama · J-Drama",
                        icon = Icons.Default.Subtitles,
                        categories = setOf("Web Series", "K-Drama"),
                        searchKeywords = "dramachi kdrama cdrama jdrama asian drama series",
                        onAction = {
                            onNavigateToDramachi?.invoke()
                                ?: onNavigateToCategory?.invoke("k_drama", "Dramachi - Asian Dramas")
                                ?: onNavigateToPlay4U()
                        }
                    ),
                    ProviderInfo(
                        id = "histream",
                        name = "HiStream",
                        subtitle = "Direct MKV · Movies, OTT & anime",
                        icon = Icons.Default.CloudDownload,
                        categories = setOf("Movies", "Web Series", "Anime"),
                        searchKeywords = "histream mkv r2 bollywood hollywood ott anime",
                        onAction = { onNavigateToHiStream?.invoke() ?: onNavigateToPlay4U() }
                    ),
                    ProviderInfo(
                        id = "vegamoviez",
                        name = "VegaMoviez",
                        subtitle = "Dual audio · R2 & direct links",
                        icon = Icons.Default.Movie,
                        categories = setOf("Movies", "Web Series"),
                        searchKeywords = "vegamoviez dual audio r2 pixeldrain bollywood series",
                        onAction = { onNavigateToVegaMoviez?.invoke() ?: onNavigateToPlay4U() }
                    ),
                    ProviderInfo(
                        id = "vegamovies9",
                        name = "VegaMovies9",
                        subtitle = "Movies, series, anime & multi-audio titles",
                        icon = Icons.Default.Movie,
                        categories = setOf("Movies", "Web Series", "Anime", "K-Drama"),
                        searchKeywords = "vega movies 9 vegamovies9 hindi dual audio korean japanese",
                        onAction = onNavigateToVegaMovies9
                    ),
                    ProviderInfo(
                        id = "allmovieshub",
                        name = "AllMoviesHub",
                        subtitle = "Movies & series · R2 and PixelDrain",
                        icon = Icons.Default.Movie,
                        categories = setOf("Movies", "Web Series", "K-Drama"),
                        searchKeywords = "allmovieshub all movies hub bollydrive gdflix pixeldrain dual audio hindi korean",
                        onAction = onNavigateToAllMoviesHub
                    ),
                    ProviderInfo(
                        id = "microtv",
                        name = "Short MicroTV Stories",
                        subtitle = "Short vertical stories · Direct MP4",
                        icon = Icons.Default.Movie,
                        categories = setOf("Movies", "Web Series"),
                        searchKeywords = "microtv short microtv stories vertical drama hindi reels full episode",
                        onAction = { onNavigateToMicroTv?.invoke() ?: onNavigateToPlay4U() }
                    ),
                    ProviderInfo(
                        id = "goodshort",
                        name = "GoodShort",
                        subtitle = "Short vertical dramas · HD HLS",
                        tagBadge = "Short Drama",
                        icon = Icons.Default.Movie,
                        categories = setOf("Web Series"),
                        searchKeywords = "goodshort short drama vertical romance billionaire revenge werewolf mafia hls",
                        onAction = { onNavigateToGoodShort?.invoke() ?: onNavigateToPlay4U() }
                    ),
                    ProviderInfo(
                        id = "yoturkish",
                        name = "YoTurkish",
                        subtitle = "Turkish series · English subtitles",
                        icon = Icons.Default.Movie,
                        categories = setOf("Web Series"),
                        searchKeywords = "yoturkish turkish series drama eng sub hls mp4 arafta",
                        onAction = { onNavigateToYoTurkish?.invoke() ?: onNavigateToPlay4U() }
                    ),
                    ProviderInfo(
                        id = "baetoon",
                        name = "BaeToon",
                        subtitle = "Korean Manhwa & Webtoons · HD WebP Reader",
                        tagBadge = "MANGA",
                        icon = Icons.Default.AutoStories,
                        categories = setOf("Manga"),
                        searchKeywords = "baetoon manga manhwa webtoon comic reader chapters webp",
                        onAction = { onNavigateToBaeToon?.invoke() ?: onNavigateToPlay4U() }
                    ),
                    ProviderInfo(
                        id = "mangadex",
                        name = "MangaDex",
                        subtitle = "Manga, Manhwa & Comics · Official HD API",
                        tagBadge = "MANGA",
                        icon = Icons.Default.AutoStories,
                        categories = setOf("Manga"),
                        searchKeywords = "mangadex manga manhwa manhua comic reader chapters english",
                        onAction = { onNavigateToMangaDex?.invoke() ?: onNavigateToPlay4U() }
                    ),
                    ProviderInfo(
                        id = "iptv",
                        name = "IpTV",
                        subtitle = "500+ HD channels · Sports & news",
                        statusText = "Live",
                        tagBadge = "24/7 Broadcast",
                        icon = Icons.Default.LiveTv,
                        categories = setOf("TV"),
                        searchKeywords = "iptv live tv channels sports news entertainment",
                        onAction = onNavigateToLiveTv
                    )
                )
            )
            if (showExplicitContent) {
                add(
                    ProviderInfo(
                        id = "xprimehub",
                        name = "XPrimeHub",
                        subtitle = "Adult web series & short films",
                        tagBadge = "18+",
                        icon = Icons.Default.VideoLibrary,
                        categories = setOf("18+"),
                        searchKeywords = "xprimehub 18+ explicit adult direct mkv",
                        isExplicit = true,
                        onAction = { onNavigateToXPrimeHub?.invoke() ?: onNavigateToPlay4U() }
                    )
                )
                add(
                    ProviderInfo(
                        id = "japanjav",
                        name = "Japan JAV",
                        subtitle = "Censored, uncensored & amateur · HLS",
                        tagBadge = "18+",
                        icon = Icons.Default.VideoLibrary,
                        categories = setOf("18+"),
                        searchKeywords = "japan jav 18+ explicit hls uncensored amateur",
                        isExplicit = true,
                        onAction = { onNavigateToJapanJav?.invoke() ?: onNavigateToPlay4U() }
                    )
                )
                add(
                    ProviderInfo(
                        id = "kissjav",
                        name = "KoreaJAV",
                        subtitle = "Korean, KVIP, JVIP & FC2 · Direct MP4",
                        tagBadge = "18+",
                        icon = Icons.Default.VideoLibrary,
                        categories = setOf("18+"),
                        searchKeywords = "koreajav kissjav 18+ explicit mp4 korean kvip jvip",
                        isExplicit = true,
                        onAction = { onNavigateToKissJav?.invoke() ?: onNavigateToPlay4U() }
                    )
                )
                add(
                    ProviderInfo(
                        id = "xmela",
                        name = "Xmela",
                        subtitle = "Viral Indian & Desi · Direct MP4",
                        tagBadge = "18+",
                        icon = Icons.Default.VideoLibrary,
                        categories = setOf("18+"),
                        searchKeywords = "xmela 18+ explicit mp4 indian desi categories actors",
                        isExplicit = true,
                        onAction = { onNavigateToXmela?.invoke() ?: onNavigateToPlay4U() }
                    )
                )
                add(
                    ProviderInfo(
                        id = "kantotero",
                        name = "Kantotero",
                        subtitle = "Pinay, Viral, Ex GFs & Rapbeh · HLS",
                        tagBadge = "18+",
                        icon = Icons.Default.VideoLibrary,
                        categories = setOf("18+"),
                        searchKeywords = "kantotero 18+ explicit hls pinay viral ex gfs rapbeh",
                        isExplicit = true,
                        onAction = { onNavigateToKantotero?.invoke() ?: onNavigateToPlay4U() }
                    )
                )
                add(
                    ProviderInfo(
                        id = "hentaimama",
                        name = "HentaiMama",
                        subtitle = "Hentai Series, 3D & Uncensored · 1080p MP4",
                        tagBadge = "18+",
                        icon = Icons.Default.VideoLibrary,
                        categories = setOf("18+"),
                        searchKeywords = "hentaimama hentai 18+ explicit 3d uncensored studios genres mp4",
                        isExplicit = true,
                        onAction = { onNavigateToHentaiMama?.invoke() ?: onNavigateToPlay4U() }
                    )
                )
                add(
                    ProviderInfo(
                        id = "mmsbunny",
                        name = "MMSBunny",
                        subtitle = "HD Videos, Models, Exclusive & Categories · MP4",
                        tagBadge = "18+",
                        icon = Icons.Default.VideoLibrary,
                        categories = setOf("18+"),
                        searchKeywords = "mmsbunny 18+ explicit mp4 models exclusive verified categories tags",
                        isExplicit = true,
                        onAction = { onNavigateToMMSBunny?.invoke() ?: onNavigateToPlay4U() }
                    )
                )
                add(
                    ProviderInfo(
                        id = "comicland",
                        name = "ComicLand",
                        subtitle = "Manhwa, Manga & Webtoons · HD WebP Reader",
                        tagBadge = "18+",
                        icon = Icons.Default.AutoStories,
                        categories = setOf("Manga", "18+"),
                        searchKeywords = "comicland 18+ explicit manga manhwa webtoon comic reader chapters webp",
                        isExplicit = true,
                        onAction = { onNavigateToComicLand?.invoke() ?: onNavigateToPlay4U() }
                    )
                )
            }
        }.let { usage.ranking.providers(it, ProviderInfo::id) }
    }

    val filteredProviders = remember(providers, selectedFilter, searchQuery) {
        val byCategory = if (selectedFilter == "All") {
            providers.filter { !it.isExplicit }
        } else {
            providers.filter { selectedFilter in it.categories }
        }
        val query = searchQuery.trim().lowercase()
        if (query.isBlank()) {
            byCategory
        } else {
            byCategory.filter {
                it.name.lowercase().contains(query) ||
                    it.subtitle.lowercase().contains(query) ||
                    it.searchKeywords.contains(query)
            }
        }
    }

    val searchBorderColor by animateColorAsState(
        targetValue = if (isSearchFocused) accent.copy(alpha = 0.65f) else BorderDark,
        animationSpec = tween(180, easing = uiEaseOut),
        label = "searchBorderColor"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(BgDark)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(topInset))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = headerAlpha
                        translationY = headerOffsetY
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (showBackButton) 4.dp else 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBackButton) {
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
                    }
                    Text(
                        text = "SumanMovies Providers",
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
                        text = "Choose a provider",
                        color = TextSecondary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Normal
                    )
                    AnimatedContent(
                        targetState = filteredProviders.size,
                        transitionSpec = {
                            if (reduceMotion) {
                                fadeIn(tween(100)) togetherWith fadeOut(tween(80))
                            } else {
                                (fadeIn(tween(180, easing = uiEaseOut)) +
                                    slideInVertically(tween(200, easing = uiEaseOut)) { it / 2 }) togetherWith
                                    fadeOut(tween(110, easing = uiEaseOut))
                            }
                        },
                        label = "providerAvailableCount"
                    ) { count ->
                        Text(
                            text = "$count available",
                            color = TextSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = searchAlpha
                        translationY = searchOffsetY
                    }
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
                            text = "Search providers",
                            color = TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = TextPrimary,
                            fontSize = 14.sp
                        ),
                        cursorBrush = SolidColor(accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { isSearchFocused = it.isFocused }
                    )
                }
                AnimatedVisibility(
                    visible = searchQuery.isNotEmpty(),
                    enter = fadeIn(tween(150, easing = uiEaseOut)) +
                        if (reduceMotion) fadeIn(tween(1)) else scaleIn(tween(160, easing = uiEaseOut), initialScale = 0.7f),
                    exit = fadeOut(tween(120, easing = uiEaseOut)) +
                        if (reduceMotion) fadeOut(tween(1)) else scaleOut(tween(120, easing = uiEaseOut), targetScale = 0.7f)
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

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = tabsAlpha
                        translationY = tabsOffsetY
                    }
            ) {
                LazyRow(
                    state = remember(filterOptions) { androidx.compose.foundation.lazy.LazyListState() },
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(filterOptions, key = { _, item -> item }) { _, filter ->
                        val isSelected = selectedFilter == filter
                        val isExplicitChip = filter == "18+"
                        val chipAccent = if (isExplicitChip) Color(0xFFEF4444) else accent
                        val chipInteraction = remember { MutableInteractionSource() }
                        val isPressed by chipInteraction.collectIsPressedAsState()
                        val chipScale by animateFloatAsState(
                            targetValue = if (!reduceMotion && isPressed) 0.94f else 1f,
                            animationSpec = tween(120, easing = uiEaseOut),
                            label = "providerTabScale"
                        )
                        val chipBg by animateColorAsState(
                            targetValue = if (isSelected) chipAccent.copy(alpha = 0.10f) else Color.Transparent,
                            animationSpec = tween(200, easing = uiEaseOut),
                            label = "providerTabBg"
                        )
                        val chipText by animateColorAsState(
                            targetValue = when {
                                isSelected && isExplicitChip -> (if (LocalThemeIsDark.current) Color(0xFFFCA5A5) else Color(0xFFA41022))
                                isSelected -> accent
                                isExplicitChip -> (if (LocalThemeIsDark.current) Color(0xFFF87171) else Color(0xFFA41022))
                                else -> TextSecondary
                            },
                            animationSpec = tween(200, easing = uiEaseOut),
                            label = "providerTabText"
                        )
                        val underlineAlpha by animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0f,
                            animationSpec = tween(200, easing = uiEaseOut),
                            label = "providerTabUnderline"
                        )
                        val underlineScaleX by animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0.3f,
                            animationSpec = tween(220, easing = pullUpEase),
                            label = "providerTabUnderlineScale"
                        )

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = chipScale
                                    scaleY = chipScale
                                }
                                .clickable(
                                    interactionSource = chipInteraction,
                                    indication = null
                                ) {
                                    if (filter != selectedFilter) {
                                        usage.recordFilter(filter)
                                        selectedFilter = filter
                                    }
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(chipBg)
                                    .padding(horizontal = 18.dp, vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filter,
                                    color = chipText,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(44.dp)
                                    .height(2.dp)
                                    .graphicsLayer {
                                        alpha = underlineAlpha
                                        scaleX = underlineScaleX
                                    }
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(chipAccent)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(BorderDark)
                )
            }

            AnimatedContent(
                targetState = selectedFilter to searchQuery.trim().lowercase(),
                transitionSpec = {
                    if (reduceMotion) {
                        fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                    } else {
                        (fadeIn(tween(220, easing = uiEaseOut)) +
                            slideInVertically(tween(260, easing = pullUpEase)) { (it * 0.06f).toInt() }) togetherWith
                            fadeOut(tween(120, easing = uiEaseOut))
                    }
                },
                label = "providersListAnim",
                modifier = Modifier.weight(1f)
            ) { (activeFilter, activeQuery) ->
                val displayList = remember(providers, activeFilter, activeQuery) {
                    val byCat = if (activeFilter == "All") {
                        providers.filter { !it.isExplicit && "18+" !in it.categories }
                    } else {
                        providers.filter { activeFilter in it.categories }
                    }
                    if (activeQuery.isBlank()) {
                        byCat
                    } else {
                        byCat.filter {
                            it.name.lowercase().contains(activeQuery) ||
                                it.subtitle.lowercase().contains(activeQuery) ||
                                it.searchKeywords.contains(activeQuery)
                        }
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
                                text = "No providers match your filter",
                                color = TextSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        state = remember(providers) { androidx.compose.foundation.lazy.LazyListState() },
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 14.dp,
                            bottom = (bottomInset + 24.dp).coerceAtLeast(32.dp)
                        ),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(displayList, key = { _, p -> p.id }) { index, provider ->
                            ProviderListCard(
                                provider = provider,
                                onOpen = {
                                    usage.recordProvider(provider.id)
                                    provider.onAction()
                                },
                                index = index,
                                filterKey = "$activeFilter|$activeQuery",
                                accent = accent,
                                uiEaseOut = uiEaseOut,
                                pullUpEase = pullUpEase,
                                reduceMotion = reduceMotion,
                                statusDotAlpha = statusDotAlpha,
                                statusDotScale = statusDotScale
                            )
                        }
                        item(key = "providers_brand_footer") {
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
private fun ProviderListCard(
    provider: ProviderInfo,
    onOpen: () -> Unit,
    index: Int,
    filterKey: String,
    accent: Color,
    uiEaseOut: CubicBezierEasing,
    pullUpEase: CubicBezierEasing,
    reduceMotion: Boolean,
    statusDotAlpha: Float,
    statusDotScale: Float
) {
    val entrance = remember(filterKey) { Animatable(if (reduceMotion) 1f else 0f) }

    LaunchedEffect(filterKey, reduceMotion) {
        if (reduceMotion) {
            entrance.snapTo(1f)
        } else {
            val staggerMs = (index.coerceAtMost(8) * 38L)
            delay(staggerMs)
            entrance.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360, easing = pullUpEase)
            )
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = if (!reduceMotion && isPressed) 0.975f else 1f,
        animationSpec = tween(120, easing = uiEaseOut),
        label = "providerCardScale"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (!reduceMotion && isPressed) 1.08f else 1f,
        animationSpec = tween(140, easing = uiEaseOut),
        label = "providerIconScale"
    )
    val chevronOffset by animateDpAsState(
        targetValue = if (!reduceMotion && isPressed) 4.dp else 0.dp,
        animationSpec = tween(140, easing = uiEaseOut),
        label = "providerChevronOffset"
    )
    val tileTint = if (provider.isExplicit) Color(0xFFEF4444) else accent
    val cardBg by animateColorAsState(
        targetValue = if (isPressed) CardElevated else CardDark,
        animationSpec = tween(130, easing = uiEaseOut),
        label = "providerCardBg"
    )
    val cardBorder by animateColorAsState(
        targetValue = if (isPressed) tileTint.copy(alpha = 0.45f) else BorderDark,
        animationSpec = tween(130, easing = uiEaseOut),
        label = "providerCardBorder"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = entrance.value
                alpha = p
                translationY = (1f - p) * 42f
                val entryScale = 0.97f + (0.03f * p)
                scaleX = entryScale * cardScale
                scaleY = entryScale * cardScale
            }
            .clip(RoundedCornerShape(14.dp))
            .background(cardBg)
            .border(BorderStroke(1.dp, cardBorder), RoundedCornerShape(14.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onOpen
            )
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
                .clip(RoundedCornerShape(12.dp))
                .background(tileTint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = provider.icon,
                contentDescription = provider.name,
                tint = tileTint,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = provider.name,
                color = TextPrimary,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.2).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .graphicsLayer {
                            alpha = statusDotAlpha
                            scaleX = statusDotScale
                            scaleY = statusDotScale
                        }
                        .clip(CircleShape)
                        .background(provider.statusColor)
                )
                Text(
                    text = provider.statusText,
                    color = provider.statusColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                provider.tagBadge?.let { badgeText ->
                    Text(
                        text = "|",
                        color = BorderDark,
                        fontSize = 11.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (provider.isExplicit) Color(0xFFEF4444).copy(alpha = 0.18f)
                                else accent.copy(alpha = 0.18f)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = if (provider.isExplicit) (if (LocalThemeIsDark.current) Color(0xFFFCA5A5) else Color(0xFFA41022)) else accent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            Text(
                text = provider.subtitle,
                color = TextSecondary,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextSecondary,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    translationX = chevronOffset.toPx()
                }
        )
    }
}
