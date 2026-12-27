package com.sumanonline.sumanmovies.ui.screens.goojam

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.remote.goojam.GoojaMContentType
import com.sumanonline.sumanmovies.data.remote.goojam.GoojaMMobileClient
import com.sumanonline.sumanmovies.data.remote.goojam.GoojaMSeriesDetails
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GoojaMUiState(
    val items: List<MediaItem> = emptyList(),
    val selectedType: GoojaMContentType = GoojaMContentType.ALL,
    val popularOnly: Boolean = false,
    val selectedGenres: Set<String> = emptySet(),
    val selectedYear: String? = null,
    val searchQuery: String = "",
    val page: Int = 1,
    val hasMore: Boolean = true,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null,
    val seriesSheetOpen: Boolean = false,
    val seriesSheetTitle: String = "",
    val seriesSheetLoading: Boolean = false,
    val seriesSheetDetails: GoojaMSeriesDetails? = null,
    val seriesSheetError: String? = null
) {
    val filteredItems: List<MediaItem>
        get() {
            val q = searchQuery.trim()
            if (q.isBlank()) return items
            return items.filter { it.title.contains(q, ignoreCase = true) }
        }

    val hasActiveFilters: Boolean
        get() = selectedType != GoojaMContentType.ALL ||
            popularOnly ||
            selectedGenres.isNotEmpty() ||
            selectedYear != null
}

class GoojaMViewModel(
    private val client: GoojaMMobileClient = GoojaMMobileClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GoojaMUiState())
    val uiState: StateFlow<GoojaMUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null
    private var seriesJob: Job? = null

    init {
        loadPage(reset = true)
    }

    fun selectType(type: GoojaMContentType) {
        if (_uiState.value.selectedType == type) return
        _uiState.update { it.copy(selectedType = type) }
        loadPage(reset = true)
    }

    fun togglePopular() {
        _uiState.update { it.copy(popularOnly = !it.popularOnly) }
        loadPage(reset = true)
    }

    fun toggleGenre(genre: String) {
        _uiState.update { state ->
            val updated = state.selectedGenres.toMutableSet()
            if (!updated.add(genre)) updated.remove(genre)
            state.copy(selectedGenres = updated)
        }
        loadPage(reset = true)
    }

    fun clearGenres() {
        if (_uiState.value.selectedGenres.isEmpty()) return
        _uiState.update { it.copy(selectedGenres = emptySet()) }
        loadPage(reset = true)
    }

    fun selectYear(year: String?) {
        val clean = year?.takeIf { it.isNotBlank() && !it.equals("all", true) }
        if (_uiState.value.selectedYear == clean) return
        _uiState.update { it.copy(selectedYear = clean) }
        loadPage(reset = true)
    }

    fun clearAllFilters() {
        _uiState.update {
            it.copy(
                selectedType = GoojaMContentType.ALL,
                popularOnly = false,
                selectedGenres = emptySet(),
                selectedYear = null,
                searchQuery = ""
            )
        }
        loadPage(reset = true)
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun refresh() {
        loadPage(reset = true)
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || !state.hasMore) return
        loadPage(reset = false)
    }

    private fun loadPage(reset: Boolean) {
        fetchJob?.cancel()
        val nextPage = if (reset) 1 else _uiState.value.page + 1
        _uiState.update {
            it.copy(
                isLoading = reset,
                isLoadingMore = !reset,
                error = if (reset) null else it.error
            )
        }
        fetchJob = viewModelScope.launch {
            val snapshot = _uiState.value
            val result = runCatching {
                client.fetchCatalog(
                    type = snapshot.selectedType,
                    popularOnly = snapshot.popularOnly,
                    genres = snapshot.selectedGenres,
                    year = snapshot.selectedYear,
                    page = nextPage
                )
            }
            result.onSuccess { pageData ->
                _uiState.update { current ->
                    val merged = if (reset) {
                        pageData.items
                    } else {
                        val seen = current.items.map { it.id }.toMutableSet()
                        current.items + pageData.items.filter { seen.add(it.id) }
                    }
                    current.copy(
                        items = merged,
                        page = nextPage,
                        hasMore = pageData.hasMore,
                        isLoading = false,
                        isLoadingMore = false,
                        error = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        error = err.message ?: "Failed to load GoojaM catalog"
                    )
                }
            }
        }
    }

    fun openSeries(item: MediaItem, season: Int? = null) {
        seriesJob?.cancel()
        _uiState.update {
            it.copy(
                seriesSheetOpen = true,
                seriesSheetTitle = item.title,
                seriesSheetLoading = true,
                seriesSheetDetails = if (season == null) null else it.seriesSheetDetails,
                seriesSheetError = null
            )
        }
        seriesJob = viewModelScope.launch {
            val details = runCatching { client.fetchSeriesDetails(item.id, season) }.getOrNull()
            _uiState.update {
                if (details != null) {
                    it.copy(
                        seriesSheetLoading = false,
                        seriesSheetDetails = details,
                        seriesSheetError = null
                    )
                } else {
                    it.copy(
                        seriesSheetLoading = false,
                        seriesSheetError = "Could not load seasons and episodes"
                    )
                }
            }
        }
    }

    fun switchSeriesSeason(season: Int) {
        val code = _uiState.value.seriesSheetDetails?.seriesCode ?: return
        seriesJob?.cancel()
        _uiState.update { it.copy(seriesSheetLoading = true, seriesSheetError = null) }
        seriesJob = viewModelScope.launch {
            val details = runCatching { client.fetchSeriesDetails(code, season) }.getOrNull()
            _uiState.update {
                if (details != null) {
                    it.copy(
                        seriesSheetLoading = false,
                        seriesSheetDetails = details,
                        seriesSheetError = null
                    )
                } else {
                    it.copy(
                        seriesSheetLoading = false,
                        seriesSheetError = "Could not load season $season"
                    )
                }
            }
        }
    }

    fun closeSeriesSheet() {
        seriesJob?.cancel()
        _uiState.update {
            it.copy(
                seriesSheetOpen = false,
                seriesSheetLoading = false,
                seriesSheetError = null
            )
        }
    }
}
