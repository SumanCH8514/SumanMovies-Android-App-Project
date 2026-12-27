package com.sumanonline.sumanmovies.data.repository

import com.sumanonline.sumanmovies.data.remote.allmovieshub.AllMoviesHubClient
import com.sumanonline.sumanmovies.data.download.AppDownloadManager
import com.sumanonline.sumanmovies.data.local.AppDatabase
import com.sumanonline.sumanmovies.data.remote.tmdb.matchDetails
import com.sumanonline.sumanmovies.data.local.entities.DownloadEntity
import com.sumanonline.sumanmovies.data.local.entities.FavoriteEntity
import com.sumanonline.sumanmovies.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaDetails
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ReAnimeAnimeDetails
import com.sumanonline.sumanmovies.data.models.ReAnimeGenre
import com.sumanonline.sumanmovies.data.models.ReAnimePlaybackInfo
import com.sumanonline.sumanmovies.data.models.ReAnimeServerOption
import com.sumanonline.sumanmovies.data.models.AnimeXinGenre
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.models.ServerState
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.data.models.SubtitleTrack
import com.sumanonline.sumanmovies.data.models.TvChannel
import com.sumanonline.sumanmovies.data.remote.animexin.AnimeXinDetails
import com.sumanonline.sumanmovies.data.remote.animexin.AnimeXinMobileClient
import com.sumanonline.sumanmovies.data.remote.backend.BackendRepository
import com.sumanonline.sumanmovies.data.remote.dramachi.DramachiMobileClient
import com.sumanonline.sumanmovies.data.remote.fourkhdhub.FourKHdHubMobileClient
import com.sumanonline.sumanmovies.data.remote.hdhub4u.HDHub4uMobileClient
import com.sumanonline.sumanmovies.data.remote.histream.HiStreamMobileClient
import com.sumanonline.sumanmovies.data.remote.histream.HiStreamPlatform
import com.sumanonline.sumanmovies.data.models.MediaSegment
import com.sumanonline.sumanmovies.data.remote.kmdl.KMDLMobileClient
import com.sumanonline.sumanmovies.data.remote.moviebox.MovieBoxMobileClient
import com.sumanonline.sumanmovies.data.remote.play4u.Play4UMobileClient
import com.sumanonline.sumanmovies.data.remote.reanime.ReAnimeMobileClient
import com.sumanonline.sumanmovies.data.remote.theintrodb.TheIntroDbClient
import com.sumanonline.sumanmovies.data.remote.japanjav.JapanJavDirectoryItem
import com.sumanonline.sumanmovies.data.remote.japanjav.JapanJavFilterGroup
import com.sumanonline.sumanmovies.data.remote.japanjav.JapanJavHomeSection
import com.sumanonline.sumanmovies.data.remote.japanjav.JapanJavMobileClient
import com.sumanonline.sumanmovies.data.remote.kissjav.KissJavFilterGroup
import com.sumanonline.sumanmovies.data.remote.kissjav.KissJavHomeSection
import com.sumanonline.sumanmovies.data.remote.kissjav.KissJavMobileClient
import com.sumanonline.sumanmovies.data.remote.xprimehub.XPrimeHubFilterCatalog
import com.sumanonline.sumanmovies.data.remote.xprimehub.XPrimeHubMobileClient
import com.sumanonline.sumanmovies.data.remote.tmdb.TmdbRepository
import com.sumanonline.sumanmovies.data.remote.firebase.FirestoreUserSyncManager
import android.util.LruCache
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class MediaRepository(
    private val database: AppDatabase,
    private val tmdbRepo: TmdbRepository,
    private val backendRepo: BackendRepository,
    private val movieBoxClient: MovieBoxMobileClient,
    private val fourKHdHubClient: FourKHdHubMobileClient,
    private val hdHub4uClient: HDHub4uMobileClient,
    private val play4UClient: Play4UMobileClient,
    private val downloadManager: AppDownloadManager,
    private val serverSelectionManager: ServerSelectionManager,
    private val playbackResolver: PlaybackResolver,
    private val searchHistoryManager: SearchHistoryManager? = null,
    private val kmdlClient: KMDLMobileClient = KMDLMobileClient(),

    private val animeXinClient: AnimeXinMobileClient = AnimeXinMobileClient(),
    private val reAnimeClient: ReAnimeMobileClient = ReAnimeMobileClient(),
    private val dramachiClient: DramachiMobileClient = DramachiMobileClient(),
    private val hiStreamClient: HiStreamMobileClient = HiStreamMobileClient(),
    private val vegaMoviezClient: com.sumanonline.sumanmovies.data.remote.vegamoviez.VegaMoviezMobileClient = com.sumanonline.sumanmovies.data.remote.vegamoviez.VegaMoviezMobileClient(),
    private val xPrimeHubClient: XPrimeHubMobileClient = XPrimeHubMobileClient(),
    private val japanJavClient: JapanJavMobileClient = JapanJavMobileClient(),
    private val kissJavClient: KissJavMobileClient = KissJavMobileClient(),
    private val theIntroDbClient: TheIntroDbClient = TheIntroDbClient(),
    private val userSyncManager: FirestoreUserSyncManager? = null,
    private val preferencesManager: com.sumanonline.sumanmovies.data.local.AppPreferencesManager? = null
) {
    private val searchCache = LruCache<String, Pair<Long, List<MediaItem>>>(60)
    private val detailsCache = LruCache<String, Pair<Long, MediaDetails>>(120)
    private val detailsTtlMs = 15 * 60 * 1000L
    private val searchTtlMs = 5 * 60 * 1000L
    private val play4uSearchCache = LruCache<String, Pair<Long, List<MediaItem>>>(50)
    private val movieBoxSearchCache = LruCache<String, Pair<Long, List<MediaItem>>>(50)
    private val tmdbArtworkCache = LruCache<String, Pair<String?, String?>>(1500)
    private val aniListClient = com.sumanonline.sumanmovies.data.remote.anilist.AniListAnimeClient()

    fun clearSearchCache() {
        synchronized(searchCache) { searchCache.evictAll() }
        synchronized(play4uSearchCache) { play4uSearchCache.evictAll() }
        synchronized(movieBoxSearchCache) { movieBoxSearchCache.evictAll() }
        synchronized(tmdbArtworkCache) { tmdbArtworkCache.evictAll() }
    }
    fun getSearchHistory(): List<String> = searchHistoryManager?.getSearchHistory() ?: emptyList()
    fun addSearchQuery(query: String) {
        searchHistoryManager?.addSearchQuery(query)
        userSyncManager?.syncSearchQueryAdded(query)
    }
    fun removeSearchQuery(query: String) {
        searchHistoryManager?.removeSearchQuery(query)
        userSyncManager?.syncSearchQueryRemoved(query)
    }
    fun clearSearchHistory() {
        searchHistoryManager?.clearSearchHistory()
        userSyncManager?.clearSearchHistory()
    }
    private val historyExcludedKeys = setOf(
        "xprimehub",
        "japanjav",
        "kissjav",
        "koreajav",
        "xmela",
        "kantotero",
        "hentaimama",
        "mmsbunny",
        "ytdl",
        "youtube",
        "youtube_shorts",
        "youtubeshorts",
        "instagram",
        "facebook",
        "twitter",
        "whatsapp",
        "whatsapp_status",
        "whatsappstatus",
        "linkedin",
        "music",
        "spotify",
        "app_update"
    )

    private fun shouldExcludeFromHistory(mediaId: String, providerName: String?): Boolean {
        val lowerId = mediaId.trim().lowercase()
        if (lowerId == "app_update" || historyExcludedKeys.any { lowerId.startsWith("$it:") }) {
            return true
        }
        val normalizedProvider = providerName
            ?.trim()
            ?.lowercase()
            ?.replace(" ", "")
            ?.replace("_", "")
            .orEmpty()
        return normalizedProvider.isNotEmpty() && normalizedProvider in historyExcludedKeys
    }

    fun getContinueWatchingFlow(): Flow<List<WatchHistoryEntity>> {
        return database.watchHistoryDao().getContinueWatching().map { list ->
            list.filterNot { shouldExcludeFromHistory(it.mediaId, it.providerName) }
                .distinctBy { it.mediaId }
        }
    }

    fun getContinueWatchingByProviderFlow(
        providerKey: String,
        mediaIdPrefix: String = providerKey.lowercase()
    ): Flow<List<WatchHistoryEntity>> {
        val cleanKey = providerKey.trim().lowercase()
        val cleanPrefix = "${mediaIdPrefix.trim().lowercase()}:"
        return database.watchHistoryDao().getContinueWatching().map { list ->
            list.filter { entity ->
                !shouldExcludeFromHistory(entity.mediaId, entity.providerName) && (
                    entity.mediaId.startsWith(cleanPrefix, ignoreCase = true) ||
                        entity.providerName?.trim()?.lowercase() == cleanKey
                    )
            }.distinctBy { it.mediaId }
        }
    }

    fun getAllHistoryFlow(): Flow<List<WatchHistoryEntity>> {
        return database.watchHistoryDao().getAllHistory().map { list ->
            list.filterNot { shouldExcludeFromHistory(it.mediaId, it.providerName) }
        }
    }

    fun getCompletedHistoryFlow(): Flow<List<WatchHistoryEntity>> {
        return database.watchHistoryDao().getCompleted().map { list ->
            list.filterNot { shouldExcludeFromHistory(it.mediaId, it.providerName) }
        }
    }

    suspend fun saveWatchProgress(
        mediaId: String,
        title: String,
        mediaType: MediaType,
        posterUrl: String?,
        season: Int = 1,
        episode: Int = 1,
        positionMs: Long,
        durationMs: Long,
        backdropUrl: String? = null,
        stillUrl: String? = null,
        providerName: String? = null,
        providerDataType: String? = null
    ) {
        if (shouldExcludeFromHistory(mediaId, providerName)) {
            return
        }
        val isCompleted = durationMs > 0 && positionMs >= (durationMs * 0.95)
        val cleanBase = title
            .replace(Regex("""(?i)\s*-\s*s\d+e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*s\d+e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*-\s*season\s*\d+.*$"""), "")
            .trim()
            .ifBlank { title }
        val isSeries = mediaType == MediaType.SERIES || mediaType == MediaType.ANIME || mediaType == MediaType.DRAMA
        val resolvedTitle = if (isSeries) "$cleanBase - S${season}E${episode}" else title
        val existing = database.watchHistoryDao().getProgress("$mediaId:s${season}e${episode}")
        val finalBackdrop = backdropUrl ?: existing?.backdropUrl
        val finalStill = stillUrl ?: existing?.stillUrl
        val entity = WatchHistoryEntity(
            id = "$mediaId:s${season}e${episode}",
            mediaId = mediaId,
            title = resolvedTitle,
            mediaType = mediaType.name,
            posterUrl = posterUrl ?: existing?.posterUrl,
            backdropUrl = finalBackdrop,
            stillUrl = finalStill,
            seasonNumber = season,
            episodeNumber = episode,
            positionMs = positionMs,
            durationMs = durationMs,
            isCompleted = isCompleted,
            providerName = providerName?.takeIf { it.isNotBlank() } ?: existing?.providerName,
            providerDataType = providerDataType?.takeIf { it.isNotBlank() } ?: existing?.providerDataType
        )
        database.watchHistoryDao().insertOrUpdate(entity)
        userSyncManager?.syncWatchProgress(entity)
    }

    suspend fun getWatchProgress(id: String): WatchHistoryEntity? {
        return database.watchHistoryDao().getProgress(id)
    }

    suspend fun getLatestProgressForMedia(mediaId: String): WatchHistoryEntity? {
        return database.watchHistoryDao().getLatestProgressForMedia(mediaId)
    }

    suspend fun resetWatchProgress(id: String) {
        val existing = database.watchHistoryDao().getProgress(id)
        if (existing != null) {
            val updated = existing.copy(
                positionMs = 0L,
                isCompleted = false,
                lastWatchedTimestamp = System.currentTimeMillis()
            )
            database.watchHistoryDao().insertOrUpdate(updated)
            userSyncManager?.syncWatchProgress(updated, forceImmediate = true)
        }
    }

    suspend fun markCompleted(id: String, completed: Boolean) {
        database.watchHistoryDao().markCompleted(id, completed)
        database.watchHistoryDao().getProgress(id)?.let {
            userSyncManager?.syncWatchProgress(it, forceImmediate = true)
        }
    }

    suspend fun clearContinueWatching() {
        database.watchHistoryDao().clearContinueWatching()
        userSyncManager?.clearContinueWatching()
    }

    suspend fun removeContinueWatchingItem(id: String, mediaId: String = "") {
        val cleanMediaId = mediaId.ifBlank { id.substringBefore(":") }
        database.watchHistoryDao().deleteContinueWatchingByMedia(id, cleanMediaId)
        userSyncManager?.removeContinueWatchingByMedia(cleanMediaId)
    }

    suspend fun markContinueWatchingCompleted(id: String, mediaId: String = "") {
        val cleanMediaId = mediaId.ifBlank { id.substringBefore(":") }
        database.watchHistoryDao().markMediaCompleted(id, cleanMediaId)
        userSyncManager?.markContinueWatchingCompletedByMedia(cleanMediaId)
    }

    suspend fun deleteWatchProgress(id: String) {
        database.watchHistoryDao().deleteById(id)
        userSyncManager?.deleteWatchHistoryEntry(id)
    }

    suspend fun removeHistory(id: String) {
        deleteWatchProgress(id)
    }

    suspend fun clearHistory() {
        database.watchHistoryDao().clearAll()
        userSyncManager?.clearAllWatchHistory()
    }

    fun getFavoritesFlow(): Flow<List<FavoriteEntity>> {
        return database.favoriteDao().getAllFavorites()
    }

    fun isFavoriteFlow(id: String): Flow<Boolean> {
        return database.favoriteDao().isFavoriteFlow(id)
    }

    suspend fun toggleFavorite(item: MediaItem) {
        val exists = database.favoriteDao().getFavoriteById(item.id) != null
        if (exists) {
            database.favoriteDao().deleteById(item.id)
            userSyncManager?.syncFavoriteRemoved(item.id)
        } else {
            val entity = FavoriteEntity(
                id = item.id,
                title = item.title,
                mediaType = item.mediaType.name,
                posterUrl = item.posterUrl,
                year = item.year,
                rating = item.rating
            )
            database.favoriteDao().insert(entity)
            userSyncManager?.syncFavoriteAdded(entity)
        }
    }

    fun getDownloadsFlow(): Flow<List<DownloadEntity>> {
        return downloadManager.getDownloadsFlow()
    }

    fun getDownloadProgressFlow() = downloadManager.progressFlow

    fun getCompletedDownloadsCountFlow(): Flow<Int> = downloadManager.getCompletedDownloadsCountFlow()

    fun getTotalDownloadsCountFlow(): Flow<Int> = downloadManager.getTotalDownloadsCountFlow()

    suspend fun startDownload(
        item: MediaItem,
        stream: StreamSource,
        episode: Episode? = null
    ): Long {
        val resolvedYear = if (!item.year.isNullOrBlank()) {
            item.year
        } else {
            itemCache[item.id]?.year
        }
        val enrichedItem = if (resolvedYear != null && item.year != resolvedYear) {
            item.copy(year = resolvedYear)
        } else {
            item
        }
        val downloadId = downloadManager.enqueueDownload(enrichedItem, stream, episode)
        userSyncManager?.logDownloadStarted(enrichedItem.id, enrichedItem.title, stream.quality)
        return downloadId
    }

    suspend fun enqueueAppUpdateDownload(
        info: com.sumanonline.sumanmovies.data.remote.update.AppUpdateInfo
    ): String {
        return downloadManager.enqueueAppUpdateDownload(info)
    }

    suspend fun fetchHlsVariants(url: String, headers: Map<String, String>) =
        downloadManager.fetchHlsVariants(url, headers)

    suspend fun pauseDownload(id: String) {
        downloadManager.pauseDownload(id)
    }

    suspend fun resumeDownload(id: String) {
        downloadManager.resumeDownload(id)
    }

    suspend fun removeDownload(downloadId: Long) {
        downloadManager.removeDownload(downloadId)
    }

    suspend fun deleteDownloadById(id: String) {
        downloadManager.deleteDownloadById(id)
    }

    suspend fun syncDownloads() {
        downloadManager.checkAndUpdateProgress()
    }

    fun hasSavedServerSelection(mediaId: String): Boolean {
        return serverSelectionManager.hasSavedSelection(mediaId)
    }

    fun getSelectedServer(mediaId: String): StreamingServer {
        return serverSelectionManager.getSelectedServer(mediaId)
    }

    fun getDirectPlayerProvider(): StreamingServer? =
        preferencesManager?.directPlayerProvider?.value

    fun getDirectDownloadProvider(): StreamingServer? =
        preferencesManager?.directDownloadProvider?.value

    fun setSelectedServer(mediaId: String, server: StreamingServer) {
        serverSelectionManager.setSelectedServer(mediaId, server)
        userSyncManager?.syncServerSelection(mediaId, server.id)
    }

    fun getCachedServerState(
        server: StreamingServer,
        title: String,
        season: Int = 1,
        episode: Int = 1,
        providerId: String? = null,
        releaseYear: String? = null
    ): ServerState? {
        return playbackResolver.getCachedServer(server, title, season, episode, providerId, releaseYear)
    }

    suspend fun resolveServer(
        server: StreamingServer,
        title: String,
        season: Int = 1,
        episode: Int = 1,
        providerId: String? = null,
        releaseYear: String? = null,
        forceRefresh: Boolean = false,
        absoluteEpisode: Int? = null
    ): ServerState {
        return playbackResolver.resolveServer(server, title, season, episode, providerId, releaseYear, forceRefresh, absoluteEpisode)
    }

    suspend fun resolveLockerUrl(url: String): StreamSource? {
        return playbackResolver.resolveLockerUrl(url)
    }

    suspend fun resolveHdhub4uMirrors(url: String): List<com.sumanonline.sumanmovies.data.models.StreamMirror> {
        return playbackResolver.resolveHdhub4uMirrors(url)
    }

    suspend fun filterValidPixelDrainStreams(streams: List<StreamSource>): List<StreamSource> {
        return playbackResolver.filterValidPixelDrainStreams(streams)
    }

    suspend fun resolveDownload(source: StreamSource): StreamSource? = withContext(Dispatchers.IO) {
        val candidate = if (source.isLockerUrl || isLockerUrl(source.url)) {
            val direct = resolveLockerUrl(source.url) ?: return@withContext null
            source.copy(
                url = direct.url, headers = direct.headers, format = direct.format,
                codec = direct.codec ?: source.codec, directFile = direct.directFile,
                isLockerUrl = false, isOnline = direct.isOnline,
                sizeBytes = direct.sizeBytes ?: source.sizeBytes,
                sizeFormatted = direct.sizeFormatted ?: source.sizeFormatted
            )
        } else source
        candidate.takeIf {
            it.isOnline && !isLockerUrl(it.url) && it.url.toHttpUrlOrNull() != null &&
                (it.directFile || it.format.equals("HLS", true) || it.url.substringBefore('?').endsWith(".m3u8", true))
        }
    }

    fun isLockerUrl(url: String): Boolean {
        return playbackResolver.isLockerUrl(url)
    }

    suspend fun resolveAllServers(
        title: String,
        season: Int = 1,
        episode: Int = 1,
        providerId: String? = null,
        releaseYear: String? = null,
        isAnime: Boolean = false,
        contentCategory: com.sumanonline.sumanmovies.data.models.ContentCategory? = null
    ): Map<StreamingServer, ServerState> = coroutineScope {
        val effectiveCategory = contentCategory ?: com.sumanonline.sumanmovies.data.models.resolveContentCategory(
            title = title,
            mediaType = if (isAnime) MediaType.ANIME else null,
            id = providerId
        )
        val servers = StreamingServer.getAvailableServers(effectiveCategory)
        val deferreds = servers.associateWith { server ->
            async { resolveServer(server, title, season, episode, providerId, releaseYear) }
        }
        deferreds.mapValues { it.value.await() }
    }

    suspend fun getXPrimeHubFilters(): XPrimeHubFilterCatalog {
        return xPrimeHubClient.getFilterCatalog()
    }

    suspend fun browseXPrimeHub(
        filterUrl: String? = null,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> {
        val result = xPrimeHubClient.browsePaged(filterUrl = filterUrl, page = page)
        result.first.forEach { cacheItem(it) }
        return result
    }

    suspend fun searchXPrimeHub(
        query: String,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> {
        val result = xPrimeHubClient.searchPaged(query = query, page = page)
        result.first.forEach { cacheItem(it) }
        return result
    }

    fun getJapanJavDefaultFilters(): List<JapanJavFilterGroup> {
        return japanJavClient.getDefaultFilterGroups()
    }

    suspend fun getJapanJavFilters(): List<JapanJavFilterGroup> {
        return japanJavClient.getFilterGroups()
    }

    suspend fun getJapanJavHomeSections(): List<JapanJavHomeSection> {
        val sections = japanJavClient.getHomeSections()
        sections.forEach { sec -> sec.items.forEach { cacheItem(it) } }
        return sections
    }

    suspend fun browseJapanJav(
        pathOrUrl: String,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> {
        val result = japanJavClient.browsePaged(pathOrUrl = pathOrUrl, page = page)
        result.first.forEach { cacheItem(it) }
        return result
    }

    suspend fun searchJapanJav(
        query: String,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> {
        val result = japanJavClient.searchPaged(query = query, page = page)
        result.first.forEach { cacheItem(it) }
        return result
    }

    suspend fun getJapanJavDirectory(path: String): List<JapanJavDirectoryItem> {
        return japanJavClient.getDirectoryList(path)
    }

    fun getKissJavDefaultFilters(): List<KissJavFilterGroup> {
        return kissJavClient.getDefaultFilterGroups()
    }

    suspend fun getKissJavFilters(): List<KissJavFilterGroup> {
        return kissJavClient.getFilterGroups()
    }

    suspend fun getKissJavHomeSections(): List<KissJavHomeSection> {
        val sections = kissJavClient.getHomeSections()
        sections.forEach { sec -> sec.items.forEach { cacheItem(it) } }
        return sections
    }

    suspend fun browseKissJav(
        pathOrUrl: String,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> {
        val result = kissJavClient.browsePaged(pathOrUrl = pathOrUrl, page = page)
        result.first.forEach { cacheItem(it) }
        return result
    }

    suspend fun searchKissJav(
        query: String,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> {
        val result = kissJavClient.searchPaged(query = query, page = page)
        result.first.forEach { cacheItem(it) }
        return result
    }

    suspend fun getHomeHeroBanner(): MediaItem? {
        val trending = tmdbRepo.getTrending(1)
        return trending.firstOrNull()
    }

    suspend fun getHeroLogoUrl(item: MediaItem): String? {
        if (!item.logoUrl.isNullOrBlank()) return item.logoUrl
        val tmdbId = item.tmdbId ?: item.id.toIntOrNull() ?: return null
        return tmdbRepo.getLogoUrl(tmdbId, item.mediaType)
    }

    suspend fun getTrending(): List<MediaItem> = tmdbRepo.getTrending(1)
    suspend fun getTrendingMovies(): List<MediaItem> = tmdbRepo.getTrendingMovies(1)
    suspend fun getIndianMovies(): List<MediaItem> = tmdbRepo.getIndianMovies(1)
    suspend fun getPopularMovies(): List<MediaItem> = tmdbRepo.getPopularMovies(1)
    suspend fun getNowPlayingMovies(): List<MediaItem> = tmdbRepo.getNowPlayingMovies(1)
    suspend fun getTopRatedMovies(): List<MediaItem> = tmdbRepo.getTopRatedMovies(1)
    suspend fun getAnimeMovies(): List<MediaItem> = tmdbRepo.getAnimeMovies(1)
    suspend fun getActionAdventureMovies(): List<MediaItem> = tmdbRepo.getActionAdventureMovies(1)
    suspend fun getSciFiFantasyMovies(): List<MediaItem> = tmdbRepo.getSciFiFantasyMovies(1)
    suspend fun getComedyMovies(): List<MediaItem> = tmdbRepo.getComedyMovies(1)
    suspend fun getHorrorThrillerMovies(): List<MediaItem> = tmdbRepo.getHorrorThrillerMovies(1)
    suspend fun getRomanceMovies(): List<MediaItem> = tmdbRepo.getRomanceMovies(1)
    suspend fun getCrimeMysteryMovies(): List<MediaItem> = tmdbRepo.getCrimeMysteryMovies(1)

    suspend fun getTrendingTv(): List<MediaItem> = tmdbRepo.getTrendingTv(1)
    suspend fun getIndianTv(): List<MediaItem> = tmdbRepo.getIndianTv(1)
    suspend fun getHollywoodTv(): List<MediaItem> = tmdbRepo.getHollywoodTv(1)
    suspend fun getKoreanTv(): List<MediaItem> = tmdbRepo.getKoreanTv(1)
    suspend fun getChineseTv(): List<MediaItem> = tmdbRepo.getChineseTv(1)
    suspend fun getTurkishTv(): List<MediaItem> = tmdbRepo.getTurkishTv(1)
    suspend fun getPopularTv(): List<MediaItem> = tmdbRepo.getPopularTv(1)
    suspend fun getAiringTodayTv(): List<MediaItem> = tmdbRepo.getAiringTodayTv(1)
    suspend fun getTopRatedTv(): List<MediaItem> = tmdbRepo.getTopRatedTv(1)
    suspend fun getDramaSeries(): List<MediaItem> = tmdbRepo.getDramaSeries(1)
    suspend fun getCrimeSeries(): List<MediaItem> = tmdbRepo.getCrimeSeries(1)
    suspend fun getComedySeries(): List<MediaItem> = tmdbRepo.getComedySeries(1)
    suspend fun getSciFiFantasySeries(): List<MediaItem> = tmdbRepo.getSciFiFantasySeries(1)
    suspend fun getActionAdventureSeries(): List<MediaItem> = tmdbRepo.getActionAdventureSeries(1)
    suspend fun getMysterySuspenseSeries(): List<MediaItem> = tmdbRepo.getMysterySuspenseSeries(1)

    suspend fun getTrendingAnime(): List<MediaItem> = tmdbRepo.getTrendingAnime(1)
    suspend fun getNewSeasonAnime(): List<MediaItem> = tmdbRepo.getNewSeasonAnime(1)
    suspend fun getPopularAnime(): List<MediaItem> = tmdbRepo.getPopularAnime(1)
    suspend fun getJapaneseAnime(): List<MediaItem> = tmdbRepo.getJapaneseAnime(1)
    suspend fun getChineseAnime(): List<MediaItem> = tmdbRepo.getChineseAnime(1)
    suspend fun getHallOfFameAnime(): List<MediaItem> = tmdbRepo.getHallOfFameAnime(1)
    suspend fun getActionAnime(): List<MediaItem> = tmdbRepo.getActionAnime(1)
    suspend fun getFantasyAnime(): List<MediaItem> = tmdbRepo.getFantasyAnime(1)
    suspend fun getRomanceAnime(): List<MediaItem> = tmdbRepo.getRomanceAnime(1)
    suspend fun getDarkMysteryAnime(): List<MediaItem> = tmdbRepo.getDarkMysteryAnime(1)
    suspend fun getComedyAnime(): List<MediaItem> = tmdbRepo.getComedyAnime(1)
    suspend fun getActionAnimeMovies(): List<MediaItem> = tmdbRepo.getActionAnimeMovies(1)
    suspend fun getFantasyAnimeMovies(): List<MediaItem> = tmdbRepo.getFantasyAnimeMovies(1)
    suspend fun getAnime(): List<MediaItem> = tmdbRepo.getAnime(1)

    suspend fun getAnimeHomeBundle(): com.sumanonline.sumanmovies.data.remote.anilist.AnimeHomeBundle {
        val bundle = aniListClient.fetchAnimeHomeBundle()
        (bundle.latestReleased +
            bundle.top10Trending +
            bundle.hallOfFame +
            bundle.actionPulse +
            bundle.fantasyRealm +
            bundle.pureRomance +
            bundle.darkThrills +
            bundle.comedyZone +
            bundle.actionMovies +
            bundle.fantasyMovies
            ).forEach { cacheItem(it) }
        return bundle
    }

    suspend fun getExploreAnimeCatalog(page: Int, perPage: Int = 24): Triple<List<MediaItem>, Boolean, Int> {
        val res = aniListClient.fetchExploreAnimePage(page, perPage)
        res.first.forEach { cacheItem(it) }
        return res
    }

    suspend fun getKDrama(): List<MediaItem> = tmdbRepo.getKDrama(1)
    suspend fun getChineseDrama(): List<MediaItem> = tmdbRepo.getChineseDrama(1)
    suspend fun getIndianDrama(): List<MediaItem> = tmdbRepo.getIndianDrama(1)
    suspend fun getTurkishDrama(): List<MediaItem> = tmdbRepo.getTurkishDrama(1)
    suspend fun getPakistaniDrama(): List<MediaItem> = tmdbRepo.getPakistaniDrama(1)
    suspend fun getPopularDramas(): List<MediaItem> = tmdbRepo.getPopularDramas(1)
    suspend fun getAsianDramas(): List<MediaItem> = tmdbRepo.getAsianDramas(1)
    suspend fun getLiveTvChannels(): List<MediaItem> = getLiveChannels().map { it.toMediaItem() }

    private var cachedTvChannels: List<TvChannel> = emptyList()
    private var tvChannelsLastFetched: Long = 0L

    suspend fun getLiveChannels(category: String? = null, forceRefresh: Boolean = false): List<TvChannel> {
        val now = System.currentTimeMillis()
        if (!forceRefresh && cachedTvChannels.isNotEmpty() && (now - tvChannelsLastFetched) < 15 * 60 * 1000L) {
            return if (category.isNullOrBlank()) {
                cachedTvChannels
            } else {
                cachedTvChannels.filter { it.groupTitle?.contains(category, ignoreCase = true) == true }
            }
        }

        val remoteChannels = try {
            backendRepo.fetchTvChannels(category)
        } catch (_: Exception) {
            emptyList()
        }

        val channels = if (remoteChannels.isNotEmpty()) {
            remoteChannels
        } else if (cachedTvChannels.isNotEmpty()) {
            cachedTvChannels
        } else {
            getCuratedTvChannels()
        }

        if (channels.isNotEmpty()) {
            cachedTvChannels = channels
            tvChannelsLastFetched = now
            channels.forEach { cacheItem(it.toMediaItem()) }
        }

        return if (category.isNullOrBlank()) {
            channels
        } else {
            channels.filter { it.groupTitle?.contains(category, ignoreCase = true) == true }
        }
    }

    private fun getCuratedTvChannels(): List<TvChannel> = listOf(
        TvChannel("aajtak", "Aaj Tak HD", "https://live-aajtak.akamaized.net/hls/live/2016312/aajtak/aajtakmaster.m3u8", "https://upload.wikimedia.org/wikipedia/commons/2/28/Aaj_Tak_logo.png", "News", "India", "Hindi"),
        TvChannel("indiatoday", "India Today HD", "https://indiatodaylive.akamaized.net/hls/live/2014320/indiatoday/indiatodaymaster.m3u8", "https://upload.wikimedia.org/wikipedia/commons/thumb/c/cd/India_Today_logo.svg/320px-India_Today_logo.svg.png", "News", "India", "English"),
        TvChannel("ndtv247", "NDTV 24x7", "https://ndtv24x7elemarchana.akamaized.net/hls/live/2003678/ndtv24x7/master.m3u8", "https://upload.wikimedia.org/wikipedia/commons/thumb/5/52/NDTV_24x7_logo.svg/320px-NDTV_24x7_logo.svg.png", "News", "India", "English"),
        TvChannel("abpnews", "ABP News HD", "https://abp-i.akamaihd.net/hls/live/765529/abpnews/master.m3u8", "https://upload.wikimedia.org/wikipedia/commons/thumb/a/a2/ABP_News_Logo.png/320px-ABP_News_Logo.png", "News", "India", "Hindi"),
        TvChannel("ddsports", "DD Sports HD", "https://d360.live.mxtv.in/live/ddsports/live.m3u8", "https://upload.wikimedia.org/wikipedia/commons/thumb/5/5b/DD_Sports_logo_2022.png/320px-DD_Sports_logo_2022.png", "Sports", "India", "Hindi"),
        TvChannel("ddnational", "DD National HD", "https://d360.live.mxtv.in/live/ddnational/live.m3u8", "https://upload.wikimedia.org/wikipedia/commons/thumb/0/07/DD_National_logo_2022.png/320px-DD_National_logo_2022.png", "Entertainment", "India", "Hindi"),
        TvChannel("skynews", "Sky News UK", "https://skynews.akamaized.net/hls/live/2026362/skynews/master.m3u8", "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c5/Sky_News_logo_2015.svg/320px-Sky_News_logo_2015.svg.png", "News", "UK", "English"),
        TvChannel("redbulltv", "Red Bull TV HD", "https://rbmn-live.akamaized.net/hls/live/590964/BoRB-AT/master.m3u8", "https://upload.wikimedia.org/wikipedia/commons/thumb/9/90/Red_Bull_TV_logo.svg/320px-Red_Bull_TV_logo.svg.png", "Sports", "Global", "English"),
        TvChannel("aljazeera", "Al Jazeera English HD", "https://live-hls-web-aje.getaj.net/AJE/01.m3u8", "https://upload.wikimedia.org/wikipedia/en/thumb/f/f2/Aljazeera_eng.svg/320px-Aljazeera_eng.svg.png", "News", "Qatar", "English"),
        TvChannel("france24", "France 24 English HD", "https://f24hls-i.akamaihd.net/hls/live/221193/F24_EN_LO_HLS/master.m3u8", "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e0/France_24_logo.svg/320px-France_24_logo.svg.png", "News", "France", "English"),
        TvChannel("dwenglish", "DW English HD", "https://dwamdstream102.akamaized.net/hls/live/2015525/dwstream102/index.m3u8", "https://upload.wikimedia.org/wikipedia/commons/thumb/7/75/Deutsche_Welle_symbol_2012.svg/320px-Deutsche_Welle_symbol_2012.svg.png", "Documentary", "Germany", "English"),
        TvChannel("nasatv", "NASA TV HD", "https://ntv1.akamaized.net/hls/live/2014075/NASA-NTV1-HLS/master.m3u8", "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e5/NASA_logo.svg/320px-NASA_logo.svg.png", "Documentary", "USA", "English"),
        TvChannel("bloomberg", "Bloomberg Quicktake HD", "https://bloomberg.com/media-manifest/streams/us.m3u8", "https://upload.wikimedia.org/wikipedia/commons/thumb/5/56/Bloomberg_Television_logo.svg/320px-Bloomberg_Television_logo.svg.png", "News", "USA", "English"),
        TvChannel("euronews", "Euronews HD", "https://euronews-euronews-world-1-eu.plex.wurl.tv/playlist.m3u8", "https://upload.wikimedia.org/wikipedia/commons/thumb/c/c2/Euronews_2016_logo.svg/320px-Euronews_2016_logo.svg.png", "News", "Europe", "English")
    )

    suspend fun searchAll(query: String, bypassCache: Boolean = false): List<MediaItem> {
        val cleanQuery = query.trim().lowercase(java.util.Locale.ROOT)
        if (cleanQuery.isBlank()) return emptyList()

        if (!bypassCache) {
            val cached = synchronized(searchCache) { searchCache.get(cleanQuery) }
            if (cached != null && (System.currentTimeMillis() - cached.first) < searchTtlMs && cached.second.isNotEmpty()) {
                return cached.second
            }
        }

        val results = try {
            tmdbRepo.search(query)
        } catch (_: Exception) {
            emptyList()
        }

        if (results.isNotEmpty()) {
            synchronized(searchCache) {
                searchCache.put(cleanQuery, Pair(System.currentTimeMillis(), results))
            }
        }
        return results
    }

    private val itemCache = java.util.concurrent.ConcurrentHashMap<String, MediaItem>()

    fun cacheItem(item: MediaItem) {
        itemCache[item.id] = item
        item.tmdbId?.let { tmdbId ->
            itemCache[tmdbId.toString()] = item
        }
    }

    fun getCachedItem(id: String): MediaItem? = itemCache[id]

    suspend fun getPlay4UCatalog(
        type: String? = null,
        industry: String? = null,
        lang: String? = null,
        genre: String? = null,
        tag: String? = null,
        page: Int = 1
    ): Pair<List<MediaItem>, Int> {
        val res = play4UClient.getCatalog(type, industry, lang, genre, tag, page)
        res.first.forEach { cacheItem(it) }
        return res
    }

    fun getPlay4UPlatforms(): List<com.sumanonline.sumanmovies.data.remote.play4u.Play4UPlatform> {
        return play4UClient.getPlatforms()
    }

    fun getPlay4ULanguages(): List<ProviderCatalogGenre> {
        return play4UClient.getLanguages()
    }

    fun getPlay4UGenres(): List<ProviderCatalogGenre> {
        return play4UClient.getGenres()
    }

    suspend fun searchPlay4U(query: String, page: Int = 1): List<MediaItem> {
        val cleanQuery = query.trim().lowercase(java.util.Locale.ROOT)
        val cacheKey = "play4u_${cleanQuery}_$page"
        if (page == 1) {
            val cached = synchronized(play4uSearchCache) { play4uSearchCache.get(cacheKey) }
            if (cached != null && (System.currentTimeMillis() - cached.first) < searchTtlMs && cached.second.isNotEmpty()) {
                cached.second.forEach { cacheItem(it) }
                return cached.second
            }
        }
        val results = play4UClient.search(query, page)
        results.forEach { cacheItem(it) }
        if (page == 1 && results.isNotEmpty()) {
            synchronized(play4uSearchCache) {
                play4uSearchCache.put(cacheKey, Pair(System.currentTimeMillis(), results))
            }
        }
        return results
    }

    suspend fun getMovieBoxCatalog(
        type: String? = null,
        genre: String? = null,
        page: Int = 1,
        language: String? = null
    ): Pair<List<MediaItem>, Int> {
        val res = movieBoxClient.getCatalog(type, genre, page, language)
        res.first.forEach { cacheItem(it) }
        return res
    }

    fun getMovieBoxGenres(): List<com.sumanonline.sumanmovies.data.models.MovieBoxGenre> {
        return movieBoxClient.getGenres()
    }

    fun getMovieBoxLanguages(): List<String> {
        return movieBoxClient.getLanguages()
    }

    suspend fun searchMovieBox(
        query: String,
        page: Int = 1,
        includeAdult: Boolean = false
    ): List<MediaItem> {
        val cleanQuery = query.trim().lowercase(java.util.Locale.ROOT)
        val cacheKey = "moviebox_${cleanQuery}_${page}_$includeAdult"
        if (page == 1) {
            val cached = synchronized(movieBoxSearchCache) { movieBoxSearchCache.get(cacheKey) }
            if (cached != null && (System.currentTimeMillis() - cached.first) < searchTtlMs && cached.second.isNotEmpty()) {
                cached.second.forEach { cacheItem(it) }
                return cached.second
            }
        }
        val directResults = movieBoxClient.search(
            query = query,
            page = page,
            perPage = MovieBoxMobileClient.SEARCH_MAX_PER_PAGE,
            includeAdult = includeAdult
        ).distinctBy { it.id }

        val results = if (directResults.isNotEmpty() || page > 1) {
            directResults
        } else {
            val backendResults = try {
                withTimeoutOrNull(2500L) {
                    backendRepo.search(query, "moviebox")
                }
            } catch (_: Exception) {
                null
            }.orEmpty()
            if (includeAdult) {
                backendResults
            } else {
                backendResults.filter { !movieBoxClient.isAdultMediaItem(it) }
            }.distinctBy { it.id }
        }
        results.forEach { cacheItem(it) }
        if (page == 1 && results.isNotEmpty()) {
            synchronized(movieBoxSearchCache) {
                movieBoxSearchCache.put(cacheKey, Pair(System.currentTimeMillis(), results))
            }
        }
        return results
    }

    suspend fun getArtworkForTitle(
        title: String,
        year: String? = null,
        mediaType: MediaType? = null
    ): Pair<String?, String?> {
        val cacheKey = "${title.trim().lowercase()}_${year?.take(4) ?: ""}"
        val cached = synchronized(tmdbArtworkCache) { tmdbArtworkCache.get(cacheKey) }
        if (cached != null) return cached

        val fetched = tmdbRepo.fetchFastArtwork(title, year, mediaType)
        if (!fetched.first.isNullOrBlank()) {
            synchronized(tmdbArtworkCache) { tmdbArtworkCache.put(cacheKey, fetched) }
        }
        return fetched
    }

    suspend fun getKMDLCatalog(driveIndex: Int = 1, page: Int = 1): Pair<List<MediaItem>, Int> {
        val res = kmdlClient.getCatalog(driveIndex, page)
        val mapped = res.first.map { item ->
            val cacheKey = "${item.title.trim().lowercase()}_${item.year?.take(4) ?: ""}"
            val artwork = synchronized(tmdbArtworkCache) { tmdbArtworkCache.get(cacheKey) }
            val cached = getCachedItem(item.id)
            if (artwork != null && !artwork.first.isNullOrBlank()) {
                item.copy(posterUrl = artwork.first, backdropUrl = artwork.second ?: item.backdropUrl)
            } else if (cached != null && !cached.posterUrl.isNullOrBlank()) {
                item.copy(posterUrl = cached.posterUrl, backdropUrl = cached.backdropUrl ?: item.backdropUrl)
            } else {
                item
            }
        }
        mapped.forEach { cacheItem(it) }
        return Pair(mapped, res.second)
    }

    suspend fun searchKMDL(query: String, driveIndex: Int? = null): List<MediaItem> {
        val results = kmdlClient.search(query, driveIndex)
        val mapped = results.map { item ->
            val cacheKey = "${item.title.trim().lowercase()}_${item.year?.take(4) ?: ""}"
            val artwork = synchronized(tmdbArtworkCache) { tmdbArtworkCache.get(cacheKey) }
            val cached = getCachedItem(item.id)
            if (artwork != null && !artwork.first.isNullOrBlank()) {
                item.copy(posterUrl = artwork.first, backdropUrl = artwork.second ?: item.backdropUrl)
            } else if (cached != null && !cached.posterUrl.isNullOrBlank()) {
                item.copy(posterUrl = cached.posterUrl, backdropUrl = cached.backdropUrl ?: item.backdropUrl)
            } else {
                item
            }
        }
        mapped.forEach { cacheItem(it) }
        return mapped
    }
    suspend fun getHDHub4uCatalog(
        categoryFilter: String? = null,
        sortBy: String = "sort_by_date:desc",
        page: Int = 1,
        limit: Int = 24
    ): Pair<List<MediaItem>, Int> {
        val (results, totalPages) = hdHub4uClient.getCatalog(categoryFilter, sortBy, page, limit)
        results.forEach { cacheItem(it) }
        return results to totalPages
    }

    suspend fun getHDHub4uGenres(): List<ProviderCatalogGenre> {
        return hdHub4uClient.getGenres()
    }

    suspend fun searchHDHub4u(query: String): List<MediaItem> {
        val results = hdHub4uClient.search(query)
        results.forEach { cacheItem(it) }
        return results
    }

    suspend fun getFourKHdHubCatalog(
        categoryPath: String? = null,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> {
        val (results, hasMore) = fourKHdHubClient.getCatalog(categoryPath, page)
        results.forEach { cacheItem(it) }
        return results to hasMore
    }

    suspend fun getFourKHdHubGenres(): List<ProviderCatalogGenre> {
        return fourKHdHubClient.getGenres()
    }

    suspend fun searchFourKHdHub(query: String): List<MediaItem> {
        val results = fourKHdHubClient.search(query)
        results.forEach { cacheItem(it) }
        return results
    }

    suspend fun getDramachiCatalog(
        contentFilter: String = "all",
        genreFilter: String? = null,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> {
        val (results, hasMore) = dramachiClient.getCatalog(contentFilter, genreFilter, page)
        results.forEach { cacheItem(it) }
        return results to hasMore
    }

    suspend fun getDramachiGenres(): List<ProviderCatalogGenre> {
        return dramachiClient.getGenres()
    }

    suspend fun searchDramachi(query: String): List<MediaItem> {
        val results = dramachiClient.search(query)
        results.forEach { cacheItem(it) }
        return results
    }

    suspend fun getHiStreamCatalog(
        tabId: String = "all",
        genre: ProviderCatalogGenre? = null,
        platformKey: String? = null,
        languageKey: String? = null,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> {
        val (results, hasMore) = hiStreamClient.getCatalog(
            tabId = tabId,
            genre = genre,
            platformKey = platformKey,
            languageKey = languageKey,
            page = page
        )
        results.forEach { cacheItem(it) }
        return results to hasMore
    }

    suspend fun getHiStreamPlatforms(): List<HiStreamPlatform> {
        return hiStreamClient.getPlatforms()
    }

    suspend fun getHiStreamLanguages(): List<ProviderCatalogGenre> {
        return hiStreamClient.getLanguages()
    }

    suspend fun getHiStreamGenres(): List<ProviderCatalogGenre> {
        return hiStreamClient.getGenres()
    }

    suspend fun searchHiStream(query: String, page: Int = 1): List<MediaItem> {
        val results = hiStreamClient.search(query, page)
        results.forEach { cacheItem(it) }
        return results
    }
    suspend fun getVegaMoviezCatalog(
        tabId: String = "all",
        genre: ProviderCatalogGenre? = null,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> {
        val (results, hasMore) = vegaMoviezClient.getCatalog(
            tabId = tabId,
            genre = genre,
            page = page
        )
        results.forEach { cacheItem(it) }
        return results to hasMore
    }

    fun getVegaMoviezGenres(): List<ProviderCatalogGenre> {
        return vegaMoviezClient.getGenres()
    }

    suspend fun searchVegaMoviez(query: String, page: Int = 1): List<MediaItem> {
        val results = vegaMoviezClient.search(query, page)
        results.forEach { cacheItem(it) }
        return results
    }
    suspend fun getAnimeXinCatalog(categoryPath: String? = null, page: Int = 1): Pair<List<MediaItem>, Int> {
        val res = animeXinClient.getCatalog(categoryPath, page)
        res.first.forEach { cacheItem(it) }
        return res
    }

    suspend fun getAnimeXinDetails(id: String) =
        animeXinClient.getDetails(id, getCachedItem(id)).also { cacheItem(it.item) }

    suspend fun matchAnimeXinArtwork(item: MediaItem): MediaItem? {
        val title = item.title.replace(Regex("""(?i)\s+(?:[-–|]\s*)?AnimeXin$"""), "")
            .replace(Regex("""\s*\((?:19|20)\d{2}\)$"""), "").trim()
        if (title.isBlank()) return null
        val match = tmdbRepo.search(title).matchDetails(title, item.mediaType, item.year)
        if (match != null) return match

        if (item.mediaType == MediaType.MOVIE) return null
        val series = title.replace(Regex("""(?i)\s+(?:[-–:]\s*)?(?:season\s*\d+|s\d+|\d+(?:st|nd|rd|th)\s+season)$"""), "").trim()
        if (series.isEmpty() || series == title) return null
        return tmdbRepo.search(series).matchDetails(series, item.mediaType, null)
    }

    suspend fun getAnimeXinEpisodePreview(show: AnimeXinDetails, number: Int) =
        animeXinClient.loadPreview(show, number)

    suspend fun getAnimeXinDownloads(item: MediaItem, episode: Int) =
        animeXinClient.resolveStream(item.id, episode = episode)
            .filter { it.directFile && it.isOnline && it.url.isNotBlank() }
            .distinctBy { it.url }

    suspend fun getAnimeXinGenres(): List<AnimeXinGenre> {
        return animeXinClient.getGenres()
    }

    suspend fun searchAnimeXin(query: String, page: Int = 1): List<MediaItem> {
        val results = animeXinClient.search(query, page)
        results.forEach { cacheItem(it) }
        return results
    }

    private val reAnimeDetailsCache = java.util.concurrent.ConcurrentHashMap<String, ReAnimeAnimeDetails>()

    suspend fun getReAnimeCatalog(
        category: String? = null,
        genre: String? = null,
        audio: String? = null,
        page: Int = 1
    ): Pair<List<MediaItem>, Int> {
        val res = reAnimeClient.getCatalog(
            category = category,
            genre = genre,
            audio = audio,
            page = page
        )
        res.first.forEach { cacheItem(it) }
        return res
    }

    fun getReAnimeGenres(): List<ReAnimeGenre> {
        return reAnimeClient.getGenres()
    }

    suspend fun searchReAnime(
        query: String,
        category: String? = null,
        genre: String? = null,
        audio: String? = null,
        page: Int = 1
    ): Pair<List<MediaItem>, Int> {
        val res = reAnimeClient.searchPaged(
            query = query,
            category = category,
            genre = genre,
            audio = audio,
            page = page
        )
        res.first.forEach { cacheItem(it) }
        return res
    }

    suspend fun getReAnimeAnimeDetails(mediaId: String): ReAnimeAnimeDetails? {
        val cached = reAnimeDetailsCache[mediaId]
        if (cached != null) return cached
        var fetched = reAnimeClient.fetchAnimeDetails(mediaId)
        if (fetched != null) {
            val tmdbId = fetched.tmdbId
            if (tmdbId != null && fetched.episodes.any {
                    it.thumbnailUrl.isNullOrBlank() ||
                        it.thumbnailUrl == fetched.bannerUrl ||
                        it.thumbnailUrl == fetched.posterUrl
                }
            ) {
                try {
                    val tmdbEpisodes = tmdbRepo.getSeasonEpisodes(tmdbId, fetched.tmdbSeason)
                    if (tmdbEpisodes.isNotEmpty()) {
                        val tmdbByEp = tmdbEpisodes.associateBy { it.episodeNumber }
                        val enriched = fetched.episodes.map { ep ->
                            val tmdbEp = tmdbByEp[ep.episodeNumber]
                            val needsThumb = ep.thumbnailUrl.isNullOrBlank() ||
                                ep.thumbnailUrl == fetched.bannerUrl ||
                                ep.thumbnailUrl == fetched.posterUrl
                            val nextThumb = if (needsThumb && !tmdbEp?.stillUrl.isNullOrBlank()) {
                                tmdbEp?.stillUrl
                            } else {
                                ep.thumbnailUrl
                            }
                            val nextTitle = if ((ep.title.isBlank() || ep.title.startsWith("Episode ", ignoreCase = true)) &&
                                !tmdbEp?.title.isNullOrBlank()
                            ) {
                                tmdbEp!!.title
                            } else {
                                ep.title
                            }
                            ep.copy(title = nextTitle, thumbnailUrl = nextThumb)
                        }
                        fetched = fetched.copy(episodes = enriched)
                    }
                } catch (_: Exception) {}
            }
            reAnimeDetailsCache[mediaId] = fetched
            if (fetched.anilistId != null) {
                reAnimeDetailsCache["reanime:${fetched.anilistId}"] = fetched
            }
            if (fetched.slug.isNotBlank()) {
                reAnimeDetailsCache["reanime:${fetched.slug}"] = fetched
            }
        }
        return fetched
    }

    suspend fun resolveReAnimePlayback(
        anilistId: Int?,
        slug: String?,
        episodeNumber: Int,
        preferredServerName: String? = null,
        preferredDataType: String? = null
    ): ReAnimePlaybackInfo {
        return reAnimeClient.resolveEpisodePlayback(
            anilistId = anilistId,
            slug = slug,
            episodeNumber = episodeNumber,
            preferredServerName = preferredServerName,
            preferredDataType = preferredDataType
        )
    }

    suspend fun resolveReAnimeDirectStreams(server: ReAnimeServerOption): List<StreamSource> {
        return reAnimeClient.resolveDirectStreamsForServer(server)
    }

    suspend fun resolveReAnimePlaybackBundle(server: ReAnimeServerOption): com.sumanonline.sumanmovies.data.models.ReAnimePlaybackInfo {
        return reAnimeClient.resolvePlaybackBundleForServer(server)
    }

    suspend fun refreshReAnimeDirectUrl(accessId: String): String? {
        return reAnimeClient.refreshFlixDirectUrl(accessId)
    }

    suspend fun resolveReAnimeDownloadOptions(
        servers: List<ReAnimeServerOption>,
        anilistId: Int?,
        title: String?,
        episodeNumber: Int
    ): List<StreamSource> {
        return reAnimeClient.resolveDownloadOptionsForEpisode(
            servers = servers,
            anilistId = anilistId,
            title = title,
            episodeNumber = episodeNumber
        )
    }

    suspend fun getSeasonEpisodes(tvId: Int, seasonNumber: Int): List<Episode> {
        return tmdbRepo.getSeasonEpisodes(tvId, seasonNumber)
    }

    suspend fun getSeasonEpisodesForMedia(mediaId: String, seasonNumber: Int): List<Episode> {
        if (mediaId.startsWith("allmovieshub:")) {
            return getDetails(mediaId, MediaType.SERIES)?.seasons.orEmpty()
                .firstOrNull { it.seasonNumber == seasonNumber }?.episodes.orEmpty()
        }
        var movieBoxEpisodes: List<Episode> = emptyList()
        if (mediaId.startsWith("moviebox:")) {
            val cleanId = mediaId.removePrefix("moviebox:")
            val seasons = movieBoxClient.getSeasonInfo(cleanId)
            val match = seasons.firstOrNull { it.seasonNumber == seasonNumber }
            movieBoxEpisodes = match?.episodes.orEmpty()
            val isGenericOrMissing = movieBoxEpisodes.any { ep ->
                ep.stillUrl.isNullOrBlank() ||
                    ep.overview.isNullOrBlank() ||
                    ep.overview.equals("No overview available for this episode.", ignoreCase = true) ||
                    ep.title.trim().matches(Regex("""(?i)^episode\s*\d+$"""))
            }
            if (movieBoxEpisodes.isNotEmpty() && !isGenericOrMissing) {
                return movieBoxEpisodes
            }
        }

        val cleanId = mediaId.removePrefix("play4u:")
            .removePrefix("moviebox:")
            .removePrefix("kmdl:")

            .removePrefix("animexin:")
            .removePrefix("fourkhdhub:")
            .removePrefix("hdhub4u:")
            .trim()

        val cachedItem = itemCache[mediaId] ?: itemCache[cleanId]
        var resolvedTmdbId: Int? = mediaId.toIntOrNull()
            ?: cleanId.toIntOrNull()
            ?: cachedItem?.tmdbId

        if (resolvedTmdbId == null && (cleanId.startsWith("tt") || mediaId.startsWith("tt"))) {
            val imdb = if (cleanId.startsWith("tt")) cleanId else mediaId
            resolvedTmdbId = try {
                tmdbRepo.findTmdbIdByImdbId(imdb, MediaType.SERIES)
            } catch (_: Exception) {
                null
            }
        }

        if (resolvedTmdbId == null) {
            val candidateTitle = cachedItem?.title ?: cleanId
            val cleanTitle = cleanTitleForTmdbLookup(candidateTitle)
            val candidateYear = cachedItem?.year?.trim()?.take(4)
            if (cleanTitle.isNotBlank()) {
                val searchResults = try {
                    tmdbRepo.search(cleanTitle)
                } catch (_: Exception) {
                    emptyList()
                }
                val seriesResults = searchResults.filter {
                    it.mediaType == MediaType.SERIES || it.mediaType == MediaType.DRAMA || it.mediaType == MediaType.ANIME
                }.ifEmpty { searchResults }
                val matched = if (!candidateYear.isNullOrBlank()) {
                    seriesResults.firstOrNull { it.year?.take(4) == candidateYear && it.title.trim().equals(cleanTitle, ignoreCase = true) }
                        ?: seriesResults.firstOrNull { it.title.trim().equals(cleanTitle, ignoreCase = true) }
                        ?: seriesResults.firstOrNull { it.year?.take(4) == candidateYear }
                        ?: seriesResults.firstOrNull()
                } else {
                    seriesResults.firstOrNull { it.title.trim().equals(cleanTitle, ignoreCase = true) }
                        ?: seriesResults.firstOrNull()
                }
                resolvedTmdbId = matched?.tmdbId ?: matched?.id?.toIntOrNull()
            }
        }

        val tmdbEpisodes = if (resolvedTmdbId != null) {
            try {
                getSeasonEpisodes(resolvedTmdbId, seasonNumber)
            } catch (_: Exception) {
                emptyList()
            }
        } else {
            emptyList()
        }

        if (movieBoxEpisodes.isNotEmpty() && tmdbEpisodes.isNotEmpty()) {
            val tmdbByEpNum = tmdbEpisodes.associateBy { it.episodeNumber }
            return movieBoxEpisodes.map { mbEp ->
                val tmdbEp = tmdbByEpNum[mbEp.episodeNumber]
                if (tmdbEp == null) {
                    mbEp
                } else {
                    val useTmdbTitle = mbEp.title.isBlank() || mbEp.title.trim().matches(Regex("""(?i)^episode\s*\d+$"""))
                    val useTmdbOverview = mbEp.overview.isNullOrBlank() || mbEp.overview.equals("No overview available for this episode.", ignoreCase = true)
                    mbEp.copy(
                        title = if (useTmdbTitle && tmdbEp.title.isNotBlank()) tmdbEp.title else mbEp.title,
                        overview = if (useTmdbOverview && !tmdbEp.overview.isNullOrBlank()) tmdbEp.overview else mbEp.overview,
                        stillUrl = if (mbEp.stillUrl.isNullOrBlank()) tmdbEp.stillUrl else mbEp.stillUrl,
                        durationMinutes = mbEp.durationMinutes?.takeIf { it > 0 } ?: tmdbEp.durationMinutes,
                        airDate = if (mbEp.airDate.isNullOrBlank()) tmdbEp.airDate else mbEp.airDate
                    )
                }
            }
        }

        return if (tmdbEpisodes.isNotEmpty()) tmdbEpisodes else movieBoxEpisodes
    }

    suspend fun getCategoryMedia(categoryKey: String, page: Int = 1): Pair<List<MediaItem>, Int> {
        val lowerKey = categoryKey.lowercase().trim()
        val genreClean = lowerKey.removePrefix("genre_").trim()
        val isGenre = lowerKey.startsWith("genre_") || genreClean in setOf(
            "action", "adventure", "animation", "comedy", "crime", "documentary",
            "drama", "fantasy", "horror", "mystery", "romance", "science_fiction",
            "science fiction", "scifi", "sci-fi", "thriller", "war", "western", "family", "history", "music"
        )
        if (isGenre) {
            val list = tmdbRepo.getMediaByGenre(genreClean, page)
            return Pair(list, 20001)
        }

        val list = when (lowerKey) {
            "top_10_trending_movies", "top 10 trending movies", "trending_movies", "trending movies" -> tmdbRepo.getTrendingMovies(page)
            "indian_cinema", "indian cinema", "indian_movies", "indian movies" -> tmdbRepo.getIndianMovies(page)
            "anime_movies", "anime movies" -> tmdbRepo.getAnimeMovies(page)
            "popular_movies", "popular movies" -> tmdbRepo.getPopularMovies(page)
            "action_adventure_movies", "action & adventure", "action & adventure movies" -> tmdbRepo.getActionAdventureMovies(page)
            "scifi_fantasy_movies", "sci-fi & fantasy", "sci-fi & fantasy movies" -> tmdbRepo.getSciFiFantasyMovies(page)
            "comedy_movies", "comedy movies" -> tmdbRepo.getComedyMovies(page)
            "horror_thriller_movies", "horror & thriller", "horror & thriller movies" -> tmdbRepo.getHorrorThrillerMovies(page)
            "romance_movies", "romance movies" -> tmdbRepo.getRomanceMovies(page)
            "crime_mystery_movies", "crime & mystery", "crime & mystery movies" -> tmdbRepo.getCrimeMysteryMovies(page)
            "top_rated", "top rated", "top_rated_movies", "top rated movies" -> tmdbRepo.getTopRatedMovies(page)
            "now_playing", "now playing" -> tmdbRepo.getNowPlayingMovies(page)
            "trending" -> tmdbRepo.getTrending(page)

            "top_10_trending_series", "top 10 trending series", "trending_tv", "trending series" -> tmdbRepo.getTrendingTv(page)
            "indian_webseries", "indian webseries", "indian_tv", "indian tv series" -> tmdbRepo.getIndianTv(page)
            "popular_tv", "popular tv", "popular tv shows" -> tmdbRepo.getPopularTv(page)
            "drama_series", "drama series" -> tmdbRepo.getDramaSeries(page)
            "crime_stories", "crime stories", "crime series" -> tmdbRepo.getCrimeSeries(page)
            "comedy_series", "comedy series" -> tmdbRepo.getComedySeries(page)
            "scifi_fantasy_series", "sci-fi & fantasy series" -> tmdbRepo.getSciFiFantasySeries(page)
            "action_adventure_series", "action & adventure series" -> tmdbRepo.getActionAdventureSeries(page)
            "mystery_suspense_series", "mystery & suspense", "mystery & suspense series" -> tmdbRepo.getMysterySuspenseSeries(page)
            "kdrama_sensations", "k-drama sensations", "k_drama", "korean drama", "k-drama" -> tmdbRepo.getKDrama(page)
            "top_rated_tv", "top rated tv series", "top rated tv" -> tmdbRepo.getTopRatedTv(page)
            "hollywood_tv", "hollywood tv series" -> tmdbRepo.getHollywoodTv(page)
            "korean_tv", "korean tv series" -> tmdbRepo.getKoreanTv(page)
            "chinese_tv", "chinese tv series" -> tmdbRepo.getChineseTv(page)
            "turkish_tv", "turkish tv series" -> tmdbRepo.getTurkishTv(page)
            "airing_today", "airing today" -> tmdbRepo.getAiringTodayTv(page)

            "trending_anime", "trending anime" -> tmdbRepo.getTrendingAnime(page)
            "new_season_anime", "new season anime" -> tmdbRepo.getNewSeasonAnime(page)
            "popular_anime", "popular anime" -> tmdbRepo.getPopularAnime(page)
            "japanese_anime", "japanese anime" -> tmdbRepo.getJapaneseAnime(page)
            "chinese_anime", "chinese anime" -> tmdbRepo.getChineseAnime(page)
            "latest_released_anime", "new_season_anime", "new season anime",
            "trending_anime", "trending anime",
            "hall_of_fame_anime", "top_rated_anime",
            "action_anime", "shonen_anime",
            "fantasy_anime", "isekai_anime",
            "romance_anime", "harem_anime",
            "dark_thrills_anime", "mystery_anime",
            "comedy_anime",
            "action_anime_movies",
            "fantasy_anime_movies",
            "studio_mappa", "studio_ufotable", "studio_kyoto", "studio_madhouse",
            "season_winter_2025", "season_fall_2024", "season_summer_2024", "season_spring_2024" -> {
                aniListClient.fetchCategoryPage(categoryKey, page).ifEmpty { tmdbRepo.getTrendingAnime(page) }
            }
            "anime" -> tmdbRepo.getAnime(page)

            "chinese_drama", "chinese drama" -> tmdbRepo.getChineseDrama(page)
            "indian_drama", "indian drama" -> tmdbRepo.getIndianDrama(page)
            "turkish_drama", "turkish drama" -> tmdbRepo.getTurkishDrama(page)
            "pakistani_drama", "pakistani drama" -> tmdbRepo.getPakistaniDrama(page)
            "popular_dramas", "popular dramas" -> tmdbRepo.getPopularDramas(page)
            "asian_dramas", "asian dramas" -> tmdbRepo.getAsianDramas(page)
            else -> tmdbRepo.getPopularMovies(page)
        }
        return Pair(list, 20001)
    }

    fun putDetailsCache(id: String, type: MediaType, details: MediaDetails) {
        val detailsKey = "${type.name}:$id"
        synchronized(detailsCache) { detailsCache.put(detailsKey, System.currentTimeMillis() to details) }
    }

    suspend fun getCoreDetails(id: String, type: MediaType): MediaDetails? {
        val detailsKey = "${type.name}:$id"
        synchronized(detailsCache) {
            detailsCache.get(detailsKey)?.let { (ts, cachedDetails) ->
                if (System.currentTimeMillis() - ts < detailsTtlMs && cachedDetails.cast.isNotEmpty()) {
                    return cachedDetails
                }
            }
        }
        val cached = itemCache[id]
        val tmdbId = id.toIntOrNull() ?: cached?.tmdbId?.takeIf { it > 0 }
        if (tmdbId != null && !id.startsWith("allmovieshub:")) {
            val fetchCore: suspend () -> MediaDetails? = {
                if (type == MediaType.MOVIE) tmdbRepo.getMovieDetailsCore(tmdbId)
                else tmdbRepo.getTvDetailsCore(tmdbId)
            }
            val core = withTimeoutOrNull(6500L) { fetchCore() }
                ?: withTimeoutOrNull(5000L) { fetchCore() }
            if (core != null) return core
        }
        return getDetails(id, type)
    }

    suspend fun getDetailsExtras(
        tmdbId: Int,
        type: MediaType,
        needsLogo: Boolean
    ): TmdbRepository.MediaDetailsExtras? {
        return withTimeoutOrNull(10000L) {
            tmdbRepo.getDetailsExtras(tmdbId, type, needsLogo)
        }
    }

    suspend fun getDetails(id: String, type: MediaType): MediaDetails? {
        val detailsKey = "${type.name}:$id"
        synchronized(detailsCache) {
            detailsCache.get(detailsKey)?.let { (ts, cachedDetails) ->
                if (System.currentTimeMillis() - ts < detailsTtlMs) {
                    return cachedDetails
                }
            }
        }
        val cached = itemCache[id]
        if (id.startsWith("allmovieshub:")) {
            return try {
                AllMoviesHubClient.details(id, cached)?.also { det ->
                    synchronized(detailsCache) { detailsCache.put(detailsKey, System.currentTimeMillis() to det) }
                }
            } catch (_: java.io.IOException) {
                null
            }
        }
        val cleanId = id.removePrefix("play4u:").removePrefix("moviebox:").trim()
        val tmdbId = id.toIntOrNull() ?: cached?.tmdbId?.takeIf { it > 0 } ?: run {
            if (cleanId.startsWith("tt")) {
                withTimeoutOrNull(6000L) { tmdbRepo.findTmdbIdByImdbId(cleanId, type) }
            } else null
        }
        if (tmdbId != null) {
            val fetchTmdb: suspend () -> MediaDetails? = {
                if (type == MediaType.MOVIE) {
                    tmdbRepo.getMovieDetails(tmdbId)
                } else {
                    tmdbRepo.getTvDetails(tmdbId)
                }
            }
            val tmdbDetails = withTimeoutOrNull(8000L) { fetchTmdb() }
                ?: withTimeoutOrNull(6000L) { fetchTmdb() }
            if (tmdbDetails != null) {
                synchronized(detailsCache) { detailsCache.put(detailsKey, System.currentTimeMillis() to tmdbDetails) }
                return tmdbDetails
            }
        }

        if (id.startsWith("moviebox:")) {
            val mbDetails = movieBoxClient.getDetails(id)
            if (mbDetails != null) {
                return mbDetails
            }
        }

        if (id.startsWith("reanime:")) {
            val reDetails = reAnimeClient.getDetails(id)
            if (reDetails != null) {
                return reDetails
            }
        }

        if (id.startsWith("kissjav:")) {
            val kjDetails = kissJavClient.getDetails(id)
            if (kjDetails != null) {
                cacheItem(
                    MediaItem(
                        id = kjDetails.id,
                        tmdbId = kjDetails.tmdbId,
                        title = kjDetails.title,
                        mediaType = kjDetails.mediaType,
                        year = kjDetails.year,
                        rating = kjDetails.rating,
                        posterUrl = kjDetails.posterUrl,
                        backdropUrl = kjDetails.backdropUrl,
                        overview = kjDetails.overview,
                        provider = "kissjav"
                    )
                )
                kjDetails.similar.forEach { cacheItem(it) }
                return kjDetails
            }
        }

        if (id.startsWith("japanjav:")) {
            val jjDetails = japanJavClient.getDetails(id)
            if (jjDetails != null) {
                cacheItem(
                    MediaItem(
                        id = jjDetails.id,
                        tmdbId = jjDetails.tmdbId,
                        title = jjDetails.title,
                        mediaType = jjDetails.mediaType,
                        year = jjDetails.year,
                        rating = jjDetails.rating,
                        posterUrl = jjDetails.posterUrl,
                        backdropUrl = jjDetails.backdropUrl,
                        overview = jjDetails.overview,
                        provider = "japanjav"
                    )
                )
                jjDetails.similar.forEach { cacheItem(it) }
                return jjDetails
            }
        }

        if (id.startsWith("xprimehub:")) {
            val xpDetails = xPrimeHubClient.getDetails(id)
            if (xpDetails != null) {
                cacheItem(
                    MediaItem(
                        id = xpDetails.id,
                        tmdbId = xpDetails.tmdbId,
                        title = xpDetails.title,
                        mediaType = xpDetails.mediaType,
                        year = xpDetails.year,
                        rating = xpDetails.rating,
                        posterUrl = xpDetails.posterUrl,
                        backdropUrl = xpDetails.backdropUrl,
                        overview = xpDetails.overview,
                        genres = xpDetails.genres,
                        provider = xpDetails.provider
                    )
                )
                return xpDetails
            }
        }

        if (id.startsWith("histream:")) {
            val hsDetails = hiStreamClient.getDetails(id)
            if (hsDetails != null) {
                val tmdbDetails = runCatching {
                    val title = cleanTitleForTmdbLookup(hsDetails.title)
                    val matched = tmdbRepo.search(title).matchDetails(title, hsDetails.mediaType, hsDetails.year ?: cached?.year)
                    matched?.tmdbId?.let { tid ->
                        if (matched.mediaType == MediaType.MOVIE) {
                            tmdbRepo.getMovieDetails(tid)
                        } else {
                            tmdbRepo.getTvDetails(tid)
                        }
                    }
                }.getOrNull()

                val cachedPoster = cached?.posterUrl?.takeIf { it.isNotBlank() }
                val mergedPoster = tmdbDetails?.posterUrl
                    ?: cachedPoster?.takeIf { it.contains("image.tmdb.org", ignoreCase = true) }
                    ?: hsDetails.posterUrl
                    ?: cachedPoster
                val mergedBackdrop = tmdbDetails?.backdropUrl
                    ?: hsDetails.backdropUrl?.takeIf { !it.contains("metahub.space", ignoreCase = true) }
                    ?: mergedPoster
                    ?: hsDetails.backdropUrl

                val mergedSeasons = if (tmdbDetails != null && tmdbDetails.seasons.isNotEmpty()) {
                    if (hsDetails.seasons.isEmpty()) {
                        tmdbDetails.seasons
                    } else {
                        hsDetails.seasons.map { hsSeason ->
                            val tmdbSeason = tmdbDetails.seasons.firstOrNull { it.seasonNumber == hsSeason.seasonNumber }
                            if (tmdbSeason == null) {
                                hsSeason
                            } else {
                                hsSeason.copy(
                                    posterUrl = tmdbSeason.posterUrl ?: hsSeason.posterUrl,
                                    episodes = hsSeason.episodes.map { hsEp ->
                                        val tmdbEp = tmdbSeason.episodes.firstOrNull { it.episodeNumber == hsEp.episodeNumber }
                                        hsEp.copy(
                                            title = tmdbEp?.title?.takeIf { it.isNotBlank() } ?: hsEp.title,
                                            overview = tmdbEp?.overview?.takeIf { it.isNotBlank() } ?: hsEp.overview,
                                            stillUrl = tmdbEp?.stillUrl ?: mergedBackdrop
                                        )
                                    }
                                )
                            }
                        }
                    }
                } else {
                    hsDetails.seasons
                }

                val enriched = hsDetails.copy(
                    tmdbId = tmdbDetails?.tmdbId ?: hsDetails.tmdbId,
                    posterUrl = mergedPoster,
                    backdropUrl = mergedBackdrop,
                    overview = if (!hsDetails.overview.isNullOrBlank()) hsDetails.overview else tmdbDetails?.overview ?: "",
                    rating = hsDetails.rating ?: tmdbDetails?.rating,
                    runtimeMinutes = hsDetails.runtimeMinutes ?: tmdbDetails?.runtimeMinutes,
                    genres = hsDetails.genres.ifEmpty { tmdbDetails?.genres ?: emptyList() },
                    trailers = tmdbDetails?.trailers ?: hsDetails.trailers,
                    cast = tmdbDetails?.cast ?: hsDetails.cast,
                    seasons = mergedSeasons,
                    originalLanguage = tmdbDetails?.originalLanguage ?: hsDetails.originalLanguage,
                    originCountry = tmdbDetails?.originCountry ?: hsDetails.originCountry
                )

                cacheItem(
                    MediaItem(
                        id = enriched.id,
                        tmdbId = enriched.tmdbId,
                        title = enriched.title,
                        mediaType = enriched.mediaType,
                        year = enriched.year,
                        rating = enriched.rating,
                        posterUrl = enriched.posterUrl,
                        backdropUrl = enriched.backdropUrl,
                        overview = enriched.overview,
                        genres = enriched.genres,
                        provider = enriched.provider
                    )
                )
                return enriched
            }
        }
        if (id.startsWith("vegamoviez:")) {
            val vmDetails = vegaMoviezClient.getDetails(id)
            if (vmDetails != null) {
                val tmdbDetails = runCatching {
                    val title = cleanTitleForTmdbLookup(vmDetails.title)
                    val matched = tmdbRepo.search(title).matchDetails(title, vmDetails.mediaType, vmDetails.year ?: cached?.year)
                    matched?.tmdbId?.let { tid ->
                        if (matched.mediaType == MediaType.MOVIE) {
                            tmdbRepo.getMovieDetails(tid)
                        } else {
                            tmdbRepo.getTvDetails(tid)
                        }
                    }
                }.getOrNull()

                val cachedPoster = cached?.posterUrl?.takeIf { it.isNotBlank() }
                val mergedPoster = tmdbDetails?.posterUrl ?: vmDetails.posterUrl ?: cachedPoster
                val mergedBackdrop = tmdbDetails?.backdropUrl ?: vmDetails.backdropUrl ?: mergedPoster
                val mergedSeasons = if (tmdbDetails != null && tmdbDetails.seasons.isNotEmpty()) {
                    if (vmDetails.seasons.isEmpty()) tmdbDetails.seasons
                    else vmDetails.seasons.map { vmSeason ->
                        val tmdbSeason = tmdbDetails.seasons.firstOrNull { it.seasonNumber == vmSeason.seasonNumber }
                        if (tmdbSeason == null) vmSeason else vmSeason.copy(
                            posterUrl = tmdbSeason.posterUrl ?: vmSeason.posterUrl,
                            episodes = vmSeason.episodes.map { vmEp ->
                                val tmdbEp = tmdbSeason.episodes.firstOrNull { it.episodeNumber == vmEp.episodeNumber }
                                vmEp.copy(
                                    title = tmdbEp?.title?.takeIf { it.isNotBlank() } ?: vmEp.title,
                                    overview = tmdbEp?.overview?.takeIf { it.isNotBlank() } ?: vmEp.overview,
                                    stillUrl = tmdbEp?.stillUrl ?: mergedBackdrop
                                )
                            }
                        )
                    }
                } else {
                    vmDetails.seasons
                }
                val enriched = vmDetails.copy(
                    tmdbId = tmdbDetails?.tmdbId ?: vmDetails.tmdbId,
                    posterUrl = mergedPoster,
                    backdropUrl = mergedBackdrop,
                    overview = if (!vmDetails.overview.isNullOrBlank()) vmDetails.overview else tmdbDetails?.overview ?: "",
                    rating = vmDetails.rating ?: tmdbDetails?.rating,
                    runtimeMinutes = vmDetails.runtimeMinutes ?: tmdbDetails?.runtimeMinutes,
                    genres = vmDetails.genres.ifEmpty { tmdbDetails?.genres ?: emptyList() },
                    trailers = tmdbDetails?.trailers ?: vmDetails.trailers,
                    cast = tmdbDetails?.cast ?: vmDetails.cast,
                    seasons = mergedSeasons,
                    originalLanguage = tmdbDetails?.originalLanguage ?: vmDetails.originalLanguage,
                    originCountry = tmdbDetails?.originCountry ?: vmDetails.originCountry
                )
                cacheItem(
                    MediaItem(
                        id = enriched.id,
                        tmdbId = enriched.tmdbId,
                        title = enriched.title,
                        mediaType = enriched.mediaType,
                        year = enriched.year,
                        rating = enriched.rating,
                        posterUrl = enriched.posterUrl,
                        backdropUrl = enriched.backdropUrl,
                        overview = enriched.overview,
                        genres = enriched.genres,
                        provider = enriched.provider
                    )
                )
                return enriched
            }
        }

        val candidateTitle = cleanTitleForTmdbLookup(
            cached?.title ?: run {
                val withoutYear = cleanId.replace(Regex("""[-_]?(19\d{2}|20\d{2}).*"""), "")
                withoutYear.replace('-', ' ').replace('_', ' ').trim()
            }
        )
        val candidateYear = cached?.year ?: Regex("""\b(19\d{2}|20\d{2})\b""").find(cleanId)?.value

        val isNumericOnly = candidateTitle.isNotBlank() && candidateTitle.all { it.isDigit() }
        if (candidateTitle.isNotBlank() && !isNumericOnly) {
            val matched = withTimeoutOrNull(6000L) {
                tmdbRepo.search(candidateTitle).matchDetails(candidateTitle, type, candidateYear)
            }
            if (matched?.tmdbId != null) {
                val fullDetails = withTimeoutOrNull(7000L) {
                    if (matched.mediaType == MediaType.MOVIE) {
                        tmdbRepo.getMovieDetails(matched.tmdbId)
                    } else {
                        tmdbRepo.getTvDetails(matched.tmdbId)
                    }
                }
                if (fullDetails != null) {
                    synchronized(detailsCache) { detailsCache.put(detailsKey, System.currentTimeMillis() to fullDetails) }
                    return fullDetails
                }
            }
        }

        if (cached == null && cleanId.isNotBlank() && cleanId.all { it.isDigit() }) {
            return null
        }

        val fallbackTitle = cached?.title ?: candidateTitle.ifBlank { "Untitled" }
        return MediaDetails(
            id = id,
            title = fallbackTitle,
            mediaType = cached?.mediaType ?: type,
            year = cached?.year ?: candidateYear,
            rating = cached?.rating,
            posterUrl = cached?.posterUrl,
            backdropUrl = cached?.backdropUrl ?: cached?.posterUrl,
            overview = cached?.overview ?: "Curated title available for streaming and downloading.",
            genres = cached?.genres ?: emptyList(),
            seasons = if ((cached?.mediaType ?: type) == MediaType.SERIES) {
                listOf(
                    com.sumanonline.sumanmovies.data.models.Season(
                        seasonNumber = 1,
                        name = "Season 1",
                        episodeCount = 10,
                        posterUrl = cached?.posterUrl
                    )
                )
            } else emptyList()
        )
    }

    suspend fun resolveAllStreams(
        title: String,
        season: Int = 1,
        episode: Int = 1,
        providerId: String? = null,
        releaseYear: String? = null
    ): Pair<List<StreamSource>, List<SubtitleTrack>> {
        val servers = resolveAllServers(title, season, episode, providerId, releaseYear)
        val allStreams = servers.values.flatMap { it.streams }
        val allSubs = servers.values.flatMap { it.subtitles }
        return Pair(allStreams, allSubs)
    }

    suspend fun getSkipSegments(
        mediaId: String,
        title: String,
        type: MediaType,
        year: String? = null,
        seasonNumber: Int = 1,
        episodeNumber: Int = 1,
        tmdbIdOverride: Int? = null
    ): List<MediaSegment> {
        val cleanId = mediaId.removePrefix("play4u:")
            .removePrefix("moviebox:")
            .removePrefix("kmdl:")
            .removePrefix("dramachi:")

            .removePrefix("animexin:")
            .removePrefix("reanime:")
            .removePrefix("histream:")
            .removePrefix("vegamoviez:")
            .removePrefix("fourkhdhub:")
            .removePrefix("hdhub4u:")
            .removePrefix("tmdb:")
            .trim()

        val cachedItem = itemCache[mediaId] ?: itemCache[cleanId]
        var resolvedTmdbId: Int? = tmdbIdOverride
            ?: mediaId.toIntOrNull()
            ?: cleanId.toIntOrNull()
            ?: cachedItem?.tmdbId

        var resolvedImdbId: String? = if (cleanId.startsWith("tt", ignoreCase = true)) {
            cleanId
        } else if (mediaId.startsWith("tt", ignoreCase = true)) {
            mediaId
        } else null

        if (resolvedTmdbId == null && resolvedImdbId == null) {
            val cleanTitle = title
                .replace(Regex("""(?i)\s*[-–]?\s*s\d+.*$"""), "")
                .replace(Regex("""(?i)\s*[-–]?\s*season\s*\d+.*$"""), "")
                .replace(Regex("""(?i)\s*[-–]?\s*ep\s*\d+.*$"""), "")
                .replace(Regex("""\s*\((?:Season|S)\s*\d+\)""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""\s*\[[^]]*]"""), "")
                .replace(Regex("""\s*\(\d{4}\)"""), "")
                .replace(Regex("""(?i)\s*\((?:hindi|english|tamil|telugu|korean|japanese|dual audio|dubbed|subbed)[^)]*\)"""), "")
                .replace(Regex("""(?i)\b(?:1080p|720p|480p|2160p|4k|web-dl|bluray|dual audio|hindi dubbed)\b"""), "")
                .replace(Regex("""\s+"""), " ")
                .trim()

            if (cleanTitle.isNotBlank()) {
                var searchResults = try {
                    tmdbRepo.search(cleanTitle)
                } catch (_: Exception) {
                    emptyList()
                }
                if (searchResults.isEmpty()) {
                    val simplified = cleanTitle.replace(Regex("""[:\-/]+"""), " ").replace(Regex("""\s+"""), " ").trim()
                    if (simplified.isNotBlank() && simplified != cleanTitle) {
                        searchResults = try {
                            tmdbRepo.search(simplified)
                        } catch (_: Exception) {
                            emptyList()
                        }
                    }
                }
                val cleanYear = year?.trim()?.take(4)
                val targetIsSeries = type == MediaType.SERIES || type == MediaType.ANIME || type == MediaType.DRAMA
                val matched = searchResults
                    .filter { candidate ->
                        val candIsSeries = candidate.mediaType == MediaType.SERIES ||
                            candidate.mediaType == MediaType.ANIME ||
                            candidate.mediaType == MediaType.DRAMA
                        if (targetIsSeries) candIsSeries else candidate.mediaType == type
                    }
                    .let { typed ->
                        if (typed.isNotEmpty()) typed else searchResults
                    }
                    .let { pool ->
                        if (!cleanYear.isNullOrBlank()) {
                            pool.firstOrNull { it.year?.take(4) == cleanYear && it.title.trim().equals(cleanTitle, ignoreCase = true) }
                                ?: pool.firstOrNull { it.year?.take(4) == cleanYear }
                                ?: pool.firstOrNull { it.title.trim().equals(cleanTitle, ignoreCase = true) }
                                ?: pool.firstOrNull()
                        } else {
                            pool.firstOrNull { it.title.trim().equals(cleanTitle, ignoreCase = true) }
                                ?: pool.firstOrNull()
                        }
                    }
                resolvedTmdbId = matched?.tmdbId ?: matched?.id?.toIntOrNull()
            }
        }

        if (resolvedTmdbId == null && resolvedImdbId != null) {
            resolvedTmdbId = try {
                tmdbRepo.findTmdbIdByImdbId(resolvedImdbId, type)
            } catch (_: Exception) {
                null
            }
        }

        val isSeries = type == MediaType.SERIES || type == MediaType.ANIME || type == MediaType.DRAMA
        return theIntroDbClient.getSegments(
            tmdbId = resolvedTmdbId,
            imdbId = resolvedImdbId,
            season = if (isSeries) seasonNumber else null,
            episode = if (isSeries) episodeNumber else null,
            isSeries = isSeries
        )
    }

    suspend fun resolveTmdbId(
        mediaId: String,
        title: String,
        mediaType: MediaType,
        year: String? = null
    ): Int? = withContext(Dispatchers.IO) {
        val cleanId = mediaId
            .removePrefix("tmdb:")
            .removePrefix("movie:")
            .removePrefix("tv:")
            .removePrefix("moviebox:")
            .removePrefix("kmdl:")

            .removePrefix("animexin:")
            .removePrefix("fourkhdhub:")
            .removePrefix("hdhub4u:")
            .trim()

        val cachedItem = itemCache[mediaId] ?: itemCache[cleanId]
        var resolvedId = mediaId.toIntOrNull()
            ?: cleanId.toIntOrNull()
            ?: cachedItem?.tmdbId

        if (resolvedId == null && (cleanId.startsWith("tt") || mediaId.startsWith("tt"))) {
            val imdb = if (cleanId.startsWith("tt")) cleanId else mediaId
            resolvedId = try {
                tmdbRepo.findTmdbIdByImdbId(imdb, mediaType)
            } catch (_: Exception) {
                null
            }
        }

        if (resolvedId == null && title.isNotBlank()) {
            val cleanTitle = cleanTitleForTmdbLookup(title)
            if (cleanTitle.isNotBlank()) {
                val results = try {
                    tmdbRepo.search(cleanTitle)
                } catch (_: Exception) {
                    emptyList()
                }
                val isSeries = mediaType == MediaType.SERIES || mediaType == MediaType.ANIME || mediaType == MediaType.DRAMA
                val filtered = results.filter {
                    val itemSeries = it.mediaType == MediaType.SERIES || it.mediaType == MediaType.ANIME || it.mediaType == MediaType.DRAMA
                    itemSeries == isSeries
                }.ifEmpty { results }
                val matched = if (!year.isNullOrBlank()) {
                    filtered.firstOrNull { it.year == year && it.title.trim().equals(cleanTitle, ignoreCase = true) }
                        ?: filtered.firstOrNull { it.year == year }
                        ?: filtered.firstOrNull { it.title.trim().equals(cleanTitle, ignoreCase = true) }
                        ?: filtered.firstOrNull()
                } else {
                    filtered.firstOrNull { it.title.trim().equals(cleanTitle, ignoreCase = true) }
                        ?: filtered.firstOrNull()
                }
                resolvedId = matched?.tmdbId ?: matched?.id?.toIntOrNull()
            }
        }

        resolvedId
    }

    private fun cleanTitleForTmdbLookup(raw: String): String {
        return raw
            .replace(Regex("""\[[^]]*]"""), " ")
            .replace(Regex("""(?i)\s*[-–]?\s*s\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*season\s*\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*ep\s*\d+.*$"""), "")
            .replace(Regex("""\s*\((?:Season|S)\s*\d+\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\(\d{4}\)"""), "")
            .replace(Regex("""(?i)\s*\((?:hindi|english|tamil|telugu|korean|japanese|malayalam|kannada|bengali|dual audio|dubbed|subbed)[^)]*\)"""), "")
            .replace(Regex("""(?i)\b(?:1080p|720p|480p|2160p|4k|web-dl|bluray|dual audio|hindi dubbed)\b"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}
