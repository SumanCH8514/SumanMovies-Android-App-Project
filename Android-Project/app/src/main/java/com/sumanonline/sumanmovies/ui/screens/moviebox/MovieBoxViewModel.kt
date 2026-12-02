package com.sumanonline.sumanmovies.ui.screens.moviebox

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MovieBoxGenre
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class MovieBoxFilterTab(val label: String, val type: String?, val genre: String?) {
    ALL("All", null, null),
    MOVIES("Movies", "movie", null),
    SERIES("Series", "series", null),
    TRENDING("Trending", null, "trending")
}

data class MovieBoxUiState(
    val selectedTab: MovieBoxFilterTab = MovieBoxFilterTab.ALL,
    val selectedGenre: MovieBoxGenre? = null,
    val isGenreSheetOpen: Boolean = false,
    val availableGenres: List<MovieBoxGenre> = emptyList(),
    val query: String = "",
    val items: List<MediaItem> = emptyList(),
    val isLoading: Boolean = false,
    val isSearching: Boolean = false,
    val totalCount: Int = 0,
    val currentPage: Int = 1,
    val hasMore: Boolean = true,
    val errorMessage: String? = null
)

class MovieBoxViewModel(
    private val repository: MediaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MovieBoxUiState())
    val uiState: StateFlow<MovieBoxUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var catalogJob: Job? = null
    private val debounceDelayMs: Long = 800L

    init {
        loadGenres()
        loadCatalog(page = 1)
    }

    private fun loadGenres() {
        _uiState.value = _uiState.value.copy(
            availableGenres = repository.getMovieBoxGenres()
        )
    }

    fun openGenreSheet() {
        _uiState.value = _uiState.value.copy(isGenreSheetOpen = true)
    }

    fun closeGenreSheet() {
        _uiState.value = _uiState.value.copy(isGenreSheetOpen = false)
    }

    fun selectGenre(genre: MovieBoxGenre) {
        if (_uiState.value.selectedGenre == genre && _uiState.value.query.isBlank()) {
            closeGenreSheet()
            return
        }
        searchJob?.cancel()
        catalogJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedGenre = genre,
            isGenreSheetOpen = false,
            query = "",
            isSearching = false,
            currentPage = 1,
            hasMore = true,
            items = emptyList(),
            totalCount = 0,
            errorMessage = null
        )
        loadCatalog(type = null, genre = genre.key, page = 1)
    }

    fun clearGenre() {
        if (_uiState.value.selectedGenre == null) return
        searchJob?.cancel()
        catalogJob?.cancel()
        val tab = _uiState.value.selectedTab
        _uiState.value = _uiState.value.copy(
            selectedGenre = null,
            currentPage = 1,
            hasMore = true,
            items = emptyList(),
            totalCount = 0,
            errorMessage = null
        )
        loadCatalog(type = tab.type, genre = tab.genre, page = 1)
    }

    fun selectTab(tab: MovieBoxFilterTab) {
        if (_uiState.value.selectedTab == tab &&
            _uiState.value.selectedGenre == null &&
            _uiState.value.query.isBlank()
        ) return
        searchJob?.cancel()
        catalogJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedTab = tab,
            selectedGenre = null,
            query = "",
            isSearching = false,
            currentPage = 1,
            hasMore = true,
            items = emptyList(),
            totalCount = 0,
            errorMessage = null
        )
        loadCatalog(type = tab.type, genre = tab.genre, page = 1)
    }

    fun onQueryChange(newQuery: String) {
        _uiState.value = _uiState.value.copy(query = newQuery)
        searchJob?.cancel()

        if (newQuery.isBlank()) {
            catalogJob?.cancel()
            _uiState.value = _uiState.value.copy(
                isSearching = false,
                hasMore = true,
                currentPage = 1,
                items = emptyList(),
                totalCount = 0,
                errorMessage = null
            )
            val s = _uiState.value
            loadCatalog(
                type = if (s.selectedGenre != null) null else s.selectedTab.type,
                genre = s.selectedGenre?.key ?: s.selectedTab.genre,
                page = 1
            )
            return
        }

        searchJob = viewModelScope.launch {
            delay(debounceDelayMs)
            executeSearch(newQuery.trim(), page = 1, append = false)
        }
    }

    fun searchImmediately(overrideQuery: String? = null) {
        val targetQuery = (overrideQuery ?: _uiState.value.query).trim()
        if (targetQuery.isBlank()) return
        searchJob?.cancel()
        catalogJob?.cancel()
        _uiState.value = _uiState.value.copy(query = targetQuery)
        searchJob = viewModelScope.launch {
            executeSearch(targetQuery, page = 1, append = false)
        }
    }

    private suspend fun executeSearch(query: String, page: Int = 1, append: Boolean = false) {
        if (!append) {
            catalogJob?.cancel()
            _uiState.value = _uiState.value.copy(isSearching = true, errorMessage = null)
        } else {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        }
        try {
            val includeAdult = _uiState.value.selectedGenre?.isAdult == true
            val results = repository.searchMovieBox(
                query = query,
                page = page,
                includeAdult = includeAdult
            )
            val existingIds = if (append) _uiState.value.items.map { it.id }.toSet() else emptySet()
            val uniqueNew = results.filter { !existingIds.contains(it.id) }
            val combined = if (append) _uiState.value.items + uniqueNew else results.distinctBy { it.id }

            _uiState.value = _uiState.value.copy(
                items = combined,
                totalCount = combined.size,
                currentPage = page,
                hasMore = results.isNotEmpty() && (!append || uniqueNew.isNotEmpty()),
                isSearching = false,
                isLoading = false,
                errorMessage = if (combined.isEmpty()) "No titles found on MovieBox for '$query'" else null
            )
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isSearching = false,
                isLoading = false,
                errorMessage = e.message ?: "Failed to search MovieBox"
            )
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        catalogJob?.cancel()
        _uiState.value = _uiState.value.copy(
            query = "",
            isSearching = false,
            hasMore = true,
            currentPage = 1,
            items = emptyList(),
            totalCount = 0,
            errorMessage = null
        )
        val s = _uiState.value
        loadCatalog(
            type = if (s.selectedGenre != null) null else s.selectedTab.type,
            genre = s.selectedGenre?.key ?: s.selectedTab.genre,
            page = 1
        )
    }

    fun loadNextPage() {
        val s = _uiState.value
        if (s.isLoading || s.isSearching || !s.hasMore) return
        if (s.query.isNotBlank()) {
            searchJob = viewModelScope.launch {
                executeSearch(s.query.trim(), page = s.currentPage + 1, append = true)
            }
        } else {
            loadCatalog(
                type = if (s.selectedGenre != null) null else s.selectedTab.type,
                genre = s.selectedGenre?.key ?: s.selectedTab.genre,
                page = s.currentPage + 1,
                append = true
            )
        }
    }

    fun refresh() {
        val s = _uiState.value
        if (s.query.isNotBlank()) {
            searchImmediately(s.query)
        } else {
            loadCatalog(
                type = if (s.selectedGenre != null) null else s.selectedTab.type,
                genre = s.selectedGenre?.key ?: s.selectedTab.genre,
                page = 1,
                append = false
            )
        }
    }

    private fun loadCatalog(
        type: String? = if (_uiState.value.selectedGenre != null) null else _uiState.value.selectedTab.type,
        genre: String? = _uiState.value.selectedGenre?.key ?: _uiState.value.selectedTab.genre,
        page: Int = 1,
        append: Boolean = false
    ) {
        catalogJob?.cancel()
        catalogJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )
            try {
                val (newItems, _) = repository.getMovieBoxCatalog(
                    type = type,
                    genre = genre,
                    page = page
                )
                val existingIds = if (append) _uiState.value.items.map { it.id }.toSet() else emptySet()
                val uniqueNew = newItems.filter { !existingIds.contains(it.id) }
                val combined = if (append) {
                    _uiState.value.items + uniqueNew
                } else {
                    newItems.distinctBy { it.id }
                }

                _uiState.value = _uiState.value.copy(
                    items = combined,
                    totalCount = combined.size,
                    currentPage = page,
                    hasMore = newItems.isNotEmpty() && (!append || uniqueNew.isNotEmpty()),
                    isLoading = false,
                    errorMessage = if (combined.isEmpty()) "No titles found in this category" else null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Failed to load MovieBox catalog"
                )
            }
        }
    }
}
