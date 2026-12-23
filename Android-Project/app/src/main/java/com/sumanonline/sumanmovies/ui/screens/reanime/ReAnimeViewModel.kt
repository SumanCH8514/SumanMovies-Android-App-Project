package com.sumanonline.sumanmovies.ui.screens.reanime

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ReAnimeGenre
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ReAnimeFilterTab(val label: String, val categoryPath: String?) {
    ALL("All", "all"),
    LATEST("Latest", "latest"),
    MOVIES("Movies", "movies"),
    SERIES("Series", "series"),
    DONGHUA("Donghua", "donghua")
}

data class ReAnimeUiState(
    val selectedTab: ReAnimeFilterTab = ReAnimeFilterTab.ALL,
    val isDubOnly: Boolean = false,
    val selectedGenre: ReAnimeGenre? = null,
    val isGenreSheetOpen: Boolean = false,
    val availableGenres: List<ReAnimeGenre> = emptyList(),
    val query: String = "",
    val items: List<MediaItem> = emptyList(),
    val isLoading: Boolean = false,
    val isSearching: Boolean = false,
    val totalCount: Int = 0,
    val currentPage: Int = 1,
    val hasMore: Boolean = true,
    val errorMessage: String? = null
)

class ReAnimeViewModel(
    private val repository: MediaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReAnimeUiState())
    val uiState: StateFlow<ReAnimeUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var catalogJob: Job? = null
    private val debounceDelayMs: Long = 800L

    init {
        loadGenres()
        loadCatalog(page = 1)
    }

    private fun loadGenres() {
        _uiState.value = _uiState.value.copy(
            availableGenres = repository.getReAnimeGenres()
        )
    }

    fun openGenreSheet() {
        _uiState.value = _uiState.value.copy(isGenreSheetOpen = true)
    }

    fun closeGenreSheet() {
        _uiState.value = _uiState.value.copy(isGenreSheetOpen = false)
    }

    fun selectGenre(genre: ReAnimeGenre) {
        val current = _uiState.value
        if (current.selectedGenre == genre && current.query.isBlank()) {
            closeGenreSheet()
            return
        }
        searchJob?.cancel()
        catalogJob?.cancel()
        _uiState.value = current.copy(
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
        loadCatalog(
            tab = current.selectedTab,
            genre = genre.key,
            dubOnly = current.isDubOnly,
            page = 1
        )
    }

    fun clearGenre() {
        val current = _uiState.value
        if (current.selectedGenre == null) return
        searchJob?.cancel()
        catalogJob?.cancel()
        _uiState.value = current.copy(
            selectedGenre = null,
            currentPage = 1,
            hasMore = true,
            items = emptyList(),
            totalCount = 0,
            errorMessage = null
        )
        if (current.query.isNotBlank()) {
            searchJob = viewModelScope.launch {
                executeSearch(current.query.trim(), page = 1, append = false)
            }
        } else {
            loadCatalog(
                tab = current.selectedTab,
                genre = null,
                dubOnly = current.isDubOnly,
                page = 1
            )
        }
    }

    fun toggleDub() {
        val current = _uiState.value
        val nextDub = !current.isDubOnly
        searchJob?.cancel()
        catalogJob?.cancel()
        _uiState.value = current.copy(
            isDubOnly = nextDub,
            currentPage = 1,
            hasMore = true,
            items = emptyList(),
            totalCount = 0,
            errorMessage = null
        )
        if (current.query.isNotBlank()) {
            searchJob = viewModelScope.launch {
                executeSearch(current.query.trim(), page = 1, append = false)
            }
        } else {
            loadCatalog(
                tab = current.selectedTab,
                genre = current.selectedGenre?.key,
                dubOnly = nextDub,
                page = 1
            )
        }
    }

    fun selectTab(tab: ReAnimeFilterTab) {
        val current = _uiState.value
        if (current.selectedTab == tab && current.query.isBlank()) return
        searchJob?.cancel()
        catalogJob?.cancel()
        _uiState.value = current.copy(
            selectedTab = tab,
            query = "",
            isSearching = false,
            currentPage = 1,
            hasMore = true,
            items = emptyList(),
            totalCount = 0,
            errorMessage = null
        )
        loadCatalog(
            tab = tab,
            genre = current.selectedGenre?.key,
            dubOnly = current.isDubOnly,
            page = 1
        )
    }

    fun resetFilters() {
        searchJob?.cancel()
        catalogJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedTab = ReAnimeFilterTab.ALL,
            isDubOnly = false,
            selectedGenre = null,
            query = "",
            isSearching = false,
            currentPage = 1,
            hasMore = true,
            items = emptyList(),
            totalCount = 0,
            errorMessage = null
        )
        loadCatalog(
            tab = ReAnimeFilterTab.ALL,
            genre = null,
            dubOnly = false,
            page = 1
        )
    }

    fun onQueryChange(newQuery: String) {
        _uiState.value = _uiState.value.copy(query = newQuery)
        searchJob?.cancel()

        if (newQuery.isBlank()) {
            catalogJob?.cancel()
            val current = _uiState.value
            _uiState.value = current.copy(
                isSearching = false,
                hasMore = true,
                currentPage = 1,
                items = emptyList(),
                totalCount = 0,
                errorMessage = null
            )
            loadCatalog(
                tab = current.selectedTab,
                genre = current.selectedGenre?.key,
                dubOnly = current.isDubOnly,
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
        val snapshot = _uiState.value
        if (!append) {
            catalogJob?.cancel()
            _uiState.value = snapshot.copy(isSearching = true, errorMessage = null)
        } else {
            _uiState.value = snapshot.copy(isLoading = true, errorMessage = null)
        }
        try {
            val (results, serverTotal) = repository.searchReAnime(
                query = query,
                category = snapshot.selectedTab.categoryPath,
                genre = snapshot.selectedGenre?.key,
                audio = if (snapshot.isDubOnly) "dub" else null,
                page = page
            )
            val existingIds = if (append) _uiState.value.items.map { it.id }.toSet() else emptySet()
            val uniqueNew = results.filter { !existingIds.contains(it.id) }
            val combined = if (append) _uiState.value.items + uniqueNew else results.distinctBy { it.id }
            val effectiveTotal = if (serverTotal > 0) maxOf(serverTotal, combined.size) else combined.size
            val moreAvailable = results.isNotEmpty() &&
                (!append || uniqueNew.isNotEmpty()) &&
                (serverTotal <= 0 || combined.size < serverTotal)

            _uiState.value = _uiState.value.copy(
                items = combined,
                totalCount = effectiveTotal,
                currentPage = page,
                hasMore = moreAvailable,
                isSearching = false,
                isLoading = false,
                errorMessage = if (combined.isEmpty()) "No anime found on SumanAnime for '$query'" else null
            )
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isSearching = false,
                isLoading = false,
                errorMessage = e.message ?: "Failed to search SumanAnime"
            )
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        catalogJob?.cancel()
        val current = _uiState.value
        _uiState.value = current.copy(
            query = "",
            isSearching = false,
            hasMore = true,
            currentPage = 1,
            items = emptyList(),
            totalCount = 0,
            errorMessage = null
        )
        loadCatalog(
            tab = current.selectedTab,
            genre = current.selectedGenre?.key,
            dubOnly = current.isDubOnly,
            page = 1
        )
    }

    fun refresh() {
        val current = _uiState.value
        if (current.query.isNotBlank()) {
            searchImmediately(current.query)
        } else {
            loadCatalog(
                tab = current.selectedTab,
                genre = current.selectedGenre?.key,
                dubOnly = current.isDubOnly,
                page = 1,
                append = false
            )
        }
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
                tab = s.selectedTab,
                genre = s.selectedGenre?.key,
                dubOnly = s.isDubOnly,
                page = s.currentPage + 1,
                append = true
            )
        }
    }

    private fun loadCatalog(
        tab: ReAnimeFilterTab = _uiState.value.selectedTab,
        genre: String? = _uiState.value.selectedGenre?.key,
        dubOnly: Boolean = _uiState.value.isDubOnly,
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
                val (newItems, serverTotal) = repository.getReAnimeCatalog(
                    category = tab.categoryPath,
                    genre = genre,
                    audio = if (dubOnly) "dub" else null,
                    page = page
                )

                val existingIds = if (append) _uiState.value.items.map { it.id }.toSet() else emptySet()
                val uniqueNew = newItems.filter { !existingIds.contains(it.id) }

                val combined = if (append) {
                    _uiState.value.items + uniqueNew
                } else {
                    newItems.distinctBy { it.id }
                }

                val effectiveTotal = if (serverTotal > 0) maxOf(serverTotal, combined.size) else combined.size
                val moreAvailable = newItems.isNotEmpty() &&
                    (!append || uniqueNew.isNotEmpty()) &&
                    (serverTotal <= 0 || combined.size < serverTotal)

                _uiState.value = _uiState.value.copy(
                    items = combined,
                    isLoading = false,
                    totalCount = effectiveTotal,
                    currentPage = page,
                    hasMore = moreAvailable,
                    errorMessage = if (combined.isEmpty()) "No anime found for the selected filters" else null
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Failed to load SumanAnime catalog"
                )
            }
        }
    }
}
