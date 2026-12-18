package com.sumanonline.sumanmovies.ui.navigation

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.sumanonline.sumanmovies.ui.screens.moviesleech.MoviesLeechScreen
import com.sumanonline.sumanmovies.ui.screens.moviesleech.MoviesLeechViewModel
import com.sumanonline.sumanmovies.ui.screens.animexin.AnimeXinScreen
import com.sumanonline.sumanmovies.ui.screens.animexin.AnimeXinViewModel
import com.sumanonline.sumanmovies.ui.screens.moviesmod.MoviesModScreen
import com.sumanonline.sumanmovies.ui.screens.moviesmod.MoviesModViewModel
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
import com.sumanonline.sumanmovies.ui.screens.uhdmovies.UHDMoviesScreen
import com.sumanonline.sumanmovies.ui.screens.uhdmovies.UHDMoviesViewModel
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
    customizationViewModel: CustomizationViewModel
) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val context = LocalContext.current

    val libraryState by libraryViewModel.uiState.collectAsState()
    val customState by customizationViewModel.uiState.collectAsState()
    val downloadsBadgeCount = libraryState.downloads.count { it.status == "DOWNLOADING" || it.status == "COMPLETED" || it.status == "PAUSED" }

    val showBottomBar = when (currentRoute) {
        Screen.Home.route,
        Screen.Catalog.route,
        Screen.Activity.route,
        Screen.Library.route,
        Screen.Profile.route -> true
        else -> false
    }

    fun launchPlayer(
        context: Context,
        item: MediaItem,
        stream: StreamSource? = null,
        server: StreamingServer? = null,
        allStreams: List<StreamSource> = emptyList(),
        subtitles: List<com.sumanonline.sumanmovies.data.models.SubtitleTrack> = emptyList(),
        season: Int? = null,
        episode: Int? = null
    ) {
        val sMatch = Regex("""S(\d+)E(\d+)""", RegexOption.IGNORE_CASE).find(item.title)
        val sWordMatch = Regex("""(?:Season|S)\s*(\d+)""", RegexOption.IGNORE_CASE).find(item.title)
        val eWordMatch = Regex("""(?:Episode|Ep|E)\s*(\d+)""", RegexOption.IGNORE_CASE).find(item.title)
        val isSeries = item.mediaType != MediaType.MOVIE
        val resolvedSeason = season ?: sMatch?.groupValues?.get(1)?.toIntOrNull() ?: sWordMatch?.groupValues?.get(1)?.toIntOrNull() ?: if (isSeries) 1 else 0
        val resolvedEpisode = episode ?: sMatch?.groupValues?.get(2)?.toIntOrNull() ?: eWordMatch?.groupValues?.get(1)?.toIntOrNull() ?: if (isSeries) 1 else 0

        val cleanBase = item.title
            .replace(Regex("""(?i)\s*-\s*s\d+e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*s\d+e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*-\s*season\s*\d+.*$"""), "")
            .replace(Regex("""(?i)\s*\((?:season|s)\s*\d+.*?\)$"""), "")
            .replace(Regex("""(?i)\s*season\s*\d+.*$"""), "")
            .replace(Regex("""(?i)\s*s\d+$"""), "")
            .trim()
            .ifBlank { item.title }
        val resolvedTitle = if (isSeries) "$cleanBase - S${resolvedSeason}E${resolvedEpisode}" else item.title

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
            putExtra("EXTRA_EPISODE", resolvedEpisode)
            if (server != null) {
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
                BottomNavBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(Screen.Home.route) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    downloadsCount = downloadsBadgeCount
                )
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
            if (auroraEnabled) {
                AuroraBackgroundOverlay(
                    accentColor = com.sumanonline.sumanmovies.ui.theme.LocalAppAccent.current.color,
                    animScale = animScale
                )
            }

            val rootTabRoutes = setOf(
                Screen.Home.route,
                Screen.Catalog.route,
                Screen.Activity.route,
                Screen.Library.route,
                Screen.Profile.route
            )

            NavHost(
                navController = navController,
                startDestination = Screen.Home.route,
                enterTransition = {
                    val isRootSwitch = initialState.destination.route in rootTabRoutes && targetState.destination.route in rootTabRoutes
                    if (isRootSwitch) {
                        fadeIn(animationSpec = tween((220 * animScale).toInt().coerceAtLeast(0), easing = LinearOutSlowInEasing))
                    } else {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween((320 * animScale).toInt().coerceAtLeast(0), easing = FastOutSlowInEasing)
                        ) + fadeIn(animationSpec = tween((300 * animScale).toInt().coerceAtLeast(0)))
                    }
                },
                exitTransition = {
                    val isRootSwitch = initialState.destination.route in rootTabRoutes && targetState.destination.route in rootTabRoutes
                    if (isRootSwitch) {
                        fadeOut(animationSpec = tween((180 * animScale).toInt().coerceAtLeast(0), easing = FastOutLinearInEasing))
                    } else {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween((320 * animScale).toInt().coerceAtLeast(0), easing = FastOutSlowInEasing),
                            targetOffset = { it / 4 }
                        ) + fadeOut(animationSpec = tween((260 * animScale).toInt().coerceAtLeast(0)))
                    }
                },
                popEnterTransition = {
                    val isRootSwitch = initialState.destination.route in rootTabRoutes && targetState.destination.route in rootTabRoutes
                    if (isRootSwitch) {
                        fadeIn(animationSpec = tween((220 * animScale).toInt().coerceAtLeast(0), easing = LinearOutSlowInEasing))
                    } else {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.End,
                            animationSpec = tween((320 * animScale).toInt().coerceAtLeast(0), easing = FastOutSlowInEasing),
                            initialOffset = { it / 4 }
                        ) + fadeIn(animationSpec = tween((300 * animScale).toInt().coerceAtLeast(0)))
                    }
                },
                popExitTransition = {
                    val isRootSwitch = initialState.destination.route in rootTabRoutes && targetState.destination.route in rootTabRoutes
                    if (isRootSwitch) {
                        fadeOut(animationSpec = tween((180 * animScale).toInt().coerceAtLeast(0), easing = FastOutLinearInEasing))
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
                        onNavigateToPlay4U = {
                            navController.navigate(Screen.Play4U.route)
                        },
                        onNavigateToMovieBox = {
                            navController.navigate(Screen.MovieBox.route)
                        },
                        onNavigateToKMDL = {
                            navController.navigate(Screen.KMDL.route)
                        },
                        onNavigateToMoviesLeech = {
                            navController.navigate(Screen.MoviesLeech.route)
                        },
                        onNavigateToAnimeXin = {
                            navController.navigate(Screen.AnimeXin.route)
                        },
                        onNavigateToMoviesMod = {
                            navController.navigate(Screen.MoviesMod.route)
                        },
                        onNavigateToReAnime = {
                            navController.navigate(Screen.ReAnime.route)
                        },
                        onNavigateToHDHub4u = {
                            navController.navigate(Screen.HDHub4u.route)
                        },
                        onNavigateToFourKHdHub = {
                            navController.navigate(Screen.FourKHdHub.route)
                        },
                        onNavigateToDramachi = {
                            navController.navigate(Screen.Dramachi.route)
                        },
                        onNavigateToHiStream = {
                            navController.navigate(Screen.HiStream.route)
                        },
                        onNavigateToUHDMovies = {
                            navController.navigate(Screen.UHDMovies.route)
                        },
                        onNavigateToVegaMoviez = {
                            navController.navigate(Screen.VegaMoviez.route)
                        },
                        onNavigateToLiveTv = {
                            navController.navigate(Screen.LiveTv.route)
                        },
                        onNavigateToAllProviders = {
                            navController.navigate(Screen.StreamingProviders.route)
                        },
                        onNavigateToCategory = { key, title ->
                            navController.navigate(Screen.CategoryMedia.createRoute(key, title))
                        },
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
                        onNavigateDetails = { item ->
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
                        }
                    )
                }

                composable(Screen.Library.route) {
                    LibraryScreen(
                        viewModel = libraryViewModel,
                        onMediaClick = { item ->
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
                        },
                        onPlayDownload = { item, stream ->
                            launchPlayer(context, item, stream)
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
                        onNavigateLinkedDevices = {
                            navController.navigate(Screen.LinkedDevices.route)
                        }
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
                        }
                    )
                }

                composable(Screen.About.route) {
                    AboutProjectScreen(
                        onBack = { navController.popBackStack() },
                        onCheckForUpdates = {
                            settingsViewModel.checkForUpdates()
                        }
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

                composable(Screen.MoviesLeech.route) {
                    val moviesLeechViewModel = remember(repository) { MoviesLeechViewModel(repository) }
                    MoviesLeechScreen(
                        viewModel = moviesLeechViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.MOVIESLEECH)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.MOVIESLEECH
                            )
                        }
                    )
                }

                composable(Screen.AnimeXin.route) {
                    val animeXinViewModel = remember(repository) { AnimeXinViewModel(repository) }
                    AnimeXinScreen(
                        viewModel = animeXinViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.ANIMEXIN)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.ANIMEXIN
                            )
                        }
                    )
                }

                composable(Screen.MoviesMod.route) {
                    val moviesModViewModel = remember(repository) { MoviesModViewModel(repository) }
                    MoviesModScreen(
                        viewModel = moviesModViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.MOVIESMOD)
                            launchPlayer(
                                context = context,
                                item = item,
                                server = StreamingServer.MOVIESMOD
                            )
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
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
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
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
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
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
                        }
                    )
                }

                composable(Screen.UHDMovies.route) { backStackEntry ->
                    val uhdMoviesViewModel: UHDMoviesViewModel = androidx.lifecycle.viewmodel.compose.viewModel(
                        viewModelStoreOwner = backStackEntry,
                        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                            @Suppress("UNCHECKED_CAST")
                            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                                return UHDMoviesViewModel(repository) as T
                            }
                        }
                    )
                    UHDMoviesScreen(
                        viewModel = uhdMoviesViewModel,
                        onBack = { navController.popBackStack() },
                        onMediaClick = { item ->
                            repository.cacheItem(item)
                            repository.setSelectedServer(item.id, StreamingServer.UHDMOVIES)
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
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
                            navController.navigate(Screen.Details.createRoute(item.id, item.mediaType.name))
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
                        onNavigateToPlay4U = { navController.navigate(Screen.Play4U.route) },
                        onNavigateToMovieBox = { navController.navigate(Screen.MovieBox.route) },
                        onNavigateToKMDL = { navController.navigate(Screen.KMDL.route) },
                        onNavigateToMoviesLeech = { navController.navigate(Screen.MoviesLeech.route) },
                        onNavigateToAnimeXin = { navController.navigate(Screen.AnimeXin.route) },
                        onNavigateToMoviesMod = { navController.navigate(Screen.MoviesMod.route) },
                        onNavigateToReAnime = { navController.navigate(Screen.ReAnime.route) },
                        onNavigateToHDHub4u = { navController.navigate(Screen.HDHub4u.route) },
                        onNavigateToFourKHdHub = { navController.navigate(Screen.FourKHdHub.route) },
                        onNavigateToDramachi = { navController.navigate(Screen.Dramachi.route) },
                        onNavigateToHiStream = { navController.navigate(Screen.HiStream.route) },
                        onNavigateToXPrimeHub = { navController.navigate(Screen.XPrimeHub.route) },
                        onNavigateToJapanJav = { navController.navigate(Screen.JapanJav.route) },
                        onNavigateToKissJav = { navController.navigate(Screen.KissJav.route) },
                        onNavigateToUHDMovies = { navController.navigate(Screen.UHDMovies.route) },
                        onNavigateToVegaMoviez = { navController.navigate(Screen.VegaMoviez.route) },
                        showExplicitContent = showExplicit,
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
        }
    }
}

@Composable
private fun AuroraBackgroundOverlay(
    accentColor: androidx.compose.ui.graphics.Color,
    animScale: Float
) {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "aurora_bg")
    val durationMs = if (animScale <= 0f) 60000 else (7000f / animScale).toInt().coerceIn(2500, 14000)
    val phase = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = durationMs,
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "aurora_phase"
    )

    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
        val p = if (animScale <= 0f) 0.35f else phase.value
        drawCircle(
            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.16f),
                    androidx.compose.ui.graphics.Color.Transparent
                ),
                center = androidx.compose.ui.geometry.Offset(
                    x = size.width * (0.18f + 0.55f * p),
                    y = size.height * (0.12f + 0.14f * p)
                ),
                radius = size.width * 0.78f
            )
        )
        drawCircle(
            brush = androidx.compose.ui.graphics.Brush.radialGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.11f),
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
