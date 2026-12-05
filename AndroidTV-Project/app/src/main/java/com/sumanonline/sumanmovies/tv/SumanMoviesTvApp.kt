package com.sumanonline.sumanmovies.tv

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.sumanonline.sumanmovies.tv.data.auth.GoogleAuthManager
import com.sumanonline.sumanmovies.tv.data.auth.TvAuthSessionManager
import com.sumanonline.sumanmovies.tv.data.download.AppDownloadManager
import com.sumanonline.sumanmovies.tv.data.local.AppDatabase
import com.sumanonline.sumanmovies.tv.data.local.AppPreferencesManager
import com.sumanonline.sumanmovies.tv.data.remote.animexin.AnimeXinMobileClient
import com.sumanonline.sumanmovies.tv.data.remote.backend.BackendRepository
import com.sumanonline.sumanmovies.tv.data.remote.dramachi.DramachiMobileClient
import com.sumanonline.sumanmovies.tv.data.remote.firebase.FirestoreUserSyncManager
import com.sumanonline.sumanmovies.tv.data.remote.fourkhdhub.FourKHdHubMobileClient
import com.sumanonline.sumanmovies.tv.data.remote.hdhub4u.HDHub4uMobileClient
import com.sumanonline.sumanmovies.tv.data.remote.kmdl.KMDLMobileClient
import com.sumanonline.sumanmovies.tv.data.remote.moviebox.MovieBoxMobileClient
import com.sumanonline.sumanmovies.tv.data.remote.moviesleech.MoviesLeechMobileClient
import com.sumanonline.sumanmovies.tv.data.remote.moviesmod.MoviesModMobileClient
import com.sumanonline.sumanmovies.tv.data.remote.play4u.Play4UMobileClient
import com.sumanonline.sumanmovies.tv.data.remote.reanime.ReAnimeMobileClient
import com.sumanonline.sumanmovies.tv.data.remote.tmdb.TmdbRepository
import com.sumanonline.sumanmovies.tv.data.remote.update.AppUpdateManager
import com.sumanonline.sumanmovies.tv.data.repository.MediaRepository
import com.sumanonline.sumanmovies.tv.data.repository.PlaybackResolver
import com.sumanonline.sumanmovies.tv.data.repository.SearchHistoryManager
import com.sumanonline.sumanmovies.tv.data.repository.ServerSelectionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

class SumanMoviesTvApp : Application(), ImageLoaderFactory {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    lateinit var preferencesManager: AppPreferencesManager
        private set

    val updateManager: AppUpdateManager by lazy { AppUpdateManager() }

    val tmdbRepository: TmdbRepository by lazy {
        TmdbRepository(apiKey = BuildConfig.TMDB_API_KEY)
    }

    val backendRepository: BackendRepository by lazy {
        BackendRepository(baseUrl = BuildConfig.BACKEND_BASE_URL)
    }

    val movieBoxClient: MovieBoxMobileClient by lazy {
        MovieBoxMobileClient(backendRepository)
    }

    val fourKHdHubClient: FourKHdHubMobileClient by lazy { FourKHdHubMobileClient() }

    val hdHub4uClient: HDHub4uMobileClient by lazy { HDHub4uMobileClient() }

    val play4UClient: Play4UMobileClient by lazy { Play4UMobileClient() }

    val kmdlClient: KMDLMobileClient by lazy { KMDLMobileClient() }

    val moviesLeechClient: MoviesLeechMobileClient by lazy { MoviesLeechMobileClient() }

    val moviesModClient: MoviesModMobileClient by lazy { MoviesModMobileClient() }

    val animeXinClient: AnimeXinMobileClient by lazy { AnimeXinMobileClient() }

    val reAnimeClient: ReAnimeMobileClient by lazy { ReAnimeMobileClient() }

    val dramachiClient: DramachiMobileClient by lazy { DramachiMobileClient() }

    val downloadManager: AppDownloadManager by lazy {
        AppDownloadManager(this, database.downloadDao(), preferencesManager)
    }

    val serverSelectionManager: ServerSelectionManager by lazy { ServerSelectionManager(this) }

    val searchHistoryManager: SearchHistoryManager by lazy { SearchHistoryManager(this) }

    val playbackResolver: PlaybackResolver by lazy {
        PlaybackResolver(
            backendRepo = backendRepository,
            movieBoxClient = movieBoxClient,
            fourKHdHubClient = fourKHdHubClient,
            hdHub4uClient = hdHub4uClient,
            play4UClient = play4UClient,
            kmdlClient = kmdlClient,
            moviesLeechClient = moviesLeechClient,
            moviesModClient = moviesModClient,
            animeXinClient = animeXinClient
        )
    }

    val googleAuthManager: GoogleAuthManager by lazy { GoogleAuthManager(this) }

    val tvAuthSessionManager: TvAuthSessionManager by lazy {
        TvAuthSessionManager(this, googleAuthManager)
    }

    val userSyncManager: FirestoreUserSyncManager by lazy {
        FirestoreUserSyncManager(
            context = this,
            database = database,
            preferencesManager = preferencesManager,
            searchHistoryManager = searchHistoryManager,
            serverSelectionManager = serverSelectionManager
        )
    }

    val mediaRepository: MediaRepository by lazy {
        MediaRepository(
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
            moviesLeechClient = moviesLeechClient,
            moviesModClient = moviesModClient,
            animeXinClient = animeXinClient,
            reAnimeClient = reAnimeClient,
            dramachiClient = dramachiClient,
            userSyncManager = userSyncManager
        )
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        instance = this
        preferencesManager = AppPreferencesManager(this)
        appScope.launch {
            userSyncManager.onDeviceAccessRevoked = {
                appScope.launch {
                    googleAuthManager.signOut()
                    userSyncManager.onUserSignedOut(clearLocalActivity = false)
                }
            }
            googleAuthManager.currentUser.collectLatest { authUser ->
                userSyncManager.onAuthStateChanged(authUser)
            }
        }
    }

    override fun newImageLoader(): ImageLoader {
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                val host = request.url.host
                val newRequestBuilder = request.newBuilder()
                if (host.contains("animexin.dev")) {
                    newRequestBuilder.header(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
                    )
                    newRequestBuilder.header("Referer", "https://animexin.dev/")
                }
                chain.proceed(newRequestBuilder.build())
            }
            .build()

        return ImageLoader.Builder(this)
            .okHttpClient(okHttpClient)
            .crossfade(true)
            .build()
    }

    companion object {
        private lateinit var instance: SumanMoviesTvApp

        fun get(): SumanMoviesTvApp = instance

        fun get(context: Context): SumanMoviesTvApp =
            context.applicationContext as SumanMoviesTvApp
    }
}
