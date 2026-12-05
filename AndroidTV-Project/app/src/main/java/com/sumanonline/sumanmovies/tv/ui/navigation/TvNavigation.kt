package com.sumanonline.sumanmovies.tv.ui.navigation

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sumanonline.sumanmovies.tv.SumanMoviesTvApp
import com.sumanonline.sumanmovies.tv.data.models.MediaItem
import com.sumanonline.sumanmovies.tv.data.models.MediaType
import com.sumanonline.sumanmovies.tv.data.models.StreamSource
import com.sumanonline.sumanmovies.tv.data.models.StreamingServer
import com.sumanonline.sumanmovies.tv.data.models.TvChannel
import com.sumanonline.sumanmovies.tv.ui.components.TvActionButton
import com.sumanonline.sumanmovies.tv.ui.components.TvNavigationRail
import com.sumanonline.sumanmovies.tv.ui.components.TvRailDestination
import com.sumanonline.sumanmovies.tv.ui.screens.auth.TvSignInScreen
import com.sumanonline.sumanmovies.tv.ui.screens.auth.TvSignInViewModel
import com.sumanonline.sumanmovies.tv.ui.screens.browse.TvBrowseMode
import com.sumanonline.sumanmovies.tv.ui.screens.browse.TvBrowseScreen
import com.sumanonline.sumanmovies.tv.ui.screens.browse.TvBrowseViewModel
import com.sumanonline.sumanmovies.tv.ui.screens.details.TvDetailsScreen
import com.sumanonline.sumanmovies.tv.ui.screens.details.TvDetailsViewModel
import com.sumanonline.sumanmovies.tv.ui.screens.home.TvHomeScreen
import com.sumanonline.sumanmovies.tv.ui.screens.home.TvHomeViewModel
import com.sumanonline.sumanmovies.tv.ui.screens.library.TvLibraryScreen
import com.sumanonline.sumanmovies.tv.ui.screens.livetv.TvLiveTvScreen
import com.sumanonline.sumanmovies.tv.ui.screens.player.TvPlayerActivity
import com.sumanonline.sumanmovies.tv.ui.screens.providers.TvProvidersScreen
import com.sumanonline.sumanmovies.tv.ui.screens.search.TvSearchScreen
import com.sumanonline.sumanmovies.tv.ui.screens.search.TvSearchViewModel
import com.sumanonline.sumanmovies.tv.ui.screens.settings.TvSettingsScreen
import com.sumanonline.sumanmovies.tv.ui.screens.splash.TvSplashScreen
import com.sumanonline.sumanmovies.tv.ui.tv.LocalTvAccent
import com.sumanonline.sumanmovies.tv.ui.tv.TvBgDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvBorderSubtle
import com.sumanonline.sumanmovies.tv.ui.tv.TvSurfaceDark
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextPrimary
import com.sumanonline.sumanmovies.tv.ui.tv.TvTextSecondary
import com.sumanonline.sumanmovies.tv.ui.tv.TvVoiceSearchManager

sealed class TvScreen(val route: String) {
    data object Splash : TvScreen("tv_splash")
    data object SignIn : TvScreen("tv_signin")
    data object Home : TvScreen("tv_home")
    data object Search : TvScreen("tv_search?voice={voice}&q={q}") {
        fun createRoute(voice: Boolean = false, query: String = ""): String =
            "tv_search?voice=$voice&q=${Uri.encode(query)}"
    }
    data object Movies : TvScreen("tv_movies")
    data object Series : TvScreen("tv_series")
    data object Anime : TvScreen("tv_anime")
    data object LiveTv : TvScreen("tv_live_tv")
    data object Library : TvScreen("tv_library")
    data object Providers : TvScreen("tv_providers")
    data object ProviderCatalog : TvScreen("tv_provider/{providerId}") {
        fun createRoute(providerId: String): String = "tv_provider/${Uri.encode(providerId)}"
    }
    data object Settings : TvScreen("tv_settings")
    data object Details : TvScreen("tv_details/{mediaId}/{mediaType}") {
        fun createRoute(mediaId: String, mediaType: MediaType): String {
            val encodedId = Base64.encodeToString(
                mediaId.toByteArray(Charsets.UTF_8),
                Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
            )
            return "tv_details/$encodedId/${mediaType.name}"
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun TvNavigation(
    app: SumanMoviesTvApp,
    voiceSearchManager: TvVoiceSearchManager,
    externalSearchRequest: Pair<Boolean, String>?,
    onExternalSearchConsumed: () -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route.orEmpty()

    val railFocusRequester = remember { FocusRequester() }
    val contentFocusRequester = remember { FocusRequester() }
    val noButtonFocusRequester = remember { FocusRequester() }
    val yesButtonFocusRequester = remember { FocusRequester() }

    val homeViewModel = remember(app) { TvHomeViewModel(app.mediaRepository) }
    val searchViewModel = remember(app) { TvSearchViewModel(app.mediaRepository) }

    var showExitDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = showExitDialog) {
        showExitDialog = false
        runCatching { contentFocusRequester.requestFocus() }
    }

    BackHandler(enabled = !showExitDialog && currentRoute == TvScreen.Home.route) {
        showExitDialog = true
    }

    LaunchedEffect(showExitDialog) {
        if (showExitDialog) {
            runCatching { noButtonFocusRequester.requestFocus() }
        }
    }

    LaunchedEffect(externalSearchRequest) {
        if (externalSearchRequest != null) {
            val (triggerVoice, query) = externalSearchRequest
            navController.navigate(TvScreen.Search.createRoute(voice = triggerVoice, query = query)) {
                launchSingleTop = true
            }
            onExternalSearchConsumed()
        }
    }

    val railDestination = when {
        currentRoute.startsWith("tv_search") -> TvRailDestination.SEARCH
        currentRoute == TvScreen.Home.route -> TvRailDestination.HOME
        currentRoute == TvScreen.Movies.route -> TvRailDestination.MOVIES
        currentRoute == TvScreen.Series.route -> TvRailDestination.SERIES
        currentRoute == TvScreen.Anime.route -> TvRailDestination.ANIME
        currentRoute == TvScreen.LiveTv.route -> TvRailDestination.LIVE_TV
        currentRoute == TvScreen.Library.route -> TvRailDestination.MY_LIST
        currentRoute == TvScreen.Providers.route || currentRoute.startsWith("tv_provider/") -> TvRailDestination.PROVIDERS
        currentRoute == TvScreen.Settings.route -> TvRailDestination.SETTINGS
        else -> null
    }

    val showRail = railDestination != null

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TvBgDark)
    ) {
        Row(
            modifier = Modifier.fillMaxSize()
        ) {
        if (railDestination != null) {
            TvNavigationRail(
                selectedDestination = railDestination,
                railFocusRequester = railFocusRequester,
                contentFocusRequester = contentFocusRequester,
                onSelectDestination = { dest ->
                    val target = when (dest) {
                        TvRailDestination.SEARCH -> TvScreen.Search.createRoute(voice = false)
                        TvRailDestination.HOME -> TvScreen.Home.route
                        TvRailDestination.MOVIES -> TvScreen.Movies.route
                        TvRailDestination.SERIES -> TvScreen.Series.route
                        TvRailDestination.ANIME -> TvScreen.Anime.route
                        TvRailDestination.LIVE_TV -> TvScreen.LiveTv.route
                        TvRailDestination.MY_LIST -> TvScreen.Library.route
                        TvRailDestination.PROVIDERS -> TvScreen.Providers.route
                        TvRailDestination.SETTINGS -> TvScreen.Settings.route
                    }
                    navController.navigate(target) {
                        popUpTo(TvScreen.Home.route) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            )
        }

        Box(modifier = Modifier.weight(1f)) {
            NavHost(
                navController = navController,
                startDestination = TvScreen.Splash.route
            ) {
                composable(TvScreen.Splash.route) {
                    TvSplashScreen(
                        onFinished = {
                            navController.navigate(TvScreen.Home.route) {
                                popUpTo(TvScreen.Splash.route) { inclusive = true }
                            }
                        }
                    )
                }

                composable(TvScreen.SignIn.route) {
                    val signInViewModel = remember(app) {
                        TvSignInViewModel(app.googleAuthManager, app.tvAuthSessionManager)
                    }
                    TvSignInScreen(
                        viewModel = signInViewModel,
                        onAuthenticated = {
                            navController.navigate(TvScreen.Home.route) {
                                popUpTo(TvScreen.SignIn.route) { inclusive = true }
                            }
                        },
                        onContinueAsGuest = {
                            navController.popBackStack()
                        }
                    )
                }

                composable(TvScreen.Home.route) {
                    TvHomeScreen(
                        viewModel = homeViewModel,
                        railFocusRequester = railFocusRequester,
                        contentFocusRequester = contentFocusRequester,
                        onMediaClick = { item ->
                            app.mediaRepository.cacheItem(item)
                            navController.navigate(TvScreen.Details.createRoute(item.id, item.mediaType))
                        },
                        onPlayClick = { item ->
                            launchTvPlayer(context, app, item)
                        },
                        onContinueClick = { entry ->
                            val item = homeViewModel.toMediaItem(entry)
                            app.mediaRepository.cacheItem(item)
                            launchTvPlayer(
                                context = context,
                                app = app,
                                item = item,
                                seasonNumber = entry.seasonNumber,
                                episodeNumber = entry.episodeNumber
                            )
                        },
                        onLiveChannelClick = { channel ->
                            launchLiveChannelPlayer(context, channel)
                        },
                        onProviderClick = { providerId ->
                            navController.navigate(TvScreen.ProviderCatalog.createRoute(providerId))
                        }
                    )
                }

                composable(
                    route = TvScreen.Search.route,
                    arguments = listOf(
                        navArgument("voice") {
                            type = NavType.BoolType
                            defaultValue = false
                        },
                        navArgument("q") {
                            type = NavType.StringType
                            defaultValue = ""
                        }
                    )
                ) { entry ->
                    val autoVoice = entry.arguments?.getBoolean("voice") ?: false
                    val initialQuery = entry.arguments?.getString("q").orEmpty()
                    LaunchedEffect(initialQuery) {
                        if (initialQuery.isNotBlank()) {
                            searchViewModel.submitQuery(initialQuery)
                        }
                    }
                    TvSearchScreen(
                        viewModel = searchViewModel,
                        voiceSearchManager = voiceSearchManager,
                        autoTriggerVoice = autoVoice,
                        railFocusRequester = railFocusRequester,
                        contentFocusRequester = contentFocusRequester,
                        onMediaClick = { item ->
                            app.mediaRepository.cacheItem(item)
                            navController.navigate(TvScreen.Details.createRoute(item.id, item.mediaType))
                        }
                    )
                }

                composable(TvScreen.Movies.route) {
                    val vm = remember(app) { TvBrowseViewModel(app.mediaRepository, TvBrowseMode.MOVIES) }
                    TvBrowseScreen(
                        viewModel = vm,
                        railFocusRequester = railFocusRequester,
                        contentFocusRequester = contentFocusRequester,
                        onMediaClick = { item ->
                            app.mediaRepository.cacheItem(item)
                            navController.navigate(TvScreen.Details.createRoute(item.id, item.mediaType))
                        }
                    )
                }

                composable(TvScreen.Series.route) {
                    val vm = remember(app) { TvBrowseViewModel(app.mediaRepository, TvBrowseMode.SERIES) }
                    TvBrowseScreen(
                        viewModel = vm,
                        railFocusRequester = railFocusRequester,
                        contentFocusRequester = contentFocusRequester,
                        onMediaClick = { item ->
                            app.mediaRepository.cacheItem(item)
                            navController.navigate(TvScreen.Details.createRoute(item.id, item.mediaType))
                        }
                    )
                }

                composable(TvScreen.Anime.route) {
                    val vm = remember(app) { TvBrowseViewModel(app.mediaRepository, TvBrowseMode.ANIME) }
                    TvBrowseScreen(
                        viewModel = vm,
                        railFocusRequester = railFocusRequester,
                        contentFocusRequester = contentFocusRequester,
                        onMediaClick = { item ->
                            app.mediaRepository.cacheItem(item)
                            navController.navigate(TvScreen.Details.createRoute(item.id, item.mediaType))
                        }
                    )
                }

                composable(TvScreen.LiveTv.route) {
                    TvLiveTvScreen(
                        repository = app.mediaRepository,
                        railFocusRequester = railFocusRequester,
                        contentFocusRequester = contentFocusRequester,
                        onChannelClick = { channel, _ ->
                            launchLiveChannelPlayer(context, channel)
                        }
                    )
                }

                composable(TvScreen.Library.route) {
                    TvLibraryScreen(
                        repository = app.mediaRepository,
                        railFocusRequester = railFocusRequester,
                        contentFocusRequester = contentFocusRequester,
                        onMediaClick = { item ->
                            app.mediaRepository.cacheItem(item)
                            navController.navigate(TvScreen.Details.createRoute(item.id, item.mediaType))
                        },
                        onContinueClick = { entry ->
                            val item = homeViewModel.toMediaItem(entry)
                            app.mediaRepository.cacheItem(item)
                            launchTvPlayer(
                                context = context,
                                app = app,
                                item = item,
                                seasonNumber = entry.seasonNumber,
                                episodeNumber = entry.episodeNumber
                            )
                        }
                    )
                }

                composable(TvScreen.Providers.route) {
                    TvProvidersScreen(
                        railFocusRequester = railFocusRequester,
                        contentFocusRequester = contentFocusRequester,
                        onProviderClick = { providerId ->
                            navController.navigate(TvScreen.ProviderCatalog.createRoute(providerId))
                        }
                    )
                }

                composable(
                    route = TvScreen.ProviderCatalog.route,
                    arguments = listOf(navArgument("providerId") { type = NavType.StringType })
                ) { entry ->
                    val providerId = entry.arguments?.getString("providerId") ?: "moviebox"
                    val vm = remember(app, providerId) {
                        TvBrowseViewModel(app.mediaRepository, TvBrowseMode.PROVIDER, providerId)
                    }
                    TvBrowseScreen(
                        viewModel = vm,
                        railFocusRequester = railFocusRequester,
                        contentFocusRequester = contentFocusRequester,
                        onMediaClick = { item ->
                            app.mediaRepository.cacheItem(item)
                            val server = StreamingServer.fromId(providerId)
                            app.mediaRepository.setSelectedServer(item.id, server)
                            navController.navigate(TvScreen.Details.createRoute(item.id, item.mediaType))
                        }
                    )
                }

                composable(TvScreen.Settings.route) {
                    TvSettingsScreen(
                        preferencesManager = app.preferencesManager,
                        googleAuthManager = app.googleAuthManager,
                        userSyncManager = app.userSyncManager,
                        railFocusRequester = railFocusRequester,
                        contentFocusRequester = contentFocusRequester,
                        onOpenSignIn = {
                            navController.navigate(TvScreen.SignIn.route)
                        }
                    )
                }

                composable(
                    route = TvScreen.Details.route,
                    arguments = listOf(
                        navArgument("mediaId") { type = NavType.StringType },
                        navArgument("mediaType") { type = NavType.StringType }
                    )
                ) { entry ->
                    val rawArg = entry.arguments?.getString("mediaId").orEmpty()
                    val mediaId = runCatching {
                        String(
                            Base64.decode(rawArg, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING),
                            Charsets.UTF_8
                        )
                    }.getOrElse { Uri.decode(rawArg) }
                    val typeStr = entry.arguments?.getString("mediaType") ?: MediaType.MOVIE.name
                    val mediaType = runCatching { MediaType.valueOf(typeStr) }.getOrDefault(MediaType.MOVIE)
                    val vm = remember(app, mediaId, mediaType) {
                        TvDetailsViewModel(app.mediaRepository, mediaId, mediaType)
                    }
                    TvDetailsScreen(
                        viewModel = vm,
                        onBack = { navController.popBackStack() },
                        onPlayMedia = { item, server, stream, season, ep ->
                            launchTvPlayer(
                                context = context,
                                app = app,
                                item = item,
                                server = server,
                                stream = stream,
                                seasonNumber = season,
                                episodeNumber = ep
                            )
                        },
                        onMediaClick = { nextItem ->
                            app.mediaRepository.cacheItem(nextItem)
                            navController.navigate(TvScreen.Details.createRoute(nextItem.id, nextItem.mediaType))
                        }
                    )
                }
            }
        }
        }

        AnimatedVisibility(
            visible = showExitDialog,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180)),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.96f, animationSpec = tween(140))
        ) {
            val accent = LocalTvAccent.current.color
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.76f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(min = 380.dp, max = 460.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(TvSurfaceDark)
                        .border(BorderStroke(1.5.dp, TvBorderSubtle), RoundedCornerShape(22.dp))
                        .padding(horizontal = 32.dp, vertical = 28.dp)
                        .focusGroup(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.16f))
                            .border(BorderStroke(1.dp, accent.copy(alpha = 0.45f)), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(26.dp)
                        )
                    }

                    Text(
                        text = "Exit SumanMovies?",
                        color = TvTextPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "Are you sure you want to close the app?",
                        color = TvTextSecondary,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally)
                    ) {
                        TvActionButton(
                            label = "No",
                            icon = Icons.Default.Close,
                            isPrimary = true,
                            onClick = {
                                showExitDialog = false
                                runCatching { contentFocusRequester.requestFocus() }
                            },
                            modifier = Modifier
                                .focusRequester(noButtonFocusRequester)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                    down = FocusRequester.Cancel
                                    left = FocusRequester.Cancel
                                    right = yesButtonFocusRequester
                                }
                        )

                        TvActionButton(
                            label = "Yes",
                            icon = Icons.AutoMirrored.Filled.ExitToApp,
                            onClick = {
                                showExitDialog = false
                                (context as? Activity)?.finishAffinity()
                            },
                            modifier = Modifier
                                .focusRequester(yesButtonFocusRequester)
                                .focusProperties {
                                    up = FocusRequester.Cancel
                                    down = FocusRequester.Cancel
                                    left = noButtonFocusRequester
                                    right = FocusRequester.Cancel
                                }
                        )
                    }
                }
            }
        }
    }
}

private fun launchTvPlayer(
    context: Context,
    app: SumanMoviesTvApp,
    item: MediaItem,
    server: StreamingServer? = null,
    stream: StreamSource? = null,
    seasonNumber: Int? = null,
    episodeNumber: Int? = null
) {
    app.mediaRepository.cacheItem(item)
    val chosenServer = server ?: app.mediaRepository.getSelectedServer(item.id)
    val intent = TvPlayerActivity.createIntent(
        context = context,
        mediaId = item.id,
        title = item.title,
        mediaType = item.mediaType,
        posterUrl = item.posterUrl,
        backdropUrl = item.backdropUrl,
        serverId = chosenServer.id,
        streamUrl = stream?.url,
        seasonNumber = seasonNumber,
        episodeNumber = episodeNumber
    )
    if (context !is Activity) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

private fun launchLiveChannelPlayer(
    context: Context,
    channel: TvChannel
) {
    val intent = TvPlayerActivity.createIntent(
        context = context,
        mediaId = "tv:${channel.id}",
        title = channel.name,
        mediaType = MediaType.TV_CHANNEL,
        posterUrl = channel.logoUrl,
        backdropUrl = channel.logoUrl,
        streamUrl = channel.streamUrl,
        isLiveTv = true,
        channelId = channel.id
    )
    if (context !is Activity) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}
