package com.sumanonline.sumanmovies.ui.screens.xmela

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.remote.xmela.XmelaFilter
import com.sumanonline.sumanmovies.data.remote.xmela.XmelaMobileClient
import com.sumanonline.sumanmovies.data.remote.xmela.XmelaTaxonomyItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class XmelaUiState(
    val items: List<MediaItem> = emptyList(),
    val selectedFilter: XmelaFilter = XmelaFilter.LATEST,
    val selectedCategory: XmelaTaxonomyItem? = null,
    val selectedActor: XmelaTaxonomyItem? = null,
    val categories: List<XmelaTaxonomyItem> = emptyList(),
    val actors: List<XmelaTaxonomyItem> = emptyList(),
    val actorsPage: Int = 1,
    val isLoadingCategories: Boolean = false,
    val isLoadingActors: Boolean = false,
    val searchQuery: String = "",
    val page: Int = 1,
    val hasMore: Boolean = true,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null
) {
    val hasActiveFilters: Boolean
        get() = selectedCategory != null || selectedActor != null || searchQuery.isNotBlank()
}

class XmelaViewModel(
    private val client: XmelaMobileClient = XmelaMobileClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(XmelaUiState())
    val uiState: StateFlow<XmelaUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null
    private var searchDebounceJob: Job? = null

    init {
        loadPage(reset = true)
    }

    fun selectFilter(filter: XmelaFilter) {
        if (_uiState.value.selectedFilter == filter) return
        _uiState.update { it.copy(selectedFilter = filter) }
        loadPage(reset = true)
    }

    fun selectCategory(category: XmelaTaxonomyItem?) {
        _uiState.update { it.copy(selectedCategory = category, selectedActor = null, searchQuery = "") }
        loadPage(reset = true)
    }

    fun selectActor(actor: XmelaTaxonomyItem?) {
        _uiState.update { it.copy(selectedActor = actor, selectedCategory = null, searchQuery = "") }
        loadPage(reset = true)
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update {
            it.copy(
                searchQuery = query,
                selectedCategory = if (query.isNotBlank()) null else it.selectedCategory,
                selectedActor = if (query.isNotBlank()) null else it.selectedActor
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
                selectedFilter = XmelaFilter.LATEST,
                selectedCategory = null,
                selectedActor = null,
                searchQuery = ""
            )
        }
        loadPage(reset = true)
    }

    fun ensureCategoriesLoaded() {
        val state = _uiState.value
        if (state.categories.isNotEmpty() || state.isLoadingCategories) return
        _uiState.update { it.copy(isLoadingCategories = true) }
        viewModelScope.launch {
            val loaded = runCatching { client.fetchCategories() }.getOrDefault(emptyList())
            _uiState.update { it.copy(categories = loaded, isLoadingCategories = false) }
        }
    }

    fun ensureActorsLoaded() {
        val state = _uiState.value
        if (state.actors.isNotEmpty() || state.isLoadingActors) return
        _uiState.update { it.copy(isLoadingActors = true) }
        viewModelScope.launch {
            val loaded = runCatching { client.fetchActors(1) }.getOrDefault(emptyList())
            _uiState.update { it.copy(actors = loaded, actorsPage = 1, isLoadingActors = false) }
        }
    }

    fun loadMoreActors() {
        val state = _uiState.value
        if (state.isLoadingActors) return
        val next = state.actorsPage + 1
        _uiState.update { it.copy(isLoadingActors = true) }
        viewModelScope.launch {
            val loaded = runCatching { client.fetchActors(next) }.getOrDefault(emptyList())
            _uiState.update { current ->
                val seen = current.actors.map { it.slug }.toMutableSet()
                current.copy(
                    actors = current.actors + loaded.filter { seen.add(it.slug) },
                    actorsPage = next,
                    isLoadingActors = false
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
                    categorySlug = snap.selectedCategory?.slug,
                    actorSlug = snap.selectedActor?.slug,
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
                        error = err.message ?: "Failed to load Xmela videos"
                    )
                }
            }
        }
    }
}
