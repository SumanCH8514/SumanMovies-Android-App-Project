package com.sumanonline.sumanmovies.ui.screens.japanjav

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.remote.japanjav.JapanJavDirectoryItem
import com.sumanonline.sumanmovies.data.remote.japanjav.JapanJavFilterGroup
import com.sumanonline.sumanmovies.data.remote.japanjav.JapanJavHomeSection
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class JapanJavUiState(
    val filterGroups: List<JapanJavFilterGroup> = emptyList(),
    val activeSheetGroup: JapanJavFilterGroup? = null,
    val selectedGroupId: String? = null,
    val selectedSubFilter: ProviderCatalogGenre? = null,
    val homeSections: List<JapanJavHomeSection> = emptyList(),
    val isLoadingHome: Boolean = true,
    val homeErrorMessage: String? = null,
    val query: String = "",
    val directoryItems: List<JapanJavDirectoryItem> = emptyList(),
    val directoryTitle: String? = null,
    val items: List<MediaItem> = emptyList(),
    val currentPage: Int = 1,
    val hasNextPage: Boolean = false,
    val isLoadingFeed: Boolean = false,
    val isLoadingMore: Boolean = false,
    val feedErrorMessage: String? = null
) {
    val isFeedMode: Boolean
        get() = query.isNotBlank() || selectedSubFilter != null || directoryItems.isNotEmpty()
}

class JapanJavViewModel(
    private val repository: MediaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        JapanJavUiState(filterGroups = repository.getJapanJavDefaultFilters())
    )
    val uiState: StateFlow<JapanJavUiState> = _uiState.asStateFlow()

    private var activeLoadJob: Job? = null
    private var searchDebounceJob: Job? = null

    init {
        loadInitial()
    }

    fun loadInitial() {
        viewModelScope.launch {
            try {
                val groups = repository.getJapanJavFilters()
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
                val sections = repository.getJapanJavHomeSections()
                _uiState.value = _uiState.value.copy(
                    homeSections = sections,
                    isLoadingHome = false,
                    homeErrorMessage = if (sections.isEmpty()) "Unable to load Japan JAV catalog." else null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingHome = false,
                    homeErrorMessage = e.message ?: "Failed to load Japan JAV"
                )
            }
        }
    }

    fun onFilterGroupClicked(group: JapanJavFilterGroup) {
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
        val path = filter.filterValue
        val isDirectory = path == "/en/genres" || path == "/en/actresses" || path == "/en/makers" || path == "/en/series"
        if (isDirectory) {
            loadDirectory(groupId, filter.name, path)
            return
        }
        _uiState.value = _uiState.value.copy(
            selectedGroupId = groupId,
            selectedSubFilter = filter,
            activeSheetGroup = null,
            directoryItems = emptyList(),
            directoryTitle = null,
            query = "",
            feedErrorMessage = null
        )
        loadFeed(reset = true)
    }

    fun openSeeAll(section: JapanJavHomeSection) {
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
            directoryItems = emptyList(),
            directoryTitle = null,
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
            val filter = _uiState.value.selectedSubFilter
            if (filter != null) {
                selectFilter(_uiState.value.selectedGroupId, filter)
            } else {
                clearToHome()
            }
            return
        }
        // Enter loading immediately so the old grid cannot paginate during debounce.
        activeLoadJob?.cancel()
        _uiState.value = _uiState.value.copy(
            directoryItems = emptyList(),
            directoryTitle = null,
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
            _uiState.value = _uiState.value.copy(
                directoryItems = emptyList(),
                directoryTitle = null
            )
            loadFeed(reset = true)
        }
    }

    fun loadNextPage() {
        val s = _uiState.value
        if (!s.isFeedMode || s.isLoadingFeed || s.isLoadingMore || !s.hasNextPage) return
        loadFeed(reset = false)
    }

    fun retry() {
        val state = _uiState.value
        val filter = state.selectedSubFilter
        if (state.directoryTitle != null && filter != null) {
            selectFilter(state.selectedGroupId, filter)
        } else if (state.isFeedMode) {
            loadFeed(reset = true)
        } else {
            loadHomeSections()
        }
    }

    private fun loadDirectory(groupId: String?, title: String, path: String) {
        activeLoadJob?.cancel()
        activeLoadJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                selectedGroupId = groupId,
                selectedSubFilter = ProviderCatalogGenre(title, path),
                activeSheetGroup = null,
                directoryItems = emptyList(),
                directoryTitle = title,
                query = "",
                hasNextPage = false,
                isLoadingMore = false,
                items = emptyList(),
                isLoadingFeed = true,
                feedErrorMessage = null
            )
            try {
                val entries = repository.getJapanJavDirectory(path)
                _uiState.value = _uiState.value.copy(
                    directoryItems = entries,
                    isLoadingFeed = false,
                    feedErrorMessage = if (entries.isEmpty()) "No items found in $title." else null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoadingFeed = false,
                    feedErrorMessage = e.message ?: "Failed to load $title"
                )
            }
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
                    repository.searchJapanJav(query = activeQuery, page = targetPage)
                } else {
                    val path = _uiState.value.selectedSubFilter?.filterValue ?: "/en/new"
                    repository.browseJapanJav(pathOrUrl = path, page = targetPage)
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
