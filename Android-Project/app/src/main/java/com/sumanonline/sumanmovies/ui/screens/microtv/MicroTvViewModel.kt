package com.sumanonline.sumanmovies.ui.screens.microtv

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.remote.microtv.MicroTvCatalogItem
import com.sumanonline.sumanmovies.data.remote.microtv.MicroTvMobileClient
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class MicroTvFilter(val label: String) {
    ALL("All"),
    MOST_VIEWED("Most Viewed")
}

data class MicroTvUiState(
    val items: List<MicroTvCatalogItem> = emptyList(),
    val selectedFilter: MicroTvFilter = MicroTvFilter.ALL,
    val searchQuery: String = "",
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val errorMessage: String? = null
)

class MicroTvViewModel(
    private val client: MicroTvMobileClient = MicroTvMobileClient()
) : ViewModel() {

    private companion object {
        const val UI_PAGE_SIZE = 20
        const val SEARCH_DEBOUNCE_MS = 420L
    }

    private val _uiState = MutableStateFlow(MicroTvUiState())
    val uiState: StateFlow<MicroTvUiState> = _uiState.asStateFlow()

    private val allFetchedItems = mutableListOf<MicroTvCatalogItem>()
    private val seenIds = mutableSetOf<String>()
    private var visibleCount = 0
    private var nextRemotePage = 1
    private var hasMoreRemote = true
    private var isFetchingRemote = false
    private var activeQuery = ""
    private var loadJob: Job? = null
    private var searchDebounceJob: Job? = null

    var savedScrollIndex: Int = 0
        private set
    var savedScrollOffset: Int = 0
        private set

    init {
        loadInitial(query = "", forceReset = true)
    }

    fun saveScrollPosition(index: Int, offset: Int) {
        savedScrollIndex = index
        savedScrollOffset = offset
    }

    fun onSearchQueryChange(newQuery: String) {
        _uiState.value = _uiState.value.copy(searchQuery = newQuery)
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            val cleaned = newQuery.trim()
            if (cleaned != activeQuery) {
                savedScrollIndex = 0
                savedScrollOffset = 0
                loadInitial(query = cleaned, forceReset = true)
            }
        }
    }

    fun submitSearch() {
        searchDebounceJob?.cancel()
        val cleaned = _uiState.value.searchQuery.trim()
        savedScrollIndex = 0
        savedScrollOffset = 0
        loadInitial(query = cleaned, forceReset = true)
    }

    fun clearSearch() {
        searchDebounceJob?.cancel()
        _uiState.value = _uiState.value.copy(searchQuery = "")
        if (activeQuery.isNotEmpty()) {
            savedScrollIndex = 0
            savedScrollOffset = 0
            loadInitial(query = "", forceReset = true)
        }
    }

    fun selectFilter(filter: MicroTvFilter) {
        if (_uiState.value.selectedFilter == filter) return
        savedScrollIndex = 0
        savedScrollOffset = 0
        _uiState.value = _uiState.value.copy(
            selectedFilter = filter,
            items = buildDisplayedList()
        )
    }

    fun refresh() {
        savedScrollIndex = 0
        savedScrollOffset = 0
        loadInitial(query = activeQuery, forceReset = true)
    }

    fun loadMore() {
        if (_uiState.value.isLoading || _uiState.value.isLoadingMore || isFetchingRemote) return
        if (visibleCount < allFetchedItems.size) {
            visibleCount = (visibleCount + UI_PAGE_SIZE).coerceAtMost(allFetchedItems.size)
            _uiState.value = _uiState.value.copy(
                items = buildDisplayedList(),
                hasMore = visibleCount < allFetchedItems.size || hasMoreRemote
            )
            return
        }
        if (!hasMoreRemote) return

        loadJob = viewModelScope.launch {
            isFetchingRemote = true
            _uiState.value = _uiState.value.copy(isLoadingMore = true)
            try {
                val res = client.fetchCatalogPage(page = nextRemotePage, query = activeQuery)
                val added = appendUnique(res.items)
                hasMoreRemote = res.hasNextPage && added > 0
                if (hasMoreRemote) {
                    nextRemotePage += 1
                }
                visibleCount = (visibleCount + UI_PAGE_SIZE).coerceAtMost(allFetchedItems.size)
                _uiState.value = _uiState.value.copy(
                    items = buildDisplayedList(),
                    isLoadingMore = false,
                    hasMore = visibleCount < allFetchedItems.size || hasMoreRemote
                )
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingMore = false,
                    hasMore = false
                )
            } finally {
                isFetchingRemote = false
            }
        }
    }

    private fun loadInitial(query: String, forceReset: Boolean) {
        loadJob?.cancel()
        activeQuery = query
        if (forceReset) {
            allFetchedItems.clear()
            seenIds.clear()
            visibleCount = 0
            nextRemotePage = 1
            hasMoreRemote = true
        }
        loadJob = viewModelScope.launch {
            isFetchingRemote = true
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                isLoadingMore = false,
                errorMessage = null,
                items = emptyList()
            )
            try {
                val res = client.fetchCatalogPage(page = 1, query = query)
                appendUnique(res.items)
                hasMoreRemote = res.hasNextPage
                nextRemotePage = 2
                visibleCount = UI_PAGE_SIZE.coerceAtMost(allFetchedItems.size)
                _uiState.value = _uiState.value.copy(
                    items = buildDisplayedList(),
                    isLoading = false,
                    hasMore = visibleCount < allFetchedItems.size || hasMoreRemote,
                    errorMessage = if (allFetchedItems.isEmpty() && query.isBlank()) {
                        "Unable to load MicroTV stories right now"
                    } else {
                        null
                    }
                )
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    hasMore = false,
                    errorMessage = "Unable to connect to MicroTV"
                )
            } finally {
                isFetchingRemote = false
            }
        }
    }

    private fun appendUnique(incoming: List<MicroTvCatalogItem>): Int {
        var count = 0
        for (item in incoming) {
            if (seenIds.add(item.id)) {
                allFetchedItems.add(item)
                count++
            }
        }
        return count
    }

    private fun buildDisplayedList(): List<MicroTvCatalogItem> {
        val base = if (_uiState.value.selectedFilter == MicroTvFilter.MOST_VIEWED) {
            allFetchedItems.sortedByDescending { it.viewsCount }
        } else {
            allFetchedItems
        }
        return base.take(visibleCount)
    }
}
