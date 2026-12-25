package com.sumanonline.sumanmovies.ui.screens.kissjav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.remote.kissjav.KissJavFilterGroup
import com.sumanonline.sumanmovies.data.remote.kissjav.KissJavHomeSection
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class KissJavUiState(
    val filterGroups: List<KissJavFilterGroup> = emptyList(),
    val activeSheetGroup: KissJavFilterGroup? = null,
    val selectedGroupId: String? = null,
    val selectedSubFilter: ProviderCatalogGenre? = null,
    val homeSections: List<KissJavHomeSection> = emptyList(),
    val isLoadingHome: Boolean = true,
    val homeErrorMessage: String? = null,
    val query: String = "",
    val items: List<MediaItem> = emptyList(),
    val currentPage: Int = 1,
    val hasNextPage: Boolean = false,
    val isLoadingFeed: Boolean = false,
    val isLoadingMore: Boolean = false,
    val feedErrorMessage: String? = null
) {
    val isFeedMode: Boolean
        get() = query.isNotBlank() || selectedSubFilter != null
}

class KissJavViewModel(
    private val repository: MediaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        KissJavUiState(filterGroups = repository.getKissJavDefaultFilters())
    )
    val uiState: StateFlow<KissJavUiState> = _uiState.asStateFlow()

    private var activeLoadJob: Job? = null
    private var searchDebounceJob: Job? = null

    init {
        loadInitial()
    }

    fun loadInitial() {
        viewModelScope.launch {
            try {
                val groups = repository.getKissJavFilters()
                _uiState.value = _uiState.value.copy(filterGroups = groups)
            } catch (_: Exception) {}
        }
        loadHomeSections()
    }

    fun loadHomeSections() {
        activeLoadJob?.cancel()
        activeLoadJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoadingHome = true,
                homeErrorMessage = null
            )
            try {
                val sections = repository.getKissJavHomeSections()
                _uiState.value = _uiState.value.copy(
                    homeSections = sections,
                    isLoadingHome = false,
                    homeErrorMessage = if (sections.isEmpty()) "Unable to load KoreaJAV catalog." else null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingHome = false,
                    homeErrorMessage = e.message ?: "Failed to load KoreaJAV"
                )
            }
        }
    }

    fun onFilterGroupClicked(group: KissJavFilterGroup) {
        if (group.directPath != null && group.subItems.isEmpty()) {
            selectFilter(
                groupId = group.id,
                filter = ProviderCatalogGenre(group.label, group.directPath)
            )
        } else {
            _uiState.value = _uiState.value.copy(activeSheetGroup = group)
        }
    }

    fun closeSheet() {
        _uiState.value = _uiState.value.copy(activeSheetGroup = null)
    }

    fun selectFilter(groupId: String?, filter: ProviderCatalogGenre) {
        searchDebounceJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedGroupId = groupId,
            selectedSubFilter = filter,
            activeSheetGroup = null,
            query = "",
            feedErrorMessage = null
        )
        loadFeed(reset = true)
    }

    fun openSeeAll(section: KissJavHomeSection) {
        selectFilter(
            groupId = section.id,
            filter = ProviderCatalogGenre(section.title, section.seeAllPath)
        )
    }

    fun clearToHome() {
        searchDebounceJob?.cancel()
        activeLoadJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedGroupId = null,
            selectedSubFilter = null,
            activeSheetGroup = null,
            query = "",
            items = emptyList(),
            currentPage = 1,
            hasNextPage = false,
            isLoadingFeed = false,
            isLoadingMore = false,
            feedErrorMessage = null
        )
        if (_uiState.value.homeSections.isEmpty()) {
            loadHomeSections()
        }
    }

    fun onQueryChange(newQuery: String) {
        _uiState.value = _uiState.value.copy(query = newQuery)
        searchDebounceJob?.cancel()
        if (newQuery.isBlank()) {
            if (_uiState.value.selectedSubFilter == null) {
                clearToHome()
            } else {
                loadFeed(reset = true)
            }
            return
        }
        // Enter loading immediately so the old grid cannot paginate during debounce.
        activeLoadJob?.cancel()
        _uiState.value = _uiState.value.copy(
            items = emptyList(),
            isLoadingFeed = true,
            isLoadingMore = false,
            hasNextPage = false,
            feedErrorMessage = null
        )
        searchDebounceJob = viewModelScope.launch {
            delay(380L)
            loadFeed(reset = true)
        }
    }

    fun submitSearch() {
        searchDebounceJob?.cancel()
        if (_uiState.value.query.isNotBlank()) {
            loadFeed(reset = true)
        }
    }

    fun loadNextPage() {
        val s = _uiState.value
        if (!s.isFeedMode || s.isLoadingFeed || s.isLoadingMore || !s.hasNextPage) return
        loadFeed(reset = false)
    }

    fun retry() {
        if (_uiState.value.isFeedMode) {
            loadFeed(reset = true)
        } else {
            loadHomeSections()
        }
    }

    private fun loadFeed(reset: Boolean) {
        activeLoadJob?.cancel()
        val s = _uiState.value
        val targetPage = if (reset) 1 else s.currentPage + 1
        activeLoadJob = viewModelScope.launch {
            _uiState.value = if (reset) {
                _uiState.value.copy(
                    isLoadingFeed = true,
                    isLoadingMore = false,
                    feedErrorMessage = null,
                    items = emptyList(),
                    hasNextPage = false,
                    currentPage = 1
                )
            } else {
                _uiState.value.copy(isLoadingMore = true, feedErrorMessage = null)
            }

            try {
                val activeQuery = _uiState.value.query.trim()
                val (newItems, hasMore) = if (activeQuery.isNotBlank()) {
                    repository.searchKissJav(query = activeQuery, page = targetPage)
                } else {
                    val path = _uiState.value.selectedSubFilter?.filterValue ?: "/latest-updates/"
                    repository.browseKissJav(pathOrUrl = path, page = targetPage)
                }
                val merged = if (reset) {
                    newItems.distinctBy { it.id }
                } else {
                    (_uiState.value.items + newItems).distinctBy { it.id }
                }
                _uiState.value = _uiState.value.copy(
                    items = merged,
                    currentPage = targetPage,
                    hasNextPage = hasMore && merged.size > _uiState.value.items.size,
                    isLoadingFeed = false,
                    isLoadingMore = false,
                    feedErrorMessage = if (merged.isEmpty()) "No titles found." else null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingFeed = false,
                    isLoadingMore = false,
                    feedErrorMessage = e.message ?: "Failed to load titles"
                )
            }
        }
    }
}
