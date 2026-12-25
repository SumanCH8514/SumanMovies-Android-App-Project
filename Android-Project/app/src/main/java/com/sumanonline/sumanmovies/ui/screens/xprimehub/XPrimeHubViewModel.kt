package com.sumanonline.sumanmovies.ui.screens.xprimehub

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class XPrimeHubSheetType {
    CATEGORY,
    GENRE,
    QUALITY,
    YEAR
}

data class XPrimeHubUiState(
    val availableCategories: List<ProviderCatalogGenre> = emptyList(),
    val availableGenres: List<ProviderCatalogGenre> = emptyList(),
    val availableQualities: List<ProviderCatalogGenre> = emptyList(),
    val availableYears: List<ProviderCatalogGenre> = emptyList(),
    val selectedFilter: ProviderCatalogGenre? = null,
    val activeSheet: XPrimeHubSheetType? = null,
    val query: String = "",
    val items: List<MediaItem> = emptyList(),
    val currentPage: Int = 1,
    val hasNextPage: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val errorMessage: String? = null
)

class XPrimeHubViewModel(
    private val repository: MediaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(XPrimeHubUiState())
    val uiState: StateFlow<XPrimeHubUiState> = _uiState.asStateFlow()

    private var activeLoadJob: Job? = null
    private var searchDebounceJob: Job? = null

    init {
        loadFiltersAndCatalog()
    }

    private fun loadFiltersAndCatalog() {
        viewModelScope.launch {
            try {
                val catalog = repository.getXPrimeHubFilters()
                _uiState.value = _uiState.value.copy(
                    availableCategories = catalog.categories,
                    availableGenres = catalog.genres,
                    availableQualities = catalog.qualities,
                    availableYears = catalog.years
                )
            } catch (_: Exception) {}
        }
        loadCatalog(reset = true)
    }

    fun openSheet(sheet: XPrimeHubSheetType) {
        _uiState.value = _uiState.value.copy(activeSheet = sheet)
    }

    fun closeSheet() {
        _uiState.value = _uiState.value.copy(activeSheet = null)
    }

    fun selectFilter(filter: ProviderCatalogGenre?) {
        searchDebounceJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedFilter = filter,
            activeSheet = null,
            query = "",
            errorMessage = null
        )
        loadCatalog(reset = true)
    }

    fun onQueryChange(newQuery: String) {
        _uiState.value = _uiState.value.copy(query = newQuery)
        searchDebounceJob?.cancel()
        if (newQuery.isBlank()) {
            loadCatalog(reset = true)
            return
        }
        // Enter loading immediately so the old grid cannot paginate during debounce.
        activeLoadJob?.cancel()
        _uiState.value = _uiState.value.copy(
            items = emptyList(),
            isLoading = true,
            isLoadingMore = false,
            hasNextPage = false,
            errorMessage = null
        )
        searchDebounceJob = viewModelScope.launch {
            delay(400)
            loadCatalog(reset = true)
        }
    }

    fun searchImmediately() {
        searchDebounceJob?.cancel()
        loadCatalog(reset = true)
    }

    fun clearSearch() {
        searchDebounceJob?.cancel()
        _uiState.value = _uiState.value.copy(query = "", errorMessage = null)
        loadCatalog(reset = true)
    }

    fun loadNextPage() {
        val current = _uiState.value
        if (current.isLoading || current.isLoadingMore || !current.hasNextPage) {
            return
        }
        loadCatalog(reset = false)
    }

    fun refresh() {
        loadCatalog(reset = true)
    }

    private fun loadCatalog(reset: Boolean) {
        activeLoadJob?.cancel()
        activeLoadJob = viewModelScope.launch {
            val current = _uiState.value
            val targetPage = if (reset) 1 else current.currentPage + 1
            _uiState.value = if (reset) {
                current.copy(isLoading = true, isLoadingMore = false, hasNextPage = false, errorMessage = null, items = emptyList())
            } else {
                current.copy(isLoadingMore = true, errorMessage = null)
            }

            try {
                val activeQuery = _uiState.value.query.trim()
                val (newItems, hasMore) = if (activeQuery.isNotBlank()) {
                    repository.searchXPrimeHub(query = activeQuery, page = targetPage)
                } else {
                    repository.browseXPrimeHub(
                        filterUrl = _uiState.value.selectedFilter?.filterValue,
                        page = targetPage
                    )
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
                    isLoading = false,
                    isLoadingMore = false,
                    errorMessage = if (merged.isEmpty()) "No titles found" else null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    errorMessage = e.message ?: "Failed to load XPrimeHub"
                )
            }
        }
    }
}
