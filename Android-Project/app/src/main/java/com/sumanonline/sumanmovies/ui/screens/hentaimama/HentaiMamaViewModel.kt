package com.sumanonline.sumanmovies.ui.screens.hentaimama

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.remote.hentaimama.HentaiMamaHomeFeed
import com.sumanonline.sumanmovies.data.remote.hentaimama.HentaiMamaMobileClient
import com.sumanonline.sumanmovies.data.remote.hentaimama.HentaiMamaSeriesDetails
import com.sumanonline.sumanmovies.data.remote.hentaimama.HentaiMamaTab
import com.sumanonline.sumanmovies.data.remote.hentaimama.HentaiMamaTaxonomy
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HentaiMamaUiState(
    val selectedTab: HentaiMamaTab = HentaiMamaTab.ALL,
    val selectedGenres: Set<String> = emptySet(),
    val selectedStudios: Set<String> = emptySet(),
    val genres: List<HentaiMamaTaxonomy> = emptyList(),
    val studios: List<HentaiMamaTaxonomy> = emptyList(),
    val isLoadingTaxonomies: Boolean = false,
    val searchQuery: String = "",
    val homeFeed: HentaiMamaHomeFeed? = null,
    val isLoadingHome: Boolean = false,
    val items: List<MediaItem> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = true,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null
) {
    val isShowingHome: Boolean
        get() = selectedTab == HentaiMamaTab.ALL &&
            selectedGenres.isEmpty() &&
            selectedStudios.isEmpty() &&
            searchQuery.isBlank()

    val hasActiveFilters: Boolean
        get() = selectedGenres.isNotEmpty() || selectedStudios.isNotEmpty() || searchQuery.isNotBlank()
}

data class HentaiMamaDetailsUiState(
    val isLoading: Boolean = true,
    val details: HentaiMamaSeriesDetails? = null,
    val error: String? = null
)

class HentaiMamaViewModel(
    private val client: HentaiMamaMobileClient = HentaiMamaMobileClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HentaiMamaUiState())
    val uiState: StateFlow<HentaiMamaUiState> = _uiState.asStateFlow()

    private val _detailsState = MutableStateFlow(HentaiMamaDetailsUiState())
    val detailsState: StateFlow<HentaiMamaDetailsUiState> = _detailsState.asStateFlow()

    private var fetchJob: Job? = null
    private var searchDebounceJob: Job? = null

    init {
        loadHome()
    }

    fun selectTab(tab: HentaiMamaTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                selectedGenres = emptySet(),
                selectedStudios = emptySet(),
                searchQuery = ""
            )
        }
        if (tab == HentaiMamaTab.ALL) {
            loadHome()
        } else {
            loadCatalog(reset = true)
        }
    }

    fun toggleGenre(value: String) {
        _uiState.update { state ->
            val updated = state.selectedGenres.toMutableSet()
            if (!updated.add(value)) updated.remove(value)
            state.copy(selectedGenres = updated)
        }
        if (_uiState.value.isShowingHome) {
            loadHome()
        } else {
            loadCatalog(reset = true)
        }
    }

    fun clearGenres() {
        _uiState.update { it.copy(selectedGenres = emptySet()) }
        if (_uiState.value.isShowingHome) loadHome() else loadCatalog(reset = true)
    }

    fun toggleStudio(value: String) {
        _uiState.update { state ->
            val updated = state.selectedStudios.toMutableSet()
            if (!updated.add(value)) updated.remove(value)
            state.copy(selectedStudios = updated)
        }
        if (_uiState.value.isShowingHome) {
            loadHome()
        } else {
            loadCatalog(reset = true)
        }
    }

    fun clearStudios() {
        _uiState.update { it.copy(selectedStudios = emptySet()) }
        if (_uiState.value.isShowingHome) loadHome() else loadCatalog(reset = true)
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(450L)
            if (_uiState.value.isShowingHome) {
                loadHome()
            } else {
                loadCatalog(reset = true)
            }
        }
    }

    fun clearAllFilters() {
        _uiState.update {
            it.copy(
                selectedTab = HentaiMamaTab.ALL,
                selectedGenres = emptySet(),
                selectedStudios = emptySet(),
                searchQuery = ""
            )
        }
        loadHome()
    }

    fun ensureTaxonomiesLoaded() {
        val state = _uiState.value
        if ((state.genres.isNotEmpty() && state.studios.isNotEmpty()) || state.isLoadingTaxonomies) return
        _uiState.update { it.copy(isLoadingTaxonomies = true) }
        viewModelScope.launch {
            val (genres, studios) = runCatching { client.fetchTaxonomies() }
                .getOrDefault(emptyList<HentaiMamaTaxonomy>() to emptyList())
            _uiState.update {
                it.copy(genres = genres, studios = studios, isLoadingTaxonomies = false)
            }
        }
    }

    fun refresh() {
        if (_uiState.value.isShowingHome) loadHome() else loadCatalog(reset = true)
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isShowingHome || state.isLoading || state.isLoadingMore || !state.hasMore) return
        loadCatalog(reset = false)
    }

    private fun loadHome() {
        fetchJob?.cancel()
        _uiState.update { it.copy(isLoadingHome = true, error = null) }
        fetchJob = viewModelScope.launch {
            val result = runCatching { client.fetchHomeFeed() }
            result.onSuccess { feed ->
                _uiState.update { it.copy(homeFeed = feed, isLoadingHome = false, error = null) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLoadingHome = false,
                        error = err.message ?: "Failed to load HentaiMama"
                    )
                }
            }
        }
    }

    private fun loadCatalog(reset: Boolean) {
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
                client.fetchCatalog(
                    tab = snap.selectedTab,
                    genres = snap.selectedGenres,
                    studios = snap.selectedStudios,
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
                        error = err.message ?: "Failed to load catalog"
                    )
                }
            }
        }
    }

    fun loadSeriesDetails(idOrUrl: String) {
        _detailsState.value = HentaiMamaDetailsUiState(isLoading = true)
        viewModelScope.launch {
            val result = runCatching { client.fetchSeriesDetails(idOrUrl) }.getOrNull()
            _detailsState.value = if (result != null) {
                HentaiMamaDetailsUiState(isLoading = false, details = result, error = null)
            } else {
                HentaiMamaDetailsUiState(isLoading = false, error = "Could not load series details")
            }
        }
    }
}
