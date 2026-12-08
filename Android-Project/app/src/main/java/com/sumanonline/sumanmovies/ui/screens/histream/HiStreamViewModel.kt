package com.sumanonline.sumanmovies.ui.screens.histream

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.remote.histream.HiStreamPlatform
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.ui.components.ProviderCatalogTab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HiStreamUiState(
    val selectedTabId: String = "all",
    val selectedPlatform: HiStreamPlatform? = null,
    val selectedLanguage: ProviderCatalogGenre? = null,
    val selectedGenre: ProviderCatalogGenre? = null,
    val availablePlatforms: List<HiStreamPlatform> = emptyList(),
    val availableLanguages: List<ProviderCatalogGenre> = emptyList(),
    val availableGenres: List<ProviderCatalogGenre> = emptyList(),
    val isPlatformSheetOpen: Boolean = false,
    val isLanguageSheetOpen: Boolean = false,
    val isGenreSheetOpen: Boolean = false,
    val query: String = "",
    val items: List<MediaItem> = emptyList(),
    val currentPage: Int = 1,
    val hasNextPage: Boolean = false,
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isSearching: Boolean = false,
    val errorMessage: String? = null
)

class HiStreamViewModel(
    private val repository: MediaRepository
) : ViewModel() {

    val tabs: List<ProviderCatalogTab> = listOf(
        ProviderCatalogTab("all", "All"),
        ProviderCatalogTab("movie", "Movies"),
        ProviderCatalogTab("series", "Series"),
        ProviderCatalogTab("anime", "Anime")
    )

    private val _uiState = MutableStateFlow(HiStreamUiState())
    val uiState: StateFlow<HiStreamUiState> = _uiState.asStateFlow()

    private var activeLoadJob: Job? = null
    private var searchDebounceJob: Job? = null

    init {
        loadFilterOptionsAndCatalog()
    }

    private fun loadFilterOptionsAndCatalog() {
        viewModelScope.launch {
            val platforms = try { repository.getHiStreamPlatforms() } catch (_: Exception) { emptyList() }
            val languages = try { repository.getHiStreamLanguages() } catch (_: Exception) { emptyList() }
            val genres = try { repository.getHiStreamGenres() } catch (_: Exception) { emptyList() }
            _uiState.value = _uiState.value.copy(
                availablePlatforms = platforms,
                availableLanguages = languages,
                availableGenres = genres
            )
        }
        loadCatalog(reset = true)
    }

    fun selectTab(tabId: String) {
        if (_uiState.value.selectedTabId == tabId && _uiState.value.query.isBlank() && _uiState.value.items.isNotEmpty()) {
            return
        }
        searchDebounceJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedTabId = tabId,
            query = "",
            isSearching = false,
            errorMessage = null
        )
        loadCatalog(reset = true)
    }

    fun openPlatformSheet() {
        _uiState.value = _uiState.value.copy(
            isPlatformSheetOpen = true,
            isLanguageSheetOpen = false,
            isGenreSheetOpen = false
        )
    }

    fun closePlatformSheet() {
        _uiState.value = _uiState.value.copy(isPlatformSheetOpen = false)
    }

    fun selectPlatform(platform: HiStreamPlatform?) {
        searchDebounceJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedPlatform = platform,
            selectedLanguage = null,
            selectedGenre = null,
            isPlatformSheetOpen = false,
            query = "",
            isSearching = false,
            errorMessage = null
        )
        loadCatalog(reset = true)
    }

    fun openLanguageSheet() {
        _uiState.value = _uiState.value.copy(
            isLanguageSheetOpen = true,
            isPlatformSheetOpen = false,
            isGenreSheetOpen = false
        )
    }

    fun closeLanguageSheet() {
        _uiState.value = _uiState.value.copy(isLanguageSheetOpen = false)
    }

    fun selectLanguage(language: ProviderCatalogGenre?) {
        searchDebounceJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedLanguage = language,
            selectedPlatform = null,
            selectedGenre = null,
            isLanguageSheetOpen = false,
            query = "",
            isSearching = false,
            errorMessage = null
        )
        loadCatalog(reset = true)
    }

    fun openGenreSheet() {
        _uiState.value = _uiState.value.copy(
            isGenreSheetOpen = true,
            isPlatformSheetOpen = false,
            isLanguageSheetOpen = false
        )
    }

    fun closeGenreSheet() {
        _uiState.value = _uiState.value.copy(isGenreSheetOpen = false)
    }

    fun selectGenre(genre: ProviderCatalogGenre?) {
        searchDebounceJob?.cancel()
        _uiState.value = _uiState.value.copy(
            selectedGenre = genre,
            selectedPlatform = null,
            selectedLanguage = null,
            isGenreSheetOpen = false,
            query = "",
            isSearching = false,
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
        searchDebounceJob = viewModelScope.launch {
            delay(400)
            executeSearch(newQuery.trim())
        }
    }

    fun searchImmediately() {
        searchDebounceJob?.cancel()
        val q = _uiState.value.query.trim()
        if (q.isBlank()) {
            loadCatalog(reset = true)
        } else {
            executeSearch(q)
        }
    }

    fun clearSearch() {
        searchDebounceJob?.cancel()
        _uiState.value = _uiState.value.copy(
            query = "",
            isSearching = false,
            errorMessage = null
        )
        loadCatalog(reset = true)
    }

    private fun executeSearch(query: String) {
        activeLoadJob?.cancel()
        activeLoadJob = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                isSearching = true,
                isLoadingMore = false,
                errorMessage = null
            )
            try {
                val results = repository.searchHiStream(query).distinctBy { it.id }
                _uiState.value = _uiState.value.copy(
                    items = results,
                    isLoading = false,
                    isSearching = false,
                    hasNextPage = false,
                    errorMessage = if (results.isEmpty()) "No titles found on HiStream for '$query'" else null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isSearching = false,
                    errorMessage = e.message ?: "Failed to search HiStream"
                )
            }
        }
    }

    fun loadNextPage() {
        val current = _uiState.value
        if (current.isLoading || current.isLoadingMore || !current.hasNextPage || current.query.isNotBlank()) {
            return
        }
        loadCatalog(reset = false)
    }

    fun refresh() {
        if (_uiState.value.query.isNotBlank()) {
            searchImmediately()
        } else {
            loadCatalog(reset = true)
        }
    }

    private fun loadCatalog(reset: Boolean) {
        activeLoadJob?.cancel()
        activeLoadJob = viewModelScope.launch {
            val current = _uiState.value
            val targetPage = if (reset) 1 else current.currentPage + 1
            _uiState.value = if (reset) {
                current.copy(isLoading = true, isLoadingMore = false, errorMessage = null, items = emptyList())
            } else {
                current.copy(isLoadingMore = true, errorMessage = null)
            }

            try {
                val (newItems, hasMore) = repository.getHiStreamCatalog(
                    tabId = current.selectedTabId,
                    genre = current.selectedGenre,
                    platformKey = current.selectedPlatform?.key,
                    languageKey = current.selectedLanguage?.filterValue,
                    page = targetPage
                )
                val merged = if (reset) {
                    newItems.distinctBy { it.id }
                } else {
                    (_uiState.value.items + newItems).distinctBy { it.id }
                }
                _uiState.value = _uiState.value.copy(
                    items = merged,
                    currentPage = targetPage,
                    hasNextPage = hasMore,
                    isLoading = false,
                    isLoadingMore = false,
                    errorMessage = if (merged.isEmpty()) "No titles found in this category" else null
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    errorMessage = if (reset) (e.message ?: "Failed to load HiStream catalog") else null
                )
            }
        }
    }
}
