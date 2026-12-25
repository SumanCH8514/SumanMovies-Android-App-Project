package com.sumanonline.sumanmovies.ui.screens.xanime

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.local.AppPreferencesManager
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.remote.xanime.XanimeMobileClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class XanimeUiState(
    val items: List<MediaItem> = emptyList(),
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val currentPage: Int = 1,
    val searchQuery: String = "",
    val selectedSort: String = "field_update",
    val selectedStatus: String = "all",
    val selectedGenre: String = "all",
    val selectedYear: String = "all",
    val includeNsfw: Boolean = false,
    val error: String? = null
)

class XanimeViewModel(
    private val preferencesManager: AppPreferencesManager,
    private val client: XanimeMobileClient = XanimeMobileClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        XanimeUiState(includeNsfw = preferencesManager.explicitContentEnabled.value)
    )
    val uiState: StateFlow<XanimeUiState> = _uiState.asStateFlow()

    val explicitContentAllowed: StateFlow<Boolean> = preferencesManager.explicitContentEnabled

    private var loadJob: Job? = null
    private var searchDebounceJob: Job? = null

    init {
        loadPage(reset = true)
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(380)
            loadPage(reset = true)
        }
    }

    fun selectSort(sort: String) {
        if (_uiState.value.selectedSort == sort) return
        _uiState.update { it.copy(selectedSort = sort) }
        loadPage(reset = true)
    }

    fun selectStatus(status: String) {
        if (_uiState.value.selectedStatus == status) return
        _uiState.update { it.copy(selectedStatus = status) }
        loadPage(reset = true)
    }

    fun selectGenre(genre: String) {
        if (_uiState.value.selectedGenre == genre) return
        _uiState.update { it.copy(selectedGenre = genre) }
        loadPage(reset = true)
    }

    fun selectYear(year: String) {
        if (_uiState.value.selectedYear == year) return
        _uiState.update { it.copy(selectedYear = year) }
        loadPage(reset = true)
    }

    fun toggleNsfw() {
        val next = !_uiState.value.includeNsfw
        val nextGenre = if (!next && _uiState.value.selectedGenre == "ecchi") "all" else _uiState.value.selectedGenre
        _uiState.update { it.copy(includeNsfw = next, selectedGenre = nextGenre) }
        loadPage(reset = true)
    }

    fun clearFilters() {
        _uiState.update {
            it.copy(
                searchQuery = "",
                selectedSort = "field_update",
                selectedStatus = "all",
                selectedGenre = "all",
                selectedYear = "all"
            )
        }
        loadPage(reset = true)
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
        if (reset) {
            loadJob?.cancel()
        }
        val state = _uiState.value
        val targetPage = if (reset) 1 else state.currentPage + 1
        loadJob = viewModelScope.launch {
            _uiState.update {
                if (reset) it.copy(isLoading = true, error = null, hasMore = true)
                else it.copy(isLoadingMore = true, error = null)
            }
            val result = client.browseCatalog(
                page = targetPage,
                genre = state.selectedGenre,
                status = state.selectedStatus,
                year = state.selectedYear,
                sortBy = state.selectedSort,
                includeNsfw = state.includeNsfw && preferencesManager.explicitContentEnabled.value,
                query = state.searchQuery
            )
            _uiState.update { current ->
                val merged = if (reset) {
                    result
                } else {
                    (current.items + result).distinctBy { it.id }
                }
                current.copy(
                    items = merged,
                    isLoading = false,
                    isLoadingMore = false,
                    currentPage = targetPage,
                    hasMore = result.size >= 12,
                    error = if (reset && result.isEmpty()) "No anime found. Try adjusting filters." else null
                )
            }
        }
    }
}
