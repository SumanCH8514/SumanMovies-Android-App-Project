package com.sumanonline.sumanmovies.tv.ui.screens.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.tv.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.tv.data.models.Episode
import com.sumanonline.sumanmovies.tv.data.models.MediaDetails
import com.sumanonline.sumanmovies.tv.data.models.MediaItem
import com.sumanonline.sumanmovies.tv.data.models.MediaType
import com.sumanonline.sumanmovies.tv.data.models.StreamSource
import com.sumanonline.sumanmovies.tv.data.models.StreamingServer
import com.sumanonline.sumanmovies.tv.data.repository.MediaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class TvDetailsUiState(
    val isLoading: Boolean = true,
    val details: MediaDetails? = null,
    val selectedSeasonNumber: Int = 1,
    val episodes: List<Episode> = emptyList(),
    val isEpisodesLoading: Boolean = false,
    val resumeHistory: WatchHistoryEntity? = null,
    val isFavorite: Boolean = false,
    val selectedServer: StreamingServer = StreamingServer.MOVIEBOX,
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

    private val _uiState = MutableStateFlow(
        TvDetailsUiState(selectedServer = repository.getSelectedServer(mediaId))
    )
    val uiState: StateFlow<TvDetailsUiState> = _uiState.asStateFlow()

    init {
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
        if (_uiState.value.resolvedStreams.isEmpty()) {
            probeServer(_uiState.value.selectedServer)
        }
    }

    fun closeServerModal() {
        _uiState.value = _uiState.value.copy(isServerModalOpen = false)
    }

    fun selectServer(server: StreamingServer) {
        repository.setSelectedServer(mediaId, server)
        _uiState.value = _uiState.value.copy(selectedServer = server)
        probeServer(server)
    }

    private fun probeServer(server: StreamingServer) {
        val item = toMediaItem() ?: return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isResolvingStreams = true)
            val season = if (item.mediaType != MediaType.MOVIE) _uiState.value.selectedSeasonNumber else 0
            val ep = if (item.mediaType != MediaType.MOVIE) {
                _uiState.value.episodes.firstOrNull()?.episodeNumber ?: 1
            } else {
                0
            }
            val result = runCatching {
                repository.resolveServer(
                    server = server,
                    title = item.title,
                    season = season,
                    episode = ep,
                    providerId = item.id,
                    releaseYear = item.year?.takeIf { it.isNotBlank() }
                )
            }.getOrNull()
            _uiState.value = _uiState.value.copy(
                isResolvingStreams = false,
                resolvedStreams = result?.streams.orEmpty()
            )
        }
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
