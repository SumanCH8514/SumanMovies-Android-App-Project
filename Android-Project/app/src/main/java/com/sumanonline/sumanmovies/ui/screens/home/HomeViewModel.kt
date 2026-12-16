package com.sumanonline.sumanmovies.ui.screens.home

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ServerAvailability
import com.sumanonline.sumanmovies.data.models.ServerState
import com.sumanonline.sumanmovies.data.models.StreamMirror
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.data.models.isAnimeCandidate
import com.sumanonline.sumanmovies.data.remote.nxsha.NxshaLinkExtractor
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeUiState(
    val selectedCategory: String = "Movies",
    val heroItem: MediaItem? = null,
    val heroItems: List<MediaItem> = emptyList(),
    val isHeroBookmarked: Boolean = false,
    val bookmarkedIds: Set<String> = emptySet(),
    val continueWatching: List<WatchHistoryEntity> = emptyList(),

    val trendingMovies: List<MediaItem> = emptyList(),
    val indianCinemaMovies: List<MediaItem> = emptyList(),
    val animeMovies: List<MediaItem> = emptyList(),
    val popularMovies: List<MediaItem> = emptyList(),
    val actionAdventureMovies: List<MediaItem> = emptyList(),
    val sciFiFantasyMovies: List<MediaItem> = emptyList(),
    val comedyMovies: List<MediaItem> = emptyList(),
    val horrorThrillerMovies: List<MediaItem> = emptyList(),
    val romanceMovies: List<MediaItem> = emptyList(),
    val crimeMysteryMovies: List<MediaItem> = emptyList(),
    val topRatedMovies: List<MediaItem> = emptyList(),

    val indianMovies: List<MediaItem> = emptyList(),
    val nowPlaying: List<MediaItem> = emptyList(),
    val topRated: List<MediaItem> = emptyList(),

    val trendingTv: List<MediaItem> = emptyList(),
    val indianWebseries: List<MediaItem> = emptyList(),
    val popularTv: List<MediaItem> = emptyList(),
    val dramaSeries: List<MediaItem> = emptyList(),
    val crimeStories: List<MediaItem> = emptyList(),
    val comedySeries: List<MediaItem> = emptyList(),
    val sciFiFantasySeries: List<MediaItem> = emptyList(),
    val actionAdventureSeries: List<MediaItem> = emptyList(),
    val mysterySuspenseSeries: List<MediaItem> = emptyList(),
    val kDramaSensations: List<MediaItem> = emptyList(),
    val topRatedTv: List<MediaItem> = emptyList(),

    val indianTv: List<MediaItem> = emptyList(),
    val hollywoodTv: List<MediaItem> = emptyList(),
    val koreanTv: List<MediaItem> = emptyList(),
    val chineseTv: List<MediaItem> = emptyList(),
    val turkishTv: List<MediaItem> = emptyList(),
    val airingToday: List<MediaItem> = emptyList(),

    val trendingAnime: List<MediaItem> = emptyList(),
    val newSeasonAnime: List<MediaItem> = emptyList(),
    val popularAnime: List<MediaItem> = emptyList(),
    val japaneseAnime: List<MediaItem> = emptyList(),
    val chineseAnime: List<MediaItem> = emptyList(),
    val hallOfFameAnime: List<MediaItem> = emptyList(),
    val actionAnime: List<MediaItem> = emptyList(),
    val fantasyAnime: List<MediaItem> = emptyList(),
    val romanceAnime: List<MediaItem> = emptyList(),
    val darkMysteryAnime: List<MediaItem> = emptyList(),
    val comedyAnime: List<MediaItem> = emptyList(),
    val actionAnimeMovies: List<MediaItem> = emptyList(),
    val fantasyAnimeMovies: List<MediaItem> = emptyList(),
    val studioPosters: Map<String, List<String>> = emptyMap(),
    val seasonPosters: Map<String, List<String>> = emptyMap(),
    val exploreAnimeCatalog: List<MediaItem> = emptyList(),
    val exploreAnimePage: Int = 0,
    val exploreAnimeHasMore: Boolean = true,
    val exploreAnimeTotalCount: Int = 0,
    val isLoadingMoreAnimeCatalog: Boolean = false,

    val kDrama: List<MediaItem> = emptyList(),
    val chineseDrama: List<MediaItem> = emptyList(),
    val indianDrama: List<MediaItem> = emptyList(),
    val turkishDrama: List<MediaItem> = emptyList(),
    val pakistaniDrama: List<MediaItem> = emptyList(),
    val popularDramas: List<MediaItem> = emptyList(),

    val isLoading: Boolean = true,
    val userToastMessage: String? = null,
    val showDownloadModal: Boolean = false,
    val downloadPageTitle: String = "",
    val downloadModalServer: StreamingServer = StreamingServer.FOURKHDHUB,
    val downloadServerStates: Map<StreamingServer, ServerState> = emptyMap(),
    val isDownloadModalLoading: Boolean = false,
    val downloadIsAnime: Boolean = false,
    val resolvingStreamUrl: String? = null,
    val expandingMirrorUrls: Set<String> = emptySet(),
    val showNxshaVerification: Boolean = false,
    val nxshaTargetUrl: String? = null
)

class HomeViewModel(private val repository: MediaRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val categories = listOf("Movies", "Series", "Anime", "Drama")

    private var activeDownloadTarget: WatchHistoryEntity? = null
    private var activeDownloadBaseTitle: String = ""
    private var activeDownloadYear: String? = null
    private var activeDownloadIsSeries: Boolean = false
    private var activeDownloadJob: Job? = null
    private var activeResolveJob: Job? = null

    init {
        loadData()
        observeContinueWatching()
        observeFavorites()
    }

    private fun observeContinueWatching() {
        viewModelScope.launch {
            repository.getContinueWatchingFlow().collectLatest { list ->
                _uiState.value = _uiState.value.copy(continueWatching = list)
            }
        }
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            repository.getFavoritesFlow().collectLatest { favorites ->
                val set = favorites.map { it.id }.toSet()
                _uiState.value = _uiState.value.copy(
                    bookmarkedIds = set,
                    isHeroBookmarked = _uiState.value.heroItem?.let { set.contains(it.id) } ?: false
                )
            }
        }
    }

    private fun extractFeatured(primary: List<MediaItem>, fallback: List<MediaItem> = emptyList()): List<MediaItem> {
        val combined = (primary + fallback).distinctBy { it.id }
        val withBackdrops = combined.filter { !it.backdropUrl.isNullOrBlank() }
        val result = if (withBackdrops.size >= 3) {
            withBackdrops.take(5)
        } else if (combined.isNotEmpty()) {
            combined.take(5)
        } else {
            emptyList()
        }
        return result
    }

    fun selectCategory(cat: String) {
        val currentItems = when (cat) {
            "Movies" -> extractFeatured(_uiState.value.trendingMovies, _uiState.value.popularMovies)
            "Series" -> extractFeatured(_uiState.value.trendingTv, _uiState.value.popularTv)
            "Anime" -> extractFeatured(_uiState.value.trendingAnime, _uiState.value.popularAnime)
            "Drama" -> extractFeatured(_uiState.value.kDrama, _uiState.value.popularDramas)
            else -> extractFeatured(_uiState.value.trendingMovies, _uiState.value.popularMovies)
        }
        val first = currentItems.firstOrNull() ?: _uiState.value.heroItem
        _uiState.value = _uiState.value.copy(
            selectedCategory = cat,
            heroItem = first,
            heroItems = currentItems,
            isHeroBookmarked = first?.let { _uiState.value.bookmarkedIds.contains(it.id) } ?: false
        )
        enrichHeroLogos(currentItems, cat)

        when (cat) {
            "Series" -> if (_uiState.value.trendingTv.isEmpty()) loadSeriesData()
            "Anime" -> if (_uiState.value.trendingAnime.isEmpty()) loadAnimeData()
            "Drama" -> if (_uiState.value.popularDramas.isEmpty() && _uiState.value.kDrama.isEmpty()) loadDramaData()
            "Movies" -> if (_uiState.value.trendingMovies.isEmpty()) loadMoviesData()
        }
    }

    private var heroLogoJob: kotlinx.coroutines.Job? = null

    private fun enrichHeroLogos(items: List<MediaItem>, category: String) {
        if (items.isEmpty()) return
        heroLogoJob?.cancel()
        heroLogoJob = viewModelScope.launch {
            val enriched = coroutineScope {
                items.map { item ->
                    async(Dispatchers.IO) {
                        val logo = repository.getHeroLogoUrl(item)
                        if (!logo.isNullOrBlank()) item.copy(logoUrl = logo) else item
                    }
                }.awaitAll()
            }
            if (_uiState.value.selectedCategory == category &&
                _uiState.value.heroItems.map { it.id } == items.map { it.id }
            ) {
                _uiState.value = _uiState.value.copy(
                    heroItems = enriched,
                    heroItem = enriched.firstOrNull() ?: _uiState.value.heroItem
                )
            }
        }
    }

    fun toggleBookmark(item: MediaItem) {
        viewModelScope.launch {
            repository.toggleFavorite(item)
        }
    }

    fun toggleBookmarkHero() {
        val hero = _uiState.value.heroItem ?: return
        toggleBookmark(hero)
    }

    fun removeContinueWatching(id: String, mediaId: String = "") {
        viewModelScope.launch {
            val target = _uiState.value.continueWatching.firstOrNull { it.id == id || it.mediaId == id || (mediaId.isNotBlank() && it.mediaId == mediaId) }
            val resolvedMediaId = mediaId.ifBlank { target?.mediaId ?: id.substringBefore(":") }
            _uiState.value = _uiState.value.copy(
                continueWatching = _uiState.value.continueWatching.filter { it.id != id && it.mediaId != resolvedMediaId },
                userToastMessage = "Removed from Continue Watching"
            )
            repository.removeContinueWatchingItem(id, resolvedMediaId)
        }
    }

    fun markWatched(id: String, mediaId: String = "") {
        viewModelScope.launch {
            val target = _uiState.value.continueWatching.firstOrNull { it.id == id || it.mediaId == id || (mediaId.isNotBlank() && it.mediaId == mediaId) }
            val resolvedMediaId = mediaId.ifBlank { target?.mediaId ?: id.substringBefore(":") }
            _uiState.value = _uiState.value.copy(
                continueWatching = _uiState.value.continueWatching.filter { it.id != id && it.mediaId != resolvedMediaId },
                userToastMessage = "Marked as completed"
            )
            repository.markContinueWatchingCompleted(id, resolvedMediaId)
        }
    }

    fun restartProgress(id: String) {
        viewModelScope.launch {
            repository.resetWatchProgress(id)
        }
    }

    fun clearAllContinueWatching() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                continueWatching = emptyList(),
                userToastMessage = "Continue Watching cleared"
            )
            repository.clearContinueWatching()
        }
    }

    fun clearToastMessage() {
        _uiState.value = _uiState.value.copy(userToastMessage = null)
    }

    private fun cleanContinueWatchingTitle(raw: String): String {
        return raw
            .replace(Regex("""(?i)\s*-\s*s\d+e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*s\d+e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*-\s*season\s*\d+.*$"""), "")
            .trim()
            .ifBlank { raw }
    }

    fun openDownloadModal(item: WatchHistoryEntity) {
        activeDownloadJob?.cancel()
        activeResolveJob?.cancel()

        val isSeries = item.mediaType.equals("SERIES", ignoreCase = true) ||
            item.mediaType.equals("ANIME", ignoreCase = true) ||
            item.mediaType.equals("DRAMA", ignoreCase = true)
        val cleanTitle = cleanContinueWatchingTitle(item.title)
        val cachedItem = repository.getCachedItem(item.mediaId)
        val year = cachedItem?.year
        val isAnime = item.mediaType.equals("ANIME", ignoreCase = true) ||
            isAnimeCandidate(cleanTitle, cachedItem?.mediaType, cachedItem?.genres, item.mediaId)

        val downloadProviders = if (isAnime) {
            listOf(
                StreamingServer.FOURKHDHUB,
                StreamingServer.HDHUB4U,
                StreamingServer.PLAY4U,
                StreamingServer.MOVIEBOX,
                StreamingServer.REANIME
            )
        } else {
            listOf(
                StreamingServer.FOURKHDHUB,
                StreamingServer.HDHUB4U,
                StreamingServer.PLAY4U,
                StreamingServer.MOVIEBOX
            )
        }

        val seasonArg = if (isSeries) item.seasonNumber else 0
        val episodeArg = if (isSeries) item.episodeNumber else 0

        val cachedStates = mutableMapOf<StreamingServer, ServerState>()
        for (srv in downloadProviders) {
            val cached = repository.getCachedServerState(
                server = srv,
                title = cleanTitle,
                season = seasonArg,
                episode = episodeArg,
                providerId = item.mediaId,
                releaseYear = year
            )
            if (cached != null) {
                cachedStates[srv] = cached
            }
        }

        val preferred = repository.getSelectedServer(item.mediaId)
        val initialServer = when {
            item.mediaId.startsWith("moviebox:") -> StreamingServer.MOVIEBOX
            item.mediaId.startsWith("reanime:") && isAnime -> StreamingServer.REANIME
            preferred in downloadProviders -> preferred
            else -> StreamingServer.FOURKHDHUB
        }

        val chosenServer = if (cachedStates[initialServer]?.status == ServerAvailability.AVAILABLE) {
            initialServer
        } else {
            cachedStates.entries.firstOrNull { it.value.status == ServerAvailability.AVAILABLE }?.key ?: initialServer
        }

        val pageTitle = if (isSeries) {
            "$cleanTitle S${item.seasonNumber}.E${item.episodeNumber} Download Page"
        } else {
            "$cleanTitle Download Page"
        }

        activeDownloadTarget = item
        activeDownloadBaseTitle = cleanTitle
        activeDownloadYear = year
        activeDownloadIsSeries = isSeries

        val alreadyAvailable = cachedStates[chosenServer]?.status == ServerAvailability.AVAILABLE
        _uiState.value = _uiState.value.copy(
            showDownloadModal = true,
            downloadPageTitle = pageTitle,
            downloadModalServer = chosenServer,
            downloadServerStates = cachedStates,
            downloadIsAnime = isAnime,
            isDownloadModalLoading = !alreadyAvailable,
            resolvingStreamUrl = null
        )

        if (!alreadyAvailable) {
            fetchDownloadQualities(chosenServer)
        }
    }

    fun selectDownloadServer(server: StreamingServer) {
        _uiState.value = _uiState.value.copy(downloadModalServer = server)
        val currentStreams = _uiState.value.downloadServerStates[server]?.streams
        if (currentStreams.isNullOrEmpty()) {
            fetchDownloadQualities(server)
        }
    }

    fun retryDownloadFetch() {
        fetchDownloadQualities(_uiState.value.downloadModalServer, forceRefresh = true)
    }

    fun expandStreamMirrors(server: StreamingServer, stream: StreamSource) {
        if (server != StreamingServer.HDHUB4U) return
        if (stream.mirrors.isNotEmpty() || _uiState.value.expandingMirrorUrls.contains(stream.url)) return

        viewModelScope.launch {
            _uiState.update { it.copy(expandingMirrorUrls = it.expandingMirrorUrls + stream.url) }
            val resolvedMirrors = try {
                repository.resolveHdhub4uMirrors(stream.url)
            } catch (_: Exception) {
                emptyList()
            }
            _uiState.update { state ->
                val serverState = state.downloadServerStates[server]
                val updatedStates = if (serverState != null) {
                    val newStreams = if (resolvedMirrors.isNotEmpty()) {
                        serverState.streams.map { s ->
                            if (s.url == stream.url) s.copy(mirrors = resolvedMirrors) else s
                        }
                    } else {
                        serverState.streams.filterNot { it.url == stream.url }
                    }
                    state.downloadServerStates.toMutableMap().apply {
                        put(server, serverState.copy(streams = newStreams))
                    }
                } else {
                    state.downloadServerStates
                }
                state.copy(
                    downloadServerStates = updatedStates,
                    expandingMirrorUrls = state.expandingMirrorUrls - stream.url
                )
            }
        }
    }

    fun onNxshaLinksExtracted(streams: List<StreamSource>) {
        _uiState.update {
            it.copy(
                showNxshaVerification = false,
                isDownloadModalLoading = true
            )
        }
        viewModelScope.launch {
            val verifiedStreams = try {
                repository.filterValidPixelDrainStreams(streams)
            } catch (_: Exception) {
                streams
            }
            _uiState.update { state ->
                val updated = state.downloadServerStates.toMutableMap()
                updated[StreamingServer.NXSHA] = ServerState(
                    server = StreamingServer.NXSHA,
                    status = if (verifiedStreams.isNotEmpty()) ServerAvailability.AVAILABLE else ServerAvailability.CONTENT_UNAVAILABLE,
                    streams = verifiedStreams,
                    bestQuality = verifiedStreams.firstOrNull()?.quality,
                    errorMessage = if (verifiedStreams.isEmpty()) "No valid media links found after Security Check." else null
                )
                state.copy(
                    downloadServerStates = updated,
                    showNxshaVerification = false,
                    isDownloadModalLoading = false
                )
            }
        }
    }

    fun dismissNxshaVerification() {
        _uiState.update { state ->
            val updated = state.downloadServerStates.toMutableMap()
            val currentNxsha = updated[StreamingServer.NXSHA]
            if (currentNxsha == null || currentNxsha.streams.isEmpty()) {
                updated[StreamingServer.NXSHA] = ServerState(
                    server = StreamingServer.NXSHA,
                    status = ServerAvailability.CONTENT_UNAVAILABLE,
                    errorMessage = "Solve the Security Check to unlock Nxsha direct links."
                )
            }
            state.copy(
                downloadServerStates = updated,
                showNxshaVerification = false,
                isDownloadModalLoading = false
            )
        }
    }

    fun closeDownloadModal() {
        activeDownloadJob?.cancel()
        activeResolveJob?.cancel()
        _uiState.value = _uiState.value.copy(
            showDownloadModal = false,
            isDownloadModalLoading = false,
            resolvingStreamUrl = null
        )
    }

    private fun fetchDownloadQualities(server: StreamingServer, forceRefresh: Boolean = false) {
        val target = activeDownloadTarget ?: return
        activeDownloadJob?.cancel()
        activeDownloadJob = viewModelScope.launch {
            if (server == StreamingServer.NXSHA) {
                val mediaType = try {
                    MediaType.valueOf(target.mediaType)
                } catch (_: Exception) {
                    if (activeDownloadIsSeries) MediaType.SERIES else MediaType.MOVIE
                }
                val tmdbId = repository.resolveTmdbId(target.mediaId, activeDownloadBaseTitle, mediaType, activeDownloadYear)
                if (tmdbId == null) {
                    _uiState.update { state ->
                        val updated = state.downloadServerStates.toMutableMap()
                        updated[StreamingServer.NXSHA] = ServerState(
                            server = StreamingServer.NXSHA,
                            status = ServerAvailability.NOT_FOUND,
                            errorMessage = "TMDB ID not available for Nxsha."
                        )
                        state.copy(downloadServerStates = updated, isDownloadModalLoading = false)
                    }
                } else {
                    val seasonArg = if (activeDownloadIsSeries) target.seasonNumber else 0
                    val episodeArg = if (activeDownloadIsSeries) target.episodeNumber else 0
                    val url = NxshaLinkExtractor.buildUrl(tmdbId, mediaType, seasonArg, episodeArg)
                    _uiState.update {
                        it.copy(
                            showNxshaVerification = true,
                            nxshaTargetUrl = url,
                            isDownloadModalLoading = false
                        )
                    }
                }
                return@launch
            }

            _uiState.update { state ->
                val checking = state.downloadServerStates.toMutableMap()
                checking[server] = ServerState(server = server, status = ServerAvailability.CHECKING)
                state.copy(
                    downloadServerStates = checking,
                    isDownloadModalLoading = true
                )
            }

            if (activeDownloadYear.isNullOrBlank() && target.mediaId.toIntOrNull() != null) {
                val mediaType = try {
                    MediaType.valueOf(target.mediaType)
                } catch (_: Exception) {
                    if (activeDownloadIsSeries) MediaType.SERIES else MediaType.MOVIE
                }
                val details = try {
                    repository.getDetails(target.mediaId, mediaType)
                } catch (_: Exception) {
                    null
                }
                if (details != null) {
                    activeDownloadYear = details.year ?: details.releaseDate?.take(4)
                }
            }

            val seasonArg = if (activeDownloadIsSeries) target.seasonNumber else 0
            val episodeArg = if (activeDownloadIsSeries) target.episodeNumber else 0

            val resolved = repository.resolveServer(
                server = server,
                title = activeDownloadBaseTitle,
                season = seasonArg,
                episode = episodeArg,
                providerId = target.mediaId,
                releaseYear = activeDownloadYear,
                forceRefresh = forceRefresh
            )

            _uiState.update { state ->
                val updated = state.downloadServerStates.toMutableMap()
                updated[server] = resolved
                state.copy(
                    downloadServerStates = updated,
                    isDownloadModalLoading = false
                )
            }
        }
    }

    fun downloadStreamOption(
        context: Context,
        stream: StreamSource,
        mirror: StreamMirror? = null,
        onComplete: () -> Unit = {}
    ) {
        val target = activeDownloadTarget ?: return
        val targetStream = if (mirror != null && mirror.url.isNotBlank()) {
            stream.copy(
                url = mirror.url,
                mirrorName = mirror.name,
                isLockerUrl = mirror.isLocker || repository.isLockerUrl(mirror.url)
            )
        } else {
            stream.copy(
                isLockerUrl = stream.isLockerUrl || repository.isLockerUrl(stream.url)
            )
        }

        val isLocker = targetStream.isLockerUrl || repository.isLockerUrl(targetStream.url)
        if (isLocker) {
            activeResolveJob?.cancel()
            activeResolveJob = viewModelScope.launch {
                _uiState.value = _uiState.value.copy(resolvingStreamUrl = targetStream.url)
                val resolved = repository.resolveLockerUrl(targetStream.url)
                _uiState.value = _uiState.value.copy(resolvingStreamUrl = null)

                if (resolved != null && resolved.url.isNotBlank() && !repository.isLockerUrl(resolved.url)) {
                    val finalStream = targetStream.copy(
                        url = resolved.url,
                        headers = resolved.headers,
                        format = resolved.format,
                        codec = resolved.codec,
                        isLockerUrl = false
                    )
                    startDownloadInternal(context, target, finalStream)
                    onComplete()
                } else {
                    Toast.makeText(context, "Could not resolve direct CDN download link. Try another mirror.", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            startDownloadInternal(context, target, targetStream)
            onComplete()
        }
    }

    fun copyDirectStreamLink(
        context: Context,
        stream: StreamSource,
        mirror: StreamMirror? = null
    ) {
        val targetStream = if (mirror != null && mirror.url.isNotBlank()) {
            stream.copy(
                url = mirror.url,
                mirrorName = mirror.name,
                isLockerUrl = mirror.isLocker || repository.isLockerUrl(mirror.url)
            )
        } else {
            stream.copy(
                isLockerUrl = stream.isLockerUrl || repository.isLockerUrl(stream.url)
            )
        }

        fun copyToClipboard(url: String, isDirect: Boolean) {
            try {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("Direct Video Link", url)
                clipboard.setPrimaryClip(clip)
                val msg = if (isDirect) "Direct link copied to clipboard" else "Link copied to clipboard"
                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Link copied to clipboard", Toast.LENGTH_SHORT).show()
            }
        }

        val isLocker = targetStream.isLockerUrl || repository.isLockerUrl(targetStream.url)
        if (!isLocker && targetStream.url.isNotBlank()) {
            copyToClipboard(targetStream.url, isDirect = true)
            return
        }

        activeResolveJob?.cancel()
        activeResolveJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(resolvingStreamUrl = targetStream.url)
            try {
                val resolved = repository.resolveLockerUrl(targetStream.url)
                if (resolved != null && resolved.url.isNotBlank() && !repository.isLockerUrl(resolved.url)) {
                    copyToClipboard(resolved.url, isDirect = true)
                } else {
                    copyToClipboard(targetStream.url, isDirect = false)
                }
            } catch (_: Exception) {
                copyToClipboard(targetStream.url, isDirect = false)
            } finally {
                _uiState.value = _uiState.value.copy(resolvingStreamUrl = null)
            }
        }
    }

    private fun startDownloadInternal(
        context: Context,
        target: WatchHistoryEntity,
        stream: StreamSource
    ) {
        viewModelScope.launch {
            val itemTitle = if (activeDownloadIsSeries) {
                "$activeDownloadBaseTitle - S${target.seasonNumber}E${target.episodeNumber}"
            } else {
                activeDownloadBaseTitle
            }
            val mediaType = try {
                MediaType.valueOf(target.mediaType)
            } catch (_: Exception) {
                if (activeDownloadIsSeries) MediaType.SERIES else MediaType.MOVIE
            }
            val mediaItem = MediaItem(
                id = target.mediaId,
                title = itemTitle,
                posterUrl = target.posterUrl ?: target.stillUrl ?: target.backdropUrl,
                backdropUrl = target.backdropUrl,
                mediaType = mediaType
            )
            val episode = if (activeDownloadIsSeries) {
                Episode(
                    id = target.id,
                    episodeNumber = target.episodeNumber,
                    seasonNumber = target.seasonNumber,
                    title = "Episode ${target.episodeNumber}",
                    stillUrl = target.stillUrl
                )
            } else null

            repository.startDownload(mediaItem, stream, episode)
            Toast.makeText(context, "Starting download: $itemTitle", Toast.LENGTH_SHORT).show()
            _uiState.value = _uiState.value.copy(showDownloadModal = false, resolvingStreamUrl = null)
        }
    }

    fun loadData() {
        loadMoviesData()
    }

    private fun loadMoviesData() {
        viewModelScope.launch {
            if (_uiState.value.trendingMovies.isEmpty()) {
                _uiState.value = _uiState.value.copy(isLoading = true)
            }

            try {
                val trendingMovies = repository.getTrendingMovies()
                val heroMovies = extractFeatured(trendingMovies)
                val activeHero = heroMovies.firstOrNull() ?: _uiState.value.heroItem

                _uiState.value = _uiState.value.copy(
                    heroItem = activeHero,
                    heroItems = heroMovies,
                    trendingMovies = trendingMovies,
                    isHeroBookmarked = activeHero?.let { _uiState.value.bookmarkedIds.contains(it.id) } ?: false,
                    isLoading = false
                )
                enrichHeroLogos(heroMovies, "Movies")

                coroutineScope {
                    val indianDef = async(Dispatchers.IO) { repository.getIndianMovies() }
                    val animeMoviesDef = async(Dispatchers.IO) { repository.getAnimeMovies() }
                    val popularDef = async(Dispatchers.IO) { repository.getPopularMovies() }
                    val actionDef = async(Dispatchers.IO) { repository.getActionAdventureMovies() }
                    val sciFiDef = async(Dispatchers.IO) { repository.getSciFiFantasyMovies() }
                    val comedyDef = async(Dispatchers.IO) { repository.getComedyMovies() }
                    val horrorDef = async(Dispatchers.IO) { repository.getHorrorThrillerMovies() }
                    val romanceDef = async(Dispatchers.IO) { repository.getRomanceMovies() }
                    val crimeDef = async(Dispatchers.IO) { repository.getCrimeMysteryMovies() }
                    val topRatedDef = async(Dispatchers.IO) { repository.getTopRatedMovies() }
                    val nowPlayingDef = async(Dispatchers.IO) { repository.getNowPlayingMovies() }

                    val indian = indianDef.await()
                    val animeM = animeMoviesDef.await()
                    val popular = popularDef.await()
                    val action = actionDef.await()
                    val sciFi = sciFiDef.await()
                    val comedy = comedyDef.await()
                    val horror = horrorDef.await()
                    val romance = romanceDef.await()
                    val crime = crimeDef.await()
                    val topRated = topRatedDef.await()
                    val nowPlaying = nowPlayingDef.await()

                    _uiState.value = _uiState.value.copy(
                        indianCinemaMovies = indian,
                        animeMovies = animeM,
                        popularMovies = popular,
                        actionAdventureMovies = action,
                        sciFiFantasyMovies = sciFi,
                        comedyMovies = comedy,
                        horrorThrillerMovies = horror,
                        romanceMovies = romance,
                        crimeMysteryMovies = crime,
                        topRatedMovies = topRated,
                        indianMovies = indian,
                        nowPlaying = nowPlaying,
                        topRated = topRated,
                        isLoading = false
                    )
                }

                launch(Dispatchers.IO) {
                    delay(1200L)
                    if (_uiState.value.trendingTv.isEmpty()) {
                        loadSeriesData(background = true)
                    }
                }
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false)
            }
        }
    }

    private fun loadSeriesData(background: Boolean = false) {
        viewModelScope.launch {
            if (!background && _uiState.value.trendingTv.isEmpty()) {
                _uiState.value = _uiState.value.copy(isLoading = true)
            }
            try {
                coroutineScope {
                    val trendingTvDef = async(Dispatchers.IO) { repository.getTrendingTv() }
                    val indianTvDef = async(Dispatchers.IO) { repository.getIndianTv() }
                    val popularTvDef = async(Dispatchers.IO) { repository.getPopularTv() }
                    val dramaSeriesDef = async(Dispatchers.IO) { repository.getDramaSeries() }
                    val crimeStoriesDef = async(Dispatchers.IO) { repository.getCrimeSeries() }
                    val comedySeriesDef = async(Dispatchers.IO) { repository.getComedySeries() }
                    val sciFiSeriesDef = async(Dispatchers.IO) { repository.getSciFiFantasySeries() }
                    val actionSeriesDef = async(Dispatchers.IO) { repository.getActionAdventureSeries() }
                    val mysterySeriesDef = async(Dispatchers.IO) { repository.getMysterySuspenseSeries() }
                    val kDramaDef = async(Dispatchers.IO) { repository.getKDrama() }
                    val topRatedTvDef = async(Dispatchers.IO) { repository.getTopRatedTv() }
                    val hollywoodTvDef = async(Dispatchers.IO) { repository.getHollywoodTv() }
                    val koreanTvDef = async(Dispatchers.IO) { repository.getKoreanTv() }
                    val chineseTvDef = async(Dispatchers.IO) { repository.getChineseTv() }
                    val turkishTvDef = async(Dispatchers.IO) { repository.getTurkishTv() }
                    val airingTodayDef = async(Dispatchers.IO) { repository.getAiringTodayTv() }

                    val trendingTv = trendingTvDef.await()
                    val indianWebseries = indianTvDef.await()
                    val popularTv = popularTvDef.await()
                    val dramaSeries = dramaSeriesDef.await()
                    val crimeStories = crimeStoriesDef.await()
                    val comedySeries = comedySeriesDef.await()
                    val sciFiFantasySeries = sciFiSeriesDef.await()
                    val actionAdventureSeries = actionSeriesDef.await()
                    val mysterySuspenseSeries = mysterySeriesDef.await()
                    val kDramaSensations = kDramaDef.await()
                    val topRatedTv = topRatedTvDef.await()
                    val hollywoodTv = hollywoodTvDef.await()
                    val koreanTv = koreanTvDef.await()
                    val chineseTv = chineseTvDef.await()
                    val turkishTv = turkishTvDef.await()
                    val airingToday = airingTodayDef.await()

                    val isSeriesActive = _uiState.value.selectedCategory == "Series"
                    val finalHeroItems = if (isSeriesActive) extractFeatured(trendingTv, popularTv) else _uiState.value.heroItems
                    val activeHero = if (isSeriesActive) finalHeroItems.firstOrNull() ?: _uiState.value.heroItem else _uiState.value.heroItem

                    _uiState.value = _uiState.value.copy(
                        heroItem = activeHero,
                        heroItems = finalHeroItems,
                        isHeroBookmarked = activeHero?.let { _uiState.value.bookmarkedIds.contains(it.id) } ?: false,
                        trendingTv = trendingTv,
                        indianWebseries = indianWebseries,
                        popularTv = popularTv,
                        dramaSeries = dramaSeries,
                        crimeStories = crimeStories,
                        comedySeries = comedySeries,
                        sciFiFantasySeries = sciFiFantasySeries,
                        actionAdventureSeries = actionAdventureSeries,
                        mysterySuspenseSeries = mysterySuspenseSeries,
                        kDramaSensations = kDramaSensations,
                        topRatedTv = topRatedTv,
                        indianTv = indianWebseries,
                        hollywoodTv = hollywoodTv,
                        koreanTv = koreanTv,
                        chineseTv = chineseTv,
                        turkishTv = turkishTv,
                        airingToday = airingToday,
                        isLoading = if (isSeriesActive) false else _uiState.value.isLoading
                    )
                    if (isSeriesActive) {
                        enrichHeroLogos(finalHeroItems, "Series")
                    }
                }
            } catch (_: Exception) {
                if (_uiState.value.selectedCategory == "Series") {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                }
            }
        }
    }

    private fun loadAnimeData() {
        viewModelScope.launch {
            if (_uiState.value.trendingAnime.isEmpty()) {
                _uiState.value = _uiState.value.copy(isLoading = true)
            }
            try {
                coroutineScope {
                    val bundleDef = async(Dispatchers.IO) { repository.getAnimeHomeBundle() }
                    val exploreDef = async(Dispatchers.IO) { repository.getExploreAnimeCatalog(page = 1, perPage = 24) }
                    val japaneseAnimeDef = async(Dispatchers.IO) { repository.getJapaneseAnime() }
                    val chineseAnimeDef = async(Dispatchers.IO) { repository.getChineseAnime() }

                    val bundle = bundleDef.await()
                    val explorePage1 = exploreDef.await()
                    val japaneseAnime = japaneseAnimeDef.await()
                    val chineseAnime = chineseAnimeDef.await()

                    val trendingAnime = bundle.top10Trending.ifEmpty { repository.getTrendingAnime() }
                    val newSeasonAnime = bundle.latestReleased.ifEmpty { repository.getNewSeasonAnime() }
                    val popularAnime = bundle.actionPulse.ifEmpty { repository.getPopularAnime() }
                    val hallOfFame = bundle.hallOfFame
                    val actionAnime = bundle.actionPulse
                    val fantasyAnime = bundle.fantasyRealm
                    val romanceAnime = bundle.pureRomance
                    val darkMystery = bundle.darkThrills
                    val comedyAnime = bundle.comedyZone
                    val actionMovies = bundle.actionMovies
                    val fantasyMovies = bundle.fantasyMovies

                    val isAnimeActive = _uiState.value.selectedCategory == "Anime"
                    val finalHeroItems = if (isAnimeActive) extractFeatured(trendingAnime, popularAnime) else _uiState.value.heroItems
                    val activeHero = if (isAnimeActive) finalHeroItems.firstOrNull() ?: _uiState.value.heroItem else _uiState.value.heroItem

                    _uiState.value = _uiState.value.copy(
                        heroItem = activeHero,
                        heroItems = finalHeroItems,
                        isHeroBookmarked = activeHero?.let { _uiState.value.bookmarkedIds.contains(it.id) } ?: false,
                        trendingAnime = trendingAnime,
                        newSeasonAnime = newSeasonAnime,
                        popularAnime = popularAnime,
                        japaneseAnime = japaneseAnime,
                        chineseAnime = chineseAnime,
                        hallOfFameAnime = hallOfFame,
                        actionAnime = actionAnime,
                        fantasyAnime = fantasyAnime,
                        romanceAnime = romanceAnime,
                        darkMysteryAnime = darkMystery,
                        comedyAnime = comedyAnime,
                        actionAnimeMovies = actionMovies,
                        fantasyAnimeMovies = fantasyMovies,
                        studioPosters = bundle.studioPosters,
                        seasonPosters = bundle.seasonPosters,
                        exploreAnimeCatalog = explorePage1.first,
                        exploreAnimePage = if (explorePage1.first.isNotEmpty()) 1 else 0,
                        exploreAnimeHasMore = explorePage1.second,
                        exploreAnimeTotalCount = explorePage1.third,
                        isLoading = if (isAnimeActive) false else _uiState.value.isLoading
                    )
                    if (isAnimeActive) {
                        enrichHeroLogos(finalHeroItems, "Anime")
                    }
                }
            } catch (_: Exception) {
                if (_uiState.value.selectedCategory == "Anime") {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                }
            }
        }
    }

    fun loadNextExploreAnimePage() {
        val snapshot = _uiState.value
        if (snapshot.selectedCategory != "Anime") return
        if (snapshot.isLoadingMoreAnimeCatalog || !snapshot.exploreAnimeHasMore) return
        val nextPage = snapshot.exploreAnimePage + 1
        _uiState.value = snapshot.copy(isLoadingMoreAnimeCatalog = true)
        viewModelScope.launch {
            try {
                val (newItems, hasMore, total) = withContext(Dispatchers.IO) {
                    repository.getExploreAnimeCatalog(page = nextPage, perPage = 24)
                }
                val combined = (_uiState.value.exploreAnimeCatalog + newItems).distinctBy { it.id }
                _uiState.value = _uiState.value.copy(
                    exploreAnimeCatalog = combined,
                    exploreAnimePage = nextPage,
                    exploreAnimeHasMore = hasMore && newItems.isNotEmpty(),
                    exploreAnimeTotalCount = if (total > 0) total else _uiState.value.exploreAnimeTotalCount,
                    isLoadingMoreAnimeCatalog = false
                )
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(isLoadingMoreAnimeCatalog = false)
            }
        }
    }

    private fun loadDramaData() {
        viewModelScope.launch {
            if (_uiState.value.popularDramas.isEmpty() && _uiState.value.kDrama.isEmpty()) {
                _uiState.value = _uiState.value.copy(isLoading = true)
            }
            try {
                coroutineScope {
                    val chineseDramaDef = async(Dispatchers.IO) { repository.getChineseDrama() }
                    val indianDramaDef = async(Dispatchers.IO) { repository.getIndianDrama() }
                    val turkishDramaDef = async(Dispatchers.IO) { repository.getTurkishDrama() }
                    val pakistaniDramaDef = async(Dispatchers.IO) { repository.getPakistaniDrama() }
                    val popularDramasDef = async(Dispatchers.IO) { repository.getPopularDramas() }
                    val kDramaDef = async(Dispatchers.IO) { repository.getKDrama() }

                    val chineseDrama = chineseDramaDef.await()
                    val indianDrama = indianDramaDef.await()
                    val turkishDrama = turkishDramaDef.await()
                    val pakistaniDrama = pakistaniDramaDef.await()
                    val popularDramas = popularDramasDef.await()
                    val kDrama = kDramaDef.await()

                    val isDramaActive = _uiState.value.selectedCategory == "Drama"
                    val finalHeroItems = if (isDramaActive) extractFeatured(kDrama, popularDramas) else _uiState.value.heroItems
                    val activeHero = if (isDramaActive) finalHeroItems.firstOrNull() ?: _uiState.value.heroItem else _uiState.value.heroItem

                    _uiState.value = _uiState.value.copy(
                        heroItem = activeHero,
                        heroItems = finalHeroItems,
                        isHeroBookmarked = activeHero?.let { _uiState.value.bookmarkedIds.contains(it.id) } ?: false,
                        kDrama = kDrama,
                        chineseDrama = chineseDrama,
                        indianDrama = indianDrama,
                        turkishDrama = turkishDrama,
                        pakistaniDrama = pakistaniDrama,
                        popularDramas = popularDramas,
                        isLoading = if (isDramaActive) false else _uiState.value.isLoading
                    )
                    if (isDramaActive) {
                        enrichHeroLogos(finalHeroItems, "Drama")
                    }
                }
            } catch (_: Exception) {
                if (_uiState.value.selectedCategory == "Drama") {
                    _uiState.value = _uiState.value.copy(isLoading = false)
                }
            }
        }
    }
}
