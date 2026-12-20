package com.sumanonline.sumanmovies.ui.screens.yoturkish

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.remote.yoturkish.YoTurkishActor
import com.sumanonline.sumanmovies.data.remote.yoturkish.YoTurkishMobileClient
import com.sumanonline.sumanmovies.data.remote.yoturkish.YoTurkishShowDetails
import com.sumanonline.sumanmovies.data.remote.yoturkish.YoTurkishShowItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class YoTurkishTab {
    ALL,
    EPISODES,
    COMPLETED
}

data class YoTurkishUiState(
    val items: List<YoTurkishShowItem> = emptyList(),
    val selectedTab: YoTurkishTab = YoTurkishTab.ALL,
    val searchQuery: String = "",
    val selectedGenre: String? = null,
    val selectedYear: String? = null,
    val selectedActor: YoTurkishActor? = null,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val errorMessage: String? = null,
    val activeShowDetails: YoTurkishShowDetails? = null,
    val isShowDetailsLoading: Boolean = false,
    val showDetailsError: String? = null
)

class YoTurkishViewModel(
    private val client: YoTurkishMobileClient = YoTurkishMobileClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(YoTurkishUiState())
    val uiState: StateFlow<YoTurkishUiState> = _uiState.asStateFlow()

    private val loadedItems = mutableListOf<YoTurkishShowItem>()
    private val seenIds = mutableSetOf<String>()
    private var nextPage = 1
    private var activeQuery = ""
    private var loadJob: Job? = null
    private var searchDebounceJob: Job? = null
    private var detailsJob: Job? = null

    var savedScrollIndex: Int = 0
        private set
    var savedScrollOffset: Int = 0
        private set

    init {
        loadCatalog(reset = true)
    }

    fun saveScrollPosition(index: Int, offset: Int) {
        savedScrollIndex = index
        savedScrollOffset = offset
    }

    fun onSearchQueryChange(newQuery: String) {
        _uiState.value = _uiState.value.copy(searchQuery = newQuery)
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(420L)
            val cleaned = newQuery.trim()
            if (cleaned != activeQuery) {
                activeQuery = cleaned
                if (cleaned.isNotBlank()) {
                    _uiState.value = _uiState.value.copy(
                        selectedActor = null,
                        selectedGenre = null,
                        selectedYear = null
                    )
                }
                savedScrollIndex = 0
                savedScrollOffset = 0
                loadCatalog(reset = true)
            }
        }
    }

    fun submitSearch() {
        searchDebounceJob?.cancel()
        activeQuery = _uiState.value.searchQuery.trim()
        if (activeQuery.isNotBlank()) {
            _uiState.value = _uiState.value.copy(
                selectedActor = null,
                selectedGenre = null,
                selectedYear = null
            )
        }
        savedScrollIndex = 0
        savedScrollOffset = 0
        loadCatalog(reset = true)
    }

    fun clearSearch() {
        searchDebounceJob?.cancel()
        activeQuery = ""
        _uiState.value = _uiState.value.copy(searchQuery = "")
        savedScrollIndex = 0
        savedScrollOffset = 0
        loadCatalog(reset = true)
    }

    fun selectTab(tab: YoTurkishTab) {
        if (_uiState.value.selectedTab == tab &&
            _uiState.value.selectedGenre == null &&
            _uiState.value.selectedYear == null &&
            _uiState.value.selectedActor == null &&
            activeQuery.isEmpty()
        ) return
        activeQuery = ""
        savedScrollIndex = 0
        savedScrollOffset = 0
        _uiState.value = _uiState.value.copy(
            selectedTab = tab,
            selectedGenre = null,
            selectedYear = null,
            selectedActor = null,
            searchQuery = ""
        )
        loadCatalog(reset = true)
    }

    fun selectGenre(slug: String?) {
        if (_uiState.value.selectedGenre == slug && _uiState.value.selectedActor == null && _uiState.value.selectedTab == YoTurkishTab.ALL) return
        activeQuery = ""
        savedScrollIndex = 0
        savedScrollOffset = 0
        _uiState.value = _uiState.value.copy(
            selectedTab = YoTurkishTab.ALL,
            selectedGenre = slug,
            selectedYear = null,
            selectedActor = null,
            searchQuery = ""
        )
        loadCatalog(reset = true)
    }

    fun selectYear(year: String?) {
        if (_uiState.value.selectedYear == year && _uiState.value.selectedActor == null && _uiState.value.selectedTab == YoTurkishTab.ALL) return
        activeQuery = ""
        savedScrollIndex = 0
        savedScrollOffset = 0
        _uiState.value = _uiState.value.copy(
            selectedTab = YoTurkishTab.ALL,
            selectedYear = year,
            selectedGenre = null,
            selectedActor = null,
            searchQuery = ""
        )
        loadCatalog(reset = true)
    }

    fun openActor(actor: YoTurkishActor) {
        detailsJob?.cancel()
        activeQuery = ""
        savedScrollIndex = 0
        savedScrollOffset = 0
        _uiState.value = _uiState.value.copy(
            activeShowDetails = null,
            isShowDetailsLoading = false,
            showDetailsError = null,
            selectedActor = actor,
            selectedGenre = null,
            selectedYear = null,
            searchQuery = ""
        )
        loadCatalog(reset = true)
    }

    fun clearActor() {
        if (_uiState.value.selectedActor == null) return
        savedScrollIndex = 0
        savedScrollOffset = 0
        _uiState.value = _uiState.value.copy(selectedActor = null)
        loadCatalog(reset = true)
    }

    fun refresh() {
        savedScrollIndex = 0
        savedScrollOffset = 0
        loadCatalog(reset = true)
    }

    fun loadMore() {
        val s = _uiState.value
        if (s.isLoading || s.isLoadingMore || !s.hasMore) return
        loadCatalog(reset = false)
    }

    fun openShow(item: YoTurkishShowItem) {
        detailsJob?.cancel()
        _uiState.value = _uiState.value.copy(
            activeShowDetails = null,
            isShowDetailsLoading = true,
            showDetailsError = null
        )
        detailsJob = viewModelScope.launch {
            val details = try {
                client.getShowDetails(item.slug)
            } catch (_: Exception) {
                null
            }
            if (details != null) {
                _uiState.value = _uiState.value.copy(
                    activeShowDetails = details,
                    isShowDetailsLoading = false,
                    showDetailsError = null
                )
            } else {
                _uiState.value = _uiState.value.copy(
                    isShowDetailsLoading = false,
                    showDetailsError = "Unable to load episodes for ${item.title}"
                )
            }
        }
    }

    fun dismissShowDetails() {
        detailsJob?.cancel()
        _uiState.value = _uiState.value.copy(
            activeShowDetails = null,
            isShowDetailsLoading = false,
            showDetailsError = null
        )
    }

    private fun loadCatalog(reset: Boolean) {
        loadJob?.cancel()
        if (reset) {
            loadedItems.clear()
            seenIds.clear()
            nextPage = 1
        }
        val targetPage = nextPage
        val s = _uiState.value
        loadJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = reset,
                isLoadingMore = !reset,
                errorMessage = if (reset) null else _uiState.value.errorMessage,
                items = if (reset) emptyList() else _uiState.value.items
            )
            try {
                val res = when {
                    activeQuery.isNotBlank() || s.selectedGenre != null || s.selectedYear != null || s.selectedActor != null -> {
                        client.fetchCatalog(
                            page = targetPage,
                            query = activeQuery,
                            genreSlug = s.selectedGenre,
                            year = s.selectedYear,
                            actorSlug = s.selectedActor?.slug
                        )
                    }
                    s.selectedTab == YoTurkishTab.EPISODES -> client.fetchEpisodesPage(page = targetPage)
                    s.selectedTab == YoTurkishTab.COMPLETED -> client.fetchCompletedPage(page = targetPage)
                    else -> client.fetchCatalog(page = targetPage)
                }
                var added = 0
                for (item in res.items) {
                    if (seenIds.add(item.id)) {
                        loadedItems.add(item)
                        added++
                    }
                }
                nextPage = targetPage + 1
                val hasMore = res.hasNextPage && added > 0
                _uiState.value = _uiState.value.copy(
                    items = loadedItems.toList(),
                    isLoading = false,
                    isLoadingMore = false,
                    hasMore = hasMore,
                    errorMessage = if (loadedItems.isEmpty() && activeQuery.isBlank() && s.selectedActor == null) {
                        "YoTurkish is unavailable or not configured on backend"
                    } else {
                        null
                    }
                )
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    hasMore = false,
                    errorMessage = "Unable to connect to YoTurkish"
                )
            }
        }
    }
}
