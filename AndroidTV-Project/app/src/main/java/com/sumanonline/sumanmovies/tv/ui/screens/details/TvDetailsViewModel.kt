package com.sumanonline.sumanmovies.tv.ui.screens.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.tv.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.tv.data.models.Episode
import com.sumanonline.sumanmovies.tv.data.models.MediaDetails
import com.sumanonline.sumanmovies.tv.data.models.MediaItem
import com.sumanonline.sumanmovies.tv.data.models.MediaType
import com.sumanonline.sumanmovies.tv.data.models.ServerAvailability
import com.sumanonline.sumanmovies.tv.data.models.ServerState
import com.sumanonline.sumanmovies.tv.data.models.StreamSource
import com.sumanonline.sumanmovies.tv.data.models.StreamingServer
import com.sumanonline.sumanmovies.tv.data.models.preferredAvailableServer
import com.sumanonline.sumanmovies.tv.data.models.resolveContentCategory
import com.sumanonline.sumanmovies.tv.data.repository.MediaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TvDetailsUiState(
    val isLoading: Boolean = true,
    val details: MediaDetails? = null,
    val selectedSeasonNumber: Int = 1,
    val episodes: List<Episode> = emptyList(),
    val isEpisodesLoading: Boolean = false,
    val resumeHistory: WatchHistoryEntity? = null,
    val isFavorite: Boolean = false,
    val selectedServer: StreamingServer = StreamingServer.PLAY4U,
    val availableServers: List<StreamingServer> = emptyList(),
    val serverStates: Map<StreamingServer, ServerState> = emptyMap(),
    val isCheckingServers: Boolean = false,
    val resolvedStreams: List<StreamSource> = emptyList(),
    val isResolvingStreams: Boolean = false,
    val isServerModalOpen: Boolean = false,
    val errorMessage: String? = null
)

class TvDetailsViewModel(
    private val repository: MediaRepository,
    private val mediaId: String,
    private val mediaType: MediaType
) : ViewModel() {

    private var userManuallySelectedServer = false
    private var checkServersJob: Job? = null

    private val _uiState = MutableStateFlow(
        TvDetailsUiState()
    )
    val uiState: StateFlow<TvDetailsUiState> = _uiState.asStateFlow()

    init {
        val hasSaved = repository.hasSavedServerSelection(mediaId)
        val initialServer = if (hasSaved) {
            userManuallySelectedServer = true
            repository.getSelectedServer(mediaId)
        } else {
            val initialCategory = resolveContentCategory("", mediaType, null, mediaId)
            StreamingServer.getAvailableServers(initialCategory).firstOrNull() ?: StreamingServer.PLAY4U
        }
        _uiState.value = _uiState.value.copy(selectedServer = initialServer)
        observeFavorite()
        loadDetails()
    }

    private fun observeFavorite() {
        viewModelScope.launch {
            repository.getFavoritesFlow().collectLatest { favs ->
                _uiState.value = _uiState.value.copy(
                    isFavorite = favs.any { it.id == mediaId }
                )
            }
        }
    }

    fun loadDetails() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            runCatching {
                val details = repository.getDetails(mediaId, mediaType)
                val latestProgress = repository.getLatestProgressForMedia(mediaId)
                details to latestProgress
            }.onSuccess { (details, progress) ->
                if (details == null) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        errorMessage = "Unable to load title details."
                    )
                    return@onSuccess
                }
                val initialSeason = progress?.seasonNumber
                    ?: details.seasons.firstOrNull { it.seasonNumber > 0 }?.seasonNumber
                    ?: details.seasons.firstOrNull()?.seasonNumber
                    ?: 1
                val initialEpisodes = details.seasons
                    .firstOrNull { it.seasonNumber == initialSeason }
                    ?.episodes
                    .orEmpty()

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    details = details,
                    selectedSeasonNumber = initialSeason,
                    episodes = initialEpisodes,
                    resumeHistory = progress
                )

                if (details.mediaType != MediaType.MOVIE && initialEpisodes.isEmpty()) {
                    selectSeason(initialSeason)
                } else {
                    val epNum = progress?.episodeNumber?.takeIf { it > 0 }
                        ?: initialEpisodes.firstOrNull()?.episodeNumber
                        ?: 1
                    checkServersAvailability(details.title, initialSeason, epNum)
                }
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Failed to load details"
                )
            }
        }
    }

    fun selectSeason(seasonNumber: Int) {
        val details = _uiState.value.details ?: return
        _uiState.value = _uiState.value.copy(
            selectedSeasonNumber = seasonNumber,
            isEpisodesLoading = true
        )
        val cachedEps = details.seasons.firstOrNull { it.seasonNumber == seasonNumber }?.episodes.orEmpty()
        if (cachedEps.isNotEmpty()) {
            _uiState.value = _uiState.value.copy(episodes = cachedEps, isEpisodesLoading = false)
            val epNum = cachedEps.firstOrNull()?.episodeNumber ?: 1
            checkServersAvailability(details.title, seasonNumber, epNum)
            return
        }
        viewModelScope.launch {
            val loaded = runCatching {
                val tmdbId = details.tmdbId
                if (tmdbId != null && tmdbId > 0) {
                    repository.getSeasonEpisodes(tmdbId, seasonNumber)
                } else {
                    repository.getSeasonEpisodesForMedia(details.id, seasonNumber)
                }
            }.getOrDefault(emptyList())
            _uiState.value = _uiState.value.copy(
                episodes = loaded,
                isEpisodesLoading = false
            )
            val epNum = loaded.firstOrNull()?.episodeNumber ?: 1
            checkServersAvailability(details.title, seasonNumber, epNum)
        }
    }

    fun toggleFavorite() {
        val item = toMediaItem() ?: return
        viewModelScope.launch {
            repository.toggleFavorite(item)
        }
    }

    fun openServerModal() {
        _uiState.value = _uiState.value.copy(isServerModalOpen = true)
        val state = _uiState.value
        val details = state.details
        if (details != null && state.serverStates.isEmpty()) {
            val epNum = state.episodes.firstOrNull()?.episodeNumber ?: 1
            checkServersAvailability(details.title, state.selectedSeasonNumber, epNum)
        }
    }

    fun closeServerModal() {
        _uiState.value = _uiState.value.copy(isServerModalOpen = false)
    }

    fun selectServer(server: StreamingServer) {
        userManuallySelectedServer = true
        repository.setSelectedServer(mediaId, server)
        val serverState = _uiState.value.serverStates[server]
        _uiState.value = _uiState.value.copy(
            selectedServer = server,
            resolvedStreams = if (serverState?.status == ServerAvailability.AVAILABLE) serverState.streams else emptyList()
        )
        if (serverState == null || serverState.status == ServerAvailability.OFFLINE) {
            retryServer(server)
        }
    }

    fun retryServer(server: StreamingServer) {
        val details = _uiState.value.details ?: return
        val isMovie = details.mediaType == MediaType.MOVIE
        val season = if (isMovie) 0 else _uiState.value.selectedSeasonNumber
        val ep = if (isMovie) 0 else (_uiState.value.episodes.firstOrNull()?.episodeNumber ?: 1)
        val yr = details.year?.takeIf { it.isNotBlank() } ?: details.releaseDate?.take(4)

        viewModelScope.launch {
            _uiState.update { state ->
                val updated = state.serverStates.toMutableMap()
                updated[server] = ServerState(server = server, status = ServerAvailability.CHECKING)
                state.copy(
                    serverStates = updated,
                    isResolvingStreams = state.selectedServer == server
                )
            }
            val absEp = calculateAbsoluteEpisode(season, ep)
            val resolved = runCatching {
                repository.resolveServer(
                    server = server,
                    title = details.title,
                    season = season,
                    episode = ep,
                    providerId = details.id,
                    releaseYear = yr,
                    forceRefresh = true,
                    absoluteEpisode = absEp
                )
            }.getOrElse { err ->
                ServerState(
                    server = server,
                    status = ServerAvailability.OFFLINE,
                    errorMessage = err.message ?: "${server.displayName} cannot be reached"
                )
            }
            _uiState.update { state ->
                val updated = state.serverStates.toMutableMap()
                updated[server] = resolved
                val streams = if (state.selectedServer == server && resolved.status == ServerAvailability.AVAILABLE) {
                    resolved.streams
                } else {
                    state.resolvedStreams
                }
                state.copy(
                    serverStates = updated,
                    resolvedStreams = streams,
                    isResolvingStreams = if (state.selectedServer == server) false else state.isResolvingStreams
                )
            }
        }
    }

    fun checkServersAvailability(title: String, season: Int = 1, episode: Int = 1) {
        checkServersJob?.cancel()
        checkServersJob = viewModelScope.launch {
            val details = _uiState.value.details
            val isMovie = (details?.mediaType ?: mediaType) == MediaType.MOVIE
            val actualSeason = if (isMovie) 0 else season
            val actualEpisode = if (isMovie) 0 else episode
            val yr = details?.year?.takeIf { it.isNotBlank() } ?: details?.releaseDate?.take(4)

            val contentCategory = resolveContentCategory(
                title = title,
                mediaType = details?.mediaType ?: mediaType,
                genres = details?.genres,
                id = mediaId,
                originalLanguage = details?.originalLanguage,
                originCountry = details?.originCountry ?: emptyList()
            )
            val allServers = StreamingServer.getAvailableServers(contentCategory)

            val initialStates = _uiState.value.serverStates.toMutableMap()
            allServers.forEach { srv ->
                val cached = repository.getCachedServerState(srv, title, actualSeason, actualEpisode, mediaId, yr)
                if (cached != null) {
                    initialStates[srv] = cached
                } else if (initialStates[srv]?.status != ServerAvailability.AVAILABLE) {
                    initialStates[srv] = ServerState(server = srv, status = ServerAvailability.CHECKING)
                }
            }

            val currentServer = _uiState.value.selectedServer
            val initialActiveServer = if (!userManuallySelectedServer) {
                allServers.preferredAvailableServer(initialStates) ?: currentServer
            } else {
                currentServer
            }
            val cachedSelectedStreams = initialStates[initialActiveServer]
                ?.takeIf { it.status == ServerAvailability.AVAILABLE }
                ?.streams
                .orEmpty()

            _uiState.value = _uiState.value.copy(
                selectedServer = initialActiveServer,
                availableServers = allServers,
                serverStates = initialStates,
                resolvedStreams = cachedSelectedStreams,
                isCheckingServers = initialStates.values.any { it.status == ServerAvailability.CHECKING },
                isResolvingStreams = initialStates[initialActiveServer]?.status == ServerAvailability.CHECKING
            )

            val serversToCheck = listOf(initialActiveServer) + allServers.filter { it != initialActiveServer }
            val absEp = calculateAbsoluteEpisode(actualSeason, actualEpisode)

            serversToCheck.distinct().forEach { srv ->
                val cached = initialStates[srv]
                if (cached != null && cached.status == ServerAvailability.AVAILABLE) {
                    return@forEach
                }
                launch(Dispatchers.IO) {
                    val resolved = runCatching {
                        repository.resolveServer(
                            server = srv,
                            title = title,
                            season = actualSeason,
                            episode = actualEpisode,
                            providerId = mediaId,
                            releaseYear = yr,
                            forceRefresh = false,
                            absoluteEpisode = absEp
                        )
                    }.getOrElse { err ->
                        ServerState(
                            server = srv,
                            status = ServerAvailability.OFFLINE,
                            errorMessage = err.message ?: "${srv.displayName} cannot be reached"
                        )
                    }

                    _uiState.update { state ->
                        val updated = state.serverStates.toMutableMap()
                        updated[srv] = resolved

                        var activeServer = state.selectedServer
                        var newResolved = if (activeServer == srv) {
                            if (resolved.status == ServerAvailability.AVAILABLE) resolved.streams else emptyList()
                        } else {
                            state.resolvedStreams
                        }

                        if (!userManuallySelectedServer) {
                            val bestAvailable = allServers.preferredAvailableServer(updated)
                            if (bestAvailable != null) {
                                activeServer = bestAvailable
                                newResolved = updated[bestAvailable]?.streams.orEmpty()
                            }
                        }

                        val stillChecking = updated.values.any { it.status == ServerAvailability.CHECKING }
                        val activeChecking = updated[activeServer]?.status == ServerAvailability.CHECKING
                        state.copy(
                            selectedServer = activeServer,
                            serverStates = updated,
                            resolvedStreams = newResolved,
                            isCheckingServers = stillChecking,
                            isResolvingStreams = activeChecking
                        )
                    }
                }
            }
        }
    }

    private fun calculateAbsoluteEpisode(seasonNum: Int, epNum: Int): Int? {
        if (seasonNum <= 1) return epNum.takeIf { it > 0 }
        val seasons = _uiState.value.details?.seasons.orEmpty()
        if (seasons.isEmpty()) return epNum.takeIf { it > 0 }
        val currentEpisodes = _uiState.value.episodes
        val firstEpInSeason = currentEpisodes.firstOrNull { it.seasonNumber == seasonNum }?.episodeNumber
            ?: currentEpisodes.firstOrNull()?.episodeNumber
        val currentSeasonCount = seasons.firstOrNull { it.seasonNumber == seasonNum }?.episodeCount ?: 0
        val prevCount = seasons.filter { it.seasonNumber in 1 until seasonNum }.sumOf { it.episodeCount }
        val isAlreadyAbsolute = (firstEpInSeason != null && firstEpInSeason > 1) ||
            (prevCount > 0 && epNum > prevCount) ||
            (currentSeasonCount in 1..50 && epNum > currentSeasonCount) ||
            (seasonNum > 1 && epNum > 50)
        return if (isAlreadyAbsolute) epNum else if (prevCount > 0) prevCount + epNum else epNum
    }

    fun toMediaItem(): MediaItem? {
        val d = _uiState.value.details ?: return null
        return MediaItem(
            id = d.id,
            tmdbId = d.tmdbId,
            title = d.title,
            mediaType = d.mediaType,
            posterUrl = d.posterUrl,
            backdropUrl = d.backdropUrl,
            rating = d.rating,
            overview = d.overview.orEmpty(),
            year = d.year,
            genres = d.genres,
            provider = d.provider
        )
    }
}
