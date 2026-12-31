package com.sumanonline.sumanmovies.ui.screens.baetoon

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonCard
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonChapterPages
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonGenre
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonHomeFeed
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonMobileClient
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonPage
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonReadingProgress
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonReadingStore
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonSeriesDetails
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Job
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonOffline
import com.sumanonline.sumanmovies.data.remote.baetoon.MangaCatalogClient

enum class BaeToonFilter(val label: String) {
    ALL("All"),
    LATEST("Latest"),
    ACTION("Action"),
    FANTASY("Fantasy"),
    ROMANCE("Romance")
}

data class BaeToonUiState(
    val selectedFilter: BaeToonFilter = BaeToonFilter.ALL,
    val selectedCustomTab: BaeToonGenre? = null,
    val customTabs: List<BaeToonGenre> = emptyList(),
    val selectedGenre: BaeToonGenre? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val homeFeed: BaeToonHomeFeed = BaeToonHomeFeed(emptyList(), emptyList(), emptyList()),
    val gridItems: List<BaeToonCard> = emptyList(),
    val genres: List<BaeToonGenre> = emptyList(),
    val continueReading: List<BaeToonReadingProgress> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null
)

data class BaeToonDetailsUiState(
    val isLoading: Boolean = false,
    val details: BaeToonSeriesDetails? = null,
    val readChapterIds: Set<String> = emptySet(),
    val isBookmarked: Boolean = false,
    val resumeProgress: BaeToonReadingProgress? = null,
    val error: String? = null
)

data class BaeToonReaderUiState(
    val isLoading: Boolean = false,
    val requestedId: String = "",
    val initialPage: Int = 0,
    val data: BaeToonChapterPages? = null,
    val error: String? = null
)

open class BaeToonViewModel(
    application: Application,
    private val client: MangaCatalogClient,
    private val store: BaeToonReadingStore,
    private val offline: BaeToonOffline,
    private val providerName: String = "BaeToon"
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        client = BaeToonMobileClient(),
        store = BaeToonReadingStore(application),
        offline = BaeToonOffline(application),
        providerName = "BaeToon"
    )

    private val _uiState = MutableStateFlow(
        BaeToonUiState(
            customTabs = client.customTabs(),
            continueReading = store.getContinueReading()
        )
    )
    val uiState: StateFlow<BaeToonUiState> = _uiState.asStateFlow()

    private val _detailsState = MutableStateFlow(BaeToonDetailsUiState())
    val detailsState: StateFlow<BaeToonDetailsUiState> = _detailsState.asStateFlow()

    private val _readerState = MutableStateFlow(BaeToonReaderUiState())
    val readerState: StateFlow<BaeToonReaderUiState> = _readerState.asStateFlow()

    private var detailsJob: Job? = null
    private var readerJob: Job? = null
    private val _downloads = MutableStateFlow<Map<String, String>>(emptyMap())
    val downloads = _downloads.asStateFlow()

    fun downloadChapter(id: String) {
        val book = _detailsState.value.details ?: return
        val chapter = book.chapters.firstOrNull { it.id == id } ?: return
        if (_downloads.value[id] in listOf("saved", "busy")) return
        _downloads.update { it + (id to "busy") }
        viewModelScope.launch {
            val result = runCatching {
                offline.save(checkNotNull(client.fetchChapterPages(id)), book, chapter)
            }
            ensureActive()
            _downloads.update { it + (id to if (result.isSuccess) "saved" else "failed") }
        }
    }

    init {
        viewModelScope.launch {
            val saved = offline.ids()
            _downloads.update { it + saved.associateWith { "saved" } }
        }
        loadHome()
    }

    fun refreshContinueReading() {
        _uiState.update { it.copy(continueReading = store.getContinueReading()) }
    }

    fun selectFilter(filter: BaeToonFilter) {
        _uiState.update {
            it.copy(
                selectedFilter = filter,
                selectedCustomTab = null,
                selectedGenre = null,
                isSearchActive = false,
                searchQuery = "",
                page = 1,
                error = null
            )
        }
        when (filter) {
            BaeToonFilter.ALL -> loadHome()
            BaeToonFilter.LATEST -> loadLatest(reset = true)
            BaeToonFilter.ACTION -> loadGenre(BaeToonGenre("Action", "action"), reset = true)
            BaeToonFilter.FANTASY -> loadGenre(BaeToonGenre("Fantasy", "fantasy"), reset = true)
            BaeToonFilter.ROMANCE -> loadGenre(BaeToonGenre("Romance", "romance"), reset = true)
        }
    }

    fun selectCustomTab(tab: BaeToonGenre) {
        _uiState.update {
            it.copy(
                selectedCustomTab = tab,
                selectedGenre = null,
                isSearchActive = false,
                searchQuery = "",
                page = 1,
                error = null
            )
        }
        loadCustomTab(tab, reset = true)
    }

    fun selectGenre(genre: BaeToonGenre) {
        _uiState.update {
            it.copy(
                selectedCustomTab = null,
                selectedGenre = genre,
                isSearchActive = false,
                searchQuery = "",
                page = 1,
                error = null
            )
        }
        loadGenre(genre, reset = true)
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun submitSearch() {
        val q = _uiState.value.searchQuery.trim()
        if (q.isBlank()) {
            selectFilter(BaeToonFilter.ALL)
            return
        }
        _uiState.update {
            it.copy(
                isSearchActive = true,
                selectedCustomTab = null,
                selectedGenre = null,
                page = 1,
                error = null
            )
        }
        loadSearch(q, reset = true)
    }

    fun clearSearch() {
        _uiState.update { it.copy(searchQuery = "", isSearchActive = false) }
        selectFilter(BaeToonFilter.ALL)
    }

    fun refresh() {
        refreshContinueReading()
        val st = _uiState.value
        when {
            st.isSearchActive && st.searchQuery.isNotBlank() -> loadSearch(st.searchQuery.trim(), reset = true)
            st.selectedGenre != null -> loadGenre(st.selectedGenre, reset = true)
            st.selectedCustomTab != null -> loadCustomTab(st.selectedCustomTab, reset = true)
            st.selectedFilter == BaeToonFilter.ALL -> loadHome()
            st.selectedFilter == BaeToonFilter.LATEST -> loadLatest(reset = true)
            st.selectedFilter == BaeToonFilter.ACTION -> loadGenre(BaeToonGenre("Action", "action"), reset = true)
            st.selectedFilter == BaeToonFilter.FANTASY -> loadGenre(BaeToonGenre("Fantasy", "fantasy"), reset = true)
            st.selectedFilter == BaeToonFilter.ROMANCE -> loadGenre(BaeToonGenre("Romance", "romance"), reset = true)
        }
    }

    fun loadMore() {
        val st = _uiState.value
        if (st.isLoading || st.isLoadingMore || !st.hasMore) return
        when {
            st.isSearchActive && st.searchQuery.isNotBlank() -> loadSearch(st.searchQuery.trim(), reset = false)
            st.selectedGenre != null -> loadGenre(st.selectedGenre, reset = false)
            st.selectedCustomTab != null -> loadCustomTab(st.selectedCustomTab, reset = false)
            st.selectedFilter == BaeToonFilter.LATEST -> loadLatest(reset = false)
            st.selectedFilter == BaeToonFilter.ACTION -> loadGenre(BaeToonGenre("Action", "action"), reset = false)
            st.selectedFilter == BaeToonFilter.FANTASY -> loadGenre(BaeToonGenre("Fantasy", "fantasy"), reset = false)
            st.selectedFilter == BaeToonFilter.ROMANCE -> loadGenre(BaeToonGenre("Romance", "romance"), reset = false)
        }
    }

    private fun loadCustomTab(tab: BaeToonGenre, reset: Boolean) {
        val nextPage = if (reset) 1 else _uiState.value.page + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = reset, isLoadingMore = !reset, error = if (reset) null else it.error) }
            val res = runCatching { client.fetchByTab(tab.slug, nextPage) }.getOrNull()
                ?: BaeToonPage(emptyList(), false)
            _uiState.update { s ->
                val merged = if (reset) res.items else (s.gridItems + res.items).distinctBy { it.slugPath }
                s.copy(
                    gridItems = merged,
                    page = nextPage,
                    hasMore = res.hasMore,
                    isLoading = false,
                    isLoadingMore = false,
                    error = if (reset && merged.isEmpty()) "No titles found in ${tab.name}" else null
                )
            }
        }
    }

    private fun loadHome() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val feed = runCatching { client.fetchHomeFeed() }.getOrElse {
                _uiState.update { s -> s.copy(isLoading = false, error = "Failed to load $providerName feed") }
                return@launch
            }
            _uiState.update { s ->
                s.copy(
                    homeFeed = feed,
                    genres = feed.genres.ifEmpty { s.genres },
                    continueReading = store.getContinueReading(),
                    isLoading = false,
                    error = if (feed.trending.isEmpty() && feed.latest.isEmpty()) {
                        "No titles found. Make sure BaeToon is added to the backend API domains."
                    } else null
                )
            }
        }
    }

    private fun loadLatest(reset: Boolean) {
        val nextPage = if (reset) 1 else _uiState.value.page + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = reset, isLoadingMore = !reset, error = if (reset) null else it.error) }
            val res = runCatching { client.fetchLatest(nextPage) }.getOrElse {
                _uiState.update { s -> s.copy(isLoading = false, isLoadingMore = false, error = "Failed to load latest updates") }
                return@launch
            }
            _uiState.update { s ->
                val merged = if (reset) res.items else (s.gridItems + res.items).distinctBy { it.slugPath }
                s.copy(
                    gridItems = merged,
                    page = nextPage,
                    hasMore = res.hasMore,
                    isLoading = false,
                    isLoadingMore = false,
                    error = if (reset && merged.isEmpty()) "No titles found" else null
                )
            }
        }
    }

    private fun loadGenre(genre: BaeToonGenre, reset: Boolean) {
        val nextPage = if (reset) 1 else _uiState.value.page + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = reset, isLoadingMore = !reset, error = if (reset) null else it.error) }
            val res = runCatching { client.fetchByGenre(genre.slug, nextPage) }.getOrElse {
                _uiState.update { s -> s.copy(isLoading = false, isLoadingMore = false, error = "Failed to load ${genre.name}") }
                return@launch
            }
            _uiState.update { s ->
                val merged = if (reset) res.items else (s.gridItems + res.items).distinctBy { it.slugPath }
                s.copy(
                    gridItems = merged,
                    page = nextPage,
                    hasMore = res.hasMore,
                    isLoading = false,
                    isLoadingMore = false,
                    error = if (reset && merged.isEmpty()) "No titles found in ${genre.name}" else null
                )
            }
        }
    }

    private fun loadSearch(query: String, reset: Boolean) {
        val nextPage = if (reset) 1 else _uiState.value.page + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = reset, isLoadingMore = !reset, error = if (reset) null else it.error) }
            val res = runCatching { client.search(query, nextPage) }.getOrElse {
                _uiState.update { s -> s.copy(isLoading = false, isLoadingMore = false, error = "Search failed") }
                return@launch
            }
            _uiState.update { s ->
                val merged = if (reset) res.items else (s.gridItems + res.items).distinctBy { it.slugPath }
                s.copy(
                    gridItems = merged,
                    page = nextPage,
                    hasMore = res.hasMore,
                    isLoading = false,
                    isLoadingMore = false,
                    error = if (reset && merged.isEmpty()) "No results for \"$query\"" else null
                )
            }
        }
    }

    fun loadSeriesDetails(slugPath: String) {
        detailsJob?.cancel()
        _detailsState.value = BaeToonDetailsUiState(isLoading = true, isBookmarked = slugPath in store.getBookmarks())
        detailsJob = viewModelScope.launch {
            val details = runCatching { client.fetchSeriesDetails(slugPath) }.getOrNull()
                ?: offline.localSeries(slugPath)
            ensureActive()
            val bookmarks = store.getBookmarks()
            val resolvedSlug = details?.slugPath ?: slugPath
            if (details != null && bookmarks.contains(resolvedSlug)) {
                store.upsertBookmarkMeta(resolvedSlug, details.title, details.coverUrl, details.status)
            }
            val readIds = store.getReadChapterIds()
            val resume = store.getContinueReading().firstOrNull { it.seriesSlugPath == slugPath }
            _detailsState.update {
                BaeToonDetailsUiState(
                    isLoading = false,
                    details = details,
                    readChapterIds = readIds,
                    isBookmarked = bookmarks.contains(resolvedSlug),
                    resumeProgress = resume,
                    error = if (details == null) "Failed to load series details" else null
                )
            }
        }
    }

    fun toggleBookmark(slugPath: String) {
        val details = _detailsState.value.details?.takeIf {
            it.slugPath == slugPath || it.slugPath == "/$slugPath"
        }
        val added = store.toggleBookmark(
            seriesSlugPath = slugPath,
            title = details?.title,
            coverUrl = details?.coverUrl,
            status = details?.status
        )
        _detailsState.update { it.copy(isBookmarked = added) }
    }

    fun loadChapterPages(chapterIdOrUrl: String) {
        readerJob?.cancel()
        val id = chapterIdOrUrl.substringBefore('?').trimEnd('/').substringAfterLast('/')
        _readerState.value = BaeToonReaderUiState(isLoading = true, requestedId = id)
        readerJob = viewModelScope.launch {
            val pages = offline.read(id) ?: runCatching { client.fetchChapterPages(chapterIdOrUrl) }.getOrNull()
            ensureActive()
            _readerState.update {
                BaeToonReaderUiState(
                    isLoading = false,
                    requestedId = id,
                    initialPage = store.pageFor(id),
                    data = pages,
                    error = if (pages == null || pages.pages.isEmpty()) "Failed to load chapter pages" else null
                )
            }
        }
    }

    fun saveReadingProgress(
        seriesSlugPath: String,
        title: String,
        coverUrl: String?,
        chapterId: String,
        chapterLabel: String,
        pageIndex: Int,
        totalPages: Int
    ) {
        if (seriesSlugPath.isBlank() || totalPages <= 0) return
        store.saveProgress(
            BaeToonReadingProgress(
                seriesSlugPath = seriesSlugPath,
                title = title,
                coverUrl = coverUrl,
                lastChapterId = chapterId,
                lastChapterLabel = chapterLabel,
                lastPageIndex = pageIndex,
                totalPages = totalPages,
                updatedAt = System.currentTimeMillis()
            )
        )
        val entries = store.getContinueReading()
        _uiState.update { it.copy(continueReading = entries) }
        _detailsState.update {
            it.copy(
                readChapterIds = store.getReadChapterIds(),
                resumeProgress = entries.firstOrNull { r -> r.seriesSlugPath == seriesSlugPath }
            )
        }
    }
}
