package com.sumanonline.sumanmovies.ui.screens.player

import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.cast.CastManager
import com.sumanonline.sumanmovies.cast.CastUiState
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaSegment
import com.sumanonline.sumanmovies.data.models.MediaSegmentType
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.Season
import com.sumanonline.sumanmovies.data.models.ServerState
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.data.models.StreamMirror
import com.sumanonline.sumanmovies.data.models.SubtitleTrack
import com.sumanonline.sumanmovies.data.subtitles.OpenSubtitleResult
import com.sumanonline.sumanmovies.data.subtitles.OpenSubtitlesService
import com.sumanonline.sumanmovies.data.models.deduplicateStreams
import com.sumanonline.sumanmovies.data.models.extractMediaFileNameFromUrl
import com.sumanonline.sumanmovies.data.models.isSameSourceAs
import com.sumanonline.sumanmovies.data.models.mergeWith
import com.sumanonline.sumanmovies.data.models.normalizeStreamUrlForMatch
import com.sumanonline.sumanmovies.ui.screens.player.thumbnail.ThumbnailFrame
import com.sumanonline.sumanmovies.ui.screens.player.thumbnail.ThumbnailPreviewManager
import com.sumanonline.sumanmovies.ui.screens.player.thumbnail.ThumbnailRepository
import com.sumanonline.sumanmovies.util.StreamHealthValidator
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

fun normalizeQualityBucket(stream: StreamSource): String {
    val qRaw = stream.quality.lowercase().trim()
    when {
        qRaw.contains("2160") || qRaw.contains("4k") -> return "4K"
        qRaw.contains("1080") -> return "1080p"
        qRaw.contains("720") -> return "720p"
        qRaw.contains("480") -> return "480p"
        qRaw.contains("360") -> return "360p"
    }
    val q = "${stream.quality} ${stream.category} ${stream.title ?: ""} ${stream.label}".lowercase()
    return when {
        q.contains("2160") || q.contains("4k") || q.contains("uhd") -> "4K"
        q.contains("1080") || q.contains("fhd") || q.contains("full hd") -> "1080p"
        q.contains("480") || q.contains("sd") -> "480p"
        q.contains("360") -> "360p"
        q.contains("720") || q.contains("hd") -> "720p"
        else -> "Auto"
    }
}

fun getAvailableQualitiesForServer(streams: List<StreamSource>): List<String> {
    if (streams.isEmpty()) return emptyList()
    val present = streams.map { normalizeQualityBucket(it) }.toSet()
    val standardOrder = listOf("4K", "1080p", "720p", "480p", "360p", "Auto")
    val sorted = standardOrder.filter { present.contains(it) }
    val extra = present.filter { !standardOrder.contains(it) }
    return sorted + extra
}

data class PlayerUiState(
    val mediaTitle: String = "",
    val mediaId: String = "",
    val tmdbId: Int? = null,
    val mediaType: MediaType = MediaType.MOVIE,
    val releaseYear: String? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val logoUrl: String? = null,
    val episodeStillUrl: String? = null,
    val episodeTitle: String? = null,
    val serverName: String? = null,
    val serverDisplayName: String? = null,
    val selectedServer: StreamingServer = StreamingServer.MOVIEBOX,
    val seasonNumber: Int = 1,
    val episodeNumber: Int = 1,
    val availableStreams: List<StreamSource> = emptyList(),
    val currentStream: StreamSource? = null,
    val showControls: Boolean = true,
    val isStreamsDrawerOpen: Boolean = false,
    val failedStreamUrls: Set<String> = emptySet(),
    val playbackErrorMessage: String? = null,
    val recoveryMessage: String? = null,
    val pendingFallbackStream: StreamSource? = null,
    val resolvingStreamUrl: String? = null,
    val isLoadingStreams: Boolean = false,
    val drawerSelectedServer: StreamingServer = StreamingServer.MOVIEBOX,
    val drawerSelectedQuality: String? = null,
    val serverStreamsMap: Map<StreamingServer, List<StreamSource>> = emptyMap(),
    val loadingServers: Set<StreamingServer> = emptySet(),
    val availableAudioTracks: List<PlayerAudioTrack> = emptyList(),
    val selectedAudioTrack: PlayerAudioTrack? = null,
    val isAudioTracksModalOpen: Boolean = false,
    val availableSubtitleTracks: List<PlayerSubtitleTrack> = emptyList(),
    val selectedSubtitleTrack: PlayerSubtitleTrack? = null,
    val isSubtitlesEnabled: Boolean = true,
    val isSubtitlesModalOpen: Boolean = false,
    val openSubtitlesResults: List<OpenSubtitleResult> = emptyList(),
    val isSearchingOpenSubtitles: Boolean = false,
    val hasSearchedOpenSubtitles: Boolean = false,
    val openSubtitlesError: String? = null,
    val downloadingSubtitleId: String? = null,
    val activeOpenSubtitleId: String? = null,
    val openSubtitleLanguageFilter: String = "All",
    val isEpisodesDrawerOpen: Boolean = false,
    val episodesDrawerTab: String = "EPISODES",
    val selectedDrawerSeason: Int = 1,
    val seasonsList: List<Season> = emptyList(),
    val currentSeasonEpisodes: List<Episode> = emptyList(),
    val hasNextEpisode: Boolean = false,
    val hasPreviousEpisode: Boolean = false,
    val dialogueBoostEnabled: Boolean = false,
    val loadingStageText: String? = null,
    val skipSegments: List<MediaSegment> = emptyList(),
    val currentSkipSegment: MediaSegment? = null,
    val autoSkipNotice: String? = null,
    val autoPlayNextEpisode: Boolean = true,
    val autoSkipIntro: Boolean = false,
    val autoSkipCredits: Boolean = false
)

class PlayerViewModel(application: Application) : AndroidViewModel(application) {
    val playerManager = ExoPlayerManager(application)
    val castManager = CastManager.getInstance(application)
    val castState: StateFlow<CastUiState> = castManager.castState
    private val _isCastPickerOpen = MutableStateFlow(false)
    val isCastPickerOpen: StateFlow<Boolean> = _isCastPickerOpen.asStateFlow()
    private val app = application as SumanMoviesApp
    private val repository = app.mediaRepository
    private val trackerSession = app.playbackTrackingCoordinator.PlayerSession()
    private val connectivityObserver = NetworkConnectivityObserver(application)
    val thumbnailRepository = ThumbnailRepository(application)
    val thumbnailPreviewManager = ThumbnailPreviewManager(viewModelScope, thumbnailRepository)

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private val _serverSubtitles = MutableStateFlow<List<SubtitleTrack>>(emptyList())
    private val _serverStreamsCache = ConcurrentHashMap<StreamingServer, List<StreamSource>>()
    private val _serverSubtitlesCache = ConcurrentHashMap<StreamingServer, List<SubtitleTrack>>()
    private val _seasonEpisodesCache = ConcurrentHashMap<Int, List<Episode>>()
    private var prefetchJob: Job? = null
    private var nextEpisodePrefetchDeferred: Deferred<ServerState?>? = null
    @Volatile
    private var prefetchedNextEpisodeKey: String? = null
    @Volatile
    private var prefetchedNextEpisodeState: ServerState? = null
    @Volatile
    private var prefetchedNextEpisodeTimestampMs: Long = 0L
    private var episodeLoadJob: Job? = null
    private var skipSegmentsJob: Job? = null
    private var openSubtitlesSearchJob: Job? = null
    private var autoSkipNoticeJob: Job? = null
    private val autoSkippedSegmentTypes = mutableSetOf<MediaSegmentType>()
    private val dismissedSegmentTypes = mutableSetOf<MediaSegmentType>()
    private var hasAutoAdvancedCurrentEpisode = false
    private var lastSkipSegmentsTmdbId: Int? = null

    private fun calculateAbsoluteEpisode(seasonNum: Int, epNum: Int): Int? {
        if (seasonNum <= 1) return epNum.takeIf { it > 0 }
        val seasons = _uiState.value.seasonsList
        if (seasons.isEmpty()) return epNum.takeIf { it > 0 }

        val currentEpisodes = _uiState.value.currentSeasonEpisodes
        val firstEpInSeason = currentEpisodes.firstOrNull { it.seasonNumber == seasonNum }?.episodeNumber
            ?: currentEpisodes.firstOrNull()?.episodeNumber

        val currentSeason = seasons.firstOrNull { it.seasonNumber == seasonNum }
        val currentSeasonCount = currentSeason?.episodeCount ?: 0

        val prevCount = seasons
            .filter { it.seasonNumber in 1 until seasonNum }
            .sumOf { it.episodeCount }

        val isAlreadyAbsolute = (firstEpInSeason != null && firstEpInSeason > 1) ||
                (prevCount > 0 && epNum > prevCount) ||
                (currentSeasonCount in 1..50 && epNum > currentSeasonCount) ||
                (seasonNum > 1 && epNum > 50)

        return if (isAlreadyAbsolute) {
            epNum
        } else if (prevCount > 0) {
            prevCount + epNum
        } else {
            epNum
        }
    }

    private fun prefetchOtherServers(
        title: String,
        seasonNum: Int,
        epNum: Int,
        mediaId: String,
        releaseYear: String?,
        currentServer: StreamingServer
    ) {
        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch(Dispatchers.IO) {
            val cachedGenres = repository.getCachedItem(mediaId)?.genres
            val isCachedAnime = com.sumanonline.sumanmovies.data.models.isAnimeCandidate(
                title = title,
                mediaType = _uiState.value.mediaType,
                genres = cachedGenres,
                id = mediaId
            )
            if (isCachedAnime && _uiState.value.mediaType != MediaType.ANIME) {
                _uiState.value = _uiState.value.copy(mediaType = MediaType.ANIME)
            }
            val contentCategory = com.sumanonline.sumanmovies.data.models.resolvePlayerContentCategory(
                title = title,
                mediaType = if (isCachedAnime) MediaType.ANIME else _uiState.value.mediaType,
                mediaId = mediaId,
                selectedServer = currentServer,
                drawerSelectedServer = _uiState.value.drawerSelectedServer,
                serverStreamsMap = _uiState.value.serverStreamsMap
            )
            val targets = StreamingServer.getAvailableServers(
                category = contentCategory,
                hasReAnime = true
            ).filter { it != currentServer && !_serverStreamsCache.containsKey(it) }
            if (targets.isNotEmpty()) {
                _uiState.update { state ->
                    state.copy(loadingServers = state.loadingServers + targets)
                }
            }
            val absEp = calculateAbsoluteEpisode(seasonNum, epNum)
            targets.forEach { srv ->
                launch(Dispatchers.IO) {
                    if (_serverStreamsCache.containsKey(srv)) {
                        _uiState.update { state -> state.copy(loadingServers = state.loadingServers - srv) }
                        return@launch
                    }
                    try {
                        val resolved = repository.resolveServer(srv, title, seasonNum, epNum, mediaId, releaseYear, false, absEp)
                        if (resolved.streams.isNotEmpty()) {
                            _serverStreamsCache[srv] = resolved.streams
                            validateStreamsHealthAsync(srv, resolved.streams)
                            if (resolved.subtitles.isNotEmpty()) {
                                _serverSubtitlesCache[srv] = resolved.subtitles
                            }
                            _uiState.update { state ->
                                val cur = state.serverStreamsMap.toMutableMap()
                                cur[srv] = resolved.streams
                                val loading = state.loadingServers - srv
                                val autoQuality = if (state.drawerSelectedServer == srv && state.drawerSelectedQuality == null) {
                                    val qList = getAvailableQualitiesForServer(resolved.streams)
                                    qList.firstOrNull { it == "1080p" } ?: qList.firstOrNull()
                                } else {
                                    state.drawerSelectedQuality
                                }
                                state.copy(
                                    serverStreamsMap = cur,
                                    loadingServers = loading,
                                    drawerSelectedQuality = autoQuality
                                )
                            }
                        } else {
                            _uiState.update { state ->
                                state.copy(loadingServers = state.loadingServers - srv)
                            }
                        }
                    } catch (_: Exception) {
                        _uiState.update { state ->
                            state.copy(loadingServers = state.loadingServers - srv)
                        }
                    }
                }
            }
        }
    }

    init {
        startPositionLoop()
        observePlaybackErrors()
        observePlaybackCompletion()
        observeAudioTracks()
        observeSubtitleTracks()
        observeSkipPreferences()
        observeConnectivity()
        observeCastSession()
    }

    private val castFailedUrls = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var lastKnownCastPositionMs: Long = 0L

    private fun observeCastSession() {
        castManager.setSessionCallbacks(
            onConnected = {
                castFailedUrls.clear()
                playerManager.pause()
                if (castManager.hasActiveRemoteMedia(_uiState.value.mediaId)) {
                    castManager.syncRemotePlaybackState()
                    syncUiStateToRemoteEpisode(castManager.castState.value)
                } else {
                    val localPos = playerManager.playbackState.value.currentPositionMs
                    val cur = _uiState.value.currentStream
                    if (cur != null) {
                        val preferred = if (!castManager.isCastPreferredFormat(cur)) {
                            _uiState.value.availableStreams.firstOrNull { st ->
                                st.isOnline && castManager.isCastPreferredFormat(st)
                            } ?: cur
                        } else {
                            cur
                        }
                        castStream(preferred, localPos)
                    }
                }
            },
            onDisconnected = { lastCastPosMs ->
                castFailedUrls.clear()
                val resumePosMs = maxOf(lastCastPosMs, lastKnownCastPositionMs)
                lastKnownCastPositionMs = 0L
                val cur = _uiState.value.currentStream
                if (cur != null && !cur.format.equals("EMBED", ignoreCase = true)) {
                    playerManager.prepareStream(cur, _serverSubtitles.value, resumePosMs)
                }
            },
            onProxyUnreachable = {
                tryFallbackCastStream(requireDirectOnly = true)
            },
            onMediaError = {
                tryFallbackCastStream(requireDirectOnly = false)
            }
        )

        viewModelScope.launch {
            var lastSavedCastSyncMs = 0L
            castManager.castState.collectLatest { cState ->
                if (!cState.isCasting) return@collectLatest
                if (cState.remotePositionMs > 0L) {
                    lastKnownCastPositionMs = cState.remotePositionMs
                }
                if (cState.remoteAudioTracks.isNotEmpty()) {
                    val mappedTracks = cState.remoteAudioTracks.mapIndexed { idx, ct ->
                        PlayerAudioTrack(
                            id = "cast_audio_${ct.id}",
                            language = ct.language,
                            label = ct.name,
                            displayName = ct.name,
                            channelCount = 2,
                            isSelected = ct.isSelected,
                            isSupported = true,
                            mimeType = null,
                            mediaTrackGroup = null,
                            trackIndex = idx
                        )
                    }
                    _uiState.value = _uiState.value.copy(
                        availableAudioTracks = mappedTracks,
                        selectedAudioTrack = mappedTracks.firstOrNull { it.isSelected } ?: mappedTracks.firstOrNull()
                    )
                }
                val s = _uiState.value
                if (
                    cState.remoteSeason > 0 &&
                    cState.remoteEpisode > 0 &&
                    (cState.remoteMediaId == null || cState.remoteMediaId == s.mediaId) &&
                    (cState.remoteSeason != s.seasonNumber || cState.remoteEpisode != s.episodeNumber) &&
                    !s.isLoadingStreams
                ) {
                    syncUiStateToRemoteEpisode(cState)
                }
                if (
                    cState.remoteIsEnded &&
                    !hasAutoAdvancedCurrentEpisode &&
                    s.autoPlayNextEpisode &&
                    s.hasNextEpisode &&
                    !s.isLoadingStreams
                ) {
                    hasAutoAdvancedCurrentEpisode = true
                    castManager.clearEndedFlag()
                    playNextEpisode()
                    return@collectLatest
                }
                val now = System.currentTimeMillis()
                val sameMediaAsUi = cState.remoteMediaId.isNullOrBlank() || cState.remoteMediaId == s.mediaId
                val sameEpisodeAsUi = cState.remoteSeason <= 0 ||
                    cState.remoteEpisode <= 0 ||
                    (cState.remoteSeason == s.seasonNumber && cState.remoteEpisode == s.episodeNumber)
                if (sameMediaAsUi && !s.isLoadingStreams && sameEpisodeAsUi && cState.remotePositionMs > 0L && cState.remoteDurationMs > 0L && now - lastSavedCastSyncMs >= 10_000L) {
                    lastSavedCastSyncMs = now
                    if (s.mediaId.isNotBlank()) {
                        val curEp = s.currentSeasonEpisodes.firstOrNull {
                            it.seasonNumber == s.seasonNumber && it.episodeNumber == s.episodeNumber
                        }
                        val still = curEp?.stillUrl ?: s.episodeStillUrl
                        repository.saveWatchProgress(
                            mediaId = s.mediaId,
                            title = s.mediaTitle,
                            mediaType = s.mediaType,
                            posterUrl = s.posterUrl,
                            season = s.seasonNumber,
                            episode = s.episodeNumber,
                            positionMs = cState.remotePositionMs,
                            durationMs = cState.remoteDurationMs,
                            backdropUrl = s.backdropUrl,
                            stillUrl = still,
                            providerName = s.selectedServer.name
                        )
                    }
                }
            }
        }
    }

    private fun tryFallbackCastStream(requireDirectOnly: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val s = _uiState.value
            s.currentStream?.url?.let { castFailedUrls.add(it) }
            val localPos = castManager.castState.value.remotePositionMs

            val sameServerCandidate = s.availableStreams.firstOrNull { st ->
                st.isOnline &&
                    !castFailedUrls.contains(st.url) &&
                    !st.isLockerUrl &&
                    !repository.isLockerUrl(st.url) &&
                    castManager.isCastPreferredFormat(st) &&
                    (!requireDirectOnly || castManager.isStreamDirectCastCapable(st.url, st.format))
            }
            if (sameServerCandidate != null) {
                castFailedUrls.add(sameServerCandidate.url)
                viewModelScope.launch(Dispatchers.Main) {
                    _uiState.value = _uiState.value.copy(currentStream = sameServerCandidate)
                    castStream(sameServerCandidate, localPos)
                }
                return@launch
            }

            val candidateServers = listOf(
                StreamingServer.HISTREAM,
                StreamingServer.VEGAMOVIEZ,
                StreamingServer.XPRIMEHUB,
                StreamingServer.FOURKHDHUB,
                StreamingServer.HDHUB4U,
                StreamingServer.KMDL,
                StreamingServer.MOVIEBOX,
                StreamingServer.PLAY4U
            ).filter { it != s.selectedServer }

            for (altSrv in candidateServers) {
                val altStreams = s.serverStreamsMap[altSrv]
                    ?: _serverStreamsCache[altSrv]
                    ?: continue
                val preferredStream = altStreams.firstOrNull { st ->
                    st.isOnline &&
                        !castFailedUrls.contains(st.url) &&
                        !st.isLockerUrl &&
                        !repository.isLockerUrl(st.url) &&
                        castManager.isCastPreferredFormat(st) &&
                        castManager.isStreamDirectCastCapable(st.url, st.format)
                } ?: if (!requireDirectOnly) {
                    altStreams.firstOrNull { st ->
                        st.isOnline &&
                            !castFailedUrls.contains(st.url) &&
                            !st.isLockerUrl &&
                            !repository.isLockerUrl(st.url) &&
                            castManager.isStreamDirectCastCapable(st.url, st.format)
                    }
                } else null
                if (preferredStream != null) {
                    castFailedUrls.add(preferredStream.url)
                    viewModelScope.launch(Dispatchers.Main) {
                        _uiState.value = _uiState.value.copy(
                            selectedServer = altSrv,
                            serverName = altSrv.name,
                            serverDisplayName = altSrv.displayName,
                            availableStreams = altStreams,
                            currentStream = preferredStream
                        )
                        castStream(preferredStream, localPos)
                        showAutoSkipNotice("Switched Cast to ${altSrv.displayName}")
                    }
                    return@launch
                }
            }

            castManager.setErrorMessage("No Cast-compatible MP4/HLS stream found for this title on any server.")
        }
    }

    private fun castStream(stream: StreamSource, startPositionMs: Long) {
        val s = _uiState.value
        val epLabel = if (s.mediaType == MediaType.SERIES || s.mediaType == MediaType.ANIME || s.mediaType == MediaType.DRAMA) {
            "S${s.seasonNumber}E${s.episodeNumber}" + (s.episodeTitle?.let { " • $it" } ?: "")
        } else {
            s.releaseYear
        }
        castManager.updateActiveSnapshot(
            com.sumanonline.sumanmovies.cast.ActiveCastSnapshot(
                mediaId = s.mediaId,
                title = s.mediaTitle,
                mediaTypeName = s.mediaType.name,
                posterUrl = s.posterUrl,
                backdropUrl = s.backdropUrl,
                releaseYear = s.releaseYear,
                tmdbId = s.tmdbId,
                season = s.seasonNumber,
                episode = s.episodeNumber,
                episodeTitle = s.episodeTitle,
                serverName = s.serverName,
                serverDisplayName = s.serverDisplayName,
                currentStream = stream,
                availableStreams = s.availableStreams,
                subtitles = _serverSubtitles.value
            )
        )
        castManager.loadMedia(
            stream = stream,
            subtitles = _serverSubtitles.value,
            title = s.mediaTitle,
            subtitleText = epLabel,
            posterUrl = s.posterUrl,
            backdropUrl = s.backdropUrl,
            startPositionMs = startPositionMs,
            mediaId = s.mediaId,
            season = s.seasonNumber,
            episode = s.episodeNumber,
            episodeTitle = s.episodeTitle,
            serverName = s.selectedServer.name
        )
    }

    fun syncCastOnPhoneUnlock() {
        val cState = castManager.castState.value
        if (!cState.isCasting) return
        castManager.syncRemotePlaybackState()
        syncUiStateToRemoteEpisode(cState)
    }

    private fun syncUiStateToRemoteEpisode(cState: com.sumanonline.sumanmovies.cast.CastUiState) {
        val rSeason = cState.remoteSeason
        val rEp = cState.remoteEpisode
        if (rSeason <= 0 || rEp <= 0) return
        val s = _uiState.value
        if (cState.remoteMediaId != null && s.mediaId.isNotBlank() && cState.remoteMediaId != s.mediaId) return
        if (s.seasonNumber == rSeason && s.episodeNumber == rEp) return

        val cleanBase = s.mediaTitle
            .replace(Regex("""(?i)\s*[-–]?\s*s\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*season\s*\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*ep\s*\d+.*$"""), "")
            .replace(Regex("""\s*\((?:Season|S)\s*\d+\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\(\d{4}\)"""), "")
            .trim()
            .ifBlank { s.mediaTitle }
        val updatedTitle = "$cleanBase - S${rSeason}E${rEp}"
        val cachedEps = _seasonEpisodesCache[rSeason] ?: s.currentSeasonEpisodes
        val matchedEp = cachedEps.firstOrNull { it.seasonNumber == rSeason && it.episodeNumber == rEp }
        val isSeries = s.mediaType == MediaType.SERIES || s.mediaType == MediaType.ANIME || s.mediaType == MediaType.DRAMA
        val curMaxEp = cachedEps.maxOfOrNull { it.episodeNumber }
            ?: (s.seasonsList.firstOrNull { it.seasonNumber == rSeason }?.episodeCount?.takeIf { it > 0 })
            ?: (rEp + 1)
        val hasNext = isSeries && (rEp < curMaxEp || s.seasonsList.any { it.seasonNumber > rSeason })
        val hasPrev = isSeries && (rEp > 1 || rSeason > 1)

        hasAutoAdvancedCurrentEpisode = false
        _uiState.value = s.copy(
            mediaTitle = updatedTitle,
            seasonNumber = rSeason,
            episodeNumber = rEp,
            episodeTitle = cState.remoteEpisodeTitle ?: matchedEp?.title ?: s.episodeTitle,
            episodeStillUrl = matchedEp?.stillUrl ?: s.episodeStillUrl,
            hasNextEpisode = hasNext,
            hasPreviousEpisode = hasPrev,
            drawerSelectedQuality = cState.remoteQuality ?: s.drawerSelectedQuality
        )
    }

    fun openCastPicker() {
        _isCastPickerOpen.value = true
        castManager.startDiscovery()
    }

    fun closeCastPicker() {
        _isCastPickerOpen.value = false
        castManager.stopDiscovery()
    }

    fun selectCastDevice(routeId: String) {
        castManager.selectDevice(routeId)
    }

    fun disconnectCast() {
        castManager.disconnect()
    }

    fun setCastVolume(volume: Float) {
        castManager.setVolume(volume)
    }

    fun togglePlayPauseUnified() {
        if (castState.value.isCasting) {
            castManager.togglePlayPause()
        } else {
            playerManager.togglePlayPause()
        }
    }

    fun seekToUnified(positionMs: Long) {
        if (castState.value.isCasting) {
            castManager.seekTo(positionMs)
        } else {
            playerManager.seekTo(positionMs)
        }
    }

    fun seekRelativeUnified(deltaMs: Long) {
        if (castState.value.isCasting) {
            castManager.seekRelative(deltaMs)
        } else {
            val target = (playerManager.playbackState.value.currentPositionMs + deltaMs).coerceAtLeast(0L)
            playerManager.seekTo(target)
        }
    }

    private fun observeSkipPreferences() {
        viewModelScope.launch {
            app.preferencesManager.autoPlayNextEpisode.collectLatest { autoPlay ->
                _uiState.value = _uiState.value.copy(autoPlayNextEpisode = autoPlay)
            }
        }
        viewModelScope.launch {
            app.preferencesManager.autoSkipIntro.collectLatest { autoIntro ->
                _uiState.value = _uiState.value.copy(autoSkipIntro = autoIntro)
            }
        }
        viewModelScope.launch {
            app.preferencesManager.autoSkipCredits.collectLatest { autoCredits ->
                _uiState.value = _uiState.value.copy(autoSkipCredits = autoCredits)
            }
        }
    }

    private fun observePlaybackCompletion() {
        viewModelScope.launch {
            playerManager.playbackState.collectLatest { pState ->
                val cState = castState.value
                if (cState.isCasting && cState.remoteAudioTracks.isNotEmpty() &&
                    (_uiState.value.availableAudioTracks.isEmpty() || _uiState.value.availableAudioTracks.all { it.id.startsWith("cast_audio_") })
                ) {
                    val mappedTracks = cState.remoteAudioTracks.mapIndexed { idx, ct ->
                        PlayerAudioTrack(
                            id = "cast_audio_${ct.id}",
                            language = ct.language,
                            label = ct.name,
                            displayName = ct.name,
                            channelCount = 2,
                            isSelected = ct.isSelected,
                            isSupported = true,
                            mimeType = null,
                            mediaTrackGroup = null,
                            trackIndex = idx
                        )
                    }
                    _uiState.value = _uiState.value.copy(
                        availableAudioTracks = mappedTracks,
                        selectedAudioTrack = mappedTracks.firstOrNull { it.isSelected } ?: mappedTracks.firstOrNull()
                    )
                }
                if (pState.isEnded) {
                    advanceToNextEpisodeFromEnd(pState.currentPositionMs, pState.durationMs)
                }
            }
        }
    }

    private fun observeConnectivity() {
        connectivityObserver.startObserving()
        viewModelScope.launch {
            var hadNetworkLoss = false
            connectivityObserver.status.collectLatest { netStatus ->
                when (netStatus) {
                    NetworkStatus.LOST, NetworkStatus.UNAVAILABLE -> {
                        hadNetworkLoss = true
                    }
                    NetworkStatus.AVAILABLE -> {
                        if (hadNetworkLoss) {
                            hadNetworkLoss = false
                            val pState = playerManager.playbackState.value
                            val curStream = _uiState.value.currentStream
                            if (curStream != null && (pState.errorMessage != null || (pState.isBuffering && !pState.isPlaying))) {
                                val resumePos = pState.currentPositionMs
                                playerManager.clearError()
                                playerManager.prepareStream(curStream, _serverSubtitles.value, resumePos, pState.isPlaying)
                            }
                        }
                    }
                }
            }
        }
    }

    val seekStepSeconds: Int
        get() = app.preferencesManager.doubleTapSeekDuration.value

    private fun matchesLanguageCode(pref: String, code: String?): Boolean {
        if (code.isNullOrBlank()) return false
        val cleanCode = code.trim().lowercase()
        val p = pref.trim().lowercase()
        return when (p) {
            "english" -> cleanCode.startsWith("en")
            "hindi" -> cleanCode.startsWith("hi")
            "spanish" -> cleanCode.startsWith("es")
            "french" -> cleanCode.startsWith("fr")
            "arabic" -> cleanCode.startsWith("ar")
            "german" -> cleanCode.startsWith("de")
            "japanese" -> cleanCode.startsWith("ja")
            "korean" -> cleanCode.startsWith("ko")
            "chinese" -> cleanCode.startsWith("zh")
            "tamil" -> cleanCode.startsWith("ta")
            "telugu" -> cleanCode.startsWith("te")
            "bengali" -> cleanCode.startsWith("bn")
            "russian" -> cleanCode.startsWith("ru")
            "portuguese" -> cleanCode.startsWith("pt")
            "italian" -> cleanCode.startsWith("it")
            else -> cleanCode.contains(p) || p.contains(cleanCode)
        }
    }

    private var hasUserSelectedAudio = false
    private var hasAttemptedInitialAudio = false
    private var hasUserSelectedSubtitle = false
    private var hasAttemptedInitialSubtitle = false

    private fun observeAudioTracks() {
        viewModelScope.launch {
            playerManager.audioTracks.collectLatest { tracks ->
                val preferredAudio = app.preferencesManager.preferredAudioLanguage.value
                val selected = tracks.firstOrNull { it.isSelected }

                if (!hasUserSelectedAudio && !hasAttemptedInitialAudio && tracks.isNotEmpty() && preferredAudio.isNotBlank() && !preferredAudio.equals("None", ignoreCase = true)) {
                    val matchingTrack = tracks.firstOrNull { t ->
                        t.isSupported && (
                            t.displayName.contains(preferredAudio, ignoreCase = true) ||
                            t.label?.contains(preferredAudio, ignoreCase = true) == true ||
                            matchesLanguageCode(preferredAudio, t.language)
                        )
                    }
                    if (matchingTrack != null && !matchingTrack.isSelected && (selected == null || !selected.displayName.contains(preferredAudio, ignoreCase = true))) {
                        hasAttemptedInitialAudio = true
                        playerManager.selectAudioTrack(matchingTrack)
                    } else if (matchingTrack != null) {
                        hasAttemptedInitialAudio = true
                    }
                }

                val currentSelected = tracks.firstOrNull { it.isSelected } ?: selected
                _uiState.value = _uiState.value.copy(
                    availableAudioTracks = tracks,
                    selectedAudioTrack = currentSelected
                )
            }
        }
    }

    private fun observeSubtitleTracks() {
        viewModelScope.launch {
            playerManager.subtitleTracks.collectLatest { tracks ->
                val preferredSub = app.preferencesManager.preferredSubtitleLanguage.value
                val subtitlesByDefault = app.preferencesManager.subtitlesByDefault.value

                if (!hasUserSelectedSubtitle && !hasAttemptedInitialSubtitle && tracks.isNotEmpty() && subtitlesByDefault && preferredSub.isNotBlank() && !preferredSub.equals("None", ignoreCase = true)) {
                    val currentSelected = tracks.firstOrNull { it.isSelected }
                    val matchingTrack = tracks.firstOrNull { t ->
                        t.displayName.contains(preferredSub, ignoreCase = true) ||
                        t.label.contains(preferredSub, ignoreCase = true) ||
                        matchesLanguageCode(preferredSub, t.language)
                    }
                    if (matchingTrack != null && !matchingTrack.isSelected && (currentSelected == null || !currentSelected.displayName.contains(preferredSub, ignoreCase = true))) {
                        hasAttemptedInitialSubtitle = true
                        playerManager.selectSubtitleTrack(matchingTrack)
                    } else if (matchingTrack != null) {
                        hasAttemptedInitialSubtitle = true
                    }
                } else if (!hasUserSelectedSubtitle && !hasAttemptedInitialSubtitle && !subtitlesByDefault && tracks.any { it.isSelected }) {
                    hasAttemptedInitialSubtitle = true
                    playerManager.disableSubtitles()
                }

                val selected = tracks.firstOrNull { it.isSelected }
                val isEnabled = playerManager.isSubtitlesEnabled.value
                _uiState.value = _uiState.value.copy(
                    availableSubtitleTracks = tracks,
                    selectedSubtitleTrack = selected,
                    isSubtitlesEnabled = isEnabled
                )
            }
        }
        viewModelScope.launch {
            playerManager.isSubtitlesEnabled.collectLatest { isEnabled ->
                val selected = if (isEnabled) _uiState.value.availableSubtitleTracks.firstOrNull { it.isSelected } else null
                _uiState.value = _uiState.value.copy(
                    isSubtitlesEnabled = isEnabled,
                    selectedSubtitleTrack = selected
                )
            }
        }
    }

    private fun observePlaybackErrors() {
        viewModelScope.launch {
            var lastHandledError: String? = null
            var lastHandledStreamKey: String? = null

            playerManager.playbackState.collectLatest { state ->
                val video = _uiState.value
                val source = video.currentStream
                if (source != null) {
                    val offline = source.provider.equals("offline", true) || source.url.startsWith("/") ||
                        source.url.startsWith("file:") || source.url.startsWith("content:")
                    trackerSession.sample(
                        com.sumanonline.sumanmovies.data.tracker.PlaybackTrackingCoordinator.Source(
                            video.selectedServer.name, video.mediaId, video.mediaTitle, video.mediaType,
                            video.tmdbId?.takeIf { it > 0 && video.mediaType != MediaType.ANIME },
                            if (video.mediaType != MediaType.ANIME) null else when {
                                video.mediaId.startsWith("anilist:") -> video.mediaId.substringAfter(':').toIntOrNull()
                                video.mediaId.startsWith("reanime:") -> video.mediaId.substringAfter(':')
                                    .substringBefore(':', "").toIntOrNull()
                                else -> null
                            }?.takeIf { it > 0 },
                            video.seasonNumber, video.episodeNumber, offline, video.posterUrl
                        ), state.currentPositionMs, state.durationMs, state.isPlaying && !state.isBuffering
                    )
                }
                if ((state.isPlaying || state.durationMs > 0) && !state.isBuffering && _uiState.value.loadingStageText != null) {
                    _uiState.value = _uiState.value.copy(loadingStageText = null)
                }
                if (_uiState.value.recoveryMessage != state.recoveryMessage) {
                    _uiState.value = _uiState.value.copy(recoveryMessage = state.recoveryMessage)
                }
                val error = state.errorMessage
                val current = _uiState.value.currentStream

                if ((state.recoveryMessage != null || error != null) &&
                    isNearEpisodeEnd(state.currentPositionMs, state.durationMs) &&
                    advanceToNextEpisodeFromEnd(state.currentPositionMs, state.durationMs)
                ) {
                    lastHandledError = null
                    lastHandledStreamKey = null
                    return@collectLatest
                }

                if (error != null && current != null && state.recoveryMessage == null) {
                    val streamKey = "${current.url}#${current.quality}#${current.format}"
                    if (error == lastHandledError && streamKey == lastHandledStreamKey) {
                        return@collectLatest
                    }
                    lastHandledError = error
                    lastHandledStreamKey = streamKey

                    triggerAutoFallback(current, error)
                } else if (error == null) {
                    lastHandledError = null
                    lastHandledStreamKey = null
                }
            }
        }
    }

    private fun triggerAutoFallback(failedStream: StreamSource, reason: String) {
        val playbackSnapshot = playerManager.playbackState.value
        if (isNearEpisodeEnd(playbackSnapshot.currentPositionMs, playbackSnapshot.durationMs) &&
            advanceToNextEpisodeFromEnd(playbackSnapshot.currentPositionMs, playbackSnapshot.durationMs)
        ) {
            return
        }
        if (failedStream.provider == "reanime" && failedStream.mirrorName?.startsWith("FlixCloud-HLS:") == true) {
            val accessId = failedStream.mirrorName.removePrefix("FlixCloud-HLS:")
            com.sumanonline.sumanmovies.data.remote.reanime.FlixCloudHlsResolver.invalidateCache(accessId)
        }
        val s = _uiState.value
        val streamKey = "${failedStream.url}#${failedStream.quality}#${failedStream.format}"
        val failed = s.failedStreamUrls.toMutableSet()
        failed.add(streamKey)
        failed.add(failedStream.url)

        val server = s.selectedServer
        val serverStreams = s.serverStreamsMap[server] ?: s.availableStreams
        val currentBucket = normalizeQualityBucket(failedStream)

        val sameQualityCandidate = serverStreams.firstOrNull { candidate ->
            val key = "${candidate.url}#${candidate.quality}#${candidate.format}"
            candidate.isOnline && !failed.contains(key) && !failed.contains(candidate.url) && normalizeQualityBucket(candidate) == currentBucket
        }

        val fallbackOrder = when (currentBucket) {
            "4K" -> listOf("1080p", "720p", "480p", "360p", "Auto")
            "1080p" -> listOf("720p", "480p", "360p", "4K", "Auto")
            "720p" -> listOf("480p", "360p", "1080p", "4K", "Auto")
            "480p" -> listOf("360p", "720p", "1080p", "4K", "Auto")
            else -> listOf("1080p", "720p", "480p", "360p", "Auto")
        }

        var nextStream: StreamSource? = sameQualityCandidate
        var nextQualityBucket: String? = currentBucket

        if (nextStream == null) {
            for (bucket in fallbackOrder) {
                val candidate = serverStreams.firstOrNull { c ->
                    val key = "${c.url}#${c.quality}#${c.format}"
                    c.isOnline && !failed.contains(key) && !failed.contains(c.url) && normalizeQualityBucket(c) == bucket
                }
                if (candidate != null) {
                    nextStream = candidate
                    nextQualityBucket = bucket
                    break
                }
            }
        }

        if (nextStream != null) {
            val currentPos = playerManager.playbackState.value.currentPositionMs
            _uiState.value = s.copy(
                failedStreamUrls = failed,
                drawerSelectedQuality = nextQualityBucket,
                playbackErrorMessage = null,
                pendingFallbackStream = null
            )
            playerManager.clearError()
            switchStream(nextStream, currentPos)
        } else {
            val contentCategory = com.sumanonline.sumanmovies.data.models.resolvePlayerContentCategory(
                title = s.mediaTitle,
                mediaType = s.mediaType,
                mediaId = s.mediaId,
                selectedServer = server,
                drawerSelectedServer = s.drawerSelectedServer,
                serverStreamsMap = s.serverStreamsMap
            )
            val otherServers = StreamingServer.getAvailableServers(
                category = contentCategory,
                hasReAnime = s.serverStreamsMap.containsKey(StreamingServer.REANIME)
            ).filter { it != server }
            var altServerStream: Pair<StreamingServer, StreamSource>? = null
            for (altSrv in otherServers) {
                val altStreams = s.serverStreamsMap[altSrv]
                if (!altStreams.isNullOrEmpty()) {
                    val candidate = altStreams.firstOrNull { c ->
                        val key = "${c.url}#${c.quality}#${c.format}"
                        c.isOnline && !failed.contains(key) && !failed.contains(c.url) && normalizeQualityBucket(c) == "1080p"
                    } ?: altStreams.firstOrNull { c ->
                        val key = "${c.url}#${c.quality}#${c.format}"
                        c.isOnline && !failed.contains(key) && !failed.contains(c.url)
                    }
                    if (candidate != null) {
                        altServerStream = altSrv to candidate
                        break
                    }
                }
            }

            if (altServerStream != null) {
                val (altSrv, candidate) = altServerStream
                val currentPos = playerManager.playbackState.value.currentPositionMs
                val serverSubs = _serverSubtitlesCache[altSrv] ?: _serverSubtitles.value
                _serverSubtitles.value = serverSubs
                val streamsForServer = s.serverStreamsMap[altSrv] ?: listOf(candidate)
                _uiState.value = s.copy(
                    failedStreamUrls = failed,
                    selectedServer = altSrv,
                    serverName = altSrv.name,
                    serverDisplayName = altSrv.displayName,
                    drawerSelectedServer = altSrv,
                    drawerSelectedQuality = normalizeQualityBucket(candidate),
                    availableStreams = streamsForServer,
                    playbackErrorMessage = null,
                    pendingFallbackStream = null
                )
                playerManager.clearError()
                switchStream(candidate, currentPos)
            } else {
                _uiState.value = s.copy(
                    failedStreamUrls = failed,
                    playbackErrorMessage = reason,
                    pendingFallbackStream = null
                )
            }
        }
    }

    private fun startPositionLoop() {
        viewModelScope.launch {
            var bufferingStallTicks = 0
            while (isActive) {
                val cState = castState.value
                if (cState.isCasting && cState.remoteAudioTracks.isNotEmpty() &&
                    (_uiState.value.availableAudioTracks.isEmpty() || _uiState.value.availableAudioTracks.all { it.id.startsWith("cast_audio_") })
                ) {
                    val mappedTracks = cState.remoteAudioTracks.mapIndexed { idx, ct ->
                        PlayerAudioTrack(
                            id = "cast_audio_${ct.id}",
                            language = ct.language,
                            label = ct.name,
                            displayName = ct.name,
                            channelCount = 2,
                            isSelected = ct.isSelected,
                            isSupported = true,
                            mimeType = null,
                            mediaTrackGroup = null,
                            trackIndex = idx
                        )
                    }
                    _uiState.value = _uiState.value.copy(
                        availableAudioTracks = mappedTracks,
                        selectedAudioTrack = mappedTracks.firstOrNull { it.isSelected } ?: mappedTracks.firstOrNull()
                    )
                }
                val s = _uiState.value
                if (s.resolvingStreamUrl == null && s.pendingFallbackStream == null) {
                    playerManager.updatePosition()
                    val current = playerManager.playbackState.value
                    if (!s.isLoadingStreams && current.isBuffering && current.currentPositionMs <= 500L && s.currentStream != null && s.playbackErrorMessage == null && !current.isSeeking) {
                        bufferingStallTicks++
                        if (bufferingStallTicks >= 16) {
                            bufferingStallTicks = 0
                            triggerAutoFallback(s.currentStream, "Stream buffering timed out (stalled)")
                        }
                    } else if (!current.isBuffering || current.currentPositionMs > 500L || current.isSeeking || s.isLoadingStreams) {
                        bufferingStallTicks = 0
                    }
                    if (current.durationMs > 0 && current.currentPositionMs > 0 && !playerManager.hasPendingInitialSeek()) {
                        if (s.mediaId.isNotBlank()) {
                            val curEp = s.currentSeasonEpisodes.firstOrNull {
                                it.seasonNumber == s.seasonNumber && it.episodeNumber == s.episodeNumber
                            }
                            val still = curEp?.stillUrl ?: s.episodeStillUrl
                            repository.saveWatchProgress(
                                mediaId = s.mediaId,
                                title = s.mediaTitle,
                                mediaType = s.mediaType,
                                posterUrl = s.posterUrl,
                                season = s.seasonNumber,
                                episode = s.episodeNumber,
                                positionMs = current.currentPositionMs,
                                durationMs = current.durationMs,
                                backdropUrl = s.backdropUrl,
                                stillUrl = still,
                                providerName = s.selectedServer.name
                            )
                        }

                        val curStream = s.currentStream
                        if (curStream != null) {
                            thumbnailPreviewManager.startPrewarming(
                                mediaId = s.mediaId,
                                streamUrl = curStream.url,
                                headers = curStream.headers,
                                currentPosMs = current.currentPositionMs,
                                durationMs = current.durationMs,
                                posterUrl = s.backdropUrl ?: s.posterUrl
                            )
                        }

                        if (s.hasNextEpisode &&
                            s.mediaType != MediaType.MOVIE &&
                            s.mediaType != MediaType.TV_CHANNEL &&
                            !s.isLoadingStreams &&
                            s.currentStream != null
                        ) {
                            val ratio = current.currentPositionMs.toDouble() / current.durationMs.toDouble()
                            if (ratio >= 0.80) {
                                prefetchNextEpisodeIfNeeded(s)
                            }
                        }
                    }

                    if (current.durationMs > 0 && !playerManager.hasPendingInitialSeek() && (!current.isBuffering || current.currentPositionMs > 0L)) {
                        val pos = current.currentPositionMs
                        val dur = current.durationMs
                        val segments = s.skipSegments

                        segments.forEach { seg ->
                            val endBound = seg.endMs ?: Long.MAX_VALUE
                            if (pos < seg.startMs - 2000L || pos > endBound + 2000L) {
                                autoSkippedSegmentTypes.remove(seg.type)
                                dismissedSegmentTypes.remove(seg.type)
                            }
                        }

                        val activeSegment = if (segments.isNotEmpty()) {
                            segments.firstOrNull { !it.isEstimated && it.contains(pos) && !dismissedSegmentTypes.contains(it.type) }
                        } else null

                        if (activeSegment != s.currentSkipSegment) {
                            _uiState.value = _uiState.value.copy(currentSkipSegment = activeSegment)
                        }

                        val isPlayerReadyForSeek = current.isSeekable &&
                            (!current.isBuffering || pos > 500L)

                        if (activeSegment != null && isPlayerReadyForSeek && !activeSegment.isEstimated) {
                            val autoIntro = s.autoSkipIntro
                            val autoCredits = s.autoSkipCredits
                            val shouldAutoSkip = when (activeSegment.type) {
                                MediaSegmentType.INTRO, MediaSegmentType.RECAP ->
                                    autoIntro && !autoSkippedSegmentTypes.contains(activeSegment.type)
                                MediaSegmentType.CREDITS ->
                                    autoCredits && !autoSkippedSegmentTypes.contains(activeSegment.type)
                                MediaSegmentType.PREVIEW -> false
                            }
                            if (shouldAutoSkip) {
                                val executed = performSkipSegment(activeSegment, isAuto = true)
                                if (executed) {
                                    autoSkippedSegmentTypes.add(activeSegment.type)
                                }
                            }
                        }
                    }
                }
                delay(500)
            }
        }
    }

    fun initPlayback(
        mediaId: String,
        title: String,
        mediaType: MediaType,
        posterUrl: String?,
        backdropUrl: String? = null,
        releaseYear: String? = null,
        initialStreamUrl: String?,
        initialFormat: String?,
        initialQuality: String? = null,
        initialProvider: String? = null,
        initialDirect: Boolean = false,
        initialIsLocker: Boolean = false,
        initialHeaders: Map<String, String> = emptyMap(),
        serverName: String? = null,
        serverDisplayName: String? = null,
        initialStreams: List<StreamSource> = emptyList(),
        initialSubtitles: List<SubtitleTrack> = emptyList(),
        seasonNumber: Int = 1,
        episodeNumber: Int = 1,
        initialEpisodeTitle: String? = null,
        initialTmdbId: Int? = null,
        playFromStart: Boolean = false
    ) {
        hasUserSelectedAudio = false
        hasAttemptedInitialAudio = false
        hasUserSelectedSubtitle = false
        hasAttemptedInitialSubtitle = false
        playerManager.resetPlayback()
        _serverSubtitles.value = initialSubtitles
        val serverEnum = try {
            if (serverName != null) StreamingServer.valueOf(serverName)
            else repository.getSelectedServer(mediaId)
        } catch (_: Exception) {
            StreamingServer.MOVIEBOX
        }
        val resolvedServerDisplay = serverDisplayName ?: serverEnum.displayName

        val isSeries = mediaType == MediaType.SERIES || mediaType == MediaType.ANIME || mediaType == MediaType.DRAMA
        val cleanBase = title
            .replace(Regex("""(?i)\s*[-–]?\s*s\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*season\s*\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*ep\s*\d+.*$"""), "")
            .replace(Regex("""\s*\((?:Season|S)\s*\d+\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\(\d{4}\)"""), "")
            .trim()
            .ifBlank { title }
        val resolvedMediaTitle = if (isSeries) "$cleanBase - S${seasonNumber}E${episodeNumber}" else title
        val hasPrevInit = isSeries && (episodeNumber > 1 || seasonNumber > 1)
        val hasNextInit = isSeries

        autoSkippedSegmentTypes.clear()
        dismissedSegmentTypes.clear()
        hasAutoAdvancedCurrentEpisode = false
        lastSkipSegmentsTmdbId = null
        autoSkipNoticeJob?.cancel()
        _seasonEpisodesCache.clear()
        val cachedItem = repository.getCachedItem(mediaId)
        val resolvedInitialTmdbId = initialTmdbId ?: mediaId.toIntOrNull() ?: cachedItem?.tmdbId
        val resolvedInitialBackdrop = backdropUrl?.takeIf { it.isNotBlank() } ?: cachedItem?.backdropUrl
        val resolvedInitialLogo = cachedItem?.logoUrl?.takeIf { it.isNotBlank() }
        _uiState.value = _uiState.value.copy(
            mediaId = mediaId,
            tmdbId = resolvedInitialTmdbId,
            mediaTitle = resolvedMediaTitle,
            mediaType = mediaType,
            releaseYear = releaseYear,
            posterUrl = posterUrl,
            backdropUrl = resolvedInitialBackdrop,
            logoUrl = resolvedInitialLogo,
            episodeTitle = initialEpisodeTitle,
            serverName = serverEnum.name,
            serverDisplayName = resolvedServerDisplay,
            selectedServer = serverEnum,
            seasonNumber = seasonNumber,
            episodeNumber = episodeNumber,
            hasNextEpisode = hasNextInit,
            hasPreviousEpisode = hasPrevInit,
            skipSegments = emptyList(),
            currentSkipSegment = null,
            autoSkipNotice = null
        )
        val alreadyCastingAtStart = castManager.hasActiveRemoteMedia(mediaId)
        val isSwitchingCastMedia = castManager.castState.value.isCasting && !alreadyCastingAtStart
        if (isSwitchingCastMedia) {
            playerManager.pause()
            castManager.stopAndPrepareForNewMedia(
                mediaId = mediaId,
                title = resolvedMediaTitle,
                artworkUrl = posterUrl ?: resolvedInitialBackdrop
            )
        }
        loadSkipSegments(mediaId, title, mediaType, releaseYear, seasonNumber, episodeNumber, resolvedInitialTmdbId)

        if (resolvedInitialLogo.isNullOrBlank() && resolvedInitialTmdbId != null && resolvedInitialTmdbId > 0 && mediaType != MediaType.TV_CHANNEL) {
            viewModelScope.launch {
                try {
                    val logo = repository.getHeroLogoUrl(
                        com.sumanonline.sumanmovies.data.models.MediaItem(
                            id = mediaId,
                            tmdbId = resolvedInitialTmdbId,
                            title = title,
                            mediaType = mediaType
                        )
                    )
                    if (!logo.isNullOrBlank() && _uiState.value.mediaId == mediaId && _uiState.value.logoUrl.isNullOrBlank()) {
                        _uiState.value = _uiState.value.copy(logoUrl = logo)
                    }
                } catch (_: Exception) {}
            }
        }

        if (isSeries) {
            loadSeriesMetadata(mediaId, title, mediaType, seasonNumber, episodeNumber, initialEpisodeTitle)
        } else if (mediaType != MediaType.TV_CHANNEL) {
            viewModelScope.launch {
                try {
                    val details = repository.getDetails(mediaId, mediaType)
                    val yr = details?.year ?: details?.releaseDate?.take(4)
                    val bd = details?.backdropUrl
                    val resolvedTmdb = details?.tmdbId
                    val effectiveYear = if (releaseYear.isNullOrBlank() && !yr.isNullOrBlank()) yr else _uiState.value.releaseYear
                    _uiState.value = _uiState.value.copy(
                        releaseYear = effectiveYear,
                        backdropUrl = if (_uiState.value.backdropUrl.isNullOrBlank() && !bd.isNullOrBlank()) bd else _uiState.value.backdropUrl,
                        logoUrl = if (_uiState.value.logoUrl.isNullOrBlank() && !details?.logoUrl.isNullOrBlank()) details?.logoUrl else _uiState.value.logoUrl,
                        tmdbId = resolvedTmdb ?: _uiState.value.tmdbId
                    )
                    if (resolvedTmdb != null && resolvedTmdb != lastSkipSegmentsTmdbId && _uiState.value.mediaId == mediaId) {
                        loadSkipSegments(mediaId, title, mediaType, effectiveYear, seasonNumber, episodeNumber, resolvedTmdb)
                    }
                } catch (_: Exception) {}
            }
        }

        viewModelScope.launch {
            val inferredProvider = initialProvider ?: serverEnum.id
            val initialStream = if (!initialStreamUrl.isNullOrBlank()) {
                val matched = initialStreams.firstOrNull {
                    it.url == initialStreamUrl || normalizeStreamUrlForMatch(it.url) == normalizeStreamUrlForMatch(initialStreamUrl)
                }
                if (matched != null) {
                    if (matched.title.isNullOrBlank() && (inferredProvider.equals("dramachi", ignoreCase = true) || serverEnum == StreamingServer.DRAMACHI)) {
                        matched.copy(title = extractMediaFileNameFromUrl(matched.url))
                    } else {
                        matched
                    }
                } else {
                    val inferredTitle = if (inferredProvider.equals("dramachi", ignoreCase = true) || serverEnum == StreamingServer.DRAMACHI) {
                        extractMediaFileNameFromUrl(initialStreamUrl)
                    } else {
                        null
                    }
                    StreamSource(
                        quality = initialQuality ?: "HD",
                        format = initialFormat ?: "MP4",
                        url = initialStreamUrl,
                        label = "$resolvedServerDisplay - ${initialQuality ?: "HD"}",
                        provider = inferredProvider,
                        directFile = initialDirect,
                        headers = initialHeaders,
                        title = inferredTitle,
                        isLockerUrl = initialIsLocker || repository.isLockerUrl(initialStreamUrl)
                    )
                }
            } else null

            val normalizedInitialList = initialStreams.map { s ->
                if (s.title.isNullOrBlank() && (s.provider.equals("dramachi", ignoreCase = true) || serverEnum == StreamingServer.DRAMACHI)) {
                    s.copy(title = extractMediaFileNameFromUrl(s.url))
                } else s
            }
            val mergedInitial = (if (initialStream != null) {
                listOf(initialStream) + normalizedInitialList.filter { !it.isSameSourceAs(initialStream) }
            } else {
                normalizedInitialList
            }).map { s ->
                if (!s.isLockerUrl && repository.isLockerUrl(s.url)) {
                    s.copy(isLockerUrl = true)
                } else s
            }.deduplicateStreams()

            val supports4k = com.sumanonline.sumanmovies.util.DeviceCapabilities.supports4KHevc()
            val streamableInitial = mergedInitial.filter { it.canStream() }
            val fullMergedBase = streamableInitial.filter { it.sourceQualityTag != "Preview" }.ifEmpty { streamableInitial }
            val forceR2Top = serverEnum == StreamingServer.VEGAMOVIEZ || serverEnum == StreamingServer.HISTREAM
            val fullMerged = if (forceR2Top) {
                fullMergedBase.sortedByDescending { isR2Source(it) }
            } else {
                fullMergedBase
            }
            val candidateInitial = if (!supports4k && initialStream != null && initialStream.canStream() && (initialStream.quality.contains("2160") || initialStream.quality.contains("4k", ignoreCase = true))) {
                fullMerged.firstOrNull { it.quality.contains("1080") || it.category == "1080p" }
                    ?: fullMerged.firstOrNull { !it.quality.contains("2160") && !it.quality.contains("4k", ignoreCase = true) }
                    ?: initialStream
            } else if (initialStream != null && initialStream.canStream() && initialStream.sourceQualityTag != "Preview") {
                initialStream
            } else {
                fullMerged.firstOrNull { it.quality.contains("1080") || it.category == "1080p" }
                    ?: fullMerged.firstOrNull()
            }

            val defaultStream = candidateInitial ?: if (!supports4k) {
                fullMerged.firstOrNull { it.quality.contains("1080") || it.category == "1080p" }
                    ?: fullMerged.firstOrNull { !it.quality.contains("2160") && !it.quality.contains("4k", ignoreCase = true) }
                    ?: fullMerged.firstOrNull()
            } else {
                fullMerged.firstOrNull()
            }

            val initialMap = if (mergedInitial.isNotEmpty()) {
                mapOf(serverEnum to mergedInitial)
            } else {
                emptyMap()
            }
            _serverStreamsCache.clear()
            _serverSubtitlesCache.clear()
            if (mergedInitial.isNotEmpty()) {
                _serverStreamsCache[serverEnum] = mergedInitial
                validateStreamsHealthAsync(serverEnum, mergedInitial)
            }
            if (initialSubtitles.isNotEmpty()) {
                _serverSubtitlesCache[serverEnum] = initialSubtitles
            }

            val initialQualities = getAvailableQualitiesForServer(mergedInitial)
            val initialQualityBucket = defaultStream?.let { normalizeQualityBucket(it) }
                ?: initialQualities.firstOrNull { it == "1080p" }
                ?: initialQualities.firstOrNull()

            _uiState.value = _uiState.value.copy(
                availableStreams = mergedInitial,
                currentStream = defaultStream,
                drawerSelectedServer = serverEnum,
                drawerSelectedQuality = initialQualityBucket,
                serverStreamsMap = initialMap
            )

            val episodeHistoryId = "$mediaId:s${seasonNumber}e${episodeNumber}"
            val savedProgress = if (playFromStart) {
                null
            } else if (isSeries) {
                repository.getWatchProgress(episodeHistoryId)
            } else {
                repository.getWatchProgress(episodeHistoryId)
                    ?: repository.getWatchProgress("$mediaId:s0e0")
                    ?: repository.getWatchProgress("$mediaId:s1e1")
                    ?: repository.getWatchProgress(mediaId)
                    ?: repository.getLatestProgressForMedia(mediaId)
            }
            val resumePositionMs = if (
                savedProgress != null &&
                !savedProgress.isCompleted &&
                savedProgress.positionMs > 0L &&
                (savedProgress.durationMs <= 0L || savedProgress.positionMs < (savedProgress.durationMs * 0.95))
            ) {
                savedProgress.positionMs
            } else {
                0L
            }

            val alreadyCastingMedia = !playFromStart && castManager.hasActiveRemoteMedia(mediaId)
            if (alreadyCastingMedia) {
                playerManager.pause()
                castManager.syncRemotePlaybackState()
                syncUiStateToRemoteEpisode(castManager.castState.value)
            } else {
                val toPrepare = defaultStream
                if (toPrepare != null) {
                    val isLocker = toPrepare.isLockerUrl || repository.isLockerUrl(toPrepare.url)
                    if (isLocker) {
                        _uiState.value = _uiState.value.copy(resolvingStreamUrl = toPrepare.url)
                        val resolved = repository.resolveLockerUrl(toPrepare.url)
                        _uiState.value = _uiState.value.copy(resolvingStreamUrl = null)
                        if (resolved != null && resolved.url.isNotBlank() && !repository.isLockerUrl(resolved.url)) {
                            val finalStream = toPrepare.copy(
                                url = resolved.url,
                                headers = resolved.headers,
                                format = resolved.format,
                                codec = resolved.codec,
                                isLockerUrl = false
                            )
                            _uiState.value = _uiState.value.copy(
                                currentStream = finalStream,
                                availableStreams = _uiState.value.availableStreams.map {
                                    if (it.url == toPrepare.url) finalStream else it
                                }
                            )
                            if (!finalStream.format.equals("EMBED", ignoreCase = true)) {
                                if (castState.value.isCasting) {
                                    playerManager.pause()
                                    castStream(finalStream, resumePositionMs)
                                } else {
                                    playerManager.prepareStream(finalStream, _serverSubtitles.value, resumePositionMs)
                                }
                            }
                        } else {
                            triggerAutoFallback(toPrepare, "Direct playback link unavailable")
                        }
                    } else {
                        if (!toPrepare.format.equals("EMBED", ignoreCase = true)) {
                            if (castState.value.isCasting) {
                                playerManager.pause()
                                val castTarget = if (!castManager.isCastPreferredFormat(toPrepare)) {
                                    _uiState.value.availableStreams.firstOrNull { st ->
                                        st.isOnline && castManager.isCastPreferredFormat(st)
                                    } ?: toPrepare
                                } else {
                                    toPrepare
                                }
                                castStream(castTarget, resumePositionMs)
                            } else {
                                playerManager.prepareStream(toPrepare, _serverSubtitles.value, resumePositionMs)
                            }
                        }
                    }
                }
            }

            val actualSeason = if (isSeries) seasonNumber.coerceAtLeast(1) else 0
            val actualEpisode = if (isSeries) episodeNumber.coerceAtLeast(1) else 0
            val absEp = calculateAbsoluteEpisode(actualSeason, actualEpisode)

            _uiState.value = _uiState.value.copy(isLoadingStreams = true)
            val resolvedState = repository.resolveServer(
                serverEnum,
                cleanBase,
                actualSeason,
                actualEpisode,
                mediaId,
                _uiState.value.releaseYear ?: releaseYear,
                false,
                absEp
            )
            val currentList = _uiState.value.availableStreams.toMutableList()
            for (newS in resolvedState.streams) {
                val existingIndex = currentList.indexOfFirst { existing ->
                    existing.isSameSourceAs(newS)
                }
                if (existingIndex >= 0) {
                    val existing = currentList[existingIndex]
                    currentList[existingIndex] = existing.mergeWith(newS)
                } else {
                    currentList.add(newS)
                }
            }
            val dedupedList = currentList.deduplicateStreams()
            if (resolvedState.subtitles.isNotEmpty()) {
                _serverSubtitles.value = resolvedState.subtitles
                _serverSubtitlesCache[serverEnum] = resolvedState.subtitles
                val cur = _uiState.value.currentStream
                val currentPlayback = playerManager.playbackState.value
                val isActivelyPlaying = currentPlayback.isPlaying || currentPlayback.currentPositionMs > 1000L || currentPlayback.isSeeking
                if (!castState.value.isCasting && cur != null && !isActivelyPlaying && initialSubtitles.isEmpty()) {
                    val pos = currentPlayback.currentPositionMs
                    playerManager.prepareStream(cur, resolvedState.subtitles, pos)
                }
            }
            _serverStreamsCache[serverEnum] = dedupedList
            validateStreamsHealthAsync(serverEnum, dedupedList)
            val curMap = _uiState.value.serverStreamsMap.toMutableMap()
            curMap[serverEnum] = dedupedList
            val updatedQualities = getAvailableQualitiesForServer(dedupedList)
            val autoQ = _uiState.value.drawerSelectedQuality ?: (updatedQualities.firstOrNull { it == "1080p" } ?: updatedQualities.firstOrNull())

            _uiState.value = _uiState.value.copy(
                availableStreams = dedupedList,
                serverStreamsMap = curMap,
                drawerSelectedServer = serverEnum,
                drawerSelectedQuality = autoQ,
                isLoadingStreams = false
            )
            val streamableCurrent = dedupedList.filter { it.canStream() }
            if (_uiState.value.currentStream == null && streamableCurrent.isNotEmpty()) {
                val first = streamableCurrent.first()
                switchStream(first, resumePositionMs)
            }
            prefetchOtherServers(
                title = cleanBase,
                seasonNum = actualSeason,
                epNum = actualEpisode,
                mediaId = mediaId,
                releaseYear = _uiState.value.releaseYear ?: releaseYear,
                currentServer = serverEnum
            )
        }
    }

    private fun loadSeriesMetadata(
        mediaId: String,
        title: String,
        mediaType: MediaType,
        seasonNum: Int,
        epNum: Int,
        initialEpTitle: String?
    ) {
        viewModelScope.launch {
            if (mediaId.startsWith("goodshort:", ignoreCase = true)) {
                val gsEpisodes = runCatching {
                    com.sumanonline.sumanmovies.data.remote.goodshort.GoodShortMobileClient()
                        .fetchEpisodes(mediaId)
                }.getOrDefault(emptyList())
                if (gsEpisodes.isNotEmpty()) {
                    val cover = _uiState.value.posterUrl ?: _uiState.value.backdropUrl
                    val realEpisodes = gsEpisodes.map { ep ->
                        Episode(
                            id = "${mediaId}-1-${ep.number}",
                            episodeNumber = ep.number,
                            seasonNumber = 1,
                            title = ep.label.ifBlank { "Episode ${ep.number}" },
                            overview = null,
                            stillUrl = cover,
                            durationMinutes = null,
                            airDate = null
                        )
                    }
                    _seasonEpisodesCache[1] = realEpisodes
                    val activeEp = realEpisodes.firstOrNull { it.episodeNumber == epNum }
                    val maxEp = realEpisodes.maxOfOrNull { it.episodeNumber } ?: realEpisodes.size
                    _uiState.value = _uiState.value.copy(
                        seasonsList = listOf(Season(1, "Season 1", realEpisodes.size)),
                        selectedDrawerSeason = 1,
                        currentSeasonEpisodes = realEpisodes,
                        episodeTitle = activeEp?.title ?: initialEpTitle,
                        episodeStillUrl = activeEp?.stillUrl ?: _uiState.value.episodeStillUrl,
                        hasNextEpisode = epNum < maxEp,
                        hasPreviousEpisode = epNum > 1
                    )
                    return@launch
                }
            }
            if (mediaId.startsWith("hentaimama:", ignoreCase = true)) {
                val hmDetails = runCatching {
                    com.sumanonline.sumanmovies.data.remote.hentaimama.HentaiMamaMobileClient()
                        .fetchSeriesDetails(mediaId)
                }.getOrNull()
                if (hmDetails != null && hmDetails.episodes.isNotEmpty()) {
                    val realEpisodes = hmDetails.episodes.map { ep ->
                        Episode(
                            id = "${mediaId}-1-${ep.number}",
                            episodeNumber = ep.number,
                            seasonNumber = 1,
                            title = ep.title.ifBlank { "Episode ${ep.number}" },
                            overview = ep.overview.ifBlank { null },
                            stillUrl = ep.thumbUrl ?: hmDetails.posterUrl,
                            durationMinutes = null,
                            airDate = ep.airDate.ifBlank { null }
                        )
                    }
                    _seasonEpisodesCache[1] = realEpisodes
                    val activeEp = realEpisodes.firstOrNull { it.episodeNumber == epNum }
                    _uiState.value = _uiState.value.copy(
                        releaseYear = hmDetails.year ?: _uiState.value.releaseYear,
                        backdropUrl = hmDetails.backdropUrl ?: _uiState.value.backdropUrl,
                        seasonsList = listOf(Season(1, "Season 1", realEpisodes.size)),
                        selectedDrawerSeason = 1,
                        currentSeasonEpisodes = realEpisodes,
                        episodeTitle = activeEp?.title ?: initialEpTitle
                    )
                    return@launch
                }
            }
            try {
                val details = repository.getDetails(mediaId, mediaType)
                val yr = details?.year ?: details?.releaseDate?.take(4)
                val resolvedTmdbId = details?.tmdbId
                if (!yr.isNullOrBlank()) {
                    _uiState.value = _uiState.value.copy(releaseYear = yr)
                }
                if (!details?.backdropUrl.isNullOrBlank()) {
                    _uiState.value = _uiState.value.copy(backdropUrl = details?.backdropUrl)
                }
                if (!details?.logoUrl.isNullOrBlank() && _uiState.value.logoUrl.isNullOrBlank()) {
                    _uiState.value = _uiState.value.copy(logoUrl = details?.logoUrl)
                }
                if (resolvedTmdbId != null) {
                    _uiState.value = _uiState.value.copy(tmdbId = resolvedTmdbId)
                    val curState = _uiState.value
                    if (resolvedTmdbId != lastSkipSegmentsTmdbId && curState.mediaId == mediaId) {
                        loadSkipSegments(
                            mediaId = mediaId,
                            title = title,
                            type = mediaType,
                            year = yr ?: curState.releaseYear,
                            seasonNumber = curState.seasonNumber,
                            episodeNumber = curState.episodeNumber,
                            tmdbIdOverride = resolvedTmdbId
                        )
                    }
                }
                val loadedSeasons = details?.seasons?.filter { it.seasonNumber > 0 }?.ifEmpty { null }
                    ?: listOf(
                        Season(1, "Season 1", 8),
                        Season(2, "Season 2", 8),
                        Season(3, "Season 3", 6)
                    )
                _uiState.value = _uiState.value.copy(
                    seasonsList = loadedSeasons,
                    selectedDrawerSeason = seasonNum,
                    episodeTitle = initialEpTitle,
                    tmdbId = resolvedTmdbId ?: _uiState.value.tmdbId
                )
                loadDrawerSeasonEpisodes(seasonNum, epNum, resolvedTmdbId)
            } catch (_: Exception) {
                val defaultSeasons = listOf(
                    Season(1, "Season 1", 8),
                    Season(2, "Season 2", 8),
                    Season(3, "Season 3", 6)
                )
                _uiState.value = _uiState.value.copy(
                    seasonsList = defaultSeasons,
                    selectedDrawerSeason = seasonNum,
                    episodeTitle = initialEpTitle
                )
                loadDrawerSeasonEpisodes(seasonNum, epNum, _uiState.value.tmdbId)
            }
        }
    }

    fun loadDrawerSeasonEpisodes(seasonNum: Int, currentEpNum: Int? = null, tmdbIdOverride: Int? = null) {
        viewModelScope.launch {
            try {
                val effectiveTmdbId = tmdbIdOverride
                    ?: _uiState.value.tmdbId
                    ?: _uiState.value.mediaId.toIntOrNull()
                    ?: repository.getCachedItem(_uiState.value.mediaId)?.tmdbId

                if (effectiveTmdbId != null && effectiveTmdbId != _uiState.value.tmdbId) {
                    _uiState.value = _uiState.value.copy(tmdbId = effectiveTmdbId)
                }

                val cached = _seasonEpisodesCache[seasonNum]
                val episodes = if (!cached.isNullOrEmpty()) {
                    cached
                } else {
                    val fetched = if (effectiveTmdbId != null) {
                        repository.getSeasonEpisodes(effectiveTmdbId, seasonNum)
                    } else {
                        repository.getSeasonEpisodesForMedia(_uiState.value.mediaId, seasonNum)
                    }
                    if (fetched.isNotEmpty()) {
                        _seasonEpisodesCache[seasonNum] = fetched
                        fetched
                    } else {
                        emptyList()
                    }
                }

                val seasonObj = _uiState.value.seasonsList.firstOrNull { it.seasonNumber == seasonNum }
                val expectedEpCount = seasonObj?.episodeCount?.takeIf { it > 0 } ?: 10

                val finalEpisodes = episodes.ifEmpty {
                    (1..expectedEpCount).map { ep ->
                        Episode(
                            id = "${_uiState.value.mediaId}-$seasonNum-$ep",
                            episodeNumber = ep,
                            seasonNumber = seasonNum,
                            title = "Episode $ep",
                            overview = null,
                            stillUrl = null,
                            durationMinutes = null,
                            airDate = null
                        )
                    }
                }

                val targetEp = currentEpNum ?: _uiState.value.episodeNumber
                val epObj = finalEpisodes.firstOrNull { it.episodeNumber == targetEp }
                val epTitle = epObj?.title
                val epStill = epObj?.stillUrl
                val maxEp = finalEpisodes.maxOfOrNull { it.episodeNumber } ?: finalEpisodes.size
                val hasNext = targetEp < maxEp || _uiState.value.seasonsList.any { it.seasonNumber > seasonNum }
                val hasPrev = targetEp > 1 || seasonNum > 1

                _uiState.value = _uiState.value.copy(
                    currentSeasonEpisodes = finalEpisodes,
                    selectedDrawerSeason = seasonNum,
                    episodeTitle = epTitle ?: _uiState.value.episodeTitle,
                    episodeStillUrl = epStill ?: _uiState.value.episodeStillUrl,
                    hasNextEpisode = hasNext,
                    hasPreviousEpisode = hasPrev
                )
            } catch (_: Exception) {}
        }
    }

    fun playEpisode(seasonNum: Int, epNum: Int, startFromBeginning: Boolean = false) {
        hasUserSelectedAudio = false
        hasAttemptedInitialAudio = false
        hasUserSelectedSubtitle = false
        hasAttemptedInitialSubtitle = false
        lastKnownCastPositionMs = 0L

        val oldState = _uiState.value
        val preferredQuality = oldState.currentStream?.quality?.takeIf { it.isNotBlank() }
            ?: oldState.drawerSelectedQuality
        val preferredMirror = oldState.currentStream?.mirrorName?.takeIf { it.isNotBlank() }
        val preferR2 = isR2Source(oldState.currentStream) ||
            oldState.selectedServer == StreamingServer.VEGAMOVIEZ ||
            oldState.selectedServer == StreamingServer.HISTREAM
        val isCastingNow = castManager.castState.value.isCasting
        val oldPos = if (isCastingNow) {
            castManager.castState.value.remotePositionMs
        } else {
            playerManager.playbackState.value.currentPositionMs
        }
        val oldDur = if (isCastingNow) {
            castManager.castState.value.remoteDurationMs
        } else {
            playerManager.playbackState.value.durationMs
        }
        if (oldState.mediaId.isNotBlank() && oldDur > 0L && oldPos > 0L) {
            val oldEp = oldState.currentSeasonEpisodes.firstOrNull {
                it.seasonNumber == oldState.seasonNumber && it.episodeNumber == oldState.episodeNumber
            }
            val still = oldEp?.stillUrl ?: oldState.episodeStillUrl
            viewModelScope.launch {
                repository.saveWatchProgress(
                    mediaId = oldState.mediaId,
                    title = oldState.mediaTitle,
                    mediaType = oldState.mediaType,
                    posterUrl = oldState.posterUrl,
                    season = oldState.seasonNumber,
                    episode = oldState.episodeNumber,
                    positionMs = oldPos,
                    durationMs = oldDur,
                    backdropUrl = oldState.backdropUrl,
                    stillUrl = still,
                    providerName = oldState.selectedServer.name
                )
            }
        }
        if (!isCastingNow) {
            playerManager.resetPlayback()
        }

        val cleanBase = _uiState.value.mediaTitle
            .replace(Regex("""(?i)\s*[-–]?\s*s\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*season\s*\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*ep\s*\d+.*$"""), "")
            .replace(Regex("""\s*\((?:Season|S)\s*\d+\)""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\(\d{4}\)"""), "")
            .trim()
            .ifBlank { _uiState.value.mediaTitle }
        val updatedTitle = "$cleanBase - S${seasonNum}E${epNum}"

        val isSeries = _uiState.value.mediaType == MediaType.SERIES || _uiState.value.mediaType == MediaType.ANIME || _uiState.value.mediaType == MediaType.DRAMA
        val curMaxEp = _uiState.value.currentSeasonEpisodes.maxOfOrNull { it.episodeNumber }
            ?: (_uiState.value.seasonsList.firstOrNull { it.seasonNumber == seasonNum }?.episodeCount?.takeIf { it > 0 })
            ?: (epNum + 1)
        val hasNextImmediate = isSeries && (epNum < curMaxEp || _uiState.value.seasonsList.any { it.seasonNumber > seasonNum })
        val hasPrevImmediate = isSeries && (epNum > 1 || seasonNum > 1)

        val cachedSeasonEps = _seasonEpisodesCache[seasonNum] ?: _uiState.value.currentSeasonEpisodes
        val matchedEp = cachedSeasonEps.firstOrNull { it.episodeNumber == epNum && it.seasonNumber == seasonNum }
        val epTitle = matchedEp?.title
        val epStill = matchedEp?.stillUrl
        autoSkippedSegmentTypes.clear()
        dismissedSegmentTypes.clear()
        hasAutoAdvancedCurrentEpisode = false
        episodeLoadJob?.cancel()
        _uiState.value = _uiState.value.copy(
            mediaTitle = updatedTitle,
            seasonNumber = seasonNum,
            episodeNumber = epNum,
            episodeTitle = epTitle,
            episodeStillUrl = epStill,
            hasNextEpisode = hasNextImmediate,
            hasPreviousEpisode = hasPrevImmediate,
            currentStream = null,
            availableStreams = emptyList(),
            isEpisodesDrawerOpen = false,
            isLoadingStreams = true,
            loadingStageText = "Loading new Episode...",
            resolvingStreamUrl = null,
            playbackErrorMessage = null,
            pendingFallbackStream = null,
            skipSegments = emptyList(),
            currentSkipSegment = null
        )
        loadSkipSegments(
            mediaId = _uiState.value.mediaId,
            title = cleanBase,
            type = _uiState.value.mediaType,
            year = _uiState.value.releaseYear,
            seasonNumber = seasonNum,
            episodeNumber = epNum,
            tmdbIdOverride = _uiState.value.tmdbId
        )
        episodeLoadJob = viewModelScope.launch {
            _serverStreamsCache.clear()
            _serverSubtitlesCache.clear()
            val activeServer = _uiState.value.selectedServer
            val absEp = calculateAbsoluteEpisode(seasonNum, epNum)
            val targetPrefetchKey = "${_uiState.value.mediaId}:${activeServer.name}:s${seasonNum}e${epNum}"
            val isPrefetchFresh = (System.currentTimeMillis() - prefetchedNextEpisodeTimestampMs) < 10 * 60 * 1000L
            val inFlightDeferred = if (prefetchedNextEpisodeKey == targetPrefetchKey && isPrefetchFresh) {
                nextEpisodePrefetchDeferred
            } else {
                null
            }
            val completedPreload = if (prefetchedNextEpisodeKey == targetPrefetchKey && isPrefetchFresh) {
                prefetchedNextEpisodeState
            } else {
                null
            }
            if (inFlightDeferred == null) {
                nextEpisodePrefetchDeferred?.cancel()
            }
            nextEpisodePrefetchDeferred = null
            prefetchedNextEpisodeKey = null
            prefetchedNextEpisodeState = null
            prefetchedNextEpisodeTimestampMs = 0L

            val preloaded = when {
                completedPreload != null && completedPreload.streams.isNotEmpty() -> completedPreload
                inFlightDeferred != null -> try {
                    inFlightDeferred.await()
                } catch (_: Exception) {
                    null
                }
                else -> null
            }

            var resolvedState = if (preloaded != null && preloaded.streams.isNotEmpty()) {
                preloaded
            } else {
                repository.resolveServer(
                    activeServer,
                    cleanBase,
                    seasonNum,
                    epNum,
                    _uiState.value.mediaId,
                    _uiState.value.releaseYear,
                    false,
                    absEp
                )
            }
            if (resolvedState.streams.isEmpty()) {
                resolvedState = repository.resolveServer(
                    activeServer,
                    cleanBase,
                    seasonNum,
                    epNum,
                    _uiState.value.mediaId,
                    _uiState.value.releaseYear,
                    true,
                    absEp
                )
            }

            if (resolvedState.streams.isNotEmpty()) {
                _serverStreamsCache[activeServer] = resolvedState.streams
                if (resolvedState.subtitles.isNotEmpty()) {
                    _serverSubtitles.value = resolvedState.subtitles
                    _serverSubtitlesCache[activeServer] = resolvedState.subtitles
                }
                val curMap = mapOf(activeServer to resolvedState.streams)
                val qList = getAvailableQualitiesForServer(resolvedState.streams)
                val first = selectPreferredStreamForEpisode(
                    streams = resolvedState.streams,
                    preferredQuality = preferredQuality,
                    preferredMirror = preferredMirror,
                    preferR2 = preferR2,
                    preferCastCompatible = isCastingNow
                )
                val defaultQ = first?.quality?.takeIf { it.isNotBlank() }
                    ?: preferredQuality?.takeIf { q -> qList.any { it.equals(q, ignoreCase = true) } }
                    ?: qList.firstOrNull { it == "1080p" }
                    ?: qList.firstOrNull()

                _uiState.value = _uiState.value.copy(
                    availableStreams = resolvedState.streams,
                    serverStreamsMap = curMap,
                    drawerSelectedServer = activeServer,
                    drawerSelectedQuality = defaultQ,
                    isLoadingStreams = false
                )
                if (first != null) {
                    val resumePos = if (startFromBeginning) {
                        0L
                    } else {
                        val targetHistoryId = "${_uiState.value.mediaId}:s${seasonNum}e${epNum}"
                        val savedProgress = repository.getWatchProgress(targetHistoryId)
                        if (savedProgress != null && !savedProgress.isCompleted && savedProgress.positionMs > 10000L && (savedProgress.durationMs <= 0L || savedProgress.positionMs < (savedProgress.durationMs * 0.95))) {
                            savedProgress.positionMs
                        } else {
                            0L
                        }
                    }
                    switchStream(first, resumePos)
                }
                prefetchOtherServers(
                    title = cleanBase,
                    seasonNum = seasonNum,
                    epNum = epNum,
                    mediaId = _uiState.value.mediaId,
                    releaseYear = _uiState.value.releaseYear,
                    currentServer = activeServer
                )
            } else {
                val contentCategory = com.sumanonline.sumanmovies.data.models.resolvePlayerContentCategory(
                    title = cleanBase,
                    mediaType = _uiState.value.mediaType,
                    mediaId = _uiState.value.mediaId,
                    selectedServer = activeServer,
                    drawerSelectedServer = _uiState.value.drawerSelectedServer,
                    serverStreamsMap = _uiState.value.serverStreamsMap
                )
                val fallbackServers = StreamingServer.getAvailableServers(
                    category = contentCategory,
                    hasReAnime = true
                ).filter { it != activeServer }

                var fallbackMatch: Pair<StreamingServer, ServerState>? = null
                for (altSrv in fallbackServers) {
                    val altState = try {
                        repository.resolveServer(
                            altSrv,
                            cleanBase,
                            seasonNum,
                            epNum,
                            _uiState.value.mediaId,
                            _uiState.value.releaseYear,
                            false,
                            absEp
                        )
                    } catch (_: Exception) {
                        null
                    }
                    if (altState != null && altState.streams.isNotEmpty()) {
                        fallbackMatch = altSrv to altState
                        break
                    }
                }

                if (fallbackMatch != null) {
                    val (altSrv, altState) = fallbackMatch
                    _serverStreamsCache[altSrv] = altState.streams
                    if (altState.subtitles.isNotEmpty()) {
                        _serverSubtitles.value = altState.subtitles
                        _serverSubtitlesCache[altSrv] = altState.subtitles
                    }
                    val curMap = mapOf(altSrv to altState.streams)
                    val qList = getAvailableQualitiesForServer(altState.streams)
                    val altFirst = selectPreferredStreamForEpisode(
                        streams = altState.streams,
                        preferredQuality = preferredQuality,
                        preferredMirror = preferredMirror,
                        preferR2 = preferR2,
                        preferCastCompatible = isCastingNow
                    )
                    val defaultQ = altFirst?.quality?.takeIf { it.isNotBlank() }
                        ?: preferredQuality?.takeIf { q -> qList.any { it.equals(q, ignoreCase = true) } }
                        ?: qList.firstOrNull { it == "1080p" }
                        ?: qList.firstOrNull()

                    _uiState.value = _uiState.value.copy(
                        selectedServer = altSrv,
                        serverName = altSrv.name,
                        serverDisplayName = altSrv.displayName,
                        availableStreams = altState.streams,
                        serverStreamsMap = curMap,
                        drawerSelectedServer = altSrv,
                        drawerSelectedQuality = defaultQ,
                        isLoadingStreams = false
                    )
                    if (altFirst != null) {
                        val resumePos = if (startFromBeginning) {
                            0L
                        } else {
                            val targetHistoryId = "${_uiState.value.mediaId}:s${seasonNum}e${epNum}"
                            val savedProgress = repository.getWatchProgress(targetHistoryId)
                            if (savedProgress != null && !savedProgress.isCompleted && savedProgress.positionMs > 10000L && (savedProgress.durationMs <= 0L || savedProgress.positionMs < (savedProgress.durationMs * 0.95))) {
                                savedProgress.positionMs
                            } else {
                                0L
                            }
                        }
                        switchStream(altFirst, resumePos)
                    }
                    showAutoSkipNotice("${activeServer.displayName} unavailable, playing from ${altSrv.displayName}")
                    prefetchOtherServers(
                        title = cleanBase,
                        seasonNum = seasonNum,
                        epNum = epNum,
                        mediaId = _uiState.value.mediaId,
                        releaseYear = _uiState.value.releaseYear,
                        currentServer = altSrv
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        availableStreams = emptyList(),
                        serverStreamsMap = emptyMap(),
                        drawerSelectedServer = activeServer,
                        drawerSelectedQuality = null,
                        isLoadingStreams = false,
                        playbackErrorMessage = resolvedState.errorMessage ?: "No playable streams found on ${activeServer.displayName}."
                    )
                }
            }
        }
        loadDrawerSeasonEpisodes(seasonNum, epNum, _uiState.value.tmdbId)
    }

    private fun resolveNextEpisodeTarget(state: PlayerUiState): Pair<Int, Int>? {
        if (state.mediaType == MediaType.MOVIE || state.mediaType == MediaType.TV_CHANNEL) return null
        val curSeason = state.seasonNumber
        val curEp = state.episodeNumber
        val maxEpInSeason = state.currentSeasonEpisodes.maxOfOrNull { it.episodeNumber }
            ?: state.seasonsList.firstOrNull { it.seasonNumber == curSeason }?.episodeCount?.takeIf { it > 0 }
            ?: 8
        return if (curEp < maxEpInSeason) {
            curSeason to (curEp + 1)
        } else {
            val nextSeason = state.seasonsList.firstOrNull { it.seasonNumber > curSeason }?.seasonNumber
                ?: return null
            val isContinuous = curEp > 50 || curEp > (state.seasonsList.firstOrNull { it.seasonNumber == curSeason }?.episodeCount ?: 0)
            val targetEp = if (isContinuous) curEp + 1 else 1
            nextSeason to targetEp
        }
    }

    private fun prefetchNextEpisodeIfNeeded(state: PlayerUiState) {
        val (nextSeason, nextEp) = resolveNextEpisodeTarget(state) ?: return
        val activeServer = state.selectedServer
        val key = "${state.mediaId}:${activeServer.name}:s${nextSeason}e${nextEp}"
        val now = System.currentTimeMillis()
        val isFresh = (now - prefetchedNextEpisodeTimestampMs) < 10 * 60 * 1000L

        if (prefetchedNextEpisodeKey == key && isFresh) {
            if (nextEpisodePrefetchDeferred?.isActive == true || prefetchedNextEpisodeState != null) {
                return
            }
        }

        nextEpisodePrefetchDeferred?.cancel()
        val cleanBase = state.mediaTitle
            .replace(Regex("""\[[^]]*]"""), "")
            .replace(Regex("""(?i)\s*-\s*s\d+e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*s\d+e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*-\s*season\s*\d+.*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifBlank { state.mediaTitle }
        val absEp = calculateAbsoluteEpisode(nextSeason, nextEp)

        prefetchedNextEpisodeKey = key
        prefetchedNextEpisodeState = null
        prefetchedNextEpisodeTimestampMs = now
        nextEpisodePrefetchDeferred = viewModelScope.async(Dispatchers.IO) {
            try {
                val resolved = repository.resolveServer(
                    activeServer,
                    cleanBase,
                    nextSeason,
                    nextEp,
                    state.mediaId,
                    state.releaseYear,
                    false,
                    absEp
                )
                if (resolved.streams.isNotEmpty() && prefetchedNextEpisodeKey == key) {
                    prefetchedNextEpisodeState = resolved
                    prefetchedNextEpisodeTimestampMs = System.currentTimeMillis()
                    resolved
                } else {
                    if (prefetchedNextEpisodeKey == key) {
                        prefetchedNextEpisodeKey = null
                        prefetchedNextEpisodeTimestampMs = 0L
                    }
                    null
                }
            } catch (_: Exception) {
                if (prefetchedNextEpisodeKey == key) {
                    prefetchedNextEpisodeKey = null
                    prefetchedNextEpisodeTimestampMs = 0L
                }
                null
            }
        }
    }

    private fun isNearEpisodeEnd(positionMs: Long, durationMs: Long): Boolean {
        if (durationMs <= 0L || positionMs <= 0L) return false
        val remainingMs = durationMs - positionMs
        val ratio = positionMs.toDouble() / durationMs.toDouble()
        return ratio >= 0.97 || (ratio >= 0.90 && remainingMs <= 30_000L)
    }

    private fun advanceToNextEpisodeFromEnd(positionMs: Long, durationMs: Long): Boolean {
        val s = _uiState.value
        if (
            hasAutoAdvancedCurrentEpisode ||
            !s.autoPlayNextEpisode ||
            !s.hasNextEpisode ||
            s.isLoadingStreams ||
            s.resolvingStreamUrl != null ||
            s.currentStream == null ||
            playerManager.hasPendingInitialSeek() ||
            (durationMs <= 0L && positionMs <= 0L)
        ) {
            return false
        }
        hasAutoAdvancedCurrentEpisode = true
        playerManager.clearError()
        _uiState.value = s.copy(
            recoveryMessage = null,
            playbackErrorMessage = null,
            pendingFallbackStream = null
        )
        if (s.mediaId.isNotBlank() && durationMs > 0L) {
            val curEp = s.currentSeasonEpisodes.firstOrNull {
                it.seasonNumber == s.seasonNumber && it.episodeNumber == s.episodeNumber
            }
            val still = curEp?.stillUrl ?: s.episodeStillUrl
            viewModelScope.launch {
                repository.saveWatchProgress(
                    mediaId = s.mediaId,
                    title = s.mediaTitle,
                    mediaType = s.mediaType,
                    posterUrl = s.posterUrl,
                    season = s.seasonNumber,
                    episode = s.episodeNumber,
                    positionMs = durationMs,
                    durationMs = durationMs,
                    backdropUrl = s.backdropUrl,
                    stillUrl = still,
                    providerName = s.selectedServer.name
                )
            }
        }
        playNextEpisode()
        return true
    }

    fun playNextEpisode() {
        val curSeason = _uiState.value.seasonNumber
        val curEp = _uiState.value.episodeNumber
        val maxEpInSeason = _uiState.value.currentSeasonEpisodes.maxOfOrNull { it.episodeNumber } ?: 8
        if (curEp < maxEpInSeason) {
            playEpisode(curSeason, curEp + 1, startFromBeginning = true)
        } else {
            val nextSeason = _uiState.value.seasonsList.firstOrNull { it.seasonNumber > curSeason }?.seasonNumber ?: (curSeason + 1)
            val isContinuous = curEp > 50 || curEp > (_uiState.value.seasonsList.firstOrNull { it.seasonNumber == curSeason }?.episodeCount ?: 0)
            val targetEp = if (isContinuous) curEp + 1 else 1
            playEpisode(nextSeason, targetEp, startFromBeginning = true)
        }
    }

    fun playPreviousEpisode() {
        val curSeason = _uiState.value.seasonNumber
        val curEp = _uiState.value.episodeNumber
        val minEpInSeason = _uiState.value.currentSeasonEpisodes.minOfOrNull { it.episodeNumber } ?: 1
        if (curEp > minEpInSeason) {
            playEpisode(curSeason, curEp - 1)
        } else if (curSeason > 1) {
            val prevSeason = _uiState.value.seasonsList.lastOrNull { it.seasonNumber < curSeason }?.seasonNumber ?: (curSeason - 1)
            val prevSeasonEpCount = _seasonEpisodesCache[prevSeason]?.maxOfOrNull { it.episodeNumber }
                ?: _uiState.value.seasonsList.firstOrNull { it.seasonNumber == prevSeason }?.episodeCount
                ?: 1
            playEpisode(prevSeason, prevSeasonEpCount)
        }
    }

    fun toggleEpisodesDrawer() {
        val next = !_uiState.value.isEpisodesDrawerOpen
        val currentSeason = _uiState.value.seasonNumber
        _uiState.value = _uiState.value.copy(
            isEpisodesDrawerOpen = next,
            selectedDrawerSeason = if (next) currentSeason else _uiState.value.selectedDrawerSeason,
            episodesDrawerTab = if (next) "EPISODES" else _uiState.value.episodesDrawerTab,
            isStreamsDrawerOpen = false,
            isAudioTracksModalOpen = false,
            isSubtitlesModalOpen = false
        )
        if (next && _uiState.value.currentSeasonEpisodes.none { it.seasonNumber == currentSeason }) {
            loadDrawerSeasonEpisodes(currentSeason, null, _uiState.value.tmdbId)
        }
    }

    fun setEpisodesDrawerTab(tab: String) {
        _uiState.value = _uiState.value.copy(episodesDrawerTab = tab)
    }

    fun selectDrawerSeason(seasonNum: Int) {
        _uiState.value = _uiState.value.copy(
            selectedDrawerSeason = seasonNum,
            episodesDrawerTab = "EPISODES"
        )
        loadDrawerSeasonEpisodes(seasonNum, null, _uiState.value.tmdbId)
    }

    fun toggleDialogueBoost() {
        val nextEnabled = !_uiState.value.dialogueBoostEnabled
        _uiState.value = _uiState.value.copy(
            dialogueBoostEnabled = nextEnabled
        )
        playerManager.setDialogueBoostEnabled(nextEnabled)
    }

    fun selectDrawerServer(server: StreamingServer, forceReload: Boolean = false) {
        val s = _uiState.value
        val existingStreams = s.serverStreamsMap[server]
        if (!forceReload && s.drawerSelectedServer == server && !existingStreams.isNullOrEmpty()) return
        if (!forceReload && s.loadingServers.contains(server)) return

        val cached = if (forceReload) null else _serverStreamsCache[server]
        if (cached != null && cached.isNotEmpty()) {
            val qualities = getAvailableQualitiesForServer(cached)
            val defaultQuality = qualities.firstOrNull { it == "1080p" } ?: qualities.firstOrNull()
            _uiState.value = s.copy(
                drawerSelectedServer = server,
                drawerSelectedQuality = defaultQuality
            )
        } else {
            if (forceReload) {
                _serverStreamsCache.remove(server)
            }
            val curMap = s.serverStreamsMap.toMutableMap()
            if (forceReload) {
                curMap.remove(server)
            }
            _uiState.value = s.copy(
                serverStreamsMap = curMap,
                drawerSelectedServer = server,
                drawerSelectedQuality = null,
                loadingServers = s.loadingServers + server
            )
            viewModelScope.launch(Dispatchers.IO) {
                val isSeries = s.mediaType == MediaType.SERIES || s.mediaType == MediaType.ANIME || s.mediaType == MediaType.DRAMA
                val cleanTitle = if (isSeries) {
                    s.mediaTitle
                        .replace(Regex("""(?i)\s*[-–]?\s*s\d+.*$"""), "")
                        .replace(Regex("""(?i)\s*[-–]?\s*season\s*\d+.*$"""), "")
                        .replace(Regex("""(?i)\s*[-–]?\s*ep\s*\d+.*$"""), "")
                        .replace(Regex("""\s*\((?:Season|S)\s*\d+\)""", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("""\s*\(\d{4}\)"""), "")
                        .trim()
                        .ifBlank { s.mediaTitle }
                } else {
                    s.mediaTitle
                }
                val actualSeason = if (isSeries) s.seasonNumber.coerceAtLeast(1) else 0
                val actualEpisode = if (isSeries) s.episodeNumber.coerceAtLeast(1) else 0
                val absEp = calculateAbsoluteEpisode(actualSeason, actualEpisode)
                try {
                    val resolvedState = repository.resolveServer(
                        server,
                        cleanTitle,
                        actualSeason,
                        actualEpisode,
                        s.mediaId,
                        s.releaseYear,
                        forceReload,
                        absEp
                    )
                    _serverStreamsCache[server] = resolvedState.streams
                    validateStreamsHealthAsync(server, resolvedState.streams)
                    if (resolvedState.subtitles.isNotEmpty()) {
                        _serverSubtitlesCache[server] = resolvedState.subtitles
                    }
                    val qualities = getAvailableQualitiesForServer(resolvedState.streams)
                    val defaultQuality = qualities.firstOrNull { it == "1080p" } ?: qualities.firstOrNull()
                    _uiState.update { state ->
                        val cur = state.serverStreamsMap.toMutableMap()
                        cur[server] = resolvedState.streams
                        state.copy(
                            serverStreamsMap = cur,
                            loadingServers = state.loadingServers - server,
                            drawerSelectedQuality = if (state.drawerSelectedServer == server) defaultQuality else state.drawerSelectedQuality
                        )
                    }
                } catch (_: Exception) {
                    _uiState.update { state ->
                        val cur = state.serverStreamsMap.toMutableMap()
                        cur[server] = emptyList()
                        state.copy(
                            serverStreamsMap = cur,
                            loadingServers = state.loadingServers - server
                        )
                    }
                }
            }
        }
    }

    fun retryFetchServerStreams(server: StreamingServer) {
        selectDrawerServer(server, forceReload = true)
    }

    fun selectDrawerQuality(quality: String) {
        _uiState.value = _uiState.value.copy(drawerSelectedQuality = quality)
    }

    private fun validateStreamsHealthAsync(server: StreamingServer, streams: List<StreamSource>) {
        viewModelScope.launch(Dispatchers.IO) {
            var changed = false
            val checkedStreams = streams.map { stream ->
                var s = stream
                val isPd = s.url.contains("pixeldrain.com") || s.url.contains("pixeldrain.dev")
                if (isPd) {
                    val norm = StreamHealthValidator.normalizeDirectUrl(s.url)
                    val online = StreamHealthValidator.isStreamableMediaUrl(norm)
                    if (s.isOnline != online || s.url != norm) {
                        s = s.copy(url = norm, isOnline = online)
                        changed = true
                    }
                }
                if (s.mirrors.isNotEmpty()) {
                    var mChanged = false
                    val checkedMirrors = s.mirrors.map { mirror ->
                        val mIsPd = mirror.url.contains("pixeldrain.com") || mirror.url.contains("pixeldrain.dev")
                        if (mIsPd) {
                            val norm = StreamHealthValidator.normalizeDirectUrl(mirror.url)
                            val online = StreamHealthValidator.isStreamableMediaUrl(norm)
                            if (mirror.isOnline != online || mirror.url != norm) {
                                mChanged = true
                                mirror.copy(url = norm, isOnline = online)
                            } else mirror
                        } else mirror
                    }
                    if (mChanged) {
                        s = s.copy(mirrors = checkedMirrors)
                        changed = true
                    }
                }
                s
            }
            if (changed) {
                _serverStreamsCache[server] = checkedStreams
                synchronized(_serverStreamsCache) {
                    val cur = _uiState.value.serverStreamsMap.toMutableMap()
                    cur[server] = checkedStreams
                    val curAvailable = if (_uiState.value.selectedServer == server) checkedStreams else _uiState.value.availableStreams
                    _uiState.value = _uiState.value.copy(
                        serverStreamsMap = cur,
                        availableStreams = curAvailable
                    )
                }
            }
        }
    }

    fun selectStreamFromDrawer(stream: StreamSource) {
        if (!stream.isOnline) {
            Toast.makeText(getApplication(), "This source is currently offline (link expired or bandwidth exceeded)", Toast.LENGTH_SHORT).show()
            return
        }
        val s = _uiState.value
        val targetServer = s.drawerSelectedServer
        val serverSubs = _serverSubtitlesCache[targetServer] ?: _serverSubtitles.value
        _serverSubtitles.value = serverSubs
        val streamsForServer = s.serverStreamsMap[targetServer] ?: listOf(stream)
        _uiState.value = s.copy(
            selectedServer = targetServer,
            serverName = targetServer.name,
            serverDisplayName = targetServer.displayName,
            availableStreams = streamsForServer
        )
        switchStream(stream)
    }

    fun selectStreamMirror(stream: StreamSource, mirror: StreamMirror) {
        if (!mirror.isOnline) {
            Toast.makeText(getApplication(), "This mirror is currently offline (link expired or bandwidth exceeded)", Toast.LENGTH_SHORT).show()
            return
        }
        val targetStream = stream.copy(
            url = mirror.url,
            mirrorName = mirror.name,
            isLockerUrl = mirror.isLocker || repository.isLockerUrl(mirror.url),
            isOnline = mirror.isOnline
        )
        val s = _uiState.value
        val targetServer = s.drawerSelectedServer
        val serverSubs = _serverSubtitlesCache[targetServer] ?: _serverSubtitles.value
        _serverSubtitles.value = serverSubs
        val streamsForServer = s.serverStreamsMap[targetServer] ?: listOf(targetStream)
        _uiState.value = s.copy(
            selectedServer = targetServer,
            serverName = targetServer.name,
            serverDisplayName = targetServer.displayName,
            availableStreams = streamsForServer,
            loadingStageText = "Connecting to Server..."
        )
        switchStream(targetStream)
    }

    fun switchServerInPlayer(server: StreamingServer) {
        selectDrawerServer(server)
    }

    fun confirmFallback() {
        val next = _uiState.value.pendingFallbackStream
        _uiState.value = _uiState.value.copy(
            playbackErrorMessage = null,
            pendingFallbackStream = null
        )
        playerManager.clearError()
        if (next != null) {
            switchStream(next)
        }
    }

    fun skipCurrentSegment() {
        val seg = _uiState.value.currentSkipSegment ?: return
        performSkipSegment(seg, isAuto = false)
    }

    fun dismissAutoSkipNotice() {
        autoSkipNoticeJob?.cancel()
        _uiState.value = _uiState.value.copy(autoSkipNotice = null)
    }

    private fun showAutoSkipNotice(message: String) {
        autoSkipNoticeJob?.cancel()
        _uiState.value = _uiState.value.copy(autoSkipNotice = message)
        autoSkipNoticeJob = viewModelScope.launch {
            delay(2800L)
            _uiState.value = _uiState.value.copy(autoSkipNotice = null)
        }
    }

    private fun performSkipSegment(seg: MediaSegment, isAuto: Boolean): Boolean {
        val s = _uiState.value
        val currentPlayback = playerManager.playbackState.value
        val duration = currentPlayback.durationMs

        if (seg.type == MediaSegmentType.CREDITS && s.hasNextEpisode && seg.endMs == null) {
            if (!isAuto || s.autoPlayNextEpisode) {
                if (hasAutoAdvancedCurrentEpisode) return false
                hasAutoAdvancedCurrentEpisode = true
                if (s.mediaId.isNotBlank() && duration > 0L) {
                    val curEp = s.currentSeasonEpisodes.firstOrNull {
                        it.seasonNumber == s.seasonNumber && it.episodeNumber == s.episodeNumber
                    }
                    val still = curEp?.stillUrl ?: s.episodeStillUrl
                    viewModelScope.launch {
                        repository.saveWatchProgress(
                            mediaId = s.mediaId,
                            title = s.mediaTitle,
                            mediaType = s.mediaType,
                            posterUrl = s.posterUrl,
                            season = s.seasonNumber,
                            episode = s.episodeNumber,
                            positionMs = duration,
                            durationMs = duration,
                            backdropUrl = s.backdropUrl,
                            stillUrl = still,
                            providerName = s.selectedServer.name
                        )
                    }
                }
                _uiState.value = s.copy(currentSkipSegment = null)
                if (isAuto) {
                    showAutoSkipNotice("Playing Next Episode")
                }
                playNextEpisode()
                return true
            } else {
                if (duration <= 0L) return false
                val endTarget = (duration - 1000L).coerceAtLeast(currentPlayback.currentPositionMs)
                val didSeek = playerManager.seekTo(endTarget)
                if (didSeek) {
                    dismissedSegmentTypes.add(seg.type)
                    _uiState.value = s.copy(currentSkipSegment = null)
                    showAutoSkipNotice("Auto-skipped Credits")
                }
                return didSeek
            }
        }

        val targetMs = seg.targetPosition(duration)
        if (targetMs <= currentPlayback.currentPositionMs) {
            dismissedSegmentTypes.add(seg.type)
            _uiState.value = s.copy(currentSkipSegment = null)
            return true
        }
        val didSeek = playerManager.seekTo(targetMs)
        if (didSeek) {
            _uiState.value = s.copy(currentSkipSegment = null)
            if (isAuto) {
                val msg = when (seg.type) {
                    MediaSegmentType.INTRO -> "Auto-skipped Intro"
                    MediaSegmentType.RECAP -> "Auto-skipped Recap"
                    MediaSegmentType.CREDITS -> "Auto-skipped Credits"
                    MediaSegmentType.PREVIEW -> "Auto-skipped Preview"
                }
                showAutoSkipNotice(msg)
            }
        }
        return didSeek
    }

    fun dismissCurrentSkipSegment() {
        val seg = _uiState.value.currentSkipSegment ?: return
        autoSkippedSegmentTypes.add(seg.type)
        dismissedSegmentTypes.add(seg.type)
        _uiState.value = _uiState.value.copy(currentSkipSegment = null)
    }

    private fun loadSkipSegments(
        mediaId: String,
        title: String,
        type: MediaType,
        year: String?,
        seasonNumber: Int,
        episodeNumber: Int,
        tmdbIdOverride: Int? = null
    ) {
        lastSkipSegmentsTmdbId = tmdbIdOverride
        skipSegmentsJob?.cancel()
        skipSegmentsJob = viewModelScope.launch(Dispatchers.IO) {
            val segments = try {
                repository.getSkipSegments(
                    mediaId = mediaId,
                    title = title,
                    type = type,
                    year = year,
                    seasonNumber = seasonNumber,
                    episodeNumber = episodeNumber,
                    tmdbIdOverride = tmdbIdOverride
                )
            } catch (_: Exception) {
                emptyList()
            }
            val current = _uiState.value
            if (current.mediaId == mediaId && current.seasonNumber == seasonNumber && current.episodeNumber == episodeNumber) {
                _uiState.value = current.copy(
                    skipSegments = segments,
                    currentSkipSegment = null
                )
            }
        }
    }

    fun retryCurrentStream() {
        _uiState.value = _uiState.value.copy(
            playbackErrorMessage = null,
            pendingFallbackStream = null
        )
        playerManager.clearError()
        val cur = _uiState.value.currentStream
        if (cur != null) {
            val pos = playerManager.playbackState.value.currentPositionMs
            playerManager.prepareStream(cur, _serverSubtitles.value, pos)
        }
    }

    fun dismissPlaybackError() {
        _uiState.value = _uiState.value.copy(
            playbackErrorMessage = null,
            pendingFallbackStream = null
        )
        playerManager.clearError()
    }

    fun switchStream(stream: StreamSource, overridePositionMs: Long? = null) {
        thumbnailPreviewManager.cancelAll()
        thumbnailRepository.releaseSession()
        val currentPos = overridePositionMs ?: if (castState.value.isCasting) {
            castState.value.remotePositionMs
        } else {
            playerManager.playbackState.value.currentPositionMs
        }
        val isFlixDirectNeedsRefresh = stream.provider == "reanime" &&
            stream.directFile &&
            stream.mirrorName?.startsWith("FlixCloud:") == true &&
            isFlixDirectUrlExpiringSoon(stream.url)
        val isLocker = stream.isLockerUrl || repository.isLockerUrl(stream.url)
        if (isLocker || isFlixDirectNeedsRefresh) {
            viewModelScope.launch {
                _uiState.value = _uiState.value.copy(
                    resolvingStreamUrl = stream.url,
                    loadingStageText = if (isFlixDirectNeedsRefresh) "Refreshing Stream..." else "Checking Host..."
                )
                val finalStream = if (isFlixDirectNeedsRefresh) {
                    val accessId = stream.mirrorName?.removePrefix("FlixCloud:").orEmpty()
                    val freshUrl = repository.refreshReAnimeDirectUrl(accessId)
                    _uiState.value = _uiState.value.copy(resolvingStreamUrl = null)
                    if (!freshUrl.isNullOrBlank()) stream.copy(url = freshUrl) else stream
                } else {
                    val resolved = repository.resolveLockerUrl(stream.url)
                    _uiState.value = _uiState.value.copy(resolvingStreamUrl = null)
                    if (resolved != null && resolved.url.isNotBlank() && !repository.isLockerUrl(resolved.url)) {
                        stream.copy(
                            url = resolved.url,
                            headers = resolved.headers,
                            format = resolved.format,
                            codec = resolved.codec,
                            isLockerUrl = false
                        )
                    } else {
                        null
                    }
                }
                if (finalStream == null) {
                    triggerAutoFallback(stream, "Direct playback link unavailable")
                    return@launch
                }
                val updated = _uiState.value.availableStreams.map {
                    if (it.url == stream.url || (it.title != null && it.title == stream.title)) finalStream else it
                }
                val currentMap = _uiState.value.serverStreamsMap.toMutableMap()
                val currentServerList = currentMap[_uiState.value.selectedServer]?.map {
                    if (it.url == stream.url || (it.title != null && it.title == stream.title)) finalStream else it
                }
                if (currentServerList != null) {
                    currentMap[_uiState.value.selectedServer] = currentServerList
                }
                _uiState.value = _uiState.value.copy(
                    availableStreams = updated,
                    serverStreamsMap = currentMap,
                    currentStream = finalStream,
                    isStreamsDrawerOpen = false,
                    playbackErrorMessage = null,
                    pendingFallbackStream = null
                )
                if (!finalStream.format.equals("EMBED", ignoreCase = true)) {
                    if (castState.value.isCasting) {
                        playerManager.pause()
                        castStream(finalStream, currentPos)
                    } else {
                        playerManager.prepareStream(finalStream, _serverSubtitles.value, currentPos)
                    }
                }
            }
        } else {
            val previousStream = _uiState.value.currentStream
            val isInPlaceHlsQualitySwitch = !castState.value.isCasting &&
                previousStream != null &&
                previousStream.url == stream.url &&
                stream.format.equals("HLS", ignoreCase = true) &&
                !stream.format.equals("EMBED", ignoreCase = true)

            val updated = _uiState.value.availableStreams.map {
                if (it.url == stream.url && it.quality == stream.quality && it.codec == stream.codec) stream else it
            }
            val currentMap = _uiState.value.serverStreamsMap.toMutableMap()
            val currentServerList = currentMap[_uiState.value.selectedServer]?.map {
                if (it.url == stream.url && it.quality == stream.quality && it.codec == stream.codec) stream else it
            }
            if (currentServerList != null) {
                currentMap[_uiState.value.selectedServer] = currentServerList
            }
            _uiState.value = _uiState.value.copy(
                availableStreams = updated,
                serverStreamsMap = currentMap,
                currentStream = stream,
                isStreamsDrawerOpen = false,
                loadingStageText = if (isInPlaceHlsQualitySwitch) null else "Loading Video...",
                playbackErrorMessage = null,
                pendingFallbackStream = null
            )
            if (!stream.format.equals("EMBED", ignoreCase = true)) {
                if (castState.value.isCasting) {
                    playerManager.pause()
                    castStream(stream, currentPos)
                } else if (isInPlaceHlsQualitySwitch) {
                    playerManager.switchHlsQuality(stream)
                } else {
                    playerManager.prepareStream(stream, _serverSubtitles.value, currentPos)
                }
            }
        }
    }

    private fun isFlixDirectUrlExpiringSoon(url: String): Boolean {
        val expMatch = Regex("""[?&]exp=(\d+)""").find(url) ?: return false
        val expSec = expMatch.groupValues[1].toLongOrNull() ?: return false
        val nowSec = System.currentTimeMillis() / 1000L
        return (expSec - nowSec) <= 60L
    }

    fun downloadCurrentPlayingStream(context: Context) {
        val s = _uiState.value
        val curStream = s.currentStream
        if (curStream == null) {
            Toast.makeText(context, "No stream active to download", Toast.LENGTH_SHORT).show()
            return
        }

        viewModelScope.launch {
            try {
                val isSeries = s.mediaType == MediaType.SERIES || s.mediaType == MediaType.ANIME || s.mediaType == MediaType.DRAMA
                val cleanTitle = if (isSeries) {
                    s.mediaTitle
                        .replace(Regex("""(?i)\s*[-–]?\s*s\d+.*$"""), "")
                        .replace(Regex("""(?i)\s*[-–]?\s*season\s*\d+.*$"""), "")
                        .replace(Regex("""(?i)\s*[-–]?\s*ep\s*\d+.*$"""), "")
                        .replace(Regex("""\s*\((?:Season|S)\s*\d+\)""", RegexOption.IGNORE_CASE), "")
                        .replace(Regex("""\s*\(\d{4}\)"""), "")
                        .trim()
                        .ifBlank { s.mediaTitle }
                } else {
                    s.mediaTitle
                }

                val mediaItem = MediaItem(
                    id = s.mediaId,
                    title = cleanTitle,
                    posterUrl = s.posterUrl,
                    backdropUrl = s.posterUrl,
                    overview = "",
                    year = s.releaseYear,
                    mediaType = s.mediaType
                )

                val ep = if (isSeries) {
                    Episode(
                        id = "${s.mediaId}-${s.seasonNumber}-${s.episodeNumber}",
                        episodeNumber = s.episodeNumber,
                        seasonNumber = s.seasonNumber,
                        title = s.episodeTitle ?: "Episode ${s.episodeNumber}",
                        overview = "",
                        stillUrl = s.posterUrl,
                        durationMinutes = 0,
                        airDate = ""
                    )
                } else null

                val isLocker = curStream.isLockerUrl || repository.isLockerUrl(curStream.url)
                val streamToDownload = if (isLocker) {
                    val resolved = repository.resolveLockerUrl(curStream.url)
                    if (resolved != null && resolved.url.isNotBlank() && !repository.isLockerUrl(resolved.url)) {
                        curStream.copy(
                            url = resolved.url,
                            headers = resolved.headers,
                            format = resolved.format,
                            codec = resolved.codec,
                            isLockerUrl = false
                        )
                    } else curStream
                } else curStream

                val downloadId = repository.startDownload(mediaItem, streamToDownload, ep)
                if (downloadId > 0) {
                    val epText = if (ep != null) " (S${ep.seasonNumber}E${ep.episodeNumber})" else ""
                    Toast.makeText(context, "Downloading $cleanTitle$epText in ${streamToDownload.quality}", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Download failed to start", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Toast.makeText(context, "Download error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun toggleControls() {
        _uiState.value = _uiState.value.copy(showControls = !_uiState.value.showControls)
    }

    fun setControlsVisibility(visible: Boolean) {
        _uiState.value = _uiState.value.copy(showControls = visible)
    }

    fun toggleStreamsDrawer() {
        val opening = !_uiState.value.isStreamsDrawerOpen
        if (opening) {
            val curServer = _uiState.value.selectedServer
            val curStreams = _uiState.value.serverStreamsMap[curServer] ?: _uiState.value.availableStreams
            val qualities = getAvailableQualitiesForServer(curStreams)
            val selectedQ = _uiState.value.currentStream?.let { normalizeQualityBucket(it) }
                ?: qualities.firstOrNull { it == "1080p" }
                ?: qualities.firstOrNull()
            _uiState.value = _uiState.value.copy(
                isStreamsDrawerOpen = true,
                drawerSelectedServer = curServer,
                drawerSelectedQuality = selectedQ,
                isAudioTracksModalOpen = false,
                isSubtitlesModalOpen = false,
                isEpisodesDrawerOpen = false
            )
        } else {
            _uiState.value = _uiState.value.copy(isStreamsDrawerOpen = false)
        }
    }

    fun toggleAudioTracksModal() {
        _uiState.value = _uiState.value.copy(
            isAudioTracksModalOpen = !_uiState.value.isAudioTracksModalOpen,
            isStreamsDrawerOpen = false,
            isSubtitlesModalOpen = false,
            isEpisodesDrawerOpen = false
        )
    }

    fun toggleSubtitlesModal() {
        _uiState.value = _uiState.value.copy(
            isSubtitlesModalOpen = !_uiState.value.isSubtitlesModalOpen,
            isStreamsDrawerOpen = false,
            isAudioTracksModalOpen = false,
            isEpisodesDrawerOpen = false
        )
    }

    fun toggleSubtitlesEnabled() {
        val next = !_uiState.value.isSubtitlesEnabled
        playerManager.setSubtitlesEnabled(next)
        _uiState.value = _uiState.value.copy(isSubtitlesEnabled = next)
    }

    fun selectAudioTrack(track: PlayerAudioTrack) {
        hasUserSelectedAudio = true
        if (castState.value.isCasting) {
            val castTrackId = track.id.removePrefix("cast_audio_").toLongOrNull()
            val idx = _uiState.value.availableAudioTracks.indexOfFirst { it.id == track.id }
            castManager.selectAudioTrack(
                language = track.language,
                label = track.label,
                displayName = track.displayName,
                preferredIndex = idx,
                castTrackId = castTrackId
            )
            if (track.mediaTrackGroup != null) {
                playerManager.selectAudioTrack(track)
            }
        } else {
            playerManager.selectAudioTrack(track)
        }
        val updatedTracks = _uiState.value.availableAudioTracks.map {
            it.copy(isSelected = it.id == track.id)
        }
        _uiState.value = _uiState.value.copy(
            availableAudioTracks = updatedTracks,
            selectedAudioTrack = track.copy(isSelected = true),
            isAudioTracksModalOpen = false
        )
    }

    fun selectSubtitleTrack(track: PlayerSubtitleTrack) {
        hasUserSelectedSubtitle = true
        playerManager.selectSubtitleTrack(track)
        val matchedOpenSubId = if (track.id.startsWith("opensub_")) track.id.removePrefix("opensub_") else null
        _uiState.value = _uiState.value.copy(
            selectedSubtitleTrack = track,
            isSubtitlesEnabled = true,
            activeOpenSubtitleId = matchedOpenSubId,
            isSubtitlesModalOpen = false
        )
    }

    fun disableSubtitles() {
        hasUserSelectedSubtitle = true
        playerManager.disableSubtitles()
        _uiState.value = _uiState.value.copy(
            selectedSubtitleTrack = null,
            isSubtitlesEnabled = false,
            activeOpenSubtitleId = null,
            isSubtitlesModalOpen = false
        )
    }

    fun searchOpenSubtitles() {
        val state = _uiState.value
        val title = state.mediaTitle.trim()
        if (title.isBlank()) {
            _uiState.value = state.copy(
                hasSearchedOpenSubtitles = true,
                isSearchingOpenSubtitles = false,
                openSubtitlesError = "Title unavailable for subtitle search."
            )
            return
        }

        openSubtitlesSearchJob?.cancel()
        _uiState.value = state.copy(
            isSearchingOpenSubtitles = true,
            hasSearchedOpenSubtitles = true,
            openSubtitlesError = null,
            openSubtitlesResults = emptyList(),
            openSubtitleLanguageFilter = "All"
        )

        openSubtitlesSearchJob = viewModelScope.launch {
            try {
                val results = OpenSubtitlesService.searchSubtitles(
                    title = title,
                    mediaType = state.mediaType,
                    year = state.releaseYear,
                    imdbIdHint = state.mediaId,
                    season = state.seasonNumber,
                    episode = state.episodeNumber
                )
                _uiState.value = _uiState.value.copy(
                    isSearchingOpenSubtitles = false,
                    openSubtitlesResults = results,
                    openSubtitlesError = if (results.isEmpty()) "No subtitles found on OpenSubtitles." else null
                )
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSearchingOpenSubtitles = false,
                    openSubtitlesError = "Could not reach OpenSubtitles. Check your connection and try again."
                )
            }
        }
    }

    fun selectOpenSubtitleLanguageFilter(language: String) {
        _uiState.value = _uiState.value.copy(openSubtitleLanguageFilter = language)
    }

    fun downloadAndApplyOpenSubtitle(item: OpenSubtitleResult) {
        if (_uiState.value.downloadingSubtitleId != null) return
        _uiState.value = _uiState.value.copy(
            downloadingSubtitleId = item.id,
            openSubtitlesError = null
        )

        viewModelScope.launch {
            try {
                val file = OpenSubtitlesService.downloadSubtitle(getApplication(), item)
                if (file == null || !file.exists()) {
                    _uiState.value = _uiState.value.copy(
                        downloadingSubtitleId = null,
                        openSubtitlesError = "Failed to download subtitle. Try another result."
                    )
                    Toast.makeText(getApplication(), "Subtitle download failed", Toast.LENGTH_SHORT).show()
                    return@launch
                }

                val subTrack = SubtitleTrack(
                    id = "opensub_${item.id}",
                    language = item.languageCode,
                    label = "${item.languageName} (OpenSubtitles)",
                    url = Uri.fromFile(file).toString(),
                    format = "srt"
                )

                val existingSubs = _serverSubtitles.value.toMutableList().apply {
                    removeAll { it.id == subTrack.id || it.url == subTrack.url }
                    add(subTrack)
                }
                _serverSubtitles.value = existingSubs

                hasUserSelectedSubtitle = true
                val appliedTrack = playerManager.applyExternalSubtitle(subTrack)

                if (appliedTrack != null) {
                    val updatedList = _uiState.value.availableSubtitleTracks.map { it.copy(isSelected = false) }.toMutableList()
                    updatedList.removeAll { it.id == appliedTrack.id }
                    updatedList.add(appliedTrack)
                    _uiState.value = _uiState.value.copy(
                        availableSubtitleTracks = updatedList,
                        selectedSubtitleTrack = appliedTrack,
                        isSubtitlesEnabled = true,
                        activeOpenSubtitleId = item.id,
                        downloadingSubtitleId = null,
                        isSubtitlesModalOpen = false
                    )
                    Toast.makeText(getApplication(), "Subtitle applied: ${item.languageName}", Toast.LENGTH_SHORT).show()
                } else {
                    _uiState.value = _uiState.value.copy(
                        downloadingSubtitleId = null,
                        openSubtitlesError = "Start playback before applying a subtitle."
                    )
                }
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    downloadingSubtitleId = null,
                    openSubtitlesError = "Could not apply subtitle. Please try again."
                )
            }
        }
    }

    val preferencesManager get() = app.preferencesManager

    fun updatePreferredAudioLanguage(lang: String) {
        app.preferencesManager.setPreferredAudioLanguage(lang)
        val tracks = _uiState.value.availableAudioTracks
        val match = tracks.firstOrNull { t ->
            t.displayName.contains(lang, ignoreCase = true) ||
                t.label?.contains(lang, ignoreCase = true) == true ||
                matchesLanguageCode(lang, t.language)
        }
        if (match != null) {
            hasUserSelectedAudio = false
            hasAttemptedInitialAudio = true
            if (castState.value.isCasting) {
                val castTrackId = match.id.removePrefix("cast_audio_").toLongOrNull()
                val idx = tracks.indexOfFirst { it.id == match.id }
                castManager.selectAudioTrack(
                    language = match.language,
                    label = match.label,
                    displayName = match.displayName,
                    preferredIndex = idx,
                    castTrackId = castTrackId
                )
            }
            if (match.mediaTrackGroup != null) {
                playerManager.selectAudioTrack(match)
            }
            _uiState.value = _uiState.value.copy(selectedAudioTrack = match)
        } else if (castState.value.isCasting) {
            castManager.selectAudioTrack(language = lang, label = lang, displayName = lang)
        }
    }

    fun updatePreferredSubtitleLanguage(lang: String) {
        app.preferencesManager.setPreferredSubtitleLanguage(lang)
        if (lang.equals("None", ignoreCase = true)) {
            playerManager.disableSubtitles()
            _uiState.value = _uiState.value.copy(
                selectedSubtitleTrack = null,
                isSubtitlesEnabled = false
            )
            return
        }
        val tracks = _uiState.value.availableSubtitleTracks
        val match = tracks.firstOrNull { t ->
            t.displayName.contains(lang, ignoreCase = true) ||
                t.label.contains(lang, ignoreCase = true) ||
                matchesLanguageCode(lang, t.language)
        }
        if (match != null && app.preferencesManager.subtitlesByDefault.value) {
            hasUserSelectedSubtitle = false
            hasAttemptedInitialSubtitle = true
            playerManager.selectSubtitleTrack(match)
            _uiState.value = _uiState.value.copy(
                selectedSubtitleTrack = match,
                isSubtitlesEnabled = true
            )
        }
    }

    fun updateSubtitlesByDefault(enabled: Boolean) {
        app.preferencesManager.setSubtitlesByDefault(enabled)
        playerManager.setSubtitlesEnabled(enabled)
        _uiState.value = _uiState.value.copy(isSubtitlesEnabled = enabled)
    }

    fun updateDefaultPlaybackSpeed(speed: Float) {
        app.preferencesManager.setDefaultPlaybackSpeed(speed)
        playerManager.setSpeed(speed)
    }

    fun updateAutoPlayNextEpisode(enabled: Boolean) {
        app.preferencesManager.setAutoPlayNextEpisode(enabled)
    }

    fun updateAutoSkipIntro(enabled: Boolean) {
        app.preferencesManager.setAutoSkipIntro(enabled)
    }

    fun updateAutoSkipCredits(enabled: Boolean) {
        app.preferencesManager.setAutoSkipCredits(enabled)
    }

    fun updateShowPlayerBackdrop(enabled: Boolean) {
        app.preferencesManager.setShowPlayerBackdrop(enabled)
    }

    fun openExternalPlayer(context: Context) {
        val s = _uiState.value.currentStream
        if (s == null || s.url.isBlank()) {
            Toast.makeText(context, "No stream URL available to play externally", Toast.LENGTH_SHORT).show()
            return
        }

        playerManager.pause()

        try {
            val uri = Uri.parse(s.url)
            val mime = when {
                s.format.equals("MKV", ignoreCase = true) || s.url.contains(".mkv", ignoreCase = true) -> "video/x-matroska"
                s.format.equals("HLS", ignoreCase = true) || s.url.contains(".m3u8", ignoreCase = true) -> "application/x-mpegURL"
                s.format.equals("DASH", ignoreCase = true) || s.url.contains(".mpd", ignoreCase = true) -> "application/dash+xml"
                s.format.equals("MP4", ignoreCase = true) || s.url.contains(".mp4", ignoreCase = true) -> "video/mp4"
                s.format.equals("WEBM", ignoreCase = true) || s.url.contains(".webm", ignoreCase = true) -> "video/webm"
                else -> "video/*"
            }

            val title = if (!_uiState.value.episodeTitle.isNullOrBlank()) {
                "${_uiState.value.mediaTitle} - ${_uiState.value.episodeTitle}"
            } else {
                _uiState.value.mediaTitle
            }

            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mime)
                putExtra(Intent.EXTRA_TITLE, title)
                putExtra("title", title)
                putExtra("display_name", title)

                if (s.headers.isNotEmpty()) {
                    val headersList = mutableListOf<String>()
                    s.headers.forEach { (k, v) ->
                        headersList.add(k)
                        headersList.add(v)
                    }
                    putExtra("headers", headersList.toTypedArray())

                    s.headers["User-Agent"]?.let { putExtra("http-user-agent", it) }
                    s.headers["Referer"]?.let { putExtra("http-referer", it) }
                    s.headers["Cookie"]?.let { putExtra("http-cookie", it) }
                }

                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(intent, "Play with external player (VLC / MX / Nova / Browser)").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            try {
                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(s.url)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(browserIntent)
            } catch (_: Exception) {
                Toast.makeText(context, "No external video player or browser found", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun requestSeekPreview(targetMs: Long) {
        val s = _uiState.value
        val cur = s.currentStream
        thumbnailPreviewManager.requestPreview(
            timestampMs = targetMs,
            mediaId = s.mediaId,
            streamUrl = cur?.url,
            headers = cur?.headers ?: emptyMap(),
            posterUrl = s.episodeStillUrl ?: s.backdropUrl ?: s.posterUrl
        )
    }

    fun clearSeekPreview(immediate: Boolean = false) {
        thumbnailPreviewManager.clearPreview(immediate)
    }

    private fun isR2Source(stream: StreamSource?): Boolean {
        if (stream == null) return false
        val url = stream.url.lowercase()
        val mirror = stream.mirrorName?.lowercase() ?: ""
        return url.contains("r2.dev") ||
            url.contains("r2.cloudflarestorage.com") ||
            mirror.contains("r2") ||
            mirror.contains("fsl") ||
            mirror.contains("cloudflare")
    }

    private fun selectPreferredStreamForEpisode(
        streams: List<StreamSource>,
        preferredQuality: String?,
        preferredMirror: String?,
        preferR2: Boolean,
        preferCastCompatible: Boolean
    ): StreamSource? {
        val candidates = streams.filter { it.isOnline && it.sourceQualityTag != "Preview" }
            .ifEmpty { streams.filter { it.sourceQualityTag != "Preview" } }
            .ifEmpty { streams }
        if (candidates.isEmpty()) return null

        val normalizedQ = preferredQuality?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        val normalizedM = preferredMirror?.trim()?.lowercase()?.takeIf { it.isNotBlank() }

        fun matchesQuality(st: StreamSource): Boolean {
            if (normalizedQ == null) return false
            val sq = st.quality.trim().lowercase()
            return sq == normalizedQ || sq.contains(normalizedQ) || normalizedQ.contains(sq)
        }

        fun matchesMirror(st: StreamSource): Boolean {
            if (preferR2 && isR2Source(st)) return true
            if (normalizedM != null) {
                val sm = st.mirrorName?.trim()?.lowercase() ?: ""
                if (sm == normalizedM || (sm.isNotBlank() && (sm.contains(normalizedM) || normalizedM.contains(sm)))) {
                    return true
                }
            }
            return false
        }

        fun isCastFriendly(st: StreamSource): Boolean {
            return !preferCastCompatible || castManager.isCastPreferredFormat(st)
        }

        return candidates.firstOrNull { matchesQuality(it) && matchesMirror(it) && isCastFriendly(it) }
            ?: candidates.firstOrNull { matchesQuality(it) && matchesMirror(it) }
            ?: candidates.firstOrNull { matchesMirror(it) && isCastFriendly(it) }
            ?: candidates.firstOrNull { matchesMirror(it) }
            ?: candidates.firstOrNull { matchesQuality(it) && isCastFriendly(it) }
            ?: candidates.firstOrNull { matchesQuality(it) }
            ?: candidates.firstOrNull { isCastFriendly(it) }
            ?: candidates.firstOrNull()
    }

    override fun onCleared() {
        trackerSession.finish()
        super.onCleared()
        nextEpisodePrefetchDeferred?.cancel()
        prefetchJob?.cancel()
        thumbnailPreviewManager.cancelAll()
        thumbnailRepository.releaseSession()
        connectivityObserver.stopObserving()
        playerManager.release()
    }
}
