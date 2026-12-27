package com.sumanonline.sumanmovies

import kotlinx.coroutines.flow.first

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import com.sumanonline.sumanmovies.ui.theme.setAppearanceContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import androidx.navigation.compose.rememberNavController
import com.sumanonline.sumanmovies.ui.navigation.AppNavigation
import com.sumanonline.sumanmovies.ui.navigation.Screen
import com.sumanonline.sumanmovies.ui.screens.downloader.MusicPlaybackService
import com.sumanonline.sumanmovies.ui.screens.activity.ActivityViewModel
import com.sumanonline.sumanmovies.ui.screens.catalog.CatalogViewModel
import com.sumanonline.sumanmovies.ui.screens.customization.AppearanceMode
import com.sumanonline.sumanmovies.ui.screens.customization.CustomizationViewModel
import com.sumanonline.sumanmovies.ui.screens.home.HomeViewModel
import com.sumanonline.sumanmovies.ui.screens.library.LibraryViewModel
import com.sumanonline.sumanmovies.ui.screens.profile.ProfileViewModel
import com.sumanonline.sumanmovies.ui.screens.settings.SettingsViewModel
import com.sumanonline.sumanmovies.ui.screens.splash.CinematicSplashScreen
import com.sumanonline.sumanmovies.ui.theme.SumanMoviesTheme

class MainActivity : ComponentActivity() {

    private var pendingTvLoginUri by mutableStateOf<String?>(null)
    private var pendingAniListToken by mutableStateOf<String?>(null)
    private var pendingShareTarget by mutableStateOf<Pair<String, String>?>(null)
    private var pendingSharedMediaUrl by mutableStateOf<String?>(null)
    private var pendingMusicPlayer by mutableStateOf(false)
    private var pendingExternalAudio by mutableStateOf<Pair<String, String>?>(null)
    private var pendingTrackerEntry by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLinkIntent(intent)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }

        val app = application as SumanMoviesApp
        val repo = app.mediaRepository
        val prefs = app.preferencesManager
        val updateMgr = app.updateManager
        val authMgr = app.googleAuthManager
        val syncMgr = app.userSyncManager

        setAppearanceContent {
            val customizationViewModel: CustomizationViewModel = viewModel(
                factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                        return CustomizationViewModel(prefs) as T
                    }
                }
            )
            val appearanceMode by prefs.appearanceMode.collectAsState()
            val selectedAccent by prefs.selectedAccent.collectAsState()
            val amoledBlack by prefs.amoledBlack.collectAsState()
            val bottomBarStyle by prefs.bottomBarStyle.collectAsState()
            val blurGlass by prefs.blurAndGlassEffect.collectAsState()
            val card3DDepth by prefs.card3DDepth.collectAsState()
            val auroraBackground by prefs.auroraBackground.collectAsState()
            val showLabels by prefs.showLabels.collectAsState()
            val animationSpeed by prefs.animationSpeed.collectAsState()
            val playerPalette by prefs.applyPaletteToPlayer.collectAsState()
            val allowSplash = animationSpeed.scale > 0f && com.sumanonline.sumanmovies.ui.theme.LocalSystemMotionEnabled.current
            var showCinematicSplash by androidx.compose.runtime.saveable.rememberSaveable {
                mutableStateOf(allowSplash && pendingTvLoginUri == null && pendingAniListToken == null && pendingShareTarget == null && !pendingMusicPlayer && pendingExternalAudio == null)
            }

            val isDark = amoledBlack || when (appearanceMode) {
                AppearanceMode.DARK -> true
                AppearanceMode.LIGHT -> false
                AppearanceMode.DEVICE -> isSystemInDarkTheme()
            }

            val view = androidx.compose.ui.platform.LocalView.current
            if (!view.isInEditMode) {
                androidx.compose.runtime.SideEffect {
                    val window = (view.context as? android.app.Activity)?.window
                    if (window != null) {
                        val insetsController = androidx.core.view.WindowCompat.getInsetsController(window, view)
                        insetsController.isAppearanceLightStatusBars = !isDark && !showCinematicSplash
                        insetsController.isAppearanceLightNavigationBars = !isDark && !showCinematicSplash
                        val bgInt = when {
                            !isDark -> 0xFFF1F5F9.toInt()
                            amoledBlack -> android.graphics.Color.BLACK
                            else -> 0xFF08080A.toInt()
                        }
                        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(bgInt))
                    }
                }
            }

            SumanMoviesTheme(
                accent = selectedAccent,
                isDark = isDark,
                amoledBlack = amoledBlack,
                bottomBarStyle = bottomBarStyle,
                blurGlassEnabled = blurGlass,
                card3DDepth = card3DDepth,
                auroraBackground = auroraBackground,
                showLabels = showLabels,
                applyPaletteToPlayer = playerPalette,
                animationSpeedScale = animationSpeed.scale
            ) {
                val navController = rememberNavController()

                val homeViewModel: HomeViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return HomeViewModel(repo) as T
                        }
                    }
                )

                val catalogViewModel: CatalogViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return CatalogViewModel(repo) as T
                        }
                    }
                )

                val activityViewModel: ActivityViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return ActivityViewModel(repo) as T
                        }
                    }
                )

                val libraryViewModel: LibraryViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return LibraryViewModel(repo) as T
                        }
                    }
                )

                val profileViewModel: ProfileViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return ProfileViewModel(repo, prefs, updateMgr, authMgr, syncMgr) as T
                        }
                    }
                )

                val settingsViewModel: SettingsViewModel = viewModel(
                    factory = object : ViewModelProvider.Factory {
                        @Suppress("UNCHECKED_CAST")
                        override fun <T : ViewModel> create(modelClass: Class<T>): T {
                            return SettingsViewModel(repo, prefs, updateMgr) as T
                        }
                    }
                )

                if (showCinematicSplash) {
                    CinematicSplashScreen(onFinished = { showCinematicSplash = false })
                } else {
                    val settingsState by settingsViewModel.uiState.collectAsState()
                    val lifecycleOwner = LocalLifecycleOwner.current
                    var checkedNotificationsThisLaunch by rememberSaveable { mutableStateOf(false) }
                    var showNotificationDialog by remember { mutableStateOf(false) }
                    var openSettingsForNotification by remember { mutableStateOf(false) }
                    val notificationPermissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { granted ->
                        if (granted && !NotificationManagerCompat.from(this@MainActivity).areNotificationsEnabled()) {
                            openSettingsForNotification = true
                            showNotificationDialog = true
                        }
                    }
                    DisposableEffect(lifecycleOwner) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME &&
                                showNotificationDialog &&
                                areAppNotificationsAllowed(this@MainActivity)
                            ) {
                                showNotificationDialog = false
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                        }
                    }
                    LaunchedEffect(Unit) {
                        settingsViewModel.checkForUpdatesSilentlyOnLaunch(this@MainActivity)
                        if (!checkedNotificationsThisLaunch) {
                            checkedNotificationsThisLaunch = true
                            if (!areAppNotificationsAllowed(this@MainActivity)) {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val appPrefs = getSharedPreferences("sumanmovies_app_flags", Context.MODE_PRIVATE)
                                    val alreadyAsked = appPrefs.getBoolean("notification_permission_asked", false)
                                    val hasRuntimePermission = ContextCompat.checkSelfPermission(
                                        this@MainActivity,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    val shouldShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                                        this@MainActivity,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    )
                                    if (!hasRuntimePermission && !alreadyAsked) {
                                        appPrefs.edit().putBoolean("notification_permission_asked", true).apply()
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else if (!hasRuntimePermission && shouldShowRationale) {
                                        openSettingsForNotification = false
                                        showNotificationDialog = true
                                    } else {
                                        openSettingsForNotification = true
                                        showNotificationDialog = true
                                    }
                                } else {
                                    openSettingsForNotification = true
                                    showNotificationDialog = true
                                }
                            }
                        }
                    }
                    LaunchedEffect(pendingTvLoginUri) {
                        val deepLink = pendingTvLoginUri
                        if (!deepLink.isNullOrBlank()) {
                            pendingTvLoginUri = null
                            navController.navigate(Screen.Profile.route) {
                                launchSingleTop = true
                            }
                            profileViewModel.onTvQrScanned(deepLink)
                        }
                    }
                    LaunchedEffect(pendingAniListToken) {
                        val token = pendingAniListToken
                        if (!token.isNullOrBlank()) {
                            pendingAniListToken = null
                            this@MainActivity.lifecycleScope.launch {
                                var viewerError: String? = null
                                val viewer = try {
                                    app.aniListTrackerApi.fetchViewer(token)
                                } catch (e: Exception) {
                                    viewerError = e.message ?: e.javaClass.simpleName
                                    null
                                }
                                if (viewer != null) {
                                    app.aniListAuthManager.saveTokenAndProfile(
                                        accessToken = token,
                                        userId = viewer.id,
                                        username = viewer.name,
                                        avatarUrl = viewer.avatarUrl,
                                        bannerUrl = viewer.bannerUrl
                                    )
                                    val importCount = runCatching {
                                        app.trackerRepository.importAniListLibrary().getOrDefault(0)
                                    }.getOrDefault(0)
                                    android.widget.Toast.makeText(
                                        this@MainActivity,
                                        if (importCount > 0) "Connected as ${viewer.name} • Synced $importCount anime"
                                        else "Connected to AniList as ${viewer.name}",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                    navController.navigate(Screen.Tracker.route) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    val reason = viewerError?.takeIf { it.isNotBlank() }
                                        ?: app.aniListTrackerApi.lastError?.takeIf { it.isNotBlank() }
                                        ?: "Unknown error"
                                    android.widget.Toast.makeText(
                                        this@MainActivity,
                                        "AniList login failed ($reason). Please try again.",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    }
                    LaunchedEffect(pendingShareTarget) {
                        val target = pendingShareTarget
                        if (target != null) {
                            pendingShareTarget = null
                            val (rawType, mediaId) = target
                            if (mediaId.startsWith("reanime:", ignoreCase = true) ||
                                (rawType.equals("anime", ignoreCase = true) && mediaId.contains(":"))
                            ) {
                                val reanimeId = mediaId.removePrefix("reanime:")
                                navController.navigate(Screen.ReAnimeDetails.createRoute(reanimeId)) {
                                    launchSingleTop = true
                                }
                            } else if (mediaId.startsWith("yoturkish:", ignoreCase = true) ||
                                rawType.equals("yoturkish", ignoreCase = true)
                            ) {
                                val ytSlug = mediaId.removePrefix("yoturkish:").substringBefore(":ep:").trim('/')
                                navController.navigate(Screen.YoTurkishDetails.createRoute(ytSlug)) {
                                    launchSingleTop = true
                                }
                            } else {
                                val mediaType = when (rawType.lowercase()) {
                                    "movie" -> "MOVIE"
                                    "anime" -> "ANIME"
                                    else -> "SERIES"
                                }
                                navController.navigate(Screen.Details.createRoute(mediaId, mediaType)) {
                                    launchSingleTop = true
                                }
                            }
                        }
                    }
                    LaunchedEffect(pendingSharedMediaUrl) {
                        val sharedUrl = pendingSharedMediaUrl
                        if (!sharedUrl.isNullOrBlank()) {
                            pendingSharedMediaUrl = null
                            if (sharedUrl.contains("open.spotify.com", ignoreCase = true) ||
                                sharedUrl.contains("spotify.link", ignoreCase = true) ||
                                sharedUrl.contains("music.youtube.com", ignoreCase = true)
                            ) {
                                navController.navigate(Screen.MusicDownloader.createRoute(sharedUrl)) {
                                    launchSingleTop = true
                                }
                            } else {
                                val detectedPlatform = com.sumanonline.sumanmovies.data.remote.downloader.YtdlLolClient.detectPlatformId(sharedUrl)
                                if (detectedPlatform == "linkedin" ||
                                    sharedUrl.contains("linkedin.com", ignoreCase = true) ||
                                    sharedUrl.contains("lnkd.in", ignoreCase = true)
                                ) {
                                    navController.navigate(Screen.LinkedInDownloader.createRoute(sharedUrl)) {
                                        launchSingleTop = true
                                    }
                                } else {
                                    val isShorts = detectedPlatform == "youtube_shorts"
                                    navController.navigate(
                                        Screen.YouTubeDownloader.createRoute(
                                            isShorts = isShorts,
                                            prefillUrl = sharedUrl,
                                            platformId = detectedPlatform
                                        )
                                    ) {
                                        launchSingleTop = true
                                    }
                                }
                            }
                        }
                    }
                    LaunchedEffect(pendingTrackerEntry) {
                        pendingTrackerEntry?.let { id ->
                            pendingTrackerEntry = null
                            if (app.trackerRepository.observeEntryById(id).first() != null) {
                                navController.navigate(Screen.TrackerDetails.createRoute(id)) { launchSingleTop = true }
                            }
                        }
                    }
                    LaunchedEffect(pendingMusicPlayer) {
                        if (pendingMusicPlayer) {
                            pendingMusicPlayer = false
                            if (navController.currentDestination?.route != Screen.MusicPlayer.route) {
                                navController.navigate(Screen.MusicPlayer.route) {
                                    launchSingleTop = true
                                }
                            }
                        }
                    }
                    AppNavigation(
                        navController = navController,
                        repository = repo,
                        homeViewModel = homeViewModel,
                        catalogViewModel = catalogViewModel,
                        activityViewModel = activityViewModel,
                        libraryViewModel = libraryViewModel,
                        profileViewModel = profileViewModel,
                        settingsViewModel = settingsViewModel,
                        customizationViewModel = customizationViewModel,
                        externalAudioRequest = pendingExternalAudio,
                        onExternalAudioHandled = { pendingExternalAudio = null }
                    )
                    if (showNotificationDialog) {
                        AlertDialog(
                            onDismissRequest = { showNotificationDialog = false },
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            },
                            title = {
                                Text(text = "Enable Notifications")
                            },
                            text = {
                                Text(
                                    text = "Notifications are currently turned off. Allow them to get download progress, new episode alerts, and app update notifications.",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showNotificationDialog = false
                                        if (!openSettingsForNotification && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            openAppNotificationSettings(this@MainActivity)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    )
                                ) {
                                    Text(text = if (openSettingsForNotification) "Open Settings" else "Allow")
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showNotificationDialog = false }) {
                                    Text(text = "Not now")
                                }
                            }
                        )
                    }
                    if (settingsState.showUpdateDialog && settingsState.updateInfo != null) {
                        com.sumanonline.sumanmovies.ui.components.UpdateAvailableDialog(
                            info = settingsState.updateInfo!!,
                            accent = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                            onDismiss = { settingsViewModel.dismissUpdateDialog() },
                            onDownloadNow = { settingsViewModel.startUpdateDownload(this@MainActivity) },
                            downloadProgress = settingsState.updateDownloadProgress,
                            onPauseResume = { settingsViewModel.togglePauseResumeUpdateDownload() },
                            onInstallNow = { settingsViewModel.installDownloadedUpdate(this@MainActivity) }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        if (intent?.action == com.sumanonline.sumanmovies.data.tracker.TrackerReleaseJob.OPEN) {
            pendingTrackerEntry = intent.getStringExtra("trackerId")
            intent.action = null
            return
        }
        if (intent?.action == MusicPlaybackService.ACTION_OPEN_PLAYER) {
            pendingMusicPlayer = true
            intent.action = null
            return
        }
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
            val urlMatch = Regex("""https?://[^\s"'<>]+""", RegexOption.IGNORE_CASE).find(sharedText)?.value
            if (!urlMatch.isNullOrBlank()) {
                pendingSharedMediaUrl = urlMatch.trimEnd('.', ',', ';', ')')
                return
            }
        }
        val data = intent?.data ?: return
        val scheme = data.scheme?.lowercase() ?: return

        if (intent.action == Intent.ACTION_VIEW && (scheme == "content" || scheme == "file")) {
            val mimeType = (intent.type ?: runCatching { contentResolver.getType(data) }.getOrNull()).orEmpty().lowercase()
            val extSource = (resolveAudioDisplayName(data) ?: data.lastPathSegment.orEmpty()).lowercase()
            val isAudioExt = listOf(".mp3", ".m4a", ".aac", ".flac", ".wav", ".ogg", ".opus", ".wma", ".amr", ".mid")
                .any { extSource.endsWith(it) }
            if (mimeType.startsWith("audio/") || mimeType == "application/ogg" || isAudioExt) {
                val rawName = resolveAudioDisplayName(data) ?: data.lastPathSegment.orEmpty()
                val cleanTitle = rawName.substringBeforeLast('.').ifBlank { "Audio Track" }
                pendingExternalAudio = data.toString() to cleanTitle
                intent.action = null
                return
            }
        }

        val host = data.host?.lowercase() ?: return

        if (scheme == "sumanmovies" && host == "tv-login") {
            pendingTvLoginUri = data.toString()
            return
        }

        if (scheme == "sumanmovies" && host == "anilist-auth") {
            val fragment = data.fragment.orEmpty()
            val fragToken = fragment.split("&")
                .mapNotNull { part ->
                    val kv = part.split("=", limit = 2)
                    if (kv.size == 2 && kv[0] == "access_token") {
                        runCatching { java.net.URLDecoder.decode(kv[1], "UTF-8") }.getOrDefault(kv[1])
                    } else null
                }
                .firstOrNull()
            val token = fragToken?.takeIf { it.isNotBlank() } ?: data.getQueryParameter("access_token")
            if (!token.isNullOrBlank()) {
                pendingAniListToken = token
            } else if (data.getQueryParameter("error") != null || fragment.contains("error=")) {
                android.widget.Toast.makeText(this, "AniList login cancelled", android.widget.Toast.LENGTH_SHORT).show()
            }
            return
        }

        val isCustomShare = scheme == "sumanmovies" && host == "share"
        val isAppLinkShare = scheme == "https" &&
            host == "sumanmoviesapp.sumanonline.com" &&
            data.path?.startsWith("/share") == true

        if (isCustomShare || isAppLinkShare) {
            val queryId = data.getQueryParameter("id")?.trim()
            val queryType = data.getQueryParameter("type")?.trim()
            val pathSegments = data.pathSegments.filter { it.isNotBlank() }

            val shareIndex = if (isAppLinkShare) pathSegments.indexOfFirst { it.equals("share", ignoreCase = true) } else -1
            val pathType = if (isCustomShare) pathSegments.getOrNull(0) else pathSegments.getOrNull(shareIndex + 1)
            val pathId = if (isCustomShare) pathSegments.getOrNull(1) else pathSegments.getOrNull(shareIndex + 2)

            val resolvedId = queryId?.takeIf { it.isNotBlank() } ?: pathId?.takeIf { it.isNotBlank() }
            val resolvedType = queryType?.takeIf { it.isNotBlank() } ?: pathType?.takeIf { it.isNotBlank() } ?: "movie"

            if (!resolvedId.isNullOrBlank()) {
                pendingShareTarget = resolvedType to resolvedId
            }
        }
    }

    private fun areAppNotificationsAllowed(context: Context): Boolean {
        val managerEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!managerEnabled) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    private fun openAppNotificationSettings(context: Context) {
        val notificationIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        runCatching {
            context.startActivity(notificationIntent)
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                )
            }
        }
    }

    private fun resolveAudioDisplayName(uri: android.net.Uri): String? {
        if (uri.scheme.equals("file", ignoreCase = true)) {
            return uri.path?.let { java.io.File(it).name }
        }
        return runCatching {
            contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx)?.takeIf { it.isNotBlank() } else null
                } else null
            }
        }.getOrNull()
    }
}
