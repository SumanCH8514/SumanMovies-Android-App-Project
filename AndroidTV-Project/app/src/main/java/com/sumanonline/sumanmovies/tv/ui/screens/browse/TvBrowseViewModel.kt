package com.sumanonline.sumanmovies.tv.ui.screens.browse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.tv.data.models.MediaItem
import com.sumanonline.sumanmovies.tv.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.tv.data.repository.MediaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class TvBrowseMode(val title: String) {
    MOVIES("Movies"),
    SERIES("TV Series"),
    ANIME("Anime"),
    PROVIDER("Provider Catalog")
}

data class TvBrowseFilter(
    val key: String,
    val label: String
)

data class TvBrowseUiState(
    val title: String = "",
    val isProviderMode: Boolean = false,
    val supportsDubToggle: Boolean = false,
    val isDubOnly: Boolean = false,
    val filters: List<TvBrowseFilter> = emptyList(),
    val selectedFilterKey: String = "",
    val availableGenres: List<ProviderCatalogGenre> = emptyList(),
    val selectedGenre: ProviderCatalogGenre? = null,
    val isGenreModalOpen: Boolean = false,
    val isSearchOpen: Boolean = false,
    val searchQuery: String = "",
    val items: List<MediaItem> = emptyList(),
    val isLoading: Boolean = true,
    val currentPage: Int = 1,
    val hasMore: Boolean = true,
    val errorMessage: String? = null
)

class TvBrowseViewModel(
    private val repository: MediaRepository,
    private val mode: TvBrowseMode,
    private val providerId: String? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(TvBrowseUiState())
    val uiState: StateFlow<TvBrowseUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var catalogJob: Job? = null

    init {
        val (screenTitle, filters) = resolveModeConfig()
        val initialKey = filters.firstOrNull()?.key ?: ""
        _uiState.value = TvBrowseUiState(
            title = screenTitle,
            isProviderMode = mode == TvBrowseMode.PROVIDER,
            supportsDubToggle = mode == TvBrowseMode.PROVIDER && providerId.equals("reanime", ignoreCase = true),
            filters = filters,
            selectedFilterKey = initialKey
        )
        loadGenresIfApplicable()
        loadFilter(initialKey, selectedGenre = null, page = 1)
    }

    private fun resolveModeConfig(): Pair<String, List<TvBrowseFilter>> {
        return when (mode) {
            TvBrowseMode.MOVIES -> "Movies" to listOf(
                TvBrowseFilter("popular_movies", "Popular"),
                TvBrowseFilter("trending_movies", "Trending"),
                TvBrowseFilter("top_rated", "Top Rated"),
                TvBrowseFilter("indian_cinema", "Indian Cinema"),
                TvBrowseFilter("action_adventure_movies", "Action & Adventure"),
                TvBrowseFilter("scifi_fantasy_movies", "Sci-Fi & Fantasy"),
                TvBrowseFilter("horror_thriller_movies", "Horror & Thriller"),
                TvBrowseFilter("comedy_movies", "Comedy")
            )

            TvBrowseMode.SERIES -> "TV Series" to listOf(
                TvBrowseFilter("popular_tv", "Popular"),
                TvBrowseFilter("trending_tv", "Trending"),
                TvBrowseFilter("top_rated_tv", "Top Rated"),
                TvBrowseFilter("k_drama", "K-Drama"),
                TvBrowseFilter("chinese_drama", "C-Drama"),
                TvBrowseFilter("indian_tv", "Indian Series"),
                TvBrowseFilter("crime_stories", "Crime & Mystery"),
                TvBrowseFilter("scifi_fantasy_series", "Sci-Fi Series")
            )

            TvBrowseMode.ANIME -> "Anime" to listOf(
                TvBrowseFilter("trending_anime", "Trending"),
                TvBrowseFilter("popular_anime", "Popular"),
                TvBrowseFilter("new_season_anime", "New Season"),
                TvBrowseFilter("anime_movies", "Anime Movies"),
                TvBrowseFilter("japanese_anime", "Japanese Anime"),
                TvBrowseFilter("chinese_anime", "Donghua")
            )

            TvBrowseMode.PROVIDER -> when (providerId?.lowercase()) {
                "hdhub4u" -> "SumanMovies (HDHub4u)" to listOf(
                    TvBrowseFilter("all", "All"),
                    TvBrowseFilter("WEB-Series", "Series"),
                    TvBrowseFilter("BollyWood", "Bollywood"),
                    TvBrowseFilter("HollyWood", "Hollywood"),
                    TvBrowseFilter("South Hindi Movies", "South Hindi"),
                    TvBrowseFilter("Dual Audio", "Dual Audio"),
                    TvBrowseFilter("Hindi Dubbed", "Hindi Dubbed")
                )

                "fourkhdhub" -> "SumanMovies (4KHDHub)" to listOf(
                    TvBrowseFilter("all", "All"),
                    TvBrowseFilter("/category/2160p-HDR/", "2160p HDR"),
                    TvBrowseFilter("/category/movies/", "Movies"),
                    TvBrowseFilter("/category/series/", "Series"),
                    TvBrowseFilter("/category/hindi-movies/", "Hindi"),
                    TvBrowseFilter("/category/korean-series/", "Korean"),
                    TvBrowseFilter("/category/anime/", "Anime")
                )

                "dramachi" -> "SumanMovies (Dramachi)" to listOf(
                    TvBrowseFilter("all", "All"),
                    TvBrowseFilter("k-drama", "K-Drama"),
                    TvBrowseFilter("c-drama", "C-Drama"),
                    TvBrowseFilter("drama", "Drama"),
                    TvBrowseFilter("series", "Series"),
                    TvBrowseFilter("movies", "Movies"),
                    TvBrowseFilter("hollywood", "Hollywood"),
                    TvBrowseFilter("bollywood", "Bollywood")
                )

                "moviesleech" -> "SumanMovies (MoviesLeech)" to listOf(
                    TvBrowseFilter("all", "All"),
                    TvBrowseFilter("movies", "Movies"),
                    TvBrowseFilter("web-series", "Series"),
                    TvBrowseFilter("movies/bollywood", "Bollywood"),
                    TvBrowseFilter("movies/south-movies", "South Dubbed")
                )

                "reanime" -> "SumanMovies (ReAnime)" to listOf(
                    TvBrowseFilter("all", "All"),
                    TvBrowseFilter("movies", "Movies"),
                    TvBrowseFilter("series", "Series")
                )

                "animexin" -> "SumanMovies (AnimeXin)" to listOf(
                    TvBrowseFilter("all", "All"),
                    TvBrowseFilter("today", "Today"),
                    TvBrowseFilter("latest", "Latest")
                )

                "moviesmod" -> "SumanMovies (MoviesMod)" to listOf(
                    TvBrowseFilter("all", "Latest"),
                    TvBrowseFilter("movies", "Movies"),
                    TvBrowseFilter("web-series", "Web Series")
                )

                "play4u" -> "SumanMovies (Play4U)" to listOf(
                    TvBrowseFilter("all", "All"),
                    TvBrowseFilter("movie", "Movies"),
                    TvBrowseFilter("tv", "Series")
                )

                "kmdl" -> "SumanMovies (KMDL)" to listOf(
                    TvBrowseFilter("1", "Drive 1"),
                    TvBrowseFilter("2", "Drive 2")
                )

                else -> "SumanMovies (MovieBox)" to listOf(
                    TvBrowseFilter("trending", "Trending"),
                    TvBrowseFilter("popular_movies", "Movies"),
                    TvBrowseFilter("popular_tv", "Series"),
                    TvBrowseFilter("indian_cinema", "Indian Cinema")
                )
            }
        }
    }

    private fun loadGenresIfApplicable() {
        if (mode != TvBrowseMode.PROVIDER) return
        viewModelScope.launch {
            val genres = runCatching {
                when (providerId?.lowercase()) {
                    "reanime" -> repository.getReAnimeGenres().map {
                        ProviderCatalogGenre(name = it.name, filterValue = it.key)
                    }
                    "animexin" -> repository.getAnimeXinGenres().map {
                        ProviderCatalogGenre(name = it.name, filterValue = it.path)
                    }
                    "moviesleech" -> repository.getMoviesLeechGenres().map {
                        ProviderCatalogGenre(name = it.name, filterValue = it.path)
                    }
                    "hdhub4u" -> repository.getHDHub4uGenres()
                    "fourkhdhub" -> repository.getFourKHdHubGenres()
                    "dramachi" -> repository.getDramachiGenres()
                    else -> emptyList()
                }
            }.getOrDefault(emptyList())
            _uiState.value = _uiState.value.copy(availableGenres = genres)
        }
    }

    fun selectFilter(filterKey: String) {
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedFilterKey = filterKey,
            selectedGenre = null,
            searchQuery = "",
            isSearchOpen = false,
            items = emptyList(),
            currentPage = 1,
            hasMore = true,
            errorMessage = null
        )
        loadFilter(filterKey, selectedGenre = null, page = 1)
    }

    fun toggleDubOnly() {
        if (!_uiState.value.supportsDubToggle) return
        val nextDub = !_uiState.value.isDubOnly
        _uiState.value = _uiState.value.copy(
            isDubOnly = nextDub,
            items = emptyList(),
            currentPage = 1,
            hasMore = true,
            errorMessage = null
        )
        loadFilter(_uiState.value.selectedFilterKey, _uiState.value.selectedGenre, page = 1)
    }

    fun openGenreModal() {
        _uiState.value = _uiState.value.copy(isGenreModalOpen = true)
    }

    fun closeGenreModal() {
        _uiState.value = _uiState.value.copy(isGenreModalOpen = false)
    }

    fun selectGenre(genre: ProviderCatalogGenre) {
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedGenre = genre,
            isGenreModalOpen = false,
            searchQuery = "",
            isSearchOpen = false,
            items = emptyList(),
            currentPage = 1,
            hasMore = true,
            errorMessage = null
        )
        loadFilter(_uiState.value.selectedFilterKey, selectedGenre = genre, page = 1)
    }

    fun clearGenre() {
        if (_uiState.value.selectedGenre == null) return
        _uiState.value = _uiState.value.copy(
            selectedGenre = null,
            isGenreModalOpen = false,
            items = emptyList(),
            currentPage = 1,
            hasMore = true,
            errorMessage = null
        )
        loadFilter(_uiState.value.selectedFilterKey, selectedGenre = null, page = 1)
    }

    fun toggleSearchOpen() {
        val nextOpen = !_uiState.value.isSearchOpen
        _uiState.value = _uiState.value.copy(isSearchOpen = nextOpen)
        if (!nextOpen && _uiState.value.searchQuery.isNotBlank()) {
            clearSearch()
        }
    }

    fun onSearchQueryChange(newQuery: String) {
        _uiState.value = _uiState.value.copy(searchQuery = newQuery)
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            _uiState.value = _uiState.value.copy(
                items = emptyList(),
                currentPage = 1,
                hasMore = true,
                errorMessage = null
            )
            loadFilter(_uiState.value.selectedFilterKey, _uiState.value.selectedGenre, page = 1)
            return
        }
        searchJob = viewModelScope.launch {
            delay(450L)
            executeProviderSearch(newQuery.trim())
        }
    }

    fun submitSearch() {
        val query = _uiState.value.searchQuery.trim()
        if (query.isBlank()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeProviderSearch(query)
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(
            searchQuery = "",
            isSearchOpen = false,
            items = emptyList(),
            currentPage = 1,
            hasMore = true,
            errorMessage = null
        )
        loadFilter(_uiState.value.selectedFilterKey, _uiState.value.selectedGenre, page = 1)
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoading || !state.hasMore || state.searchQuery.isNotBlank()) return
        loadFilter(state.selectedFilterKey, state.selectedGenre, state.currentPage + 1)
    }

    fun refresh() {
        if (_uiState.value.searchQuery.isNotBlank()) {
            submitSearch()
            return
        }
        loadFilter(_uiState.value.selectedFilterKey, _uiState.value.selectedGenre, page = 1)
    }

    private fun executeProviderSearch(query: String) {
        catalogJob?.cancel()
        catalogJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            runCatching {
                if (mode == TvBrowseMode.PROVIDER) {
                    when (providerId?.lowercase()) {
                        "reanime" -> repository.searchReAnime(query).first
                        "animexin" -> repository.searchAnimeXin(query)
                        "moviesleech" -> repository.searchMoviesLeech(query)
                        "hdhub4u" -> repository.searchHDHub4u(query)
                        "fourkhdhub" -> repository.searchFourKHdHub(query)
                        "dramachi" -> repository.searchDramachi(query)
                        "moviesmod" -> repository.searchMoviesMod(query)
                        "play4u" -> repository.searchPlay4U(query)
                        "kmdl" -> repository.searchKMDL(query)
                        "moviebox" -> repository.searchMovieBox(query)
                        else -> repository.searchAll(query)
                    }
                } else {
                    repository.searchAll(query)
                }
            }.onSuccess { results ->
                _uiState.value = _uiState.value.copy(
                    items = results.distinctBy { it.id },
                    isLoading = false,
                    hasMore = false,
                    errorMessage = if (results.isEmpty()) "No results found for \"$query\"" else null
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Search failed"
                )
            }
        }
    }

    private fun loadFilter(
        filterKey: String,
        selectedGenre: ProviderCatalogGenre?,
        page: Int
    ) {
        catalogJob?.cancel()
        catalogJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            runCatching {
                if (mode == TvBrowseMode.PROVIDER) {
                    fetchProviderPage(providerId, filterKey, selectedGenre, page)
                } else {
                    val (items, totalPages) = repository.getCategoryMedia(filterKey, page)
                    items to (page < totalPages)
                }
            }.onSuccess { (fetched, hasMore) ->
                val existing = if (page == 1) emptyList() else _uiState.value.items
                val merged = (existing + fetched).distinctBy { it.id }
                _uiState.value = _uiState.value.copy(
                    items = merged,
                    isLoading = false,
                    currentPage = page,
                    hasMore = hasMore && fetched.isNotEmpty(),
                    errorMessage = if (merged.isEmpty()) "No titles available for this filter." else null
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = err.message ?: "Failed to load catalog"
                )
            }
        }
    }

    private suspend fun fetchProviderPage(
        providerId: String?,
        filterKey: String,
        selectedGenre: ProviderCatalogGenre?,
        page: Int
    ): Pair<List<MediaItem>, Boolean> {
        return when (providerId?.lowercase()) {
            "hdhub4u" -> {
                val categoryFilter = selectedGenre?.filterValue ?: filterKey.takeUnless { it == "all" }
                val (items, totalPages) = repository.getHDHub4uCatalog(
                    categoryFilter = categoryFilter,
                    page = page,
                    limit = 24
                )
                items to (page < totalPages)
            }

            "fourkhdhub" -> repository.getFourKHdHubCatalog(
                categoryPath = selectedGenre?.filterValue ?: filterKey.takeUnless { it == "all" },
                page = page
            )

            "dramachi" -> {
                val (contentFilter, genreFilter) = when {
                    selectedGenre != null && selectedGenre.filterValue.startsWith("filter:") ->
                        selectedGenre.filterValue.removePrefix("filter:") to null
                    selectedGenre != null ->
                        "all" to selectedGenre.filterValue
                    else ->
                        filterKey to null
                }
                repository.getDramachiCatalog(
                    contentFilter = contentFilter,
                    genreFilter = genreFilter,
                    page = page
                )
            }

            "moviesleech" -> {
                val path = selectedGenre?.filterValue ?: filterKey.takeUnless { it == "all" }
                val (items, totalPages) = repository.getMoviesLeechCatalog(
                    categoryPath = path,
                    page = page
                )
                items to (page < totalPages)
            }

            "reanime" -> {
                val (items, totalPages) = repository.getReAnimeCatalog(
                    category = filterKey.takeUnless { it == "all" },
                    genre = selectedGenre?.filterValue,
                    audio = if (_uiState.value.isDubOnly) "dub" else null,
                    page = page
                )
                items to (page < totalPages)
            }

            "animexin" -> {
                val path = selectedGenre?.filterValue ?: filterKey.takeUnless { it == "all" }
                val (items, totalPages) = repository.getAnimeXinCatalog(
                    categoryPath = path,
                    page = page
                )
                items to (page < totalPages)
            }

            "moviesmod" -> {
                val (items, totalPages) = repository.getMoviesModCatalog(
                    categoryPath = filterKey.takeUnless { it == "all" },
                    page = page
                )
                items to (page < totalPages)
            }

            "play4u" -> {
                val (items, totalPages) = repository.getPlay4UCatalog(
                    type = filterKey.takeUnless { it == "all" },
                    page = page
                )
                items to (page < totalPages)
            }

            "kmdl" -> {
                val driveIndex = filterKey.toIntOrNull() ?: 1
                val (items, totalPages) = repository.getKMDLCatalog(driveIndex = driveIndex, page = page)
                items to (page < totalPages)
            }

            else -> {
                val (items, totalPages) = repository.getCategoryMedia(filterKey, page)
                items to (page < totalPages)
            }
        }
    }
}
