package com.sumanonline.sumanmovies.ui.screens.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.models.MediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.sumanonline.sumanmovies.data.download.DownloadProgress
import com.sumanonline.sumanmovies.data.local.entities.DownloadEntity
import com.sumanonline.sumanmovies.data.local.entities.FavoriteEntity
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class LibraryTab {
    FAVORITES,
    DOWNLOADS
}

@androidx.annotation.Keep
data class LibraryPlaylist(val id: String, val name: String, val titles: List<MediaItem>)

data class LibraryUiState(
    val selectedTab: LibraryTab = LibraryTab.FAVORITES,
    val favorites: List<FavoriteEntity> = emptyList(),
    val downloads: List<DownloadEntity> = emptyList(),
    val progressMap: Map<String, DownloadProgress> = emptyMap(),
    val playlists: List<LibraryPlaylist> = emptyList(),
    val playlistOwner: String? = null
)

class LibraryViewModel(private val repository: MediaRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()
    private val app = SumanMoviesApp.get()
    private val storage = app.getSharedPreferences("library_playlists", android.content.Context.MODE_PRIVATE)
    private val gson = Gson()
    private val writes = Dispatchers.IO.limitedParallelism(1)

    init {
        viewModelScope.launch {
            app.googleAuthManager.currentUser.collectLatest { user ->
                val key = user?.uid?.let { "user:$it" } ?: "guest"
                _uiState.value = _uiState.value.copy(playlistOwner = null, playlists = emptyList())
                val saved = withContext(writes) {
                    runCatching {
                        gson.fromJson(storage.getString(key, "[]"), Array<LibraryPlaylist>::class.java).toList()
                    }.getOrDefault(emptyList())
                }
                _uiState.value = _uiState.value.copy(playlistOwner = key, playlists = saved)
            }
        }
        observeFavorites()
        observeDownloads()
        observeProgress()
        startDownloadSync()
    }

    private fun observeFavorites() {
        viewModelScope.launch {
            repository.getFavoritesFlow().collectLatest { list ->
                _uiState.value = _uiState.value.copy(favorites = list)
            }
        }
    }

    private fun observeDownloads() {
        viewModelScope.launch {
            repository.getDownloadsFlow().collectLatest { list ->
                _uiState.value = _uiState.value.copy(downloads = list)
            }
        }
    }

    private fun observeProgress() {
        viewModelScope.launch {
            repository.getDownloadProgressFlow().collectLatest { map ->
                _uiState.value = _uiState.value.copy(progressMap = map)
            }
        }
    }

    private fun startDownloadSync() {
        viewModelScope.launch {
            while (isActive) {
                repository.syncDownloads()
                delay(3000)
            }
        }
    }

    fun selectTab(tab: LibraryTab) {
        _uiState.value = _uiState.value.copy(selectedTab = tab)
    }

    fun pauseDownload(download: DownloadEntity) {
        viewModelScope.launch {
            repository.pauseDownload(download.id)
        }
    }

    fun resumeDownload(download: DownloadEntity) {
        viewModelScope.launch {
            repository.resumeDownload(download.id)
        }
    }

    fun deleteDownload(download: DownloadEntity) {
        viewModelScope.launch {
            repository.deleteDownloadById(download.id)
        }
    }

    fun toggleFavorite(item: MediaItem) {
        viewModelScope.launch { repository.toggleFavorite(item) }
    }

    fun savePlaylists(owner: String, lists: List<LibraryPlaylist>) {
        if (owner != _uiState.value.playlistOwner) return
        _uiState.value = _uiState.value.copy(playlists = lists)
        viewModelScope.launch(writes) {
            storage.edit().putString(owner, gson.toJson(lists)).apply()
        }
    }
}
