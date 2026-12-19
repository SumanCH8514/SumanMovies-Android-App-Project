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
    ANIME("Anime", null, "anime")
}

data class MovieBoxUiState(
    val selectedTab: MovieBoxFilterTab = MovieBoxFilterTab.ALL,
    val selectedGenre: MovieBoxGenre? = null,
    val isGenreSheetOpen: Boolean = false,
    val availableGenres: List<MovieBoxGenre> = emptyList(),
    val selectedLanguage: String? = null,
    val isLanguageSheetOpen: Boolean = false,
    val availableLanguages: List<String> = emptyList(),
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
            availableGenres = repository.getMovieBoxGenres(),
            availableLanguages = repository.getMovieBoxLanguages()
        )
    }

    fun openLanguageSheet() {
        _uiState.value = _uiState.value.copy(isLanguageSheetOpen = true)
    }

    fun closeLanguageSheet() {
        _uiState.value = _uiState.value.copy(isLanguageSheetOpen = false)
    }

    fun selectLanguage(language: String) {
        if (_uiState.value.selectedLanguage.equals(language, ignoreCase = true) && _uiState.value.query.isBlank()) {
            closeLanguageSheet()
            return
        }
        searchJob?.cancel()
        catalogJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedLanguage = language,
            isLanguageSheetOpen = false,
            query = "",
            isSearching = false,
            currentPage = 1,
            hasMore = true,
            items = emptyList(),
            totalCount = 0,
            errorMessage = null
        )
        val s = _uiState.value
        loadCatalog(
            type = s.selectedTab.type,
            genre = s.selectedGenre?.key ?: s.selectedTab.genre,
            language = language,
            page = 1
        )
    }

    fun clearLanguage() {
        if (_uiState.value.selectedLanguage == null) return
        searchJob?.cancel()
        catalogJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedLanguage = null,
            currentPage = 1,
            hasMore = true,
            items = emptyList(),
            totalCount = 0,
            errorMessage = null
        )
        val s = _uiState.value
        loadCatalog(
            type = s.selectedTab.type,
            genre = s.selectedGenre?.key ?: s.selectedTab.genre,
            language = null,
            page = 1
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
        val s = _uiState.value
        loadCatalog(
            type = s.selectedTab.type,
            genre = genre.key,
            language = s.selectedLanguage,
            page = 1
        )
    }

    fun clearGenre() {
        if (_uiState.value.selectedGenre == null) return
        searchJob?.cancel()
        catalogJob?.cancel()
        val s = _uiState.value
        val tab = s.selectedTab
        _uiState.value = s.copy(
            selectedGenre = null,
            currentPage = 1,
            hasMore = true,
            items = emptyList(),
            totalCount = 0,
            errorMessage = null
        )
        loadCatalog(
            type = tab.type,
            genre = tab.genre,
            language = s.selectedLanguage,
            page = 1
        )
    }

    fun selectTab(tab: MovieBoxFilterTab) {
        if (_uiState.value.selectedTab == tab && _uiState.value.query.isBlank()) return
        searchJob?.cancel()
        catalogJob?.cancel()
        val prev = _uiState.value
        val keptGenre = if (tab == MovieBoxFilterTab.ANIME) null else prev.selectedGenre
        val keptLanguage = prev.selectedLanguage
        _uiState.value = prev.copy(
            selectedTab = tab,
            selectedGenre = keptGenre,
            selectedLanguage = keptLanguage,
            query = "",
            isSearching = false,
            currentPage = 1,
            hasMore = true,
            items = emptyList(),
            totalCount = 0,
            errorMessage = null
        )
        loadCatalog(
            type = tab.type,
            genre = keptGenre?.key ?: tab.genre,
            language = keptLanguage,
            page = 1
        )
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
                type = s.selectedTab.type,
                genre = s.selectedGenre?.key ?: s.selectedTab.genre,
                language = s.selectedLanguage,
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
            type = s.selectedTab.type,
            genre = s.selectedGenre?.key ?: s.selectedTab.genre,
            language = s.selectedLanguage,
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
                type = s.selectedTab.type,
                genre = s.selectedGenre?.key ?: s.selectedTab.genre,
                language = s.selectedLanguage,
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
                type = s.selectedTab.type,
                genre = s.selectedGenre?.key ?: s.selectedTab.genre,
                language = s.selectedLanguage,
                page = 1,
                append = false
            )
        }
    }

    private fun loadCatalog(
        type: String? = _uiState.value.selectedTab.type,
        genre: String? = _uiState.value.selectedGenre?.key ?: _uiState.value.selectedTab.genre,
        language: String? = _uiState.value.selectedLanguage,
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
                    page = page,
                    language = language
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
