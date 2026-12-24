package com.sumanonline.sumanmovies

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import java.lang.ref.WeakReference
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.sumanonline.sumanmovies.data.auth.GoogleAuthManager
import com.sumanonline.sumanmovies.data.download.AppDownloadManager
import com.sumanonline.sumanmovies.data.local.AppDatabase
import com.sumanonline.sumanmovies.data.local.AppPreferencesManager
import com.sumanonline.sumanmovies.data.remote.animexin.AnimeXinMobileClient
import com.sumanonline.sumanmovies.data.remote.backend.BackendRepository
import com.sumanonline.sumanmovies.data.remote.firebase.FirestoreUserSyncManager
import com.sumanonline.sumanmovies.data.remote.fourkhdhub.FourKHdHubMobileClient
import com.sumanonline.sumanmovies.data.remote.hdhub4u.HDHub4uMobileClient
import com.sumanonline.sumanmovies.data.remote.histream.HiStreamMobileClient
import com.sumanonline.sumanmovies.data.remote.kmdl.KMDLMobileClient
import com.sumanonline.sumanmovies.data.remote.moviebox.MovieBoxMobileClient
import com.sumanonline.sumanmovies.data.remote.play4u.Play4UMobileClient
import com.sumanonline.sumanmovies.data.remote.tmdb.TmdbRepository
import com.sumanonline.sumanmovies.data.remote.vegamoviez.VegaMoviezMobileClient
import com.sumanonline.sumanmovies.data.remote.update.AppUpdateManager
import com.sumanonline.sumanmovies.data.remote.anilist.AniListAuthManager
import com.sumanonline.sumanmovies.data.remote.anilist.AniListTrackerApi
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.data.repository.PlaybackResolver
import com.sumanonline.sumanmovies.data.repository.ServerSelectionManager
import com.sumanonline.sumanmovies.data.tracker.FirestoreTrackerSyncManager
import com.sumanonline.sumanmovies.data.tracker.PlaybackTrackingCoordinator
import com.sumanonline.sumanmovies.data.tracker.TrackerPreferencesManager
import com.sumanonline.sumanmovies.data.tracker.TrackerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class SumanMoviesApp : Application(), ImageLoaderFactory {

    lateinit var database: AppDatabase
        private set

    lateinit var preferencesManager: AppPreferencesManager
        private set

    lateinit var updateManager: AppUpdateManager
        private set

    lateinit var tmdbRepository: TmdbRepository
        private set

    lateinit var backendRepository: BackendRepository
        private set

    lateinit var movieBoxClient: MovieBoxMobileClient
        private set

    lateinit var fourKHdHubClient: FourKHdHubMobileClient
        private set

    lateinit var hdHub4uClient: HDHub4uMobileClient
        private set

    lateinit var play4UClient: Play4UMobileClient
        private set

    lateinit var kmdlClient: KMDLMobileClient
        private set

    lateinit var animeXinClient: AnimeXinMobileClient
        private set

    lateinit var hiStreamClient: HiStreamMobileClient
        private set

    lateinit var vegaMoviezClient: VegaMoviezMobileClient
        private set

    lateinit var downloadManager: AppDownloadManager
        private set

    lateinit var serverSelectionManager: ServerSelectionManager
        private set

    lateinit var playbackResolver: PlaybackResolver
        private set

    lateinit var googleAuthManager: GoogleAuthManager
        private set

    lateinit var userSyncManager: FirestoreUserSyncManager
        private set

    lateinit var mediaRepository: MediaRepository
        private set

    lateinit var trackerPreferencesManager: TrackerPreferencesManager
        private set

    lateinit var aniListAuthManager: AniListAuthManager
        private set

    lateinit var aniListTrackerApi: AniListTrackerApi
        private set

    lateinit var trackerRepository: TrackerRepository
        private set

    lateinit var firestoreTrackerSyncManager: FirestoreTrackerSyncManager
        private set

    lateinit var playbackTrackingCoordinator: PlaybackTrackingCoordinator
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var currentActivityRef: WeakReference<Activity>? = null

    fun getCurrentActivity(): Activity? = currentActivityRef?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }

    override fun onCreate() {
        super.onCreate()
        instance = this

        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
                currentActivityRef = WeakReference(activity)
            }
            override fun onActivityStarted(activity: Activity) {
                currentActivityRef = WeakReference(activity)
            }
            override fun onActivityResumed(activity: Activity) {
                currentActivityRef = WeakReference(activity)
            }
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivityStopped(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {
                if (currentActivityRef?.get() == activity) {
                    currentActivityRef = null
                }
            }
        })

        database = AppDatabase.getInstance(this)
        preferencesManager = AppPreferencesManager(this)
        com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.init(this, BuildConfig.BACKEND_BASE_URL)
        appScope.launch(Dispatchers.IO) {
            com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.syncIfNeeded()
        }
        updateManager = AppUpdateManager()
        tmdbRepository = TmdbRepository(apiKey = BuildConfig.TMDB_API_KEY)
        backendRepository = BackendRepository(baseUrl = BuildConfig.BACKEND_BASE_URL)
        movieBoxClient = MovieBoxMobileClient(backendRepository)
        fourKHdHubClient = FourKHdHubMobileClient()
        hdHub4uClient = HDHub4uMobileClient()
        play4UClient = Play4UMobileClient()
        kmdlClient = KMDLMobileClient()
        animeXinClient = AnimeXinMobileClient()
        hiStreamClient = HiStreamMobileClient()
        vegaMoviezClient = VegaMoviezMobileClient()
        downloadManager = AppDownloadManager(this, database.downloadDao(), preferencesManager)
        serverSelectionManager = ServerSelectionManager(this)
        val searchHistoryManager = com.sumanonline.sumanmovies.data.repository.SearchHistoryManager(this)
        googleAuthManager = GoogleAuthManager(this)
        userSyncManager = FirestoreUserSyncManager(
            database = database,
            preferencesManager = preferencesManager,
            searchHistoryManager = searchHistoryManager,
            serverSelectionManager = serverSelectionManager
        )
        appScope.launch {
            googleAuthManager.currentUser.collectLatest { authUser ->
                userSyncManager.onAuthStateChanged(authUser)
            }
        }
        playbackResolver = PlaybackResolver(
            backendRepo = backendRepository,
            movieBoxClient = movieBoxClient,
            fourKHdHubClient = fourKHdHubClient,
            hdHub4uClient = hdHub4uClient,
            play4UClient = play4UClient,
            kmdlClient = kmdlClient,
            animeXinClient = animeXinClient,
            hiStreamClient = hiStreamClient,
            vegaMoviezClient = vegaMoviezClient
        )
        mediaRepository = MediaRepository(
            database = database,
            tmdbRepo = tmdbRepository,
            backendRepo = backendRepository,
            movieBoxClient = movieBoxClient,
            fourKHdHubClient = fourKHdHubClient,
            hdHub4uClient = hdHub4uClient,
            play4UClient = play4UClient,
            downloadManager = downloadManager,
            serverSelectionManager = serverSelectionManager,
            playbackResolver = playbackResolver,
            searchHistoryManager = searchHistoryManager,
            kmdlClient = kmdlClient,
            animeXinClient = animeXinClient,
            hiStreamClient = hiStreamClient,
            vegaMoviezClient = vegaMoviezClient,
            userSyncManager = userSyncManager,
            preferencesManager = preferencesManager
        )
        trackerPreferencesManager = TrackerPreferencesManager(this)
        aniListAuthManager = AniListAuthManager(this)
        appScope.launch(Dispatchers.IO) {
            aniListAuthManager.fetchClientIdFromBackend()
        }
        aniListTrackerApi = AniListTrackerApi()
        firestoreTrackerSyncManager = FirestoreTrackerSyncManager(
            trackerDao = database.trackerDao(),
            googleAuthManager = googleAuthManager
        )
        trackerRepository = TrackerRepository(
            trackerDao = database.trackerDao(),
            watchHistoryDao = database.watchHistoryDao(),
            tmdbRepository = tmdbRepository,
            aniListApi = aniListTrackerApi,
            aniListAuthManager = aniListAuthManager,
            googleAuthManager = googleAuthManager,
            preferencesManager = trackerPreferencesManager,
            cloudSync = firestoreTrackerSyncManager
        )
        playbackTrackingCoordinator = PlaybackTrackingCoordinator(trackerRepository)
        appScope.launch {
            trackerPreferencesManager.state.collectLatest {
                com.sumanonline.sumanmovies.data.tracker.TrackerReleaseJob.schedule(this@SumanMoviesApp)
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        val dispatcher = okhttp3.Dispatcher().apply {
            maxRequests = 64
            maxRequestsPerHost = 24
        }
        val okHttpClient = okhttp3.OkHttpClient.Builder()
            .dispatcher(dispatcher)
            .connectionPool(okhttp3.ConnectionPool(16, 5, java.util.concurrent.TimeUnit.MINUTES))
            .connectTimeout(10, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(15, java.util.concurrent.TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request()
                val host = request.url.host
                val newRequestBuilder = request.newBuilder()
                val animeXinHost = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getHost("AnimeXin")
                val xPrimeHubHost = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getHost("XPrimeHub")
                if ((animeXinHost.isNotBlank() && host.contains(animeXinHost, ignoreCase = true)) || host.contains("animexin", ignoreCase = true)) {
                    newRequestBuilder.header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                    val ref = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("AnimeXin", keepTrailingSlash = true)
                    if (ref.isNotBlank()) newRequestBuilder.header("Referer", ref)
                } else if (host.contains("imgbb.fit", ignoreCase = true) || (xPrimeHubHost.isNotBlank() && host.contains(xPrimeHubHost, ignoreCase = true)) || host.contains("xprimehub", ignoreCase = true)) {
                    newRequestBuilder.header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36")
                    val ref = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("XPrimeHub", keepTrailingSlash = true)
                    if (ref.isNotBlank()) newRequestBuilder.header("Referer", ref)
                }
                chain.proceed(newRequestBuilder.build())
            }
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(okHttpClient)
            .memoryCache {
                coil.memory.MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                coil.disk.DiskCache.Builder()
                    .directory(cacheDir.resolve("image_cache"))
                    .maxSizeBytes(250L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .allowHardware(true)
            .crossfade(120)
            .build()
    }

    companion object {
        private lateinit var instance: SumanMoviesApp

        fun get(): SumanMoviesApp = instance

        fun get(context: Context): SumanMoviesApp =
            context.applicationContext as SumanMoviesApp
    }
}
