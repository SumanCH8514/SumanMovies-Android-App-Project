package com.sumanonline.sumanmovies.ui.navigation

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.NavBackStackEntry
import com.sumanonline.sumanmovies.ui.components.bottomTabs
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import com.sumanonline.sumanmovies.ui.screens.downloader.MusicMiniPlayer
import com.sumanonline.sumanmovies.ui.screens.downloader.MusicRequest
import com.sumanonline.sumanmovies.ui.screens.downloader.rememberMusicSession
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.sumanonline.sumanmovies.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.ui.components.BottomNavBar
import com.sumanonline.sumanmovies.ui.screens.about.AboutProjectScreen
import com.sumanonline.sumanmovies.ui.screens.activity.ActivityScreen
import com.sumanonline.sumanmovies.ui.screens.activity.ActivityViewModel
import com.sumanonline.sumanmovies.ui.screens.catalog.CatalogScreen
import com.sumanonline.sumanmovies.ui.screens.catalog.CatalogViewModel
import com.sumanonline.sumanmovies.ui.screens.category.CategoryMediaScreen
import com.sumanonline.sumanmovies.ui.screens.category.CategoryMediaViewModel
import com.sumanonline.sumanmovies.ui.screens.customization.CustomizationScreen
import com.sumanonline.sumanmovies.ui.screens.customization.CustomizationViewModel
import com.sumanonline.sumanmovies.ui.screens.details.DetailsScreen
import com.sumanonline.sumanmovies.ui.screens.details.DetailsViewModel
import com.sumanonline.sumanmovies.ui.screens.home.HomeScreen
import com.sumanonline.sumanmovies.ui.screens.home.HomeViewModel
import com.sumanonline.sumanmovies.ui.screens.library.LibraryScreen
import com.sumanonline.sumanmovies.ui.screens.library.LibraryTab
import com.sumanonline.sumanmovies.ui.screens.library.LibraryViewModel
import com.sumanonline.sumanmovies.ui.screens.kmdl.KMDLScreen
import com.sumanonline.sumanmovies.ui.screens.kmdl.KMDLViewModel
import com.sumanonline.sumanmovies.ui.screens.livetv.LiveTvScreen
import com.sumanonline.sumanmovies.ui.screens.livetv.LiveTvViewModel
import com.sumanonline.sumanmovies.ui.screens.moviebox.MovieBoxScreen
import com.sumanonline.sumanmovies.ui.screens.moviebox.MovieBoxViewModel
import com.sumanonline.sumanmovies.ui.screens.animexin.AnimeXinDetailsScreen
import com.sumanonline.sumanmovies.ui.screens.animexin.AnimeXinScreen
import com.sumanonline.sumanmovies.ui.screens.animexin.AnimeXinViewModel
import com.sumanonline.sumanmovies.ui.screens.goojam.GoojaMScreen
import com.sumanonline.sumanmovies.ui.screens.goojam.GoojaMViewModel
import com.sumanonline.sumanmovies.ui.screens.xanime.XanimeScreen
import com.sumanonline.sumanmovies.ui.screens.xanime.XanimeViewModel
import com.sumanonline.sumanmovies.ui.screens.reanime.ReAnimeDetailsScreen
import com.sumanonline.sumanmovies.ui.screens.reanime.ReAnimeDetailsViewModel
import com.sumanonline.sumanmovies.ui.screens.reanime.ReAnimeScreen
import com.sumanonline.sumanmovies.ui.screens.reanime.ReAnimeViewModel
import com.sumanonline.sumanmovies.ui.screens.hdhub4u.HDHub4uScreen
import com.sumanonline.sumanmovies.ui.screens.hdhub4u.HDHub4uViewModel
import com.sumanonline.sumanmovies.ui.screens.fourkhdhub.FourKHdHubScreen
import com.sumanonline.sumanmovies.ui.screens.fourkhdhub.FourKHdHubViewModel
import com.sumanonline.sumanmovies.ui.screens.dramachi.DramachiScreen
import com.sumanonline.sumanmovies.ui.screens.dramachi.DramachiViewModel
import com.sumanonline.sumanmovies.ui.screens.histream.HiStreamScreen
import com.sumanonline.sumanmovies.ui.screens.histream.HiStreamViewModel
import com.sumanonline.sumanmovies.ui.screens.xprimehub.XPrimeHubScreen
import com.sumanonline.sumanmovies.ui.screens.xprimehub.XPrimeHubViewModel
import com.sumanonline.sumanmovies.ui.screens.japanjav.JapanJavScreen
import com.sumanonline.sumanmovies.ui.screens.japanjav.JapanJavViewModel
import com.sumanonline.sumanmovies.ui.screens.kissjav.KissJavScreen
import com.sumanonline.sumanmovies.ui.screens.kissjav.KissJavViewModel
import com.sumanonline.sumanmovies.ui.screens.hentaimama.HentaiMamaDetailsScreen
import com.sumanonline.sumanmovies.ui.screens.hentaimama.HentaiMamaScreen
import com.sumanonline.sumanmovies.ui.screens.hentaimama.HentaiMamaViewModel
import com.sumanonline.sumanmovies.ui.screens.mmsbunny.MMSBunnyDetailsScreen
import com.sumanonline.sumanmovies.ui.screens.mmsbunny.MMSBunnyScreen
import com.sumanonline.sumanmovies.ui.screens.mmsbunny.MMSBunnyViewModel
import com.sumanonline.sumanmovies.ui.screens.baetoon.BaeToonDetailsScreen
import com.sumanonline.sumanmovies.ui.screens.baetoon.BaeToonReaderScreen
import com.sumanonline.sumanmovies.ui.screens.baetoon.BaeToonScreen
import com.sumanonline.sumanmovies.ui.screens.baetoon.BaeToonViewModel
import com.sumanonline.sumanmovies.ui.screens.mangadex.MangaDexViewModel
import com.sumanonline.sumanmovies.ui.screens.comicland.ComicLandViewModel
import com.sumanonline.sumanmovies.ui.screens.kantotero.KantoteroScreen
import com.sumanonline.sumanmovies.ui.screens.kantotero.KantoteroViewModel
import com.sumanonline.sumanmovies.ui.screens.xmela.XmelaScreen
import com.sumanonline.sumanmovies.ui.screens.xmela.XmelaViewModel
import com.sumanonline.sumanmovies.ui.screens.microtv.MicroTvScreen
import com.sumanonline.sumanmovies.ui.screens.microtv.MicroTvViewModel
import com.sumanonline.sumanmovies.ui.screens.goodshort.GoodShortScreen
import com.sumanonline.sumanmovies.ui.screens.goodshort.GoodShortViewModel
import com.sumanonline.sumanmovies.ui.screens.yoturkish.YoTurkishDetailsScreen
import com.sumanonline.sumanmovies.ui.screens.yoturkish.YoTurkishScreen
import com.sumanonline.sumanmovies.ui.screens.yoturkish.YoTurkishViewModel
import com.sumanonline.sumanmovies.ui.screens.vegamovies9.VegaMovies9Screen
import com.sumanonline.sumanmovies.ui.screens.vegamovies9.VegaMovies9ViewModel
import com.sumanonline.sumanmovies.ui.screens.allmovieshub.AllMoviesHubScreen
import com.sumanonline.sumanmovies.ui.screens.allmovieshub.AllMoviesHubViewModel
import com.sumanonline.sumanmovies.ui.screens.vegamoviez.VegaMoviezScreen
import com.sumanonline.sumanmovies.ui.screens.vegamoviez.VegaMoviezViewModel
import com.sumanonline.sumanmovies.ui.screens.player.PlayerActivity
import com.sumanonline.sumanmovies.ui.screens.play4u.Play4UScreen
import com.sumanonline.sumanmovies.ui.screens.play4u.Play4UViewModel
import com.sumanonline.sumanmovies.ui.screens.providers.StreamingProvidersScreen
import com.sumanonline.sumanmovies.ui.screens.profile.LinkedDevicesScreen
import com.sumanonline.sumanmovies.ui.screens.profile.ProfileScreen
import com.sumanonline.sumanmovies.ui.screens.profile.ProfileViewModel
import com.sumanonline.sumanmovies.ui.screens.seasons.SeasonsEpisodesScreen
import com.sumanonline.sumanmovies.ui.screens.seasons.SeasonsEpisodesViewModel
import com.sumanonline.sumanmovies.ui.screens.settings.SettingsScreen
import com.sumanonline.sumanmovies.ui.screens.settings.SettingsViewModel
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.sp
import com.sumanonline.sumanmovies.ui.theme.contrastInk

private val rootTabRoutes = bottomTabs.map { it.route }

private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabDirection(rtl: Boolean): Int? {
    val from = rootTabRoutes.indexOf(initialState.destination.route)
    val to = rootTabRoutes.indexOf(targetState.destination.route)
    if (from < 0 || to < 0) return null
    return if (rtl) from.compareTo(to) else to.compareTo(from)
}

private fun tabEnter(direction: Int, scale: Float): EnterTransition {
    if (scale <= 0f || direction == 0) return EnterTransition.None
    return slideInHorizontally(tween((220 * scale).toInt(), easing = LinearOutSlowInEasing)) {
        direction * it / 10
    } + fadeIn(tween((180 * scale).toInt(), easing = LinearOutSlowInEasing))
}

private fun tabExit(direction: Int, scale: Float): ExitTransition {
    if (scale <= 0f || direction == 0) return ExitTransition.None
    val duration = (160 * scale).toInt()
    return slideOutHorizontally(tween(duration, easing = LinearOutSlowInEasing)) {
        -direction * it / 16
    } + fadeOut(tween(duration))
}

@Composable
fun AppNavigation(
    navController: NavHostController,
    repository: MediaRepository,
    homeViewModel: HomeViewModel,
    catalogViewModel: CatalogViewModel,
    activityViewModel: ActivityViewModel,
    libraryViewModel: LibraryViewModel,
    profileViewModel: ProfileViewModel,
    settingsViewModel: SettingsViewModel,
    customizationViewModel: CustomizationViewModel,
    externalAudioRequest: Pair<String, String>? = null,
    onExternalAudioHandled: () -> Unit = {}
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val context = LocalContext.current
    var pendingOpenExplicitFilter by remember { androidx.compose.runtime.mutableStateOf(false) }

    val libraryState by libraryViewModel.uiState.collectAsState()
    val customState by customizationViewModel.uiState.collectAsState()
    val downloadsBadgeCount = libraryState.downloads.count { it.status == "DOWNLOADING" || it.status == "COMPLETED" || it.status == "PAUSED" }

    val showBottomBar = currentRoute in rootTabRoutes
    val music = rememberMusicSession(currentRoute == Screen.MusicPlayer.route || externalAudioRequest != null)
    LaunchedEffect(externalAudioRequest) {
        externalAudioRequest?.let { (uriStr, title) ->
            onExternalAudioHandled()
            music.select(MusicRequest(path = uriStr, title = title, poster = null))
            if (navController.currentDestination?.route != Screen.MusicPlayer.route) {
                navController.navigate(Screen.MusicPlayer.route) { launchSingleTop = true }
            }
        }
    }
    val trackerViewModel = remember {
        com.sumanonline.sumanmovies.ui.screens.tracker.TrackerViewModel(
            com.sumanonline.sumanmovies.SumanMoviesApp.get().trackerRepository
        )
    }

    fun navigateTab(route: String) {
        if (navController.currentDestination?.route == Screen.MusicPlayer.route) {
            navController.popBackStack()
        }
        if (navController.currentDestination?.route == route) return
        navController.navigate(route) {
            popUpTo(Screen.Home.route) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun launchPlayer(
        context: Context,
        item: MediaItem,
        stream: StreamSource? = null,
        server: StreamingServer? = null,
        allStreams: List<StreamSource> = emptyList(),
        subtitles: List<com.sumanonline.sumanmovies.data.models.SubtitleTrack> = emptyList(),
        season: Int? = null,
        episode: Int? = null,
        playFromStart: Boolean = false
    ) {
        val sMatch = Regex("""S(\d+)E(\d+)""", RegexOption.IGNORE_CASE).find(item.title)
        val sWordMatch = Regex("""(?:Season|S)\s*(\d+)""", RegexOption.IGNORE_CASE).find(item.title)
        val eWordMatch = Regex("""(?:Episode|Ep|E)\s*(\d+)""", RegexOption.IGNORE_CASE).find(item.title)
        val isLiveTv = item.mediaType == MediaType.TV_CHANNEL
        val isSeries = item.mediaType != MediaType.MOVIE && !isLiveTv
        val resolvedSeason = if (isLiveTv) 0 else (season ?: sMatch?.groupValues?.get(1)?.toIntOrNull() ?: sWordMatch?.groupValues?.get(1)?.toIntOrNull() ?: if (isSeries) 1 else 0)
        val resolvedEpisode = if (isLiveTv) 0 else (episode ?: sMatch?.groupValues?.get(2)?.toIntOrNull() ?: eWordMatch?.groupValues?.get(1)?.toIntOrNull() ?: if (isSeries) 1 else 0)

        val cleanBase = item.title
            .replace(Regex("""\s*\[[^]]*]"""), "")
            .replace(Regex("""(?i)\s*-\s*s\d+e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*s\d+e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*-\s*season\s*\d+.*$"""), "")
            .replace(Regex("""(?i)\s*\((?:season|s)\s*\d+.*?\)$"""), "")
            .replace(Regex("""(?i)\s*season\s*\d+.*$"""), "")
            .replace(Regex("""(?i)\s*s\d+$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifBlank { item.title }
        val cleanMovieTitle = item.title
            .replace(Regex("""\s*\[[^]]*]"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifBlank { item.title }
        val resolvedTitle = when {
            isLiveTv -> item.title
            isSeries -> "$cleanBase - S${resolvedSeason}E${resolvedEpisode}"
            else -> cleanMovieTitle
        }

        val intent = Intent(context, PlayerActivity::class.java).apply {
            putExtra("EXTRA_MEDIA_ID", item.id)
            putExtra("EXTRA_TITLE", resolvedTitle)
            putExtra("EXTRA_MEDIA_TYPE", item.mediaType.name)
            putExtra("EXTRA_POSTER_URL", item.posterUrl)
            if (!item.backdropUrl.isNullOrBlank()) {
                putExtra("EXTRA_BACKDROP_URL", item.backdropUrl)
            }
            if (!item.year.isNullOrBlank()) {
                putExtra("EXTRA_RELEASE_YEAR", item.year)
            }
            if (item.tmdbId != null && item.tmdbId > 0) {
                putExtra("EXTRA_TMDB_ID", item.tmdbId)
            }
            putExtra("EXTRA_SEASON", resolvedSeason)
            putExtra("EXTRA_PLAY_FROM_START", playFromStart)
            putExtra("EXTRA_EPISODE", resolvedEpisode)
            if (isLiveTv) {
                putExtra("EXTRA_SERVER_NAME", "LIVE_TV")
                putExtra("EXTRA_SERVER_DISPLAY_NAME", "Live TV")
            } else if (server != null) {
                putExtra("EXTRA_SERVER_NAME", server.name)
                putExtra("EXTRA_SERVER_DISPLAY_NAME", server.displayName)
            }
            if (stream != null) {
                putExtra("EXTRA_STREAM_URL", stream.url)
                putExtra("EXTRA_STREAM_FORMAT", stream.format)
                putExtra("EXTRA_STREAM_QUALITY", stream.quality)
                putExtra("EXTRA_STREAM_PROVIDER", stream.provider)
                putExtra("EXTRA_STREAM_DIRECT", stream.directFile)
                putExtra("EXTRA_STREAM_IS_LOCKER", stream.isLockerUrl)
                if (stream.headers.isNotEmpty()) {
                    putExtra("EXTRA_STREAM_HEADERS", HashMap(stream.headers))
                }
            }
            if (allStreams.isNotEmpty()) {
                val json = com.google.gson.Gson().toJson(allStreams)
                putExtra("EXTRA_ALL_STREAMS_JSON", json)
            }
            if (subtitles.isNotEmpty()) {
                val json = com.google.gson.Gson().toJson(subtitles)
                putExtra("EXTRA_ALL_SUBTITLES_JSON", json)
            }
        }
        context.startActivity(intent)
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                Column {
                    MusicMiniPlayer(music) {
                        navController.navigate(Screen.MusicPlayer.route) { launchSingleTop = true }
                    }
                    BottomNavBar(
                        currentRoute = currentRoute,
                        onNavigate = ::navigateTab,
                        downloadsCount = downloadsBadgeCount
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            val auroraEnabled = com.sumanonline.sumanmovies.ui.theme.LocalAuroraBackground.current
            val animScale = com.sumanonline.sumanmovies.ui.theme.LocalAnimationSpeedScale.current

            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                enterTransition = {
                    val direction = tabDirection(rtl)
                    if (direction != null) {
                        tabEnter(direction, animScale)
                    } else {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween((320 * animScale).toInt().coerceAtLeast(0), easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween((300 * animScale).toInt().coerceAtLeast(0)))
                    }
                },
                exitTransition = {
                    val direction = tabDirection(rtl)
                    if (direction != null) {
                        tabExit(direction, animScale)
                    } else {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween((320 * animScale).toInt().coerceAtLeast(0), easing = FastOutSlowInEasing),
                            targetOffset = { it / 4 }
                        ) + fadeOut(animationSpec = tween((260 * animScale).toInt().coerceAtLeast(0)))
                    }
                },
                popEnterTransition = {
                    val direction = tabDirection(rtl)
                    if (direction != null) {
                        tabEnter(direction, animScale)
                    } else {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween((320 * animScale).toInt().coerceAtLeast(0), easing = FastOutSlowInEasing),
                            initialOffset = { it / 4 }
                        ) + fadeIn(animationSpec = tween((300 * animScale).toInt().coerceAtLeast(0)))
                    }
                },
                popExitTransition = {
                    val direction = tabDirection(rtl)
                    if (direction != null) {
                        tabExit(direction, animScale)
                    } else {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween((320 * animScale).toInt().coerceAtLeast(0), easing = FastOutSlowInEasing)
                        ) + fadeOut(animationSpec = tween((260 * animScale).toInt().coerceAtLeast(0)))
                    }
                }
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(
                        viewModel = homeViewModel,
                        homeTabsStyle = customState.homeTabsStyle,
                        onMediaClick = { item ->
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
                        },
                        onPlayClick = { item -> launchPlayer(context, item) },
                        onPlayContinueWatching = { entity ->
                            val savedStreamingServer = entity.providerName?.let { name ->
                                StreamingServer.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
                            }
                            if (entity.mediaId.startsWith("reanime:", ignoreCase = true) && savedStreamingServer == null) {
                                navController.navigate(Screen.ReAnimeDetails.createRoute(entity.mediaId))
                            } else {
                                val resolvedServer = savedStreamingServer ?: repository.getSelectedServer(entity.mediaId)
                                if (savedStreamingServer != null) {
                                    repository.setSelectedServer(entity.mediaId, savedStreamingServer)
                                }
                                val cleanBase = entity.title
                                    .replace(Regex("""(?i)\s*-\s*s\d+e\d+.*$"""), "")
                                    .replace(Regex("""(?i)\s*s\d+e\d+.*$"""), "")
                                    .replace(Regex("""(?i)\s*-\s*season\s*\d+.*$"""), "")
                                    .trim()
                                    .ifBlank { entity.title }
                                val isSeries = entity.mediaType.equals("SERIES", ignoreCase = true) ||
                                        entity.mediaType.equals("ANIME", ignoreCase = true) ||
                                        entity.mediaType.equals("DRAMA", ignoreCase = true)
                                val formattedTitle = if (isSeries) "$cleanBase - S${entity.seasonNumber}E${entity.episodeNumber}" else entity.title
                                val cachedItem = repository.getCachedItem(entity.mediaId)
                                val media = MediaItem(
                                    id = entity.mediaId,
                                    title = formattedTitle,
                                    posterUrl = entity.posterUrl,
                                    year = cachedItem?.year,
                                    tmdbId = cachedItem?.tmdbId ?: entity.mediaId.toIntOrNull(),
                                    mediaType = try {
                                        MediaType.valueOf(entity.mediaType)
                                    } catch (_: Exception) {
                                        MediaType.MOVIE
                                    }
                                )
                                launchPlayer(
                                    context = context,
                                    item = media,
                                    server = resolvedServer,
                                    season = entity.seasonNumber,
                                    episode = entity.episodeNumber
                                )
                            }
                        },
                        onSearchClick = { navController.navigate(Screen.Catalog.route) },
                        onSeeAllCategory = { catKey, title ->
                            navController.navigate(Screen.CategoryMedia.createRoute(catKey, title))
                        },
                        onNavigateHistory = {
                            navController.navigate(Screen.Activity.route)
                        },
                        onNavigateToDownloads = {
                            libraryViewModel.selectTab(LibraryTab.DOWNLOADS)
                            navController.navigate(Screen.Library.route) {
                                popUpTo(Screen.Home.route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(Screen.Catalog.route) {
                    CatalogScreen(
                        viewModel = catalogViewModel,
                        onMediaClick = { item ->
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
                        },
                        onBack = { navController.popBackStack() },
                        onGenreClick = { genre ->
                            val key = "genre_${genre.lowercase().replace(" ", "_")}"
                            navController.navigate(Screen.CategoryMedia.createRoute(key, genre))
                        }
                    )
                }

                composable(Screen.Activity.route) {
                    ActivityScreen(
                        viewModel = activityViewModel,
                        onResumeMedia = { item, season, episode ->
                            launchPlayer(context, item, season = season, episode = episode)
                        },
                        onPlayFromStart = { item, season, episode ->
                            launchPlayer(context, item, season = season, episode = episode, playFromStart = true)
                        },
                        onNavigateDetails = { item ->
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
                        },
                        onOpenTracker = {
                            navController.navigate(Screen.Tracker.route) { launchSingleTop = true }
                        }
                    )
                }

                composable(Screen.Library.route) {
                    LibraryScreen(
                        viewModel = libraryViewModel,
                        onSettings = { navController.navigate(Screen.Settings.route) },
                        onMediaClick = { item ->
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
                        },
                        onMangaClick = { manga ->
                            val route = when (manga.provider) {
                                "mangadex" -> Screen.MangaDexDetails.createRoute(manga.seriesSlugPath)
                                "comicland" -> Screen.ComicLandDetails.createRoute(manga.seriesSlugPath)
                                else -> Screen.BaeToonDetails.createRoute(manga.seriesSlugPath)
                            }
                            navController.navigate(route) {
                                launchSingleTop = true
                            }
                        },
                        onPlayDownload = { item, stream, savedSeason, savedEpisode ->
                            val fmtUpper = stream.format.trim().uppercase()
                            val urlLower = stream.url.lowercase()
                            val isAudio = fmtUpper in setOf("MP3", "M4A", "FLAC", "WAV", "OGG", "OPUS", "AAC") ||
                                listOf(".mp3", ".m4a", ".flac", ".wav", ".ogg", ".opus", ".aac").any { urlLower.endsWith(it) }
                            if (isAudio) {
                                music.select(MusicRequest(stream.url, item.title, item.posterUrl))
                                navController.navigate(Screen.MusicPlayer.route) { launchSingleTop = true }
                            } else {
                                val episodic = item.mediaType != MediaType.MOVIE && item.mediaType != MediaType.TV_CHANNEL
                                launchPlayer(context, item, stream, season = savedSeason.takeIf { episodic },
                                    episode = savedEpisode.takeIf { episodic && it > 0 })
                            }
                        }
                    )
                }

                composable(Screen.Profile.route) {
                    ProfileScreen(
                        viewModel = profileViewModel,
                        onNavigateCustomization = { navController.navigate(Screen.Customization.route) },
                        onNavigateSettings = { navController.navigate(Screen.Settings.route) },
                        onNavigateBookmarks = {
                            libraryViewModel.selectTab(LibraryTab.FAVORITES)
                            navController.navigate(Screen.Library.route) {
                                popUpTo(Screen.Home.route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onNavigateHistory = {
                            navController.navigate(Screen.Activity.route)
                        },
                        onNavigateDownloads = {
                            libraryViewModel.selectTab(LibraryTab.DOWNLOADS)
                            navController.navigate(Screen.Library.route) {
                                popUpTo(Screen.Home.route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onNavigateAbout = {
                            navController.navigate(Screen.About.route)
                        },
                        onNavigateUserGuide = {
                            navController.navigate(Screen.UserGuide.route)
                        },
                        onNavigateLinkedDevices = {
                            navController.navigate(Screen.LinkedDevices.route)
                        },
                        onNavigateMediaDownloader = {
                            navController.navigate(Screen.MediaDownloader.route)
                        },
                        onNavigateTracker = {
                            navController.navigate(Screen.Tracker.route) { launchSingleTop = true }
                        },
                        onNavigateTrackerSettings = {
                            navController.navigate(Screen.TrackerSettings.route) { launchSingleTop = true }
                        }
                    )
                }

                composable(Screen.Tracker.route) {
                    com.sumanonline.sumanmovies.ui.screens.tracker.TrackerScreen(
                        viewModel = trackerViewModel,
                        onOpenSearch = { cat ->
                            navController.navigate(Screen.TrackerSearch.createRoute(cat.key))
                        },
                        onOpenDetails = { trackerId ->
                            navController.navigate(Screen.TrackerDetails.createRoute(trackerId))
                        },
                        onOpenStatistics = {
                            navController.navigate(Screen.TrackerStatistics.route)
                        },
                        onOpenSettings = {
                            navController.navigate(Screen.TrackerSettings.route)
                        }
                    )
                }

                composable(
                    route = Screen.TrackerSearch.route,
                    arguments = listOf(
                        navArgument("category") {
                            type = NavType.StringType
                            defaultValue = "MOVIE"
                        }
                    )
                ) { backStackEntry ->
                    val catKey = backStackEntry.arguments?.getString("category")
                    val initialCat = com.sumanonline.sumanmovies.data.tracker.TrackerCategory.fromKey(catKey)
                    com.sumanonline.sumanmovies.ui.screens.tracker.TrackerSearchScreen(
                        viewModel = trackerViewModel,
                        initialCategory = initialCat,
                        onBack = { navController.popBackStack() },
                        onOpenDetails = { trackerId ->
                            navController.navigate(Screen.TrackerDetails.createRoute(trackerId))
                        }
                    )
                }

                composable(
                    route = Screen.TrackerDetails.route,
                    arguments = listOf(navArgument("trackerId") { type = NavType.StringType })
                ) { backStackEntry ->
                    val rawId = backStackEntry.arguments?.getString("trackerId").orEmpty()
                    val trackerId = try {
                        java.net.URLDecoder.decode(rawId, "UTF-8")
                    } catch (_: Exception) {
                        rawId
                    }
                    com.sumanonline.sumanmovies.ui.screens.tracker.TrackerDetailsScreen(
                        viewModel = trackerViewModel,
                        trackerId = trackerId,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.TrackerStatistics.route) {
                    com.sumanonline.sumanmovies.ui.screens.tracker.TrackerStatisticsScreen(
                        viewModel = trackerViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.TrackerSettings.route) {
                    com.sumanonline.sumanmovies.ui.screens.tracker.TrackerSettingsScreen(
                        viewModel = trackerViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.MediaDownloader.route) {
                    com.sumanonline.sumanmovies.ui.screens.downloader.MediaDownloaderScreen(
                        onBack = { navController.popBackStack() },
                        onSelectPlatform = { platformId ->
                            when (platformId) {
                                "ai_video_generator" -> navController.navigate(Screen.AIVideoGenerator.route)
                                "spotify" -> navController.navigate(Screen.MusicDownloader.createRoute())
                                "whatsapp_status" -> navController.navigate(Screen.WhatsAppStatusDownloader.route)
                                "linkedin" -> navController.navigate(Screen.LinkedInDownloader.createRoute())
                                else -> navController.navigate(
                                    Screen.YouTubeDownloader.createRoute(
                                        isShorts = platformId == "youtube_shorts",
                                        platformId = platformId
                                    )
                                )
                            }
                        }
                    )
                }

                composable(Screen.AIVideoGenerator.route) { backStackEntry ->
                    val aiVm = androidx.lifecycle.viewmodel.compose.viewModel<com.sumanonline.sumanmovies.ui.screens.downloader.AiVideoGeneratorViewModel>(
                        viewModelStoreOwner = backStackEntry
                    )
                    com.sumanonline.sumanmovies.ui.screens.downloader.AiVideoGeneratorScreen(
                        viewModel = aiVm,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.WhatsAppStatusDownloader.route) {
                    com.sumanonline.sumanmovies.ui.screens.downloader.WhatsAppStatusScreen(
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.LinkedInDownloader.route,
                    arguments = listOf(
                        androidx.navigation.navArgument("url") {
                            type = androidx.navigation.NavType.StringType
                            defaultValue = ""
                            nullable = true
                        }
                    )
                ) { backStackEntry ->
                    val rawUrl = backStackEntry.arguments?.getString("url").orEmpty()
                    val decUrl = try {
                        if (rawUrl.isNotBlank()) java.net.URLDecoder.decode(rawUrl, "UTF-8") else ""
                    } catch (_: Exception) {
                        rawUrl
                    }
                    com.sumanonline.sumanmovies.ui.screens.downloader.LinkedInDownloaderScreen(
                        initialUrl = decUrl,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.MusicPlayer.route,
                ) {
                    com.sumanonline.sumanmovies.ui.screens.downloader.MusicPlayerScreen(
                        music = music,
                        onBack = { navController.popBackStack() },
                        onNavigateTab = ::navigateTab
                    )
                }

                composable(
                    route = Screen.MusicDownloader.route,
                    arguments = listOf(
                        androidx.navigation.navArgument("query") {
                            type = androidx.navigation.NavType.StringType
                            defaultValue = ""
                            nullable = true
                        }
                    )
                ) { backStackEntry ->
                    val rawQ = backStackEntry.arguments?.getString("query").orEmpty()
                    val decodedQ = try {
                        if (rawQ.isNotBlank()) java.net.URLDecoder.decode(rawQ, "UTF-8") else ""
                    } catch (_: Exception) {
                        rawQ
                    }
                    com.sumanonline.sumanmovies.ui.screens.downloader.MusicDownloaderScreen(
                        initialQueryOrUrl = decodedQ,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(
                    route = Screen.YouTubeDownloader.route,
                    arguments = listOf(
                        androidx.navigation.navArgument("url") {
                            type = androidx.navigation.NavType.StringType
                            defaultValue = ""
                            nullable = true
                        },
                        androidx.navigation.navArgument("platform") {
                            type = androidx.navigation.NavType.StringType
                            defaultValue = "youtube"
                            nullable = true
                        }
                    )
                ) { backStackEntry ->
                    val isShorts = backStackEntry.arguments?.getString("shorts")?.toBooleanStrictOrNull() ?: false
                    val platform = backStackEntry.arguments?.getString("platform")?.takeIf { it.isNotBlank() }
                        ?: if (isShorts) "youtube_shorts" else "youtube"
                    val rawUrl = backStackEntry.arguments?.getString("url").orEmpty()
                    val decodedUrl = try {
                        if (rawUrl.isNotBlank()) java.net.URLDecoder.decode(rawUrl, "UTF-8") else ""
                    } catch (_: Exception) {
                        rawUrl
                    }
                    com.sumanonline.sumanmovies.ui.screens.downloader.YouTubeDownloaderScreen(
                        isShortsMode = isShorts,
                        platformId = platform,
                        initialUrl = decodedUrl,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.LinkedDevices.route) {
                    LinkedDevicesScreen(
                        viewModel = profileViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.Customization.route) {
                    CustomizationScreen(
                        viewModel = customizationViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.Settings.route) {
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        onBack = { navController.popBackStack() },
                        onNavigateAbout = {
                            navController.navigate(Screen.About.route)
                        },
                        onOpenExplicitProviders = {
                            pendingOpenExplicitFilter = true
                            navController.navigate(Screen.StreamingProviders.route) {
                                popUpTo(Screen.Home.route) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(Screen.About.route) {
                    val settingsState by settingsViewModel.uiState.collectAsState()
                    val aboutAccent = com.sumanonline.sumanmovies.ui.theme.LocalAppAccent.current.adaptive
                    AboutProjectScreen(
                        onBack = { navController.popBackStack() },
                        isCheckingForUpdates = settingsState.isCheckingForUpdates,
                        onCheckForUpdates = {
                            if (!settingsState.isCheckingForUpdates) {
                                settingsViewModel.checkForUpdates(com.sumanonline.sumanmovies.BuildConfig.VERSION_NAME)
                            }
                        }
                    )
                    if (settingsState.showUpdateDialog && settingsState.updateInfo != null) {
                        com.sumanonline.sumanmovies.ui.components.UpdateAvailableDialog(
                            info = settingsState.updateInfo!!,
                            accent = aboutAccent,
                            onDismiss = { settingsViewModel.dismissUpdateDialog() },
                            onDownloadNow = { settingsViewModel.startUpdateDownload(context) },
                            downloadProgress = settingsState.updateDownloadProgress,
                            onPauseResume = { settingsViewModel.togglePauseResumeUpdateDownload() },
                            onInstallNow = { settingsViewModel.installDownloadedUpdate(context) }
                        )
                    }
                    if (settingsState.showUpToDateDialog) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { settingsViewModel.dismissUpdateDialog() },
                            containerColor = com.sumanonline.sumanmovies.ui.theme.SurfaceDark,
                            title = {
                                androidx.compose.material3.Text(
                                    text = "You're up to date",
                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                    fontSize = 17.sp,
                                    color = com.sumanonline.sumanmovies.ui.theme.TextPrimary
                                )
                            },
                            text = {
                                androidx.compose.material3.Text(
                                    text = "SumanMovies v${com.sumanonline.sumanmovies.BuildConfig.VERSION_NAME} is the latest version available on GitHub.",
                                    color = com.sumanonline.sumanmovies.ui.theme.TextSecondary,
                                    fontSize = 13.5.sp
                                )
                            },
                            confirmButton = {
                                androidx.compose.material3.Button(
                                    onClick = { settingsViewModel.dismissUpdateDialog() },
                                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                        containerColor = aboutAccent,
                                        contentColor = aboutAccent.contrastInk
                                    )
                                ) {
                                    androidx.compose.material3.Text("OK", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                                }
                            }
                        )
                    }
                }

                composable(Screen.UserGuide.route) {
                    com.sumanonline.sumanmovies.ui.screens.about.UserGuideScreen(
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.Play4U.route) {
                    val play4UViewModel = remember(repository) { Play4UViewModel(repository) }
                    Play4UScreen(
                        viewModel = play4UViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.PLAY4U)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.PLAY4U
                            )
                        }
                    )
                }

                composable(Screen.MovieBox.route) {
                    val movieBoxViewModel = remember(repository) { MovieBoxViewModel(repository) }
                    MovieBoxScreen(
                        viewModel = movieBoxViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.MOVIEBOX)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.MOVIEBOX
                            )
                        }
                    )
                }

                composable(Screen.LiveTv.route) {
                    val liveTvViewModel = remember(repository) { LiveTvViewModel(repository) }
                    LiveTvScreen(
                        viewModel = liveTvViewModel,
                        onBack = { navController.popBackStack() },
                        onChannelClick = { channel ->
                            launchPlayer(
                                context = context,
                                item = channel.toMediaItem(),
                                stream = channel.toStreamSource(),
                                allStreams = listOf(channel.toStreamSource()),
                                subtitles = emptyList()
                            )
                        }
                    )
                }

                composable(Screen.KMDL.route) {
                    val kmdlViewModel = remember(repository) { KMDLViewModel(repository) }
                    KMDLScreen(
                        viewModel = kmdlViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.KMDL)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.KMDL
                            )
                        }
                    )
                }
                composable(Screen.GoojaM.route) { entry ->
                    val goojamVm = androidx.lifecycle.viewmodel.compose.viewModel<GoojaMViewModel>(
                        viewModelStoreOwner = entry
                    )
                    GoojaMScreen(
                        viewModel = goojamVm,
                        onBack = { navController.popBackStack() },
                        onPlayMovie = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.GOOJAM)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.GOOJAM
                            )
                        },
                        onPlayEpisode = { item, season, episode ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.GOOJAM)
                            launchPlayer(
                                context = context,
                                item = item,
                                season = season,
                                episode = episode,
                                server = StreamingServer.GOOJAM
                            )
                        }
                    )
                }
                composable(Screen.Xanime.route) { entry ->
                    val xanimeVm = androidx.lifecycle.viewmodel.compose.viewModel<XanimeViewModel>(
                        viewModelStoreOwner = entry,
                        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                return XanimeViewModel(
                                    com.sumanonline.sumanmovies.SumanMoviesApp.get().preferencesManager
                                ) as T
                            }
                        }
                    )
                    XanimeScreen(
                        viewModel = xanimeVm,
                        onBack = { navController.popBackStack() },
                        onPlayMedia = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.XANIME)
                            launchPlayer(
                                context,
                                item,
                                season = 1,
                                episode = 1,
                                server = StreamingServer.XANIME
                            )
                        }
                    )
                }
                composable(Screen.AnimeXin.route) { entry ->
                    val catalog = androidx.lifecycle.viewmodel.compose.viewModel<AnimeXinViewModel>(
                        viewModelStoreOwner = entry
                    ) { AnimeXinViewModel(repository) }
                    AnimeXinScreen(
                        viewModel = catalog,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            navController.navigate(Screen.AnimeXinDetails.createRoute(item.id)) {
                                launchSingleTop = true
                            }
                        },
                        onResumeItem = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.ANIMEXIN)
                            launchPlayer(context, item, server = StreamingServer.ANIMEXIN)
                        }
                    )
                }
                composable(
                    route = Screen.AnimeXinDetails.route,
                    arguments = listOf(navArgument("mediaId") { type = NavType.StringType })
                ) { entry ->
                    AnimeXinDetailsScreen(
                        mediaId = entry.arguments?.getString("mediaId").orEmpty(),
                        repository = repository,
                        onBack = { navController.popBackStack() },
                        onPlay = { item, episode ->
                            repository.setSelectedServer(item.id, StreamingServer.ANIMEXIN)
                            launchPlayer(context, item, server = StreamingServer.ANIMEXIN, episode = episode)
                        }
                    )
                }
                composable(Screen.ReAnime.route) { backStackEntry ->
                    val reAnimeViewModel: ReAnimeViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        viewModelStoreOwner = backStackEntry,
                        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                return ReAnimeViewModel(repository) as T
                            }
                        }
                    )
                    ReAnimeScreen(
                        viewModel = reAnimeViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.REANIME)
                            navController.navigate(Screen.ReAnimeDetails.createRoute(item.id))
                        }
                    )
                }

                composable(Screen.HDHub4u.route) {
                    val hdHub4uViewModel = remember(repository) { HDHub4uViewModel(repository) }
                    HDHub4uScreen(
                        viewModel = hdHub4uViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.HDHUB4U)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.HDHUB4U
                            )
                        }
                    )
                }

                composable(Screen.FourKHdHub.route) {
                    val fourKHdHubViewModel = remember(repository) { FourKHdHubViewModel(repository) }
                    FourKHdHubScreen(
                        viewModel = fourKHdHubViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.FOURKHDHUB)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.FOURKHDHUB
                            )
                        }
                    )
                }

                composable(Screen.Dramachi.route) {
                    val dramachiViewModel = remember(repository) { DramachiViewModel(repository) }
                    DramachiScreen(
                        viewModel = dramachiViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.DRAMACHI)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.DRAMACHI
                            )
                        }
                    )
                }

                composable(Screen.HiStream.route) { backStackEntry ->
                    val hiStreamViewModel: HiStreamViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        viewModelStoreOwner = backStackEntry,
                        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                return HiStreamViewModel(repository) as T
                            }
                        }
                    )
                    HiStreamScreen(
                        viewModel = hiStreamViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.HISTREAM)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.HISTREAM
                            )
                        }
                    )
                }

                composable(Screen.XPrimeHub.route) { backStackEntry ->
                    val xPrimeHubViewModel: XPrimeHubViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        viewModelStoreOwner = backStackEntry,
                        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                return XPrimeHubViewModel(repository) as T
                            }
                        }
                    )
                    XPrimeHubScreen(
                        viewModel = xPrimeHubViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.XPRIMEHUB)
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
                        }
                    )
                }

                composable(Screen.JapanJav.route) { backStackEntry ->
                    val japanJavViewModel: JapanJavViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        viewModelStoreOwner = backStackEntry,
                        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                return JapanJavViewModel(repository) as T
                            }
                        }
                    )
                    JapanJavScreen(
                        viewModel = japanJavViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.JAPANJAV)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.JAPANJAV
                            )
                        }
                    )
                }

                composable(Screen.HentaiMama.route) { backStackEntry ->
                    val hmVm = androidx.lifecycle.viewmodel.compose.viewModel<HentaiMamaViewModel>(
                        viewModelStoreOwner = backStackEntry
                    )
                    HentaiMamaScreen(
                        viewModel = hmVm,
                        onBack = { navController.popBackStack() },
                        onSeriesClick = { item ->
                            repository.cacheItem(item)
                            navController.navigate(Screen.HentaiMamaDetails.createRoute(item.id)) {
                                launchSingleTop = true
                            }
                        },
                        onPlayEpisode = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.HENTAIMAMA)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.HENTAIMAMA
                            )
                        }
                    )
                }

                composable(Screen.HentaiMamaDetails.route) { backStackEntry ->
                    val rawId = backStackEntry.arguments?.getString("mediaId").orEmpty()
                    val mediaId = try {
                        java.net.URLDecoder.decode(rawId, "UTF-8")
                    } catch (_: Exception) {
                        rawId
                    }
                    val hmVm = androidx.lifecycle.viewmodel.compose.viewModel<HentaiMamaViewModel>(
                        viewModelStoreOwner = backStackEntry
                    )
                    HentaiMamaDetailsScreen(
                        seriesIdOrUrl = mediaId,
                        viewModel = hmVm,
                        onBack = { navController.popBackStack() },
                        onPlayEpisode = { item, epNum ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.HENTAIMAMA)
                            launchPlayer(
                                context = context,
                                item = item,
                                season = 1,
                                episode = epNum,
                                server = StreamingServer.HENTAIMAMA
                            )
                        }
                    )
                }

                composable(Screen.ComicLand.route) { backStackEntry ->
                    val clVm = androidx.lifecycle.viewmodel.compose.viewModel<ComicLandViewModel>(
                        viewModelStoreOwner = backStackEntry
                    )
                    BaeToonScreen(
                        viewModel = clVm,
                        onBack = { navController.popBackStack() },
                        onSeriesClick = { slugPath ->
                            navController.navigate(Screen.ComicLandDetails.createRoute(slugPath)) {
                                launchSingleTop = true
                            }
                        },
                        onResumeChapter = { entry ->
                            navController.navigate(
                                Screen.ComicLandReader.createRoute(
                                    chapterId = entry.lastChapterId,
                                    seriesSlugPath = entry.seriesSlugPath,
                                    seriesTitle = entry.title,
                                    coverUrl = entry.coverUrl,
                                    label = entry.lastChapterLabel
                                )
                            ) {
                                launchSingleTop = true
                            }
                        },
                        providerLabel = "ComicLand",
                        providerSubtitle = "SumanMovies · Manhwa, manga & webtoons"
                    )
                }

                composable(
                    route = Screen.ComicLandDetails.route,
                    arguments = listOf(navArgument("slugPath") { type = NavType.StringType })
                ) { backStackEntry ->
                    val rawSlug = backStackEntry.arguments?.getString("slugPath").orEmpty()
                    val slugPath = try {
                        java.net.URLDecoder.decode(rawSlug, "UTF-8")
                    } catch (_: Exception) {
                        rawSlug
                    }
                    val parentEntry = remember(backStackEntry) {
                        runCatching { navController.getBackStackEntry(Screen.ComicLand.route) }.getOrNull()
                    }
                    val clVm = androidx.lifecycle.viewmodel.compose.viewModel<ComicLandViewModel>(
                        viewModelStoreOwner = parentEntry ?: backStackEntry
                    )
                    BaeToonDetailsScreen(
                        slugPath = slugPath,
                        viewModel = clVm,
                        onBack = { navController.popBackStack() },
                        onOpenChapter = { chapterId, seriesSlug, title, cover, label ->
                            navController.navigate(
                                Screen.ComicLandReader.createRoute(
                                    chapterId = chapterId,
                                    seriesSlugPath = seriesSlug,
                                    seriesTitle = title,
                                    coverUrl = cover,
                                    label = label
                                )
                            )
                        },
                        onGenreClick = { genre ->
                            clVm.selectGenre(genre)
                            navController.popBackStack(Screen.ComicLand.route, inclusive = false)
                        },
                        providerLabel = "ComicLand"
                    )
                }

                composable(
                    route = Screen.ComicLandReader.route,
                    arguments = listOf(
                        navArgument("chapterId") { type = NavType.StringType },
                        navArgument("series") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("title") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("cover") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("label") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    )
                ) { backStackEntry ->
                    val dec: (String?) -> String = { raw ->
                        if (raw.isNullOrBlank()) ""
                        else try {
                            java.net.URLDecoder.decode(raw, "UTF-8")
                        } catch (_: Exception) {
                            raw
                        }
                    }
                    val chapterId = dec(backStackEntry.arguments?.getString("chapterId"))
                    val seriesSlug = dec(backStackEntry.arguments?.getString("series"))
                    val title = dec(backStackEntry.arguments?.getString("title"))
                    val cover = dec(backStackEntry.arguments?.getString("cover")).takeIf { it.isNotBlank() }
                    val label = dec(backStackEntry.arguments?.getString("label"))
                    val parentEntry = remember(backStackEntry) {
                        runCatching { navController.getBackStackEntry(Screen.ComicLand.route) }.getOrNull()
                    }
                    val clVm = androidx.lifecycle.viewmodel.compose.viewModel<ComicLandViewModel>(
                        viewModelStoreOwner = parentEntry ?: backStackEntry
                    )
                    BaeToonReaderScreen(
                        chapterId = chapterId,
                        seriesSlugPath = seriesSlug,
                        seriesTitle = title,
                        coverUrl = cover,
                        chapterLabel = label,
                        viewModel = clVm,
                        onBack = { navController.popBackStack() },
                        onOpenAdjacentChapter = { nextUrlOrId ->
                            navController.navigate(
                                Screen.ComicLandReader.createRoute(
                                    chapterId = nextUrlOrId,
                                    seriesSlugPath = seriesSlug,
                                    seriesTitle = title,
                                    coverUrl = cover,
                                    label = ""
                                )
                            ) {
                                popUpTo(Screen.ComicLandReader.route) { inclusive = true }
                            }
                        },
                        providerLabel = "ComicLand",
                        domainKey = "ComicLand"
                    )
                }

                composable(Screen.MangaDex.route) { backStackEntry ->
                    val mdVm = androidx.lifecycle.viewmodel.compose.viewModel<MangaDexViewModel>(
                        viewModelStoreOwner = backStackEntry
                    )
                    BaeToonScreen(
                        viewModel = mdVm,
                        onBack = { navController.popBackStack() },
                        onSeriesClick = { slugPath ->
                            navController.navigate(Screen.MangaDexDetails.createRoute(slugPath)) {
                                launchSingleTop = true
                            }
                        },
                        onResumeChapter = { entry ->
                            navController.navigate(
                                Screen.MangaDexReader.createRoute(
                                    chapterId = entry.lastChapterId,
                                    seriesSlugPath = entry.seriesSlugPath,
                                    seriesTitle = entry.title,
                                    coverUrl = entry.coverUrl,
                                    label = entry.lastChapterLabel
                                )
                            ) {
                                launchSingleTop = true
                            }
                        },
                        providerLabel = "MangaDex",
                        providerSubtitle = "SumanMovies · Manga, manhwa & comics"
                    )
                }

                composable(
                    route = Screen.MangaDexDetails.route,
                    arguments = listOf(navArgument("slugPath") { type = NavType.StringType })
                ) { backStackEntry ->
                    val rawSlug = backStackEntry.arguments?.getString("slugPath").orEmpty()
                    val slugPath = try {
                        java.net.URLDecoder.decode(rawSlug, "UTF-8")
                    } catch (_: Exception) {
                        rawSlug
                    }
                    val parentEntry = remember(backStackEntry) {
                        runCatching { navController.getBackStackEntry(Screen.MangaDex.route) }.getOrNull()
                    }
                    val mdVm = androidx.lifecycle.viewmodel.compose.viewModel<MangaDexViewModel>(
                        viewModelStoreOwner = parentEntry ?: backStackEntry
                    )
                    BaeToonDetailsScreen(
                        slugPath = slugPath,
                        viewModel = mdVm,
                        onBack = { navController.popBackStack() },
                        onOpenChapter = { chapterId, seriesSlug, title, cover, label ->
                            navController.navigate(
                                Screen.MangaDexReader.createRoute(
                                    chapterId = chapterId,
                                    seriesSlugPath = seriesSlug,
                                    seriesTitle = title,
                                    coverUrl = cover,
                                    label = label
                                )
                            )
                        },
                        onGenreClick = { genre ->
                            mdVm.selectGenre(genre)
                            navController.popBackStack(Screen.MangaDex.route, inclusive = false)
                        },
                        providerLabel = "MangaDex"
                    )
                }

                composable(
                    route = Screen.MangaDexReader.route,
                    arguments = listOf(
                        navArgument("chapterId") { type = NavType.StringType },
                        navArgument("series") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("title") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("cover") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("label") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    )
                ) { backStackEntry ->
                    val dec: (String?) -> String = { raw ->
                        if (raw.isNullOrBlank()) ""
                        else try {
                            java.net.URLDecoder.decode(raw, "UTF-8")
                        } catch (_: Exception) {
                            raw
                        }
                    }
                    val chapterId = dec(backStackEntry.arguments?.getString("chapterId"))
                    val seriesSlug = dec(backStackEntry.arguments?.getString("series"))
                    val title = dec(backStackEntry.arguments?.getString("title"))
                    val cover = dec(backStackEntry.arguments?.getString("cover")).takeIf { it.isNotBlank() }
                    val label = dec(backStackEntry.arguments?.getString("label"))
                    val parentEntry = remember(backStackEntry) {
                        runCatching { navController.getBackStackEntry(Screen.MangaDex.route) }.getOrNull()
                    }
                    val mdVm = androidx.lifecycle.viewmodel.compose.viewModel<MangaDexViewModel>(
                        viewModelStoreOwner = parentEntry ?: backStackEntry
                    )
                    BaeToonReaderScreen(
                        chapterId = chapterId,
                        seriesSlugPath = seriesSlug,
                        seriesTitle = title,
                        coverUrl = cover,
                        chapterLabel = label,
                        viewModel = mdVm,
                        onBack = { navController.popBackStack() },
                        onOpenAdjacentChapter = { nextUrlOrId ->
                            navController.navigate(
                                Screen.MangaDexReader.createRoute(
                                    chapterId = nextUrlOrId,
                                    seriesSlugPath = seriesSlug,
                                    seriesTitle = title,
                                    coverUrl = cover,
                                    label = ""
                                )
                            ) {
                                popUpTo(Screen.MangaDexReader.route) { inclusive = true }
                            }
                        },
                        providerLabel = "MangaDex",
                        domainKey = "MangaDex"
                    )
                }

                composable(Screen.BaeToon.route) { backStackEntry ->
                    val btVm = androidx.lifecycle.viewmodel.compose.viewModel<BaeToonViewModel>(
                        viewModelStoreOwner = backStackEntry
                    )
                    BaeToonScreen(
                        viewModel = btVm,
                        onBack = { navController.popBackStack() },
                        onSeriesClick = { slugPath ->
                            navController.navigate(Screen.BaeToonDetails.createRoute(slugPath)) {
                                launchSingleTop = true
                            }
                        },
                        onResumeChapter = { entry ->
                            navController.navigate(
                                Screen.BaeToonReader.createRoute(
                                    chapterId = entry.lastChapterId,
                                    seriesSlugPath = entry.seriesSlugPath,
                                    seriesTitle = entry.title,
                                    coverUrl = entry.coverUrl,
                                    label = entry.lastChapterLabel
                                )
                            ) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(
                    route = Screen.BaeToonDetails.route,
                    arguments = listOf(navArgument("slugPath") { type = NavType.StringType })
                ) { backStackEntry ->
                    val rawSlug = backStackEntry.arguments?.getString("slugPath").orEmpty()
                    val slugPath = try {
                        java.net.URLDecoder.decode(rawSlug, "UTF-8")
                    } catch (_: Exception) {
                        rawSlug
                    }
                    val parentEntry = remember(backStackEntry) {
                        runCatching { navController.getBackStackEntry(Screen.BaeToon.route) }.getOrNull()
                    }
                    val btVm = androidx.lifecycle.viewmodel.compose.viewModel<BaeToonViewModel>(
                        viewModelStoreOwner = parentEntry ?: backStackEntry
                    )
                    BaeToonDetailsScreen(
                        slugPath = slugPath,
                        viewModel = btVm,
                        onBack = { navController.popBackStack() },
                        onOpenChapter = { chapterId, seriesSlug, title, cover, label ->
                            navController.navigate(
                                Screen.BaeToonReader.createRoute(
                                    chapterId = chapterId,
                                    seriesSlugPath = seriesSlug,
                                    seriesTitle = title,
                                    coverUrl = cover,
                                    label = label
                                )
                            )
                        },
                        onGenreClick = { genre ->
                            btVm.selectGenre(genre)
                            navController.popBackStack(Screen.BaeToon.route, inclusive = false)
                        }
                    )
                }

                composable(
                    route = Screen.BaeToonReader.route,
                    arguments = listOf(
                        navArgument("chapterId") { type = NavType.StringType },
                        navArgument("series") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("title") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("cover") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("label") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    )
                ) { backStackEntry ->
                    val dec: (String?) -> String = { raw ->
                        if (raw.isNullOrBlank()) ""
                        else try {
                            java.net.URLDecoder.decode(raw, "UTF-8")
                        } catch (_: Exception) {
                            raw
                        }
                    }
                    val chapterId = dec(backStackEntry.arguments?.getString("chapterId"))
                    val seriesSlug = dec(backStackEntry.arguments?.getString("series"))
                    val title = dec(backStackEntry.arguments?.getString("title"))
                    val cover = dec(backStackEntry.arguments?.getString("cover")).takeIf { it.isNotBlank() }
                    val label = dec(backStackEntry.arguments?.getString("label"))
                    val parentEntry = remember(backStackEntry) {
                        runCatching { navController.getBackStackEntry(Screen.BaeToon.route) }.getOrNull()
                    }
                    val btVm = androidx.lifecycle.viewmodel.compose.viewModel<BaeToonViewModel>(
                        viewModelStoreOwner = parentEntry ?: backStackEntry
                    )
                    BaeToonReaderScreen(
                        chapterId = chapterId,
                        seriesSlugPath = seriesSlug,
                        seriesTitle = title,
                        coverUrl = cover,
                        chapterLabel = label,
                        viewModel = btVm,
                        onBack = { navController.popBackStack() },
                        onOpenAdjacentChapter = { nextUrlOrId ->
                            navController.navigate(
                                Screen.BaeToonReader.createRoute(
                                    chapterId = nextUrlOrId,
                                    seriesSlugPath = seriesSlug,
                                    seriesTitle = title,
                                    coverUrl = cover,
                                    label = ""
                                )
                            ) {
                                popUpTo(Screen.BaeToonReader.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(Screen.MMSBunny.route) { backStackEntry ->
                    val mbVm = androidx.lifecycle.viewmodel.compose.viewModel<MMSBunnyViewModel>(
                        viewModelStoreOwner = backStackEntry
                    )
                    MMSBunnyScreen(
                        viewModel = mbVm,
                        onBack = { navController.popBackStack() },
                        onVideoClick = { video ->
                            repository.cacheItem(video.toMediaItem())
                            navController.navigate(
                                Screen.MMSBunnyDetails.createRoute(
                                    mediaId = video.id,
                                    thumb = video.thumbnailUrl,
                                    preview = video.previewVideoUrl
                                )
                            ) {
                                launchSingleTop = true
                            }
                        }
                    )
                }

                composable(
                    route = Screen.MMSBunnyDetails.route,
                    arguments = listOf(
                        navArgument("mediaId") { type = NavType.StringType },
                        navArgument("thumb") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                        navArgument("preview") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    )
                ) { backStackEntry ->
                    val decodeArg: (String?) -> String = { raw ->
                        if (raw.isNullOrBlank()) ""
                        else try {
                            java.net.URLDecoder.decode(raw, "UTF-8")
                        } catch (_: Exception) {
                            raw
                        }
                    }
                    val mediaId = decodeArg(backStackEntry.arguments?.getString("mediaId"))
                    val thumb = decodeArg(backStackEntry.arguments?.getString("thumb")).takeIf { it.isNotBlank() }
                    val preview = decodeArg(backStackEntry.arguments?.getString("preview")).takeIf { it.isNotBlank() }
                    val parentEntry = remember(backStackEntry) {
                        runCatching { navController.getBackStackEntry(Screen.MMSBunny.route) }.getOrNull()
                    }
                    val mbVm = androidx.lifecycle.viewmodel.compose.viewModel<MMSBunnyViewModel>(
                        viewModelStoreOwner = parentEntry ?: backStackEntry
                    )
                    MMSBunnyDetailsScreen(
                        videoIdOrUrl = mediaId,
                        initialThumbUrl = thumb,
                        initialPreviewUrl = preview,
                        viewModel = mbVm,
                        onBack = { navController.popBackStack() },
                        onPlayVideo = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.MMSBUNNY)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.MMSBUNNY
                            )
                        },
                        onOpenScope = { scopeType, label, url ->
                            mbVm.openScope(scopeType, label, url)
                            navController.popBackStack(Screen.MMSBunny.route, inclusive = false)
                        },
                        onRelatedClick = { related ->
                            repository.cacheItem(related.toMediaItem())
                            navController.navigate(
                                Screen.MMSBunnyDetails.createRoute(
                                    mediaId = related.id,
                                    thumb = related.thumbnailUrl,
                                    preview = related.previewVideoUrl
                                )
                            )
                        }
                    )
                }

                composable(Screen.Kantotero.route) { backStackEntry ->
                    val kantoteroVm = androidx.lifecycle.viewmodel.compose.viewModel<KantoteroViewModel>(
                        viewModelStoreOwner = backStackEntry
                    )
                    KantoteroScreen(
                        viewModel = kantoteroVm,
                        onBack = { navController.popBackStack() },
                        onPlayVideo = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.KANTOTERO)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.KANTOTERO
                            )
                        }
                    )
                }

                composable(Screen.Xmela.route) { backStackEntry ->
                    val xmelaVm = androidx.lifecycle.viewmodel.compose.viewModel<XmelaViewModel>(
                        viewModelStoreOwner = backStackEntry
                    )
                    XmelaScreen(
                        viewModel = xmelaVm,
                        onBack = { navController.popBackStack() },
                        onPlayVideo = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.XMELA)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.XMELA
                            )
                        }
                    )
                }

                composable(Screen.KissJav.route) { backStackEntry ->
                    val kissJavViewModel: KissJavViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        viewModelStoreOwner = backStackEntry,
                        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                return KissJavViewModel(repository) as T
                            }
                        }
                    )
                    KissJavScreen(
                        viewModel = kissJavViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.KISSJAV)
                            launchPlayer(context, item, server = StreamingServer.KISSJAV)
                        }
                    )
                }
                composable(Screen.MicroTv.route) { backStackEntry ->
                    val microTvViewModel: MicroTvViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        viewModelStoreOwner = backStackEntry
                    )
                    MicroTvScreen(
                        viewModel = microTvViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.MICROTV)
                            launchPlayer(context, item, server = StreamingServer.MICROTV)
                        }
                    )
                }
                composable(Screen.GoodShort.route) { backStackEntry ->
                    val gsVm: GoodShortViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        viewModelStoreOwner = backStackEntry
                    )
                    GoodShortScreen(
                        viewModel = gsVm,
                        onBack = { navController.popBackStack() },
                        onPlayDrama = { item, ep ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.GOODSHORT)
                            launchPlayer(context, item, season = 1, episode = ep, server = StreamingServer.GOODSHORT)
                        }
                    )
                }
                composable(Screen.YoTurkish.route) { backStackEntry ->
                    val yoTurkishViewModel: YoTurkishViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        viewModelStoreOwner = backStackEntry
                    )
                    val actorSlug = backStackEntry.savedStateHandle.get<String>("selected_actor_slug")
                    val actorName = backStackEntry.savedStateHandle.get<String>("selected_actor_name")
                    LaunchedEffect(actorSlug, actorName) {
                        if (!actorSlug.isNullOrBlank() && !actorName.isNullOrBlank()) {
                            yoTurkishViewModel.openActor(
                                com.sumanonline.sumanmovies.data.remote.yoturkish.YoTurkishActor(
                                    name = actorName,
                                    slug = actorSlug
                                )
                            )
                            backStackEntry.savedStateHandle.remove<String>("selected_actor_slug")
                            backStackEntry.savedStateHandle.remove<String>("selected_actor_name")
                        }
                    }
                    YoTurkishScreen(
                        viewModel = yoTurkishViewModel,
                        onBack = { navController.popBackStack() },
                        onOpenDetails = { item ->
                            navController.navigate(Screen.YoTurkishDetails.createRoute(item.slug))
                        },
                        onPlayEpisode = { item, season, ep ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.YOTURKISH)
                            launchPlayer(context, item, season = season, episode = ep, server = StreamingServer.YOTURKISH)
                        }
                    )
                }
                composable(
                    route = Screen.YoTurkishDetails.route,
                    arguments = listOf(navArgument("slug") { type = NavType.StringType })
                ) { backStackEntry ->
                    val slug = java.net.URLDecoder.decode(
                        backStackEntry.arguments?.getString("slug").orEmpty(),
                        "UTF-8"
                    )
                    YoTurkishDetailsScreen(
                        showSlug = slug,
                        onBack = { navController.popBackStack() },
                        onActorClick = { actor ->
                            navController.previousBackStackEntry?.savedStateHandle?.apply {
                                set("selected_actor_slug", actor.slug)
                                set("selected_actor_name", actor.name)
                            }
                            navController.popBackStack()
                        },
                        onPlayEpisode = { item, season, ep ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.YOTURKISH)
                            launchPlayer(context, item, season = season, episode = ep, server = StreamingServer.YOTURKISH)
                        }
                    )
                }
                composable(Screen.VegaMovies9.route) { backStackEntry ->
                    val catalog: VegaMovies9ViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        viewModelStoreOwner = backStackEntry,
                        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                return VegaMovies9ViewModel(repository) as T
                            }
                        }
                    )
                    VegaMovies9Screen(
                        viewModel = catalog,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.VEGAMOVIES9)
                            launchPlayer(context, item, server = StreamingServer.VEGAMOVIES9)
                        }
                    )
                }

                composable(Screen.AllMoviesHub.route) { backStackEntry ->
                    val allMoviesHubViewModel: AllMoviesHubViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        viewModelStoreOwner = backStackEntry,
                        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                return AllMoviesHubViewModel(repository) as T
                            }
                        }
                    )
                    AllMoviesHubScreen(
                        viewModel = allMoviesHubViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.ALLMOVIESHUB)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.ALLMOVIESHUB
                            )
                        }
                    )
                }

                composable(Screen.VegaMoviez.route) { backStackEntry ->
                    val vegaMoviezViewModel: VegaMoviezViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        viewModelStoreOwner = backStackEntry,
                        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                return VegaMoviezViewModel(repository) as T
                            }
                        }
                    )
                    VegaMoviezScreen(
                        viewModel = vegaMoviezViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.VEGAMOVIEZ)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.VEGAMOVIEZ
                            )
                        }
                    )
                }

                composable(
                    route = Screen.ReAnimeDetails.route,
                    arguments = listOf(
                        navArgument("mediaId") { type = NavType.StringType }
                    )
                ) { backStackEntry ->
                    val rawMediaId = backStackEntry.arguments?.getString("mediaId") ?: ""
                    val mediaId = java.net.URLDecoder.decode(rawMediaId, "UTF-8")
                    val reAnimeDetailsViewModel = remember(mediaId, repository) {
                        ReAnimeDetailsViewModel(repository, mediaId)
                    }
                    ReAnimeDetailsScreen(
                        viewModel = reAnimeDetailsViewModel,
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(Screen.StreamingProviders.route) {
                    val settingsState by settingsViewModel.uiState.collectAsState()
                    val showExplicit = settingsState.explicitContentEnabled
                    StreamingProvidersScreen(
                        onBack = { navController.popBackStack() },
                        showBackButton = false,
                        onNavigateToPlay4U = { navController.navigate(Screen.Play4U.route) },
                        onNavigateToMovieBox = { navController.navigate(Screen.MovieBox.route) },
                        onNavigateToKMDL = { navController.navigate(Screen.KMDL.route) },
                        onNavigateToAnimeXin = { navController.navigate(Screen.AnimeXin.route) },
                        onNavigateToXanime = { navController.navigate(Screen.Xanime.route) },
                        onNavigateToGoojaM = { navController.navigate(Screen.GoojaM.route) },
                        onNavigateToReAnime = { navController.navigate(Screen.ReAnime.route) },
                        onNavigateToHDHub4u = { navController.navigate(Screen.HDHub4u.route) },
                        onNavigateToFourKHdHub = { navController.navigate(Screen.FourKHdHub.route) },
                        onNavigateToDramachi = { navController.navigate(Screen.Dramachi.route) },
                        onNavigateToHiStream = { navController.navigate(Screen.HiStream.route) },
                        onNavigateToXPrimeHub = { navController.navigate(Screen.XPrimeHub.route) },
                        onNavigateToJapanJav = { navController.navigate(Screen.JapanJav.route) },
                        onNavigateToKissJav = { navController.navigate(Screen.KissJav.route) },
                        onNavigateToXmela = { navController.navigate(Screen.Xmela.route) },
                        onNavigateToKantotero = { navController.navigate(Screen.Kantotero.route) },
                        onNavigateToHentaiMama = { navController.navigate(Screen.HentaiMama.route) },
                        onNavigateToMMSBunny = { navController.navigate(Screen.MMSBunny.route) },
                        onNavigateToBaeToon = { navController.navigate(Screen.BaeToon.route) },
                        onNavigateToMangaDex = { navController.navigate(Screen.MangaDex.route) },
                        onNavigateToComicLand = { navController.navigate(Screen.ComicLand.route) },
                        onNavigateToVegaMovies9 = { navController.navigate(Screen.VegaMovies9.route) },
                        onNavigateToAllMoviesHub = { navController.navigate(Screen.AllMoviesHub.route) },
                        onNavigateToVegaMoviez = { navController.navigate(Screen.VegaMoviez.route) },
                        onNavigateToMicroTv = { navController.navigate(Screen.MicroTv.route) },
                        onNavigateToGoodShort = { navController.navigate(Screen.GoodShort.route) },
                        onNavigateToYoTurkish = { navController.navigate(Screen.YoTurkish.route) },
                        showExplicitContent = showExplicit,
                        openExplicitFilter = pendingOpenExplicitFilter,
                        onExplicitFilterConsumed = { pendingOpenExplicitFilter = false },
                        onNavigateToLiveTv = { navController.navigate(Screen.LiveTv.route) },
                        onNavigateToCategory = { key, title ->
                            navController.navigate(Screen.CategoryMedia.createRoute(key, title))
                        }
                    )
                }

                composable(
                    route = Screen.Details.route,
                    arguments = listOf(
                        navArgument("mediaId") { type = NavType.StringType },
                        navArgument("mediaType") { type = NavType.StringType }
                    )
                ) { backStackEntry ->
                    val rawMediaId = backStackEntry.arguments?.getString("mediaId") ?: ""
                    val mediaId = try {
                        java.net.URLDecoder.decode(rawMediaId, "UTF-8")
                    } catch (_: Exception) {
                        rawMediaId
                    }
                    val mediaType = backStackEntry.arguments?.getString("mediaType") ?: "MOVIE"
                    val detailsViewModel = DetailsViewModel(repository, mediaId, mediaType)

                    DetailsScreen(
                        viewModel = detailsViewModel,
                        onBack = { navController.popBackStack() },
                        onPlay = { item, stream, server, allStreams, subs ->
                            launchPlayer(context, item, stream, server, allStreams, subs)
                        },
                        onMediaClick = { item ->
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
                        },
                        onShowAllEpisodesClick = { id, title ->
                            navController.navigate(Screen.SeasonsEpisodes.createRoute(id, title))
                        },
                        onNavigateToDownloads = {
                            libraryViewModel.selectTab(LibraryTab.DOWNLOADS)
                            navController.navigate(Screen.Library.route) {
                                popUpTo(Screen.Home.route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(
                    route = Screen.SeasonsEpisodes.route,
                    arguments = listOf(
                        navArgument("mediaId") { type = NavType.StringType },
                        navArgument("title") { type = NavType.StringType }
                    )
                ) { backStackEntry ->
                    val mediaId = backStackEntry.arguments?.getString("mediaId") ?: ""
                    val titleRaw = backStackEntry.arguments?.getString("title") ?: "Episodes"
                    val title = java.net.URLDecoder.decode(titleRaw, "UTF-8")
                    val seasonsViewModel = SeasonsEpisodesViewModel(repository, mediaId, title)

                    SeasonsEpisodesScreen(
                        viewModel = seasonsViewModel,
                        onBack = { navController.popBackStack() },
                        onEpisodeClick = { item, ep ->
                            launchPlayer(
                                context = context,
                                item = item,
                                season = ep.seasonNumber,
                                episode = ep.episodeNumber
                            )
                        },
                        onNavigateToDownloads = {
                            libraryViewModel.selectTab(LibraryTab.DOWNLOADS)
                            navController.navigate(Screen.Library.route) {
                                popUpTo(Screen.Home.route) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    )
                }

                composable(
                    route = Screen.CategoryMedia.route,
                    arguments = listOf(
                        navArgument("categoryKey") { type = NavType.StringType },
                        navArgument("title") { type = NavType.StringType }
                    )
                ) { backStackEntry ->
                    val categoryKey = backStackEntry.arguments?.getString("categoryKey") ?: "popular_movies"
                    val titleRaw = backStackEntry.arguments?.getString("title") ?: "Popular Movies"
                    val title = java.net.URLDecoder.decode(titleRaw, "UTF-8")
                    val categoryViewModel: CategoryMediaViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        viewModelStoreOwner = backStackEntry,
                        key = "category_${categoryKey}_$title",
                        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                @Suppress("UNCHECKED_CAST")
                                return CategoryMediaViewModel(repository, categoryKey, title) as T
                            }
                        }
                    )

                    CategoryMediaScreen(
                        viewModel = categoryViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
                        }
                    )
                }
            }
            if (auroraEnabled) {
                AuroraBackgroundOverlay(
                    accentColor = com.sumanonline.sumanmovies.ui.theme.LocalAppAccent.current.adaptive,
                    animScale = animScale
                )
            }
        }
    }
}

@Composable
private fun AuroraBackgroundOverlay(
    accentColor: androidx.compose.ui.graphics.Color,
    animScale: Float
) {
    val phase = if (animScale > 0f) {
        androidx.compose.animation.core.rememberInfiniteTransition(label = "aurora_bg").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = tween(7000, easing = FastOutSlowInEasing),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "aurora_phase"
        )
    } else null

    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val p = phase?.value ?: 0.35f
        drawRect(
            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.10f),
                    androidx.compose.ui.graphics.Color.Transparent
                ),
                center = androidx.compose.ui.geometry.Offset(
                    x = size.width * (0.18f + 0.55f * p),
                    y = size.height * (0.12f + 0.14f * p)
                ),
                radius = size.width * 0.78f
            )
        )
        drawRect(
            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.07f),
                    androidx.compose.ui.graphics.Color.Transparent
                ),
                center = androidx.compose.ui.geometry.Offset(
                    x = size.width * (0.85f - 0.5f * p),
                    y = size.height * (0.78f - 0.18f * p)
                ),
                radius = size.width * 0.72f
            )
        )
    }
}
