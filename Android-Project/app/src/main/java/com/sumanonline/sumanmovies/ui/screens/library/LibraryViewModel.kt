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
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonBookmark
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonReadingStore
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
    val mangaBookmarks: List<BaeToonBookmark> = emptyList(),
    val downloads: List<DownloadEntity> = emptyList(),
    val progressMap: Map<String, DownloadProgress> = emptyMap(),
    val playlists: List<LibraryPlaylist> = emptyList(),
    val playlistOwner: String? = null
)

class LibraryViewModel(private val repository: MediaRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()
    private val app = SumanMoviesApp.get()
    private val mangaStore = BaeToonReadingStore(app)
    private val mangaDexStore = BaeToonReadingStore(app, prefsName = "mangadex_reader_prefs", providerId = "mangadex")
    private val comicLandStore = BaeToonReadingStore(app, prefsName = "comicland_reader_prefs", providerId = "comicland")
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
        refreshMangaBookmarks()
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

    fun refreshMangaBookmarks() {
        val combined = (mangaStore.getBookmarkItems() + mangaDexStore.getBookmarkItems() + comicLandStore.getBookmarkItems())
            .sortedByDescending { it.savedAt }
        _uiState.value = _uiState.value.copy(mangaBookmarks = combined)
    }

    fun removeMangaBookmark(seriesSlugPath: String, provider: String = "baetoon") {
        when (provider) {
            "mangadex" -> mangaDexStore.toggleBookmark(seriesSlugPath)
            "comicland" -> comicLandStore.toggleBookmark(seriesSlugPath)
            else -> mangaStore.toggleBookmark(seriesSlugPath)
        }
        refreshMangaBookmarks()
    }

    fun playlistArtwork(item: MediaItem): String? {
        val cached = repository.getCachedItem(item.id)
        return item.backdropUrl?.takeIf { it.isNotBlank() }
            ?: cached?.backdropUrl?.takeIf { it.isNotBlank() }
            ?: item.posterUrl ?: cached?.posterUrl
    }

    fun updatePlaylist(owner: String, id: String?, change: LibraryPlaylist?) {
        val current = _uiState.value
        if (owner != current.playlistOwner) return
        val lists = current.playlists.toMutableList()
        val index = lists.indexOfFirst { it.id == id }
        if (id != null && index < 0) return
        if (change == null) {
            if (index < 0) return
            lists.removeAt(index)
        } else {
            val name = change.name.trim()
            if (name.isEmpty() || name.length > 80 ||
                lists.any { it.id != id && it.name.equals(name, ignoreCase = true) }) return
            val updated = change.copy(name = name, titles = change.titles.distinctBy { it.id })
            if (id == null) lists.add(updated) else lists[index] = updated.copy(id = id)
        }
        _uiState.value = current.copy(playlists = lists)
        viewModelScope.launch(writes) {
            storage.edit().putString(owner, gson.toJson(lists)).apply()
        }
    }
}
