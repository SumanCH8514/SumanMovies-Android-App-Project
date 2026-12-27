package com.sumanonline.sumanmovies.ui.screens.mmsbunny

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyActiveScope
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyActor
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyHomeFeed
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyMobileClient
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyModelFilter
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyModelSort
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyScopeType
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyTab
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyTaxonomy
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyVideoCard
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyVideoDetails
import com.sumanonline.sumanmovies.data.remote.mmsbunny.MMSBunnyVideoSort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MMSBunnyUiState(
    val selectedTab: MMSBunnyTab = MMSBunnyTab.HOME,
    val videoSort: MMSBunnyVideoSort = MMSBunnyVideoSort.MOST_RECENT,
    val modelFilter: MMSBunnyModelFilter = MMSBunnyModelFilter.ALL,
    val modelSort: MMSBunnyModelSort = MMSBunnyModelSort.DEFAULT,
    val activeScope: MMSBunnyActiveScope? = null,
    val searchQuery: String = "",
    val homeFeed: MMSBunnyHomeFeed = MMSBunnyHomeFeed(emptyList(), emptyList()),
    val videos: List<MMSBunnyVideoCard> = emptyList(),
    val models: List<MMSBunnyActor> = emptyList(),
    val categories: List<MMSBunnyTaxonomy> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null
)

data class MMSBunnyDetailsUiState(
    val isLoading: Boolean = false,
    val details: MMSBunnyVideoDetails? = null,
    val error: String? = null
)

class MMSBunnyViewModel(
    private val client: MMSBunnyMobileClient = MMSBunnyMobileClient()
) : ViewModel() {

    private val _uiState = MutableStateFlow(MMSBunnyUiState())
    val uiState: StateFlow<MMSBunnyUiState> = _uiState.asStateFlow()

    private val _detailsState = MutableStateFlow(MMSBunnyDetailsUiState())
    val detailsState: StateFlow<MMSBunnyDetailsUiState> = _detailsState.asStateFlow()

    init {
        loadHome()
    }

    fun selectTab(tab: MMSBunnyTab) {
        if (_uiState.value.selectedTab == tab && _uiState.value.activeScope == null && _uiState.value.searchQuery.isBlank()) {
            return
        }
        _uiState.update {
            it.copy(
                selectedTab = tab,
                activeScope = if (tab != MMSBunnyTab.VIDEOS) null else it.activeScope,
                searchQuery = if (tab != MMSBunnyTab.VIDEOS) "" else it.searchQuery,
                page = 1,
                error = null
            )
        }
        when (tab) {
            MMSBunnyTab.HOME -> loadHome()
            MMSBunnyTab.VIDEOS -> loadVideos(reset = true)
            MMSBunnyTab.MODELS -> loadModels(reset = true)
            MMSBunnyTab.CATEGORIES -> loadCategories()
        }
    }

    fun selectVideoSort(sort: MMSBunnyVideoSort) {
        _uiState.update {
            it.copy(
                selectedTab = MMSBunnyTab.VIDEOS,
                videoSort = sort,
                page = 1,
                error = null
            )
        }
        loadVideos(reset = true)
    }

    fun selectModelFilter(filter: MMSBunnyModelFilter) {
        _uiState.update {
            it.copy(
                selectedTab = MMSBunnyTab.MODELS,
                modelFilter = filter,
                page = 1,
                error = null
            )
        }
        loadModels(reset = true)
    }

    fun selectModelSort(sort: MMSBunnyModelSort) {
        _uiState.update {
            it.copy(
                selectedTab = MMSBunnyTab.MODELS,
                modelSort = sort,
                page = 1,
                error = null
            )
        }
        loadModels(reset = true)
    }

    fun openScope(type: MMSBunnyScopeType, label: String, url: String) {
        _uiState.update {
            it.copy(
                selectedTab = MMSBunnyTab.VIDEOS,
                activeScope = MMSBunnyActiveScope(type = type, label = label, url = url),
                searchQuery = "",
                videoSort = MMSBunnyVideoSort.MOST_RECENT,
                page = 1,
                error = null
            )
        }
        loadVideos(reset = true)
    }

    fun clearScope() {
        _uiState.update {
            it.copy(
                activeScope = null,
                page = 1,
                error = null
            )
        }
        loadVideos(reset = true)
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun submitSearch() {
        val q = _uiState.value.searchQuery.trim()
        if (q.isBlank()) {
            _uiState.update { it.copy(searchQuery = "", page = 1) }
            loadVideos(reset = true)
            return
        }
        _uiState.update {
            it.copy(
                selectedTab = MMSBunnyTab.VIDEOS,
                activeScope = null,
                page = 1,
                error = null
            )
        }
        loadVideos(reset = true)
    }

    fun refresh() {
        when (_uiState.value.selectedTab) {
            MMSBunnyTab.HOME -> loadHome()
            MMSBunnyTab.VIDEOS -> loadVideos(reset = true)
            MMSBunnyTab.MODELS -> loadModels(reset = true)
            MMSBunnyTab.CATEGORIES -> loadCategories(force = true)
        }
    }

    fun loadMore() {
        val st = _uiState.value
        if (st.isLoading || st.isLoadingMore || !st.hasMore) return
        when (st.selectedTab) {
            MMSBunnyTab.VIDEOS -> loadVideos(reset = false)
            MMSBunnyTab.MODELS -> loadModels(reset = false)
            else -> Unit
        }
    }

    private fun loadHome() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val feed = runCatching { client.fetchHomeFeed() }.getOrElse {
                _uiState.update { s -> s.copy(isLoading = false, error = "Failed to load MMSBunny home feed") }
                return@launch
            }
            _uiState.update {
                it.copy(
                    homeFeed = feed,
                    isLoading = false,
                    error = if (feed.latest.isEmpty()) "No videos found. Check MMSBunny domain in API." else null
                )
            }
        }
    }

    private fun loadVideos(reset: Boolean) {
        val st = _uiState.value
        val nextPage = if (reset) 1 else st.page + 1
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = reset,
                    isLoadingMore = !reset,
                    error = if (reset) null else it.error
                )
            }
            val result = runCatching {
                client.fetchVideos(
                    sort = st.videoSort,
                    scope = st.activeScope,
                    query = st.searchQuery,
                    page = nextPage
                )
            }.getOrElse {
                _uiState.update { s ->
                    s.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        error = "Failed to load videos"
                    )
                }
                return@launch
            }
            _uiState.update { s ->
                val merged = if (reset) result.items else (s.videos + result.items).distinctBy { it.url }
                s.copy(
                    videos = merged,
                    page = nextPage,
                    hasMore = result.hasMore,
                    isLoading = false,
                    isLoadingMore = false,
                    error = if (reset && merged.isEmpty()) "No videos found" else null
                )
            }
        }
    }

    private fun loadModels(reset: Boolean) {
        val st = _uiState.value
        val nextPage = if (reset) 1 else st.page + 1
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = reset,
                    isLoadingMore = !reset,
                    error = if (reset) null else it.error
                )
            }
            val result = runCatching {
                client.fetchModels(
                    filter = st.modelFilter,
                    sort = st.modelSort,
                    page = nextPage
                )
            }.getOrElse {
                _uiState.update { s ->
                    s.copy(
                        isLoading = false,
                        isLoadingMore = false,
                        error = "Failed to load models"
                    )
                }
                return@launch
            }
            _uiState.update { s ->
                val merged = if (reset) result.items else (s.models + result.items).distinctBy { it.url }
                s.copy(
                    models = merged,
                    page = nextPage,
                    hasMore = result.hasMore,
                    isLoading = false,
                    isLoadingMore = false,
                    error = if (reset && merged.isEmpty()) "No models found" else null
                )
            }
        }
    }

    private fun loadCategories(force: Boolean = false) {
        if (!force && _uiState.value.categories.isNotEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val cats = runCatching { client.fetchCategories() }.getOrElse {
                _uiState.update { s -> s.copy(isLoading = false, error = "Failed to load categories") }
                return@launch
            }
            _uiState.update {
                it.copy(
                    categories = cats,
                    isLoading = false,
                    error = if (cats.isEmpty()) "No categories found" else null
                )
            }
        }
    }

    fun loadVideoDetails(videoIdOrUrl: String) {
        viewModelScope.launch {
            _detailsState.update { it.copy(isLoading = true, error = null, details = null) }
            val details = runCatching { client.fetchVideoDetails(videoIdOrUrl) }.getOrNull()
            _detailsState.update {
                MMSBunnyDetailsUiState(
                    isLoading = false,
                    details = details,
                    error = if (details == null) "Failed to load video details" else null
                )
            }
        }
    }
}
