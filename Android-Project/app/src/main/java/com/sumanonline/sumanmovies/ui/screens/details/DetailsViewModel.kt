package com.sumanonline.sumanmovies.ui.screens.details

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.ContentCategory
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaDetails
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.Season
import com.sumanonline.sumanmovies.data.models.ServerAvailability
import com.sumanonline.sumanmovies.data.models.ServerState
import com.sumanonline.sumanmovies.data.models.StreamMirror
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.data.models.SubtitleTrack
import com.sumanonline.sumanmovies.data.models.preferredAvailableServer
import com.sumanonline.sumanmovies.data.models.resolveContentCategory
import com.sumanonline.sumanmovies.data.remote.nxsha.NxshaLinkExtractor
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class QualityModalMode {
    STREAM,
    DOWNLOAD
}

data class DetailsUiState(
    val details: MediaDetails? = null,
    val selectedSeason: Int = 1,
    val seasons: List<Season> = emptyList(),
    val episodes: List<Episode> = emptyList(),
    val selectedServer: StreamingServer = StreamingServer.MOVIEBOX,
    val serverStates: Map<StreamingServer, ServerState> = StreamingServer.entries.associateWith {
        if (it == StreamingServer.NXSHA) {
            ServerState(
                server = it,
                status = ServerAvailability.CONTENT_UNAVAILABLE,
                errorMessage = "Solve the Security Check to unlock Nxsha direct links."
            )
        } else {
            ServerState(server = it, status = ServerAvailability.CHECKING)
        }
    },
    val availableStreams: List<StreamSource> = emptyList(),
    val isFavorite: Boolean = false,
    val isLoading: Boolean = true,
    val isStreamsLoading: Boolean = false,
    val isOverviewExpanded: Boolean = false,
    val serverErrorTitle: String? = null,
    val serverErrorMessage: String? = null,
    val fallbackCandidates: List<StreamingServer> = emptyList(),
    val showQualityModal: Boolean = false,
    val qualityModalMode: QualityModalMode = QualityModalMode.STREAM,
    val qualityModalServer: StreamingServer? = null,
    val isQualityModalLoading: Boolean = false,
    val resolvingStreamUrl: String? = null,
    val expandingMirrorUrls: Set<String> = emptySet(),
    val isDirectPlaying: Boolean = false,
    val showNxshaVerification: Boolean = false,
    val nxshaTargetUrl: String? = null
)

class DetailsViewModel(
    private val repository: MediaRepository,
    private val mediaId: String,
    private val mediaTypeStr: String
) : ViewModel() {

    companion object {
        private val imdbRatingCache = java.util.concurrent.ConcurrentHashMap<String, Float>()
    }
    private val _uiState = MutableStateFlow(DetailsUiState())
    val uiState: StateFlow<DetailsUiState> = _uiState.asStateFlow()
    private var userManuallySelectedServer = false

    private val mediaType = try {
        MediaType.valueOf(mediaTypeStr.uppercase())
    } catch (_: Exception) {
        MediaType.MOVIE
    }

    private fun serverForProviderPrefix(id: String): StreamingServer? {
        val prefix = id.substringBefore(":", "").lowercase().trim()
        return when (prefix) {
            "play4u" -> StreamingServer.PLAY4U
            "moviebox" -> StreamingServer.MOVIEBOX
            "hdhub4u" -> StreamingServer.HDHUB4U
            "fourkhdhub", "4khdhub" -> StreamingServer.FOURKHDHUB
            "dramachi" -> StreamingServer.DRAMACHI
            "reanime" -> StreamingServer.REANIME
            "kmdl" -> StreamingServer.KMDL
            "animexin" -> StreamingServer.ANIMEXIN
            "histream" -> StreamingServer.HISTREAM
            "xprimehub" -> StreamingServer.XPRIMEHUB
            "japanjav" -> StreamingServer.JAPANJAV
            "kissjav" -> StreamingServer.KISSJAV
            "allmovieshub" -> StreamingServer.ALLMOVIESHUB
            "vegamoviez" -> StreamingServer.VEGAMOVIEZ
            else -> null
        }
    }

    init {
        val hasSaved = repository.hasSavedServerSelection(mediaId)
        val prefixServer = serverForProviderPrefix(mediaId)
        val initialServer = when {
            mediaId.startsWith("xprimehub:") -> {
                userManuallySelectedServer = true
                StreamingServer.XPRIMEHUB
            }
            mediaId.startsWith("japanjav:") -> {
                userManuallySelectedServer = true
                StreamingServer.JAPANJAV
            }
            mediaId.startsWith("kissjav:") -> {
                userManuallySelectedServer = true
                StreamingServer.KISSJAV
            }
            hasSaved -> {
                userManuallySelectedServer = true
                repository.getSelectedServer(mediaId)
            }
            prefixServer != null -> {
                userManuallySelectedServer = true
                prefixServer
            }
            else -> {
                val directPlayer = repository.getDirectPlayerProvider()
                if (directPlayer != null) {
                    directPlayer
                } else {
                    val initialCategory = resolveContentCategory("", mediaType, null, mediaId)
                    StreamingServer.getAvailableServers(initialCategory).firstOrNull() ?: StreamingServer.PLAY4U
                }
            }
        }
        _uiState.value = _uiState.value.copy(selectedServer = initialServer)
        loadDetails()
        observeFavorite()
    }

    private fun statusTitleFor(status: ServerAvailability?): String = when (status) {
        ServerAvailability.OFFLINE -> "Provider Offline"
        ServerAvailability.NOT_FOUND -> "Content Not Found"
        ServerAvailability.CONTENT_UNAVAILABLE -> "Content Unavailable"
        else -> "Server Unavailable"
    }

    private fun buildUnavailableMessage(
        server: StreamingServer,
        serverState: ServerState?,
        episodeLabel: String? = null
    ): String {
        val customReason = serverState?.errorMessage?.takeIf { it.isNotBlank() }
        if (customReason != null) return customReason
        val target = if (episodeLabel != null) "for $episodeLabel" else "for this title"
        return when (serverState?.status) {
            ServerAvailability.NOT_FOUND -> "This title was not found on ${server.displayName}."
            ServerAvailability.CONTENT_UNAVAILABLE -> "No playable streams are available on ${server.displayName} $target."
            ServerAvailability.OFFLINE -> "${server.displayName} cannot be reached right now."
            else -> "${server.displayName} is currently unavailable $target."
        }
    }

    private fun observeFavorite() {
        viewModelScope.launch {
            repository.isFavoriteFlow(mediaId).collectLatest { fav ->
                _uiState.value = _uiState.value.copy(isFavorite = fav)
            }
        }
    }

    fun toggleFavorite() {
        val d = _uiState.value.details ?: return
        viewModelScope.launch {
            val item = MediaItem(
                id = d.id,
                title = d.title,
                mediaType = d.mediaType,
                year = d.year,
                rating = d.rating,
                posterUrl = d.posterUrl
            )
            repository.toggleFavorite(item)
        }
    }

    fun toggleOverviewExpanded() {
        _uiState.value = _uiState.value.copy(isOverviewExpanded = !_uiState.value.isOverviewExpanded)
    }

    fun selectServer(server: StreamingServer, openModalIfSupported: Boolean = true) {
        userManuallySelectedServer = true
        val serverState = _uiState.value.serverStates[server]
        _uiState.value = _uiState.value.copy(
            selectedServer = server,
            availableStreams = if (serverState?.status == ServerAvailability.AVAILABLE) serverState.streams else emptyList()
        )
        repository.setSelectedServer(mediaId, server)

        if (serverState?.status == ServerAvailability.AVAILABLE) {
            if (openModalIfSupported && (server == StreamingServer.ALLMOVIESHUB || server == StreamingServer.FOURKHDHUB || server == StreamingServer.HDHUB4U || server == StreamingServer.MOVIEBOX || server == StreamingServer.REANIME)) {
                openQualityModal(server)
            }
        } else if (serverState == null || serverState.status == ServerAvailability.OFFLINE) {
            retryServer(server)
        }
    }

    fun playDirectOrOpenModal(
        context: Context,
        onLaunchPlayer: (MediaItem, StreamSource, StreamingServer, List<StreamSource>, List<SubtitleTrack>) -> Unit
    ) {
        val currentServer = _uiState.value.selectedServer
        val currentState = _uiState.value.serverStates[currentServer]
        if (currentState != null &&
            (currentState.status == ServerAvailability.OFFLINE ||
                currentState.status == ServerAvailability.NOT_FOUND ||
                currentState.status == ServerAvailability.CONTENT_UNAVAILABLE)
        ) {
            val availableAlternatives = _uiState.value.serverStates.filter {
                it.key != currentServer && it.value.status == ServerAvailability.AVAILABLE
            }.keys.toList()
            _uiState.value = _uiState.value.copy(
                serverErrorTitle = statusTitleFor(currentState.status),
                serverErrorMessage = buildUnavailableMessage(currentServer, currentState),
                fallbackCandidates = availableAlternatives
            )
            return
        }
        if (currentServer == StreamingServer.PLAY4U ||
            currentServer == StreamingServer.DRAMACHI ||
            currentServer == StreamingServer.XPRIMEHUB ||
            currentServer == StreamingServer.JAPANJAV ||
            currentServer == StreamingServer.KISSJAV
        ) {
            playDirect(context, currentServer, onLaunchPlayer)
        } else {
            openStreamModal(currentServer)
        }
    }

    private fun calculateAbsoluteEpisode(seasonNum: Int, epNum: Int): Int? {
        if (seasonNum <= 1) return epNum.takeIf { it > 0 }
        val seasons = _uiState.value.details?.seasons ?: _uiState.value.seasons
        if (seasons.isEmpty()) return epNum.takeIf { it > 0 }

        val currentEpisodes = _uiState.value.episodes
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

    fun playDirect(
        context: Context,
        server: StreamingServer = _uiState.value.selectedServer,
        onLaunchPlayer: (MediaItem, StreamSource, StreamingServer, List<StreamSource>, List<SubtitleTrack>) -> Unit
    ) {
        val d = _uiState.value.details ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isDirectPlaying = true)
            val currentState = _uiState.value.serverStates[server]
            val isMovie = d.mediaType == MediaType.MOVIE
            val actualSeason = if (isMovie) 0 else _uiState.value.selectedSeason
            val actualEpisode = if (isMovie) 0 else _uiState.value.episodes.firstOrNull()?.episodeNumber ?: 1
            val yr = d.year ?: d.releaseDate?.take(4)
            val absEp = calculateAbsoluteEpisode(actualSeason, actualEpisode)

            val resolvedState = if (currentState != null && currentState.status == ServerAvailability.AVAILABLE && currentState.streams.isNotEmpty()) {
                currentState
            } else {
                val probed = repository.resolveServer(server, d.title, actualSeason, actualEpisode, mediaId, yr, false, absEp)
                _uiState.update { state ->
                    val updated = state.serverStates.toMutableMap()
                    updated[server] = probed
                    state.copy(
                        serverStates = updated,
                        availableStreams = if (state.selectedServer == server && probed.status == ServerAvailability.AVAILABLE) {
                            probed.streams
                        } else {
                            state.availableStreams
                        }
                    )
                }
                probed
            }

            _uiState.value = _uiState.value.copy(isDirectPlaying = false)

            val stream = pickBestStream(resolvedState.streams)
            if (stream != null) {
                val displayTitle = if (isMovie) d.title else "${d.title} - S${actualSeason}E$actualEpisode"
                val item = MediaItem(
                    id = d.id,
                    title = displayTitle,
                    posterUrl = d.posterUrl,
                    backdropUrl = d.backdropUrl,
                    mediaType = d.mediaType,
                    year = d.year ?: d.releaseDate?.take(4),
                    tmdbId = d.tmdbId
                )

                if (stream.isLockerUrl || repository.isLockerUrl(stream.url)) {
                    _uiState.value = _uiState.value.copy(resolvingStreamUrl = stream.url)
                    val resolved = repository.resolveLockerUrl(stream.url)
                    _uiState.value = _uiState.value.copy(resolvingStreamUrl = null)
                    val finalStream = if (resolved != null && resolved.url.isNotBlank()) {
                        stream.copy(
                            url = resolved.url,
                            headers = resolved.headers,
                            format = resolved.format,
                            codec = resolved.codec,
                            isLockerUrl = false
                        )
                    } else {
                        stream
                    }
                    onLaunchPlayer(item, finalStream, server, resolvedState.streams, resolvedState.subtitles)
                } else {
                    onLaunchPlayer(item, stream, server, resolvedState.streams, resolvedState.subtitles)
                }
            } else {
                val availableAlternatives = _uiState.value.serverStates.filter {
                    it.key != server && it.value.status == ServerAvailability.AVAILABLE
                }.keys.toList()

                _uiState.value = _uiState.value.copy(
                    serverErrorTitle = statusTitleFor(resolvedState.status),
                    serverErrorMessage = buildUnavailableMessage(server, resolvedState),
                    fallbackCandidates = availableAlternatives
                )
            }
        }
    }

    fun openStreamModal(server: StreamingServer = _uiState.value.selectedServer) {
        _uiState.value = _uiState.value.copy(
            showQualityModal = true,
            qualityModalMode = QualityModalMode.STREAM,
            qualityModalServer = server
        )
        val currentStreams = _uiState.value.serverStates[server]?.streams
        if (currentStreams.isNullOrEmpty()) {
            fetchRealtimeQualities(server)
        }
    }

    fun openDownloadModal(server: StreamingServer = _uiState.value.selectedServer) {
        _uiState.value = _uiState.value.copy(
            showQualityModal = true,
            qualityModalMode = QualityModalMode.DOWNLOAD,
            qualityModalServer = server
        )
        val currentStreams = _uiState.value.serverStates[server]?.streams
        if (currentStreams.isNullOrEmpty()) {
            fetchRealtimeQualities(server)
        }
    }

    fun selectDownloadServer(server: StreamingServer) {
        qualityJob?.cancel()
        _uiState.update { it.copy(isQualityModalLoading = false) }
        _uiState.value = _uiState.value.copy(
            qualityModalServer = server
        )
        val currentStreams = _uiState.value.serverStates[server]?.streams
        if (currentStreams.isNullOrEmpty()) {
            fetchRealtimeQualities(server)
        }
    }

    fun openQualityModal(
        server: StreamingServer = _uiState.value.selectedServer,
        mode: QualityModalMode = QualityModalMode.STREAM
    ) {
        _uiState.value = _uiState.value.copy(
            showQualityModal = true,
            qualityModalMode = mode,
            qualityModalServer = server
        )
        val currentStreams = _uiState.value.serverStates[server]?.streams
        if (currentStreams.isNullOrEmpty()) {
            fetchRealtimeQualities(server)
        }
    }

    private var qualityJob: Job? = null
    private var streamPlayJob: Job? = null

    fun closeQualityModal() {
        qualityJob?.cancel()
        streamPlayJob?.cancel()
        _uiState.update {
            it.copy(
                showQualityModal = false,
                showNxshaVerification = false,
                isQualityModalLoading = false,
                resolvingStreamUrl = if (it.qualityModalMode == QualityModalMode.STREAM) null else it.resolvingStreamUrl
            )
        }
    }

    fun fetchRealtimeQualities(server: StreamingServer, forceRefresh: Boolean = false) {
        val details = _uiState.value.details ?: return
        qualityJob?.cancel()
        _uiState.update { it.copy(isQualityModalLoading = true) }
        qualityJob = viewModelScope.launch {
            try {
                loadQualities(details, server, forceRefresh)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                ensureActive()
                _uiState.update { state ->
                    val failure = ServerState(server, ServerAvailability.OFFLINE,
                        errorMessage = "Couldn’t load links from ${server.displayName}. Please retry.")
                    state.copy(
                        serverStates = state.serverStates + (server to failure),
                        isQualityModalLoading = false
                    )
                }
            }
        }
    }

    private suspend fun loadQualities(d: MediaDetails, server: StreamingServer, forceRefresh: Boolean) {
        val isMovie = d.mediaType == MediaType.MOVIE
        val actualSeason = if (isMovie) 0 else _uiState.value.selectedSeason
        val actualEpisode = if (isMovie) 0 else _uiState.value.episodes.firstOrNull()?.episodeNumber ?: 1
        val yr = d.year ?: d.releaseDate?.take(4)

        if (server == StreamingServer.NXSHA) {
            val tmdbId = d.tmdbId ?: repository.resolveTmdbId(mediaId, d.title, d.mediaType, yr)
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            if (tmdbId == null) {
                _uiState.update { state ->
                    val updated = state.serverStates.toMutableMap()
                    updated[StreamingServer.NXSHA] = ServerState(
                        server = StreamingServer.NXSHA,
                        status = ServerAvailability.NOT_FOUND,
                        errorMessage = "TMDB ID not available for Nxsha."
                    )
                    state.copy(serverStates = updated, isQualityModalLoading = false)
                }
            } else {
                val url = NxshaLinkExtractor.buildUrl(tmdbId, d.mediaType, actualSeason, actualEpisode)
                _uiState.update {
                    it.copy(
                        showNxshaVerification = true,
                        nxshaTargetUrl = url,
                        isQualityModalLoading = false
                    )
                }
            }
            return
        }

        val absEp = calculateAbsoluteEpisode(actualSeason, actualEpisode)
        val resolved = repository.resolveServer(server, d.title, actualSeason, actualEpisode, mediaId, yr, forceRefresh, absEp)
        kotlinx.coroutines.currentCoroutineContext().ensureActive()
        _uiState.update { state ->
            val updated = state.serverStates.toMutableMap()
            updated[server] = resolved
            state.copy(
                serverStates = updated,
                availableStreams = if (state.selectedServer == server && resolved.status == ServerAvailability.AVAILABLE) {
                    resolved.streams
                } else {
                    state.availableStreams
                },
                isQualityModalLoading = false
            )
        }
    }

    fun onNxshaLinksExtracted(streams: List<StreamSource>) {
        _uiState.update {
            it.copy(
                showNxshaVerification = false,
                isQualityModalLoading = true
            )
        }
        qualityJob = viewModelScope.launch {
            val verifiedStreams = try {
                repository.filterValidPixelDrainStreams(streams)
            } catch (_: Exception) {
                streams
            }
            ensureActive()
            _uiState.update { state ->
                val updated = state.serverStates.toMutableMap()
                updated[StreamingServer.NXSHA] = ServerState(
                    server = StreamingServer.NXSHA,
                    status = if (verifiedStreams.isNotEmpty()) ServerAvailability.AVAILABLE else ServerAvailability.CONTENT_UNAVAILABLE,
                    streams = verifiedStreams,
                    bestQuality = verifiedStreams.firstOrNull()?.quality,
                    errorMessage = if (verifiedStreams.isEmpty()) "No valid media links found after Security Check." else null
                )
                state.copy(
                    serverStates = updated,
                    showNxshaVerification = false,
                    isQualityModalLoading = false
                )
            }
        }
    }

    fun dismissNxshaVerification() {
        _uiState.update { state ->
            val updated = state.serverStates.toMutableMap()
            val currentNxsha = updated[StreamingServer.NXSHA]
            if (currentNxsha == null || currentNxsha.streams.isEmpty()) {
                updated[StreamingServer.NXSHA] = ServerState(
                    server = StreamingServer.NXSHA,
                    status = ServerAvailability.CONTENT_UNAVAILABLE,
                    errorMessage = "Solve the Security Check to unlock Nxsha direct links."
                )
            }
            state.copy(
                serverStates = updated,
                showNxshaVerification = false,
                isQualityModalLoading = false
            )
        }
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
                val serverState = state.serverStates[server]
                val updatedStates = if (serverState != null) {
                    val newStreams = if (resolvedMirrors.isNotEmpty()) {
                        serverState.streams.map { s ->
                            if (s.url == stream.url) s.copy(mirrors = resolvedMirrors) else s
                        }
                    } else {
                        serverState.streams.filterNot { it.url == stream.url }
                    }
                    state.serverStates.toMutableMap().apply {
                        put(server, serverState.copy(streams = newStreams))
                    }
                } else {
                    state.serverStates
                }
                state.copy(
                    serverStates = updatedStates,
                    expandingMirrorUrls = state.expandingMirrorUrls - stream.url
                )
            }
        }
    }

    fun playStreamOption(
        context: Context,
        stream: StreamSource,
        mirror: StreamMirror? = null,
        onLaunchPlayer: (MediaItem, StreamSource, StreamingServer) -> Unit
    ) {
        if (!_uiState.value.showQualityModal || _uiState.value.resolvingStreamUrl != null) return
        val d = _uiState.value.details ?: return
        val server = _uiState.value.qualityModalServer ?: _uiState.value.selectedServer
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
            streamPlayJob = viewModelScope.launch {
                _uiState.value = _uiState.value.copy(resolvingStreamUrl = targetStream.url)
                val resolved = try {
                    repository.resolveLockerUrl(targetStream.url)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                ensureActive()
                _uiState.value = _uiState.value.copy(resolvingStreamUrl = null)

                if (resolved != null && resolved.url.isNotBlank() && !repository.isLockerUrl(resolved.url)) {
                    val finalStream = targetStream.copy(
                        url = resolved.url,
                        headers = resolved.headers,
                        format = resolved.format,
                        codec = resolved.codec,
                        isLockerUrl = false
                    )
                    updateStreamInState(server, targetStream.url, finalStream)
                    _uiState.value = _uiState.value.copy(showQualityModal = false)
                    val isMovie = d.mediaType == MediaType.MOVIE
                    val displayTitle = if (isMovie) d.title else "${d.title} - S${_uiState.value.selectedSeason}E1"
                    val item = MediaItem(
                        id = d.id,
                        title = displayTitle,
                        posterUrl = d.posterUrl,
                        backdropUrl = d.backdropUrl,
                        mediaType = d.mediaType,
                        year = d.year ?: d.releaseDate?.take(4),
                        tmdbId = d.tmdbId
                    )
                    onLaunchPlayer(item, finalStream, server)
                } else {
                    Toast.makeText(context, "Could not resolve direct CDN link. Try another mirror.", Toast.LENGTH_SHORT).show()
                }
            }
        } else {
            _uiState.value = _uiState.value.copy(showQualityModal = false)
            val isMovie = d.mediaType == MediaType.MOVIE
            val displayTitle = if (isMovie) d.title else "${d.title} - S${_uiState.value.selectedSeason}E1"
            val item = MediaItem(
                id = d.id,
                title = displayTitle,
                posterUrl = d.posterUrl,
                backdropUrl = d.backdropUrl,
                mediaType = d.mediaType,
                year = d.year ?: d.releaseDate?.take(4),
                tmdbId = d.tmdbId
            )
            onLaunchPlayer(item, targetStream, server)
        }
    }

    fun downloadStreamOption(
        context: Context,
        stream: StreamSource,
        mirror: StreamMirror? = null
    ) {
        val server = _uiState.value.qualityModalServer ?: _uiState.value.selectedServer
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
            viewModelScope.launch {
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
                    updateStreamInState(server, targetStream.url, finalStream)
                    _uiState.value = _uiState.value.copy(showQualityModal = false)
                    downloadStream(context, finalStream)
                } else {
                    Toast.makeText(context, "Could not resolve direct download link. Try another mirror.", Toast.LENGTH_LONG).show()
                }
            }
        } else {
            _uiState.value = _uiState.value.copy(showQualityModal = false)
            downloadStream(context, targetStream)
        }
    }

    private fun updateStreamInState(server: StreamingServer, originalUrl: String, updatedStream: StreamSource) {
        val state = _uiState.value.serverStates[server] ?: return
        val newStreams = state.streams.map {
            if (it.url == originalUrl || it.mirrors.any { m -> m.url == originalUrl }) {
                updatedStream
            } else {
                it
            }
        }
        val updatedStates = _uiState.value.serverStates.toMutableMap()
        updatedStates[server] = state.copy(streams = newStreams)
        _uiState.value = _uiState.value.copy(
            serverStates = updatedStates,
            availableStreams = if (_uiState.value.selectedServer == server) newStreams else _uiState.value.availableStreams
        )
    }

    suspend fun resolveDownload(source: StreamSource): StreamSource? = repository.resolveDownload(source)

    fun downloadStream(context: Context, stream: StreamSource) {
        val d = _uiState.value.details ?: return
        viewModelScope.launch {
            var finalStream = stream
            if (finalStream.isLockerUrl || repository.isLockerUrl(finalStream.url)) {
                _uiState.value = _uiState.value.copy(resolvingStreamUrl = finalStream.url)
                val resolved = repository.resolveLockerUrl(finalStream.url)
                _uiState.value = _uiState.value.copy(resolvingStreamUrl = null)
                if (resolved != null && resolved.url.isNotBlank() && !repository.isLockerUrl(resolved.url)) {
                    finalStream = finalStream.copy(
                        url = resolved.url,
                        headers = resolved.headers,
                        format = resolved.format,
                        codec = resolved.codec,
                        isLockerUrl = false
                    )
                } else {
                    Toast.makeText(context, "Could not resolve direct download link. Try another mirror.", Toast.LENGTH_LONG).show()
                    return@launch
                }
            }

            val item = MediaItem(
                id = d.id,
                title = d.title,
                mediaType = d.mediaType,
                year = d.year,
                rating = d.rating,
                posterUrl = d.posterUrl
            )
            val currentEpisode = if (d.mediaType != MediaType.MOVIE) {
                _uiState.value.episodes.firstOrNull() ?: Episode(
                    id = "${d.id}-${_uiState.value.selectedSeason}-1",
                    episodeNumber = 1,
                    seasonNumber = _uiState.value.selectedSeason,
                    title = "Episode 1"
                )
            } else null

            repository.startDownload(item, finalStream, currentEpisode)
            Toast.makeText(
                context,
                "Starting download: ${item.title} (${finalStream.quality} ${finalStream.format}) via ${_uiState.value.selectedServer.displayName}...",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun retryServer(server: StreamingServer) {
        val d = _uiState.value.details ?: return
        viewModelScope.launch {
            _uiState.update { state ->
                val currentStates = state.serverStates.toMutableMap()
                currentStates[server] = ServerState(server = server, status = ServerAvailability.CHECKING)
                state.copy(
                    serverStates = currentStates,
                    serverErrorTitle = null,
                    serverErrorMessage = null,
                    fallbackCandidates = emptyList()
                )
            }

            val isMovie = d.mediaType == MediaType.MOVIE
            val actualSeason = if (isMovie) 0 else _uiState.value.selectedSeason
            val actualEpisode = if (isMovie) 0 else _uiState.value.episodes.firstOrNull()?.episodeNumber ?: 1

            val yr = d.year ?: d.releaseDate?.take(4)
            val absEp = calculateAbsoluteEpisode(actualSeason, actualEpisode)
            val resolved = repository.resolveServer(server, d.title, actualSeason, actualEpisode, mediaId, yr, true, absEp)
            _uiState.update { state ->
                val updated = state.serverStates.toMutableMap()
                updated[server] = resolved
                state.copy(
                    serverStates = updated,
                    availableStreams = if (state.selectedServer == server && resolved.status == ServerAvailability.AVAILABLE) {
                        resolved.streams
                    } else if (state.selectedServer == server) {
                        emptyList()
                    } else {
                        state.availableStreams
                    }
                )
            }
        }
    }

    fun dismissServerError() {
        _uiState.value = _uiState.value.copy(
            serverErrorTitle = null,
            serverErrorMessage = null,
            fallbackCandidates = emptyList()
        )
    }

    fun switchToFallbackServer(server: StreamingServer) {
        dismissServerError()
        selectServer(server, openModalIfSupported = false)
    }

    fun onDownloadClicked(context: Context) {
        val directDownload = repository.getDirectDownloadProvider()
        if (directDownload == null) {
            openDownloadModal(_uiState.value.selectedServer)
            return
        }
        val d = _uiState.value.details ?: run {
            openDownloadModal(directDownload)
            return
        }
        val cachedStreams = _uiState.value.serverStates[directDownload]?.streams.orEmpty()
        val bestCached = pickBestStream(cachedStreams)
        if (bestCached != null) {
            _uiState.value = _uiState.value.copy(qualityModalServer = directDownload)
            downloadStreamOption(context, bestCached, null)
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isStreamsLoading = true, qualityModalServer = directDownload)
            val isMovie = d.mediaType == MediaType.MOVIE
            val season = if (isMovie) 0 else _uiState.value.selectedSeason
            val ep = if (isMovie) 0 else (_uiState.value.seasons
                .firstOrNull { it.seasonNumber == season }?.episodes?.firstOrNull()?.episodeNumber ?: 1)
            val yr = d.year ?: d.releaseDate?.take(4)
            val resolved = repository.resolveServer(
                server = directDownload,
                title = d.title,
                season = season,
                episode = ep,
                providerId = d.id,
                releaseYear = yr,
                forceRefresh = false,
                absoluteEpisode = if (isMovie) null else calculateAbsoluteEpisode(season, ep)
            )
            _uiState.value = _uiState.value.copy(isStreamsLoading = false)
            val best = pickBestStream(resolved.streams)
            if (best != null) {
                downloadStreamOption(context, best, null)
            } else {
                openDownloadModal(directDownload)
            }
        }
    }

    fun startDownload(context: Context) {
        onDownloadClicked(context)
    }

    fun openExternalPlayer(context: Context) {
        val d = _uiState.value.details ?: return
        val currentServer = _uiState.value.selectedServer
        val state = _uiState.value.serverStates[currentServer]
        val stream = state?.streams?.firstOrNull() ?: _uiState.value.availableStreams.firstOrNull()

        if (stream != null) {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                val mime = if (stream.format.equals("MKV", ignoreCase = true) || stream.url.contains(".mkv")) {
                    "video/x-matroska"
                } else {
                    "video/mp4"
                }
                setDataAndType(Uri.parse(stream.url), mime)
                putExtra("title", d.title)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            try {
                val chooser = Intent.createChooser(intent, "Play with (VLC / Nova / Video Player)").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            } catch (_: Exception) {
                Toast.makeText(context, "No external video player found. Streaming in app player.", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "No stream available on ${currentServer.displayName} to open externally.", Toast.LENGTH_SHORT).show()
        }
    }

    fun selectSeason(seasonNumber: Int) {
        if (seasonNumber == _uiState.value.selectedSeason) return
        checkServersJob?.cancel()
        _uiState.update { it.copy(
            selectedSeason = seasonNumber,
            episodes = emptyList(),
            serverStates = DetailsUiState().serverStates,
            availableStreams = emptyList(),
            isStreamsLoading = true
        ) }
        loadEpisodes(seasonNumber)
    }

    fun retry() {
        loadDetails()
    }

    private fun loadDetails() {
        viewModelScope.launch {
            val cachedItem = repository.getCachedItem(mediaId)
            if (cachedItem != null && _uiState.value.details == null) {
                _uiState.value = _uiState.value.copy(
                    details = MediaDetails(
                        id = cachedItem.id,
                        tmdbId = cachedItem.tmdbId,
                        title = cachedItem.title,
                        mediaType = cachedItem.mediaType,
                        year = cachedItem.year,
                        rating = cachedItem.rating,
                        posterUrl = cachedItem.posterUrl,
                        backdropUrl = cachedItem.backdropUrl ?: cachedItem.posterUrl,
                        overview = cachedItem.overview ?: "",
                        genres = cachedItem.genres,
                        provider = cachedItem.provider
                    ),
                    isLoading = false
                )
            } else {
                _uiState.value = _uiState.value.copy(isLoading = true)
            }
            val d = try {
                repository.getCoreDetails(mediaId, mediaType)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

            val seasonsList = if (d != null && d.mediaType != MediaType.MOVIE) {
                d.seasons
            } else emptyList()

            val prefixServer = serverForProviderPrefix(mediaId)
            val initialServer = if (mediaId.startsWith("xprimehub:")) {
                userManuallySelectedServer = true
                StreamingServer.XPRIMEHUB
            } else if (mediaId.startsWith("japanjav:")) {
                userManuallySelectedServer = true
                StreamingServer.JAPANJAV
            } else if (mediaId.startsWith("kissjav:")) {
                userManuallySelectedServer = true
                StreamingServer.KISSJAV
            } else if (!userManuallySelectedServer && prefixServer != null) {
                userManuallySelectedServer = true
                prefixServer
            } else if (!userManuallySelectedServer && d != null) {
                val directPlayer = repository.getDirectPlayerProvider()
                if (directPlayer != null) {
                    directPlayer
                } else {
                    val category = resolveContentCategory(
                        title = d.title,
                        mediaType = d.mediaType,
                        genres = d.genres,
                        id = d.id,
                        originalLanguage = d.originalLanguage,
                        originCountry = d.originCountry
                    )
                    StreamingServer.getAvailableServers(category).firstOrNull() ?: _uiState.value.selectedServer
                }
            } else {
                _uiState.value.selectedServer
            }

            _uiState.value = _uiState.value.copy(
                details = d,
                seasons = seasonsList,
                selectedSeason = seasonsList.firstOrNull()?.seasonNumber ?: 1,
                selectedServer = initialServer,
                isLoading = false
            )

            if (d != null) {
                val tmdbIdForExtras = d.tmdbId ?: mediaId.toIntOrNull()
                if (tmdbIdForExtras != null && d.cast.isEmpty() && d.similar.isEmpty() && d.recommendations.isEmpty()) {
                    viewModelScope.launch(Dispatchers.IO) {
                        val extras = repository.getDetailsExtras(
                            tmdbId = tmdbIdForExtras,
                            type = d.mediaType,
                            needsLogo = d.logoUrl.isNullOrBlank()
                        ) ?: return@launch
                        var enrichedToCache: MediaDetails? = null
                        _uiState.update { state ->
                            val current = state.details ?: return@update state
                            if (current.id != d.id) return@update state
                            val merged = current.copy(
                                logoUrl = current.logoUrl?.takeIf { it.isNotBlank() } ?: extras.fallbackLogoUrl,
                                cast = if (current.cast.isEmpty()) extras.cast else current.cast,
                                trailers = if (current.trailers.isEmpty()) extras.trailers else current.trailers,
                                similar = if (current.similar.isEmpty()) extras.similar else current.similar,
                                recommendations = if (current.recommendations.isEmpty()) extras.recommendations else current.recommendations
                            )
                            enrichedToCache = merged
                            state.copy(details = merged)
                        }
                        enrichedToCache?.let { repository.putDetailsCache(mediaId, mediaType, it) }
                    }
                }
                val realImdbId = d.imdbId?.trim()?.takeIf { it.startsWith("tt") }
                if (realImdbId != null && d.imdbRating == null) {
                    fetchImdbRatingAsync(d.id, realImdbId, d.mediaType)
                }
                if (seasonsList.isNotEmpty()) {
                    loadEpisodes(seasonsList.first().seasonNumber)
                } else {
                    checkServersAvailability(d.title, 1, 1)
                }
            }
        }
    }

    private fun fetchImdbRatingAsync(detailsId: String, imdbId: String, type: MediaType) {
        val cached = imdbRatingCache[imdbId]
        if (cached != null) {
            val current = _uiState.value.details
            if (current != null && current.id == detailsId) {
                _uiState.value = _uiState.value.copy(
                    details = current.copy(imdbRating = cached)
                )
            }
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val rating = fetchImdbRatingFromGraphQl(imdbId)
                ?: fetchImdbRatingFromCinemeta(imdbId, type)
                ?: return@launch
            imdbRatingCache[imdbId] = rating
            val current = _uiState.value.details ?: return@launch
            if (current.id == detailsId) {
                _uiState.value = _uiState.value.copy(
                    details = current.copy(imdbRating = rating)
                )
            }
        }
    }

    private fun fetchImdbRatingFromGraphQl(imdbId: String): Float? {
        return try {
            val queryJson = org.json.JSONObject()
                .put("query", "{ title(id: \"$imdbId\") { ratingsSummary { aggregateRating } } }")
                .toString()
            val conn = (java.net.URL("https://caching.graphql.imdb.com/").openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "POST"
                doOutput = true
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Origin", "https://www.imdb.com")
                setRequestProperty("Referer", "https://www.imdb.com/")
                setRequestProperty("x-imdb-client-name", "imdb-web-next")
                setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36")
            }
            try {
                conn.outputStream.use { it.write(queryJson.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode !in 200..299) return null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = org.json.JSONObject(body)
                val summary = root.optJSONObject("data")?.optJSONObject("title")?.optJSONObject("ratingsSummary")
                    ?: return null
                if (summary.isNull("aggregateRating")) return null
                val value = summary.optDouble("aggregateRating", Double.NaN)
                if (value.isNaN()) return null
                val parsed = value.toFloat()
                if (parsed > 0f && parsed <= 10f) parsed else null
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchImdbRatingFromCinemeta(imdbId: String, type: MediaType): Float? {
        val kind = if (type == MediaType.MOVIE) "movie" else "series"
        val endpoint = "https://v3-cinemeta.strem.io/meta/$kind/$imdbId.json"
        return try {
            val conn = (java.net.URL(endpoint).openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = 6000
                readTimeout = 6000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            try {
                if (conn.responseCode !in 200..299) return null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val root = org.json.JSONObject(body)
                val raw = root.optJSONObject("meta")?.optString("imdbRating", "")?.trim().orEmpty()
                val parsed = raw.toFloatOrNull() ?: return null
                if (parsed > 0f && parsed <= 10f) parsed else null
            } finally {
                conn.disconnect()
            }
        } catch (_: Exception) {
            null
        }
    }

    private var episodesJob: Job? = null

    private fun loadEpisodes(seasonNumber: Int) {
        episodesJob?.cancel()
        val tmdbId = _uiState.value.details?.tmdbId ?: mediaId.toIntOrNull()
        episodesJob = viewModelScope.launch {
            val eps = if (tmdbId != null) {
                repository.getSeasonEpisodes(tmdbId, seasonNumber)
            } else {
                val matchedSeason = _uiState.value.details?.seasons?.firstOrNull { it.seasonNumber == seasonNumber }
                if (matchedSeason != null && matchedSeason.episodes.isNotEmpty()) {
                    matchedSeason.episodes
                } else if (matchedSeason != null && matchedSeason.episodeCount > 0) {
                    (1..matchedSeason.episodeCount).map { epIdx ->
                        Episode(
                            id = "${mediaId}:s${seasonNumber}e${epIdx}",
                            episodeNumber = epIdx,
                            seasonNumber = seasonNumber,
                            title = "Episode $epIdx"
                        )
                    }
                } else {
                    repository.getSeasonEpisodesForMedia(mediaId, seasonNumber)
                }
            }

            if (_uiState.value.selectedSeason != seasonNumber) return@launch
            _uiState.value = _uiState.value.copy(episodes = eps)
            val d = _uiState.value.details
            if (d != null) {
                val firstEp = eps.firstOrNull()?.episodeNumber ?: 1
                checkServersAvailability(d.title, seasonNumber, firstEp)
            }
        }
    }

    private var checkServersJob: Job? = null
    private val autoRetriedServers = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    fun checkServersAvailability(title: String, season: Int = 1, episode: Int = 1) {
        checkServersJob?.cancel()
        checkServersJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isStreamsLoading = true)
            val isMovie = _uiState.value.details?.mediaType == MediaType.MOVIE
            val actualSeason = if (isMovie) 0 else season
            val actualEpisode = if (isMovie) 0 else episode
            val yr = _uiState.value.details?.year ?: _uiState.value.details?.releaseDate?.take(4)

            val currentServer = _uiState.value.selectedServer
            val details = _uiState.value.details
            val contentCategory = resolveContentCategory(
                title = title,
                mediaType = details?.mediaType ?: mediaType,
                genres = details?.genres,
                id = mediaId,
                originalLanguage = details?.originalLanguage,
                originCountry = details?.originCountry ?: emptyList()
            )
            val baseServers = if (mediaId.startsWith("xprimehub:")) {
                listOf(StreamingServer.XPRIMEHUB)
            } else if (mediaId.startsWith("japanjav:")) {
                listOf(StreamingServer.JAPANJAV)
            } else if (mediaId.startsWith("kissjav:")) {
                listOf(StreamingServer.KISSJAV)
            } else {
                StreamingServer.getAvailableServers(contentCategory)
            }
            val allServers = if (currentServer in baseServers) baseServers else listOf(currentServer) + baseServers

            val initialStates = _uiState.value.serverStates.toMutableMap()
            allServers.forEach { srv ->
                val cached = repository.getCachedServerState(srv, title, actualSeason, actualEpisode, mediaId, yr)
                if (cached != null) {
                    initialStates[srv] = cached
                } else {
                    initialStates[srv] = ServerState(server = srv, status = ServerAvailability.CHECKING)
                }
            }

            val initialActiveServer = if (!userManuallySelectedServer) {
                allServers.preferredAvailableServer(initialStates) ?: currentServer
            } else {
                currentServer
            }
            val cachedSelectedStreams = initialStates[initialActiveServer]?.takeIf { it.status == ServerAvailability.AVAILABLE }?.streams
            _uiState.value = _uiState.value.copy(
                selectedServer = initialActiveServer,
                serverStates = initialStates,
                availableStreams = cachedSelectedStreams.orEmpty(),
                isStreamsLoading = allServers.any { initialStates[it]?.status == ServerAvailability.CHECKING }
            )

            val serversToCheck = listOf(initialActiveServer) + allServers.filter { it != initialActiveServer }

            serversToCheck.forEach { srv ->
                val cached = initialStates[srv]
                if (cached != null && cached.status == ServerAvailability.AVAILABLE) {
                    return@forEach
                }
                launch(Dispatchers.IO) {
                    val absEp = calculateAbsoluteEpisode(actualSeason, actualEpisode)
                    var resolved = repository.resolveServer(srv, title, actualSeason, actualEpisode, mediaId, yr, false, absEp)

                    val retryKey = "${mediaId}|S${actualSeason}E${actualEpisode}|${srv.id}"
                    val isCurrentlySelected = _uiState.value.selectedServer == srv
                    val shouldAutoRetry = when (resolved.status) {
                        ServerAvailability.OFFLINE,
                        ServerAvailability.CONTENT_UNAVAILABLE -> true
                        ServerAvailability.NOT_FOUND -> isCurrentlySelected
                        else -> false
                    } && autoRetriedServers.add(retryKey)

                    if (shouldAutoRetry) {
                        _uiState.update { state ->
                            if (!isMovie && state.selectedSeason != season) return@update state
                            val updated = state.serverStates.toMutableMap()
                            updated[srv] = ServerState(server = srv, status = ServerAvailability.CHECKING)
                            state.copy(
                                serverStates = updated,
                                isStreamsLoading = true
                            )
                        }
                        kotlinx.coroutines.delay(1500L)
                        val retried = kotlinx.coroutines.withTimeoutOrNull(15_000L) {
                            repository.resolveServer(srv, title, actualSeason, actualEpisode, mediaId, yr, true, absEp)
                        }
                        if (retried != null) {
                            resolved = retried
                        }
                    }
                    _uiState.update { state ->
                        if (!isMovie && state.selectedSeason != season) return@update state
                        val updated = state.serverStates.toMutableMap()
                        updated[srv] = resolved

                        var activeServer = state.selectedServer
                        var newAvailable = if (activeServer == srv && resolved.status == ServerAvailability.AVAILABLE) {
                            resolved.streams
                        } else {
                            state.availableStreams
                        }

                        if (!userManuallySelectedServer) {
                            val bestAvailable = allServers.preferredAvailableServer(updated)
                            if (bestAvailable != null) {
                                activeServer = bestAvailable
                                newAvailable = updated[bestAvailable]?.streams ?: emptyList()
                            }
                        }

                        val stillChecking = allServers.any { updated[it]?.status == ServerAvailability.CHECKING }
                        state.copy(
                            selectedServer = activeServer,
                            serverStates = updated,
                            availableStreams = newAvailable,
                            isStreamsLoading = stillChecking
                        )
                    }
                }
            }
        }
    }

    private fun pickBestStream(streams: List<StreamSource>): StreamSource? {
        val supports4k = com.sumanonline.sumanmovies.util.DeviceCapabilities.supports4KHevc()
        val fullStreams = streams.filter { it.sourceQualityTag != "Preview" }
        val baseCandidates = fullStreams.ifEmpty { streams }
        val prioritizeR2 = baseCandidates.any {
            it.provider.equals("xprimehub", ignoreCase = true) ||
                it.provider.equals("histream", ignoreCase = true) ||
                it.provider.equals("vegamoviez", ignoreCase = true)
        }
        val candidates = if (prioritizeR2) {
            baseCandidates.filter {
                it.url.contains(".r2.dev", ignoreCase = true) ||
                    it.url.contains(".r2.cloudflarestorage.com", ignoreCase = true) ||
                    (it.mirrorName?.contains("r2", ignoreCase = true) == true) ||
                    it.label.contains("r2", ignoreCase = true)
            }.ifEmpty { baseCandidates }
        } else {
            baseCandidates
        }
        return if (!supports4k) {
            candidates.firstOrNull { it.quality.contains("1080") || it.category == "1080p" }
                ?: candidates.firstOrNull { !it.quality.contains("2160") && !it.quality.contains("4k", ignoreCase = true) }
                ?: candidates.firstOrNull()
        } else {
            candidates.firstOrNull()
        }
    }

    fun onPlayClicked(
        onLaunchPlayer: (MediaItem, StreamSource, StreamingServer) -> Unit
    ) {
        val d = _uiState.value.details ?: return
        val preferredDirect = repository.getDirectPlayerProvider()
        val currentServer = _uiState.value.selectedServer
        val currentStreams = _uiState.value.serverStates[currentServer]?.streams ?: _uiState.value.availableStreams
        val directStreams = preferredDirect?.let { _uiState.value.serverStates[it]?.streams }.orEmpty()
        val (activeServer, allAvailable) = if (currentStreams.isNotEmpty()) {
            currentServer to currentStreams
        } else if (directStreams.isNotEmpty() && preferredDirect != null) {
            preferredDirect to directStreams
        } else {
            currentServer to currentStreams
        }
        val state = _uiState.value.serverStates[activeServer]
        val stream = pickBestStream(allAvailable)

        if (stream != null) {
            val item = MediaItem(
                id = d.id,
                title = d.title,
                posterUrl = d.posterUrl,
                backdropUrl = d.backdropUrl,
                mediaType = d.mediaType,
                year = d.year ?: d.releaseDate?.take(4),
                tmdbId = d.tmdbId
            )
            val isLocker = stream.isLockerUrl || repository.isLockerUrl(stream.url)
            if (isLocker) {
                viewModelScope.launch {
                    val resolved = repository.resolveLockerUrl(stream.url)
                    val finalStream = if (resolved != null && resolved.url.isNotBlank()) {
                        stream.copy(
                            url = resolved.url,
                            headers = resolved.headers,
                            format = resolved.format,
                            codec = resolved.codec,
                            isLockerUrl = false
                        )
                    } else {
                        stream
                    }
                    onLaunchPlayer(item, finalStream, activeServer)
                }
            } else {
                onLaunchPlayer(item, stream, activeServer)
            }
        } else {
            val availableAlternatives = _uiState.value.serverStates.filter {
                it.key != currentServer && it.value.status == ServerAvailability.AVAILABLE
            }.keys.toList()

            _uiState.value = _uiState.value.copy(
                serverErrorTitle = statusTitleFor(state?.status),
                serverErrorMessage = buildUnavailableMessage(currentServer, state),
                fallbackCandidates = availableAlternatives
            )
        }
    }

    fun onEpisodeClicked(
        episode: Episode,
        onLaunchPlayer: (MediaItem, StreamSource, StreamingServer, List<StreamSource>, List<SubtitleTrack>) -> Unit
    ) {
        val d = _uiState.value.details ?: return
        val currentServer = _uiState.value.selectedServer
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isStreamsLoading = true)
            val yr = d.year ?: d.releaseDate?.take(4)
            val absEp = calculateAbsoluteEpisode(episode.seasonNumber, episode.episodeNumber)
            val resolvedState = repository.resolveServer(
                currentServer,
                d.title,
                episode.seasonNumber,
                episode.episodeNumber,
                d.id,
                yr,
                false,
                absEp
            )
            _uiState.value = _uiState.value.copy(isStreamsLoading = false)
            val stream = pickBestStream(resolvedState.streams)

            if (stream != null) {
                val item = MediaItem(
                    id = d.id,
                    title = "${d.title} - S${episode.seasonNumber}E${episode.episodeNumber}",
                    posterUrl = episode.stillUrl ?: d.posterUrl,
                    backdropUrl = d.backdropUrl,
                    mediaType = d.mediaType,
                    year = d.year ?: d.releaseDate?.take(4),
                    tmdbId = d.tmdbId
                )
                val isLocker = stream.isLockerUrl || repository.isLockerUrl(stream.url)
                if (isLocker) {
                    _uiState.value = _uiState.value.copy(resolvingStreamUrl = stream.url)
                    val resolved = repository.resolveLockerUrl(stream.url)
                    _uiState.value = _uiState.value.copy(resolvingStreamUrl = null)
                    val finalStream = if (resolved != null && resolved.url.isNotBlank()) {
                        stream.copy(
                            url = resolved.url,
                            headers = resolved.headers,
                            format = resolved.format,
                            codec = resolved.codec,
                            isLockerUrl = false
                        )
                    } else {
                        stream
                    }
                    onLaunchPlayer(item, finalStream, currentServer, resolvedState.streams, resolvedState.subtitles)
                } else {
                    onLaunchPlayer(item, stream, currentServer, resolvedState.streams, resolvedState.subtitles)
                }
            } else {
                val availableAlternatives = _uiState.value.serverStates.filter {
                    it.key != currentServer && it.value.status == ServerAvailability.AVAILABLE
                }.keys.toList()

                _uiState.value = _uiState.value.copy(
                    serverErrorTitle = statusTitleFor(resolvedState.status),
                    serverErrorMessage = buildUnavailableMessage(
                        currentServer,
                        resolvedState,
                        "S${episode.seasonNumber}E${episode.episodeNumber}"
                    ),
                    fallbackCandidates = availableAlternatives
                )
            }
        }
    }
}
