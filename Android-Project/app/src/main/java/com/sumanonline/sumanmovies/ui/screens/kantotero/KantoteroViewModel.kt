package com.sumanonline.sumanmovies.ui.screens.kantotero

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.remote.kantotero.KantoteroFilter
import com.sumanonline.sumanmovies.data.remote.kantotero.KantoteroMobileClient
import com.sumanonline.sumanmovies.data.remote.kantotero.KantoteroTaxonomy
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class KantoteroUiState(
    val items: List<MediaItem> = emptyList(),
    val selectedFilter: KantoteroFilter = KantoteroFilter.LATEST,
    val selectedCategory: KantoteroTaxonomy? = null,
    val selectedGenre: KantoteroTaxonomy? = null,
    val categories: List<KantoteroTaxonomy> = emptyList(),
    val genres: List<KantoteroTaxonomy> = emptyList(),
    val isLoadingTaxonomies: Boolean = false,
    val searchQuery: String = "",
    val page: Int = 1,
    val hasMore: Boolean = true,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null
) {
    val hasActiveFilters: Boolean
        get() = selectedCategory != null || selectedGenre != null || searchQuery.isNotBlank()
}

class KantoteroViewModel(
    private val client: KantoteroMobileClient = KantoteroMobileClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(KantoteroUiState())
    val uiState: StateFlow<KantoteroUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null
    private var searchDebounceJob: Job? = null

    init {
        loadPage(reset = true)
    }

    fun selectFilter(filter: KantoteroFilter) {
        _uiState.update {
            it.copy(
                selectedFilter = filter,
                selectedCategory = null,
                selectedGenre = null,
                searchQuery = ""
            )
        }
        loadPage(reset = true)
    }

    fun selectCategory(category: KantoteroTaxonomy?) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                selectedGenre = null,
                searchQuery = ""
            )
        }
        loadPage(reset = true)
    }

    fun selectGenre(genre: KantoteroTaxonomy?) {
        _uiState.update {
            it.copy(
                selectedGenre = genre,
                selectedCategory = null,
                searchQuery = ""
            )
        }
        loadPage(reset = true)
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                selectedCategory = if (query.isNotBlank()) null else it.selectedCategory,
                selectedGenre = if (query.isNotBlank()) null else it.selectedGenre
            )
        }
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(450L)
            loadPage(reset = true)
        }
    }

    fun clearAllFilters() {
        _uiState.update {
            it.copy(
                selectedFilter = KantoteroFilter.LATEST,
                selectedCategory = null,
                selectedGenre = null,
                searchQuery = ""
            )
        }
        loadPage(reset = true)
    }

    fun ensureTaxonomiesLoaded() {
        val state = _uiState.value
        if ((state.categories.isNotEmpty() && state.genres.isNotEmpty()) || state.isLoadingTaxonomies) return
        _uiState.update { it.copy(isLoadingTaxonomies = true) }
        viewModelScope.launch {
            val (cats, gens) = runCatching { client.fetchTaxonomies() }
                .getOrDefault(emptyList<KantoteroTaxonomy>() to emptyList())
            _uiState.update {
                it.copy(
                    categories = cats,
                    genres = gens,
                    isLoadingTaxonomies = false
                )
            }
        }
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
            val snap = _uiState.value
            val result = runCatching {
                client.fetchVideos(
                    filter = snap.selectedFilter,
                    selectedCategorySlug = snap.selectedCategory?.slug,
                    selectedGenreSlug = snap.selectedGenre?.slug,
                    query = snap.searchQuery,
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
                        error = err.message ?: "Failed to load Kantotero videos"
                    )
                }
            }
        }
    }
}
