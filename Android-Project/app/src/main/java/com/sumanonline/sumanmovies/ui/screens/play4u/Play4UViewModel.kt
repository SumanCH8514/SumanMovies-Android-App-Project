package com.sumanonline.sumanmovies.ui.screens.play4u

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.remote.play4u.Play4UPlatform
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class Play4UFilterTab(val label: String, val type: String?, val industry: String?, val lang: String?) {
    ALL("All", null, null, null),
    MOVIES("Movies", "movie", null, null),
    SERIES("Series", "series", null, null),
    HOLLYWOOD("Hollywood", null, "hollywood", null),
    BOLLYWOOD("Bollywood", null, "bollywood", null)
}

data class Play4UUiState(
    val selectedTab: Play4UFilterTab = Play4UFilterTab.ALL,
    val selectedPlatform: Play4UPlatform? = null,
    val selectedLanguage: ProviderCatalogGenre? = null,
    val selectedGenre: ProviderCatalogGenre? = null,
    val availablePlatforms: List<Play4UPlatform> = emptyList(),
    val availableLanguages: List<ProviderCatalogGenre> = emptyList(),
    val availableGenres: List<ProviderCatalogGenre> = emptyList(),
    val isPlatformSheetOpen: Boolean = false,
    val isLanguageSheetOpen: Boolean = false,
    val isGenreSheetOpen: Boolean = false,
    val query: String = "",
    val items: List<MediaItem> = emptyList(),
    val isLoading: Boolean = false,
    val isSearching: Boolean = false,
    val totalCount: Int = 0,
    val currentPage: Int = 1,
    val hasMore: Boolean = true,
    val errorMessage: String? = null
)

class Play4UViewModel(
    private val repository: MediaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(Play4UUiState())
    val uiState: StateFlow<Play4UUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private val debounceDelayMs: Long = 1000L

    init {
        _uiState.value = _uiState.value.copy(
            availablePlatforms = repository.getPlay4UPlatforms(),
            availableLanguages = repository.getPlay4ULanguages(),
            availableGenres = repository.getPlay4UGenres()
        )
        loadCatalog(page = 1)
    }

    fun selectTab(tab: Play4UFilterTab) {
        val current = _uiState.value
        if (tab == Play4UFilterTab.ALL) {
            if (current.selectedTab == tab &&
                current.selectedPlatform == null &&
                current.selectedLanguage == null &&
                current.selectedGenre == null &&
                current.query.isBlank() &&
                current.items.isNotEmpty()
            ) {
                return
            }
            _uiState.value = current.copy(
                selectedTab = tab,
                selectedPlatform = null,
                selectedLanguage = null,
                selectedGenre = null,
                query = "",
                isSearching = false,
                currentPage = 1,
                items = emptyList()
            )
        } else {
            if (current.selectedTab == tab && current.query.isBlank() && current.items.isNotEmpty()) return
            _uiState.value = current.copy(
                selectedTab = tab,
                query = "",
                isSearching = false,
                currentPage = 1,
                items = emptyList()
            )
        }
        loadCatalog(page = 1)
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

    fun selectPlatform(platform: Play4UPlatform?) {
        _uiState.value = _uiState.value.copy(
            selectedPlatform = platform,
            isPlatformSheetOpen = false,
            query = "",
            isSearching = false,
            currentPage = 1,
            items = emptyList()
        )
        loadCatalog(page = 1)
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
        _uiState.value = _uiState.value.copy(
            selectedLanguage = language,
            isLanguageSheetOpen = false,
            query = "",
            isSearching = false,
            currentPage = 1,
            items = emptyList()
        )
        loadCatalog(page = 1)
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
        _uiState.value = _uiState.value.copy(
            selectedGenre = genre,
            isGenreSheetOpen = false,
            query = "",
            isSearching = false,
            currentPage = 1,
            items = emptyList()
        )
        loadCatalog(page = 1)
    }

    fun onQueryChange(newQuery: String) {
        _uiState.value = _uiState.value.copy(query = newQuery)
        searchJob?.cancel()

        if (newQuery.isBlank()) {
            _uiState.value = _uiState.value.copy(isSearching = false)
            loadCatalog(page = 1)
            return
        }

        searchJob = viewModelScope.launch {
            delay(debounceDelayMs)
            executeSearch(newQuery.trim())
        }
    }

    fun searchImmediately(overrideQuery: String? = null) {
        val targetQuery = (overrideQuery ?: _uiState.value.query).trim()
        if (targetQuery.isBlank()) return
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(query = targetQuery)
        searchJob = viewModelScope.launch {
            executeSearch(targetQuery)
        }
    }

    private suspend fun executeSearch(query: String) {
        _uiState.value = _uiState.value.copy(isSearching = true)
        try {
            val results = repository.searchPlay4U(query).distinctBy { it.id }
            _uiState.value = _uiState.value.copy(
                items = results,
                totalCount = results.size,
                isSearching = false,
                errorMessage = if (results.isEmpty()) "No titles found on Play4U for '$query'" else null
            )
        } catch (e: Exception) {
            _uiState.value = _uiState.value.copy(
                isSearching = false,
                errorMessage = e.message ?: "Failed to search Play4U"
            )
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(query = "", isSearching = false)
        loadCatalog(page = 1)
    }

    fun loadNextPage() {
        if (_uiState.value.isLoading || !_uiState.value.hasMore || _uiState.value.query.isNotBlank()) return
        val nextPage = _uiState.value.currentPage + 1
        loadCatalog(page = nextPage, append = true)
    }

    fun refresh() {
        if (_uiState.value.query.isNotBlank()) {
            searchImmediately(_uiState.value.query)
        } else {
            loadCatalog(page = 1)
        }
    }

    private fun loadCatalog(
        page: Int = 1,
        append: Boolean = false
    ) {
        val snapshot = _uiState.value
        val tab = snapshot.selectedTab
        val langParam = snapshot.selectedLanguage?.filterValue ?: tab.lang
        val genreParam = snapshot.selectedGenre?.filterValue
        val tagParam = snapshot.selectedPlatform?.key

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isLoading = true,
                errorMessage = null
            )
            try {
                val (newItems, found) = repository.getPlay4UCatalog(
                    type = tab.type,
                    industry = tab.industry,
                    lang = langParam,
                    genre = genreParam,
                    tag = tagParam,
                    page = page
                )
                val combined = (if (append) _uiState.value.items + newItems else newItems).distinctBy { it.id }
                _uiState.value = _uiState.value.copy(
                    items = combined,
                    totalCount = found,
                    currentPage = page,
                    hasMore = newItems.isNotEmpty() && combined.size < found,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = e.message ?: "Failed to load Play4U catalog"
                )
            }
        }
    }
}
