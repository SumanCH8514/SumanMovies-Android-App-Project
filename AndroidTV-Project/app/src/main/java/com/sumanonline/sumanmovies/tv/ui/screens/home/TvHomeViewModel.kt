package com.sumanonline.sumanmovies.tv.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.tv.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.tv.data.models.MediaItem
import com.sumanonline.sumanmovies.tv.data.models.MediaType
import com.sumanonline.sumanmovies.tv.data.models.TvChannel
import com.sumanonline.sumanmovies.tv.data.repository.MediaRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

data class TvProviderShortcut(
    val id: String,
    val name: String,
    val badge: String,
    val subtitle: String
)

data class TvHomeUiState(
    val isLoading: Boolean = true,
    val heroItems: List<MediaItem> = emptyList(),
    val continueWatching: List<WatchHistoryEntity> = emptyList(),
    val trendingNow: List<MediaItem> = emptyList(),
    val popularMovies: List<MediaItem> = emptyList(),
    val topSeries: List<MediaItem> = emptyList(),
    val animePicks: List<MediaItem> = emptyList(),
    val liveChannels: List<TvChannel> = emptyList(),
    val favoriteIds: Set<String> = emptySet(),
    val errorMessage: String? = null
) {
    val providerShortcuts: List<TvProviderShortcut>
        get() = listOf(
            TvProviderShortcut("moviebox", "MovieBox", "Default", "Global HD Movies & Series"),
            TvProviderShortcut("hdhub4u", "HDHub4u", "1080p / 4K", "Bollywood, Hollywood & Dual Audio"),
            TvProviderShortcut("fourkhdhub", "4KHDHub", "4K HDR", "2160p Remux & Multi-Audio"),
            TvProviderShortcut("moviesleech", "MoviesLeech", "Fast CDN", "Indian & South Cinema"),
            TvProviderShortcut("dramachi", "Dramachi", "K-Drama", "K-Dramas, C-Dramas & Asian Series"),
            TvProviderShortcut("reanime", "ReAnime", "Anime HD", "Sub & Dub Anime with Skip Intro"),
            TvProviderShortcut("animexin", "AnimeXin", "Donghua", "3D Donghua & Anime Series"),
            TvProviderShortcut("moviesmod", "MoviesMod", "Dual Audio", "Multi-Language Web Series & Films"),
            TvProviderShortcut("play4u", "Play4U", "1080p HLS", "Fast HLS Streaming Mirrors"),
            TvProviderShortcut("kmdl", "KMDL", "Cloud Drive", "Direct Cloud Index Streams")
        )
}

class TvHomeViewModel(
    private val repository: MediaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TvHomeUiState())
    val uiState: StateFlow<TvHomeUiState> = _uiState.asStateFlow()

    init {
        observeUserCollections()
        loadHome()
    }

    private fun observeUserCollections() {
        viewModelScope.launch {
            repository.getContinueWatchingFlow().collectLatest { history ->
                _uiState.value = _uiState.value.copy(continueWatching = history)
            }
        }
        viewModelScope.launch {
            repository.getFavoritesFlow().collectLatest { favorites ->
                _uiState.value = _uiState.value.copy(favoriteIds = favorites.map { it.id }.toSet())
            }
        }
    }

    fun loadHome() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            runCatching {
                coroutineScope {
                    val trendingDeferred = async { runCatching { repository.getTrending() }.getOrDefault(emptyList()) }
                    val moviesDeferred = async { runCatching { repository.getPopularMovies() }.getOrDefault(emptyList()) }
                    val seriesDeferred = async { runCatching { repository.getTopRatedTv() }.getOrDefault(emptyList()) }
                    val animeDeferred = async { runCatching { repository.getTrendingAnime() }.getOrDefault(emptyList()) }
                    val liveDeferred = async { runCatching { repository.getLiveChannels() }.getOrDefault(emptyList()) }

                    val trending = trendingDeferred.await()
                    val movies = moviesDeferred.await()
                    val series = seriesDeferred.await()
                    val anime = animeDeferred.await()
                    val live = liveDeferred.await()

                    val heroes = trending.ifEmpty { movies }.take(6)
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        heroItems = heroes,
                        trendingNow = trending,
                        popularMovies = movies,
                        topSeries = series,
                        animePicks = anime,
                        liveChannels = live,
                        errorMessage = if (heroes.isEmpty() && movies.isEmpty() && series.isEmpty()) {
                            "Unable to load catalog. Check your network connection."
                        } else {
                            null
                        }
                    )

                    if (heroes.isNotEmpty()) {
                        launch {
                            val enriched = runCatching { repository.enrichHeroLogos(heroes) }.getOrNull()
                            if (!enriched.isNullOrEmpty()) {
                                _uiState.value = _uiState.value.copy(heroItems = enriched)
                            }
                        }
                    }
                }
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Failed to load TV Home"
                )
            }
        }
    }

    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch {
            repository.toggleFavorite(item)
        }
    }

    fun toMediaItem(history: WatchHistoryEntity): MediaItem {
        return MediaItem(
            id = history.mediaId,
            title = history.title,
            mediaType = runCatching { MediaType.valueOf(history.mediaType) }.getOrDefault(MediaType.MOVIE),
            posterUrl = history.posterUrl,
            backdropUrl = history.backdropUrl
        )
    }
}
