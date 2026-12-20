package com.sumanonline.sumanmovies.ui.components

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

abstract class BaseProviderCatalogViewModel : ViewModel() {

    protected val _uiState = MutableStateFlow(ProviderCatalogUiState())
    val uiState: StateFlow<ProviderCatalogUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var catalogJob: Job? = null

    abstract val tabs: List<ProviderCatalogTab>
    protected open val allowSparsePages = false

    protected abstract suspend fun fetchGenres(): List<ProviderCatalogGenre>

    protected abstract suspend fun fetchCatalog(
        tabId: String,
        genre: ProviderCatalogGenre?,
        page: Int
    ): Pair<List<MediaItem>, Boolean>

    protected abstract suspend fun performSearch(query: String): List<MediaItem>

    protected fun initializeCatalog() {
        loadGenres()
        loadPage(1)
    }

    private fun loadGenres() {
        viewModelScope.launch {
            runCatching { fetchGenres() }
                .onSuccess { genres ->
                    _uiState.value = _uiState.value.copy(availableGenres = genres)
                }
        }
    }

    fun selectTab(tabId: String) {
        if (_uiState.value.selectedTabId == tabId &&
            _uiState.value.selectedGenre == null &&
            _uiState.value.query.isBlank()
        ) return
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedTabId = tabId,
            selectedGenre = null,
            query = "",
            items = emptyList(),
            currentPage = 1,
            hasMore = true,
            errorMessage = null
        )
        loadPage(1)
    }

    fun openGenreSheet() {
        _uiState.value = _uiState.value.copy(isGenreSheetOpen = true)
    }

    fun closeGenreSheet() {
        _uiState.value = _uiState.value.copy(isGenreSheetOpen = false)
    }

    fun selectGenre(genre: ProviderCatalogGenre) {
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedGenre = genre,
            isGenreSheetOpen = false,
            query = "",
            items = emptyList(),
            currentPage = 1,
            hasMore = true,
            errorMessage = null
        )
        loadPage(1)
    }

    fun clearGenre() {
        if (_uiState.value.selectedGenre == null) return
        _uiState.value = _uiState.value.copy(
            selectedGenre = null,
            items = emptyList(),
            currentPage = 1,
            hasMore = true,
            errorMessage = null
        )
        loadPage(1)
    }

    fun onQueryChange(newQuery: String) {
        _uiState.value = _uiState.value.copy(query = newQuery)
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            _uiState.value = _uiState.value.copy(
                items = emptyList(),
                currentPage = 1,
                hasMore = true,
                errorMessage = null
            )
            loadPage(1)
            return
        }
        searchJob = viewModelScope.launch {
            delay(450)
            executeSearch(newQuery.trim())
        }
    }

    fun searchImmediately() {
        val currentQuery = _uiState.value.query.trim()
        if (currentQuery.isBlank()) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeSearch(currentQuery)
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(
            query = "",
            items = emptyList(),
            currentPage = 1,
            hasMore = true,
            errorMessage = null
        )
        loadPage(1)
    }

    open fun refresh() {
        val currentQuery = _uiState.value.query.trim()
        if (currentQuery.isNotBlank()) {
            searchImmediately()
            return
        }
        loadGenres()
        _uiState.value = _uiState.value.copy(
            items = emptyList(),
            currentPage = 1,
            hasMore = true,
            errorMessage = null
        )
        loadPage(1)
    }

    fun loadNextPage() {
        val state = _uiState.value
        if (state.isLoading || !state.hasMore || state.query.isNotBlank()) return
        loadPage(state.currentPage + 1)
    }

    private fun loadPage(page: Int) {
        catalogJob?.cancel()
        catalogJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            runCatching {
                fetchCatalog(
                    tabId = _uiState.value.selectedTabId,
                    genre = _uiState.value.selectedGenre,
                    page = page
                )
            }.onSuccess { (fetched, hasMore) ->
                val existing = if (page == 1) emptyList() else _uiState.value.items
                val merged = (existing + fetched).distinctBy { it.id }
                val sparse = allowSparsePages && hasMore && merged.size == existing.size
                _uiState.value = _uiState.value.copy(
                    items = merged,
                    isLoading = false,
                    currentPage = page,
                    hasMore = hasMore && (sparse || fetched.isNotEmpty()),
                    showPaginationButton = allowSparsePages,
                    manualNextPage = sparse,
                    errorMessage = when {
                        sparse -> "No new matches on these pages."
                        merged.isEmpty() -> "No titles available right now."
                        else -> null
                    }
                )
            }.onFailure { error ->
                if (error is kotlinx.coroutines.CancellationException) throw error
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    manualNextPage = allowSparsePages && page > 1,
                    errorMessage = error.message ?: "Failed to load catalog"
                )
            }
        }
    }

    private suspend fun executeSearch(query: String) {
        catalogJob?.cancel()
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null, manualNextPage = false)
        runCatching {
            performSearch(query)
        }.onSuccess { results ->
            _uiState.value = _uiState.value.copy(
                items = results.distinctBy { it.id },
                isLoading = false,
                hasMore = false,
                errorMessage = if (results.isEmpty()) "No results found for \"$query\"" else null
            )
        }.onFailure { error ->
            if (error is kotlinx.coroutines.CancellationException) throw error
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = error.message ?: "Search failed"
            )
        }
    }
}
