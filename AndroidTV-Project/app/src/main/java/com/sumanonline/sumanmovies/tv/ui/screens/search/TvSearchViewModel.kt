package com.sumanonline.sumanmovies.tv.ui.screens.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.tv.data.models.MediaItem
import com.sumanonline.sumanmovies.tv.data.repository.MediaRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class TvSearchUiState(
    val query: String = "",
    val results: List<MediaItem> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val recentSearches: List<String> = emptyList()
) {
    val quickGenres: List<String>
        get() = listOf("Action", "Thriller", "Comedy", "Sci-Fi", "K-Drama", "Anime", "Horror", "Crime")
}

class TvSearchViewModel(
    private val repository: MediaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        TvSearchUiState(recentSearches = repository.getSearchHistory())
    )
    val uiState: StateFlow<TvSearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    fun onQueryChange(newQuery: String) {
        _uiState.value = _uiState.value.copy(query = newQuery)
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            _uiState.value = _uiState.value.copy(
                results = emptyList(),
                isLoading = false,
                errorMessage = null
            )
            return
        }
        searchJob = viewModelScope.launch {
            delay(400L)
            executeSearch(newQuery.trim())
        }
    }

    fun submitQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        _uiState.value = _uiState.value.copy(query = trimmed)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeSearch(trimmed)
        }
    }

    fun clearQuery() {
        searchJob?.cancel()
        _uiState.value = _uiState.value.copy(
            query = "",
            results = emptyList(),
            isLoading = false,
            errorMessage = null
        )
    }

    private suspend fun executeSearch(query: String) {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
        runCatching {
            repository.addSearchQuery(query)
            repository.searchAll(query)
        }.onSuccess { items ->
            _uiState.value = _uiState.value.copy(
                results = items.distinctBy { it.id },
                isLoading = false,
                recentSearches = repository.getSearchHistory(),
                errorMessage = if (items.isEmpty()) "No matches found for \"$query\"" else null
            )
        }.onFailure { err ->
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                errorMessage = err.message ?: "Search failed"
            )
        }
    }
}
