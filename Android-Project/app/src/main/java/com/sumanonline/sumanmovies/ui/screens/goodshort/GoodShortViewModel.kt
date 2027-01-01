package com.sumanonline.sumanmovies.ui.screens.goodshort

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.SumanMoviesApp
import com.sumanonline.sumanmovies.data.local.entities.WatchHistoryEntity
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.remote.goodshort.GoodShortItem
import com.sumanonline.sumanmovies.data.remote.goodshort.GoodShortMobileClient
import com.sumanonline.sumanmovies.data.remote.goodshort.GoodShortSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

enum class GoodShortTab(val label: String) {
    ALL("All"),
    NEW_RELEASES("New Releases"),
    POPULAR("Popular")
}

data class GoodShortContinueEntry(
    val dramaSlug: String,
    val title: String,
    val coverUrl: String?,
    val episode: Int,
    val updatedAt: Long,
    val progressFraction: Float = 0f
)

data class GoodShortUiState(
    val selectedTab: GoodShortTab = GoodShortTab.ALL,
    val selectedCategory: ProviderCatalogGenre? = null,
    val activeSection: GoodShortSection? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val sections: List<GoodShortSection> = emptyList(),
    val categories: List<ProviderCatalogGenre> = emptyList(),
    val continueWatching: List<GoodShortContinueEntry> = emptyList(),
    val gridItems: List<GoodShortItem> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val error: String? = null
)

class GoodShortViewModel(application: Application) : AndroidViewModel(application) {
    private val client = GoodShortMobileClient()
    private val prefs = application.getSharedPreferences("goodshort_continue_prefs", Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        GoodShortUiState(continueWatching = loadContinueWatching())
    )
    val uiState: StateFlow<GoodShortUiState> = _uiState.asStateFlow()

    init {
        observeWatchHistory()
        loadHome()
    }

    private fun cleanHistoryTitle(raw: String): String {
        return raw
            .replace(Regex("^(?:poster|cover|thumbnail)(?:\\s*[:\\-|]\\s*|\\s+)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""(?i)\s*-\s*s\d+e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*s\d+e\d+.*$"""), "")
            .replace(Regex("""(?i)\s*-\s*episode\s*\d+.*$"""), "")
            .trim()
            .ifBlank { raw }
    }

    private fun mergeWithHistory(
        local: List<GoodShortContinueEntry>,
        history: List<WatchHistoryEntity>
    ): List<GoodShortContinueEntry> {
        val map = LinkedHashMap<String, GoodShortContinueEntry>()
        local.forEach { map[it.dramaSlug] = it }

        history.forEach { h ->
            val isGoodShort = h.mediaId.startsWith("goodshort:", ignoreCase = true) ||
                h.providerName.equals("goodshort", ignoreCase = true)
            if (!isGoodShort) return@forEach
            val slug = h.mediaId.substringAfter("goodshort:").trim().trim('/')
            if (slug.isBlank()) return@forEach
            val fraction = if (h.durationMs > 0L) {
                (h.positionMs.toFloat() / h.durationMs.toFloat()).coerceIn(0f, 1f)
            } else 0f
            val ep = h.episodeNumber.coerceAtLeast(1)
            val existing = map[slug]
            if (existing == null) {
                map[slug] = GoodShortContinueEntry(
                    dramaSlug = slug,
                    title = cleanHistoryTitle(h.title),
                    coverUrl = h.posterUrl,
                    episode = ep,
                    updatedAt = h.lastWatchedTimestamp,
                    progressFraction = fraction
                )
            } else if (h.lastWatchedTimestamp >= existing.updatedAt || ep > existing.episode) {
                map[slug] = existing.copy(
                    title = existing.title.ifBlank { cleanHistoryTitle(h.title) },
                    coverUrl = existing.coverUrl ?: h.posterUrl,
                    episode = maxOf(ep, if (h.lastWatchedTimestamp >= existing.updatedAt) ep else existing.episode),
                    updatedAt = maxOf(existing.updatedAt, h.lastWatchedTimestamp),
                    progressFraction = fraction
                )
            }
        }
        return map.values.sortedByDescending { it.updatedAt }.take(20)
    }

    private fun observeWatchHistory() {
        viewModelScope.launch {
            runCatching {
                SumanMoviesApp.get().database.watchHistoryDao().getAllHistory().collectLatest { history ->
                    val merged = mergeWithHistory(loadContinueWatching(), history)
                    _uiState.update { it.copy(continueWatching = merged) }
                }
            }
        }
    }

    private fun loadContinueWatching(): List<GoodShortContinueEntry> {
        val raw = prefs.getString("continue_watching", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val slug = o.optString("dramaSlug").trim()
                    if (slug.isBlank()) continue
                    add(
                        GoodShortContinueEntry(
                            dramaSlug = slug,
                            title = o.optString("title"),
                            coverUrl = o.optString("coverUrl").takeIf { it.isNotBlank() },
                            episode = o.optInt("episode", 1).coerceAtLeast(1),
                            updatedAt = o.optLong("updatedAt", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    fun recordWatched(item: GoodShortItem, episode: Int = 1) {
        val existing = loadContinueWatching().filterNot { it.dramaSlug == item.dramaSlug }.toMutableList()
        existing.add(
            0,
            GoodShortContinueEntry(
                dramaSlug = item.dramaSlug,
                title = item.title,
                coverUrl = item.coverUrl,
                episode = episode.coerceAtLeast(1),
                updatedAt = System.currentTimeMillis()
            )
        )
        val arr = JSONArray()
        existing.take(20).forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("dramaSlug", entry.dramaSlug)
                    put("title", entry.title)
                    put("coverUrl", entry.coverUrl.orEmpty())
                    put("episode", entry.episode)
                    put("updatedAt", entry.updatedAt)
                }
            )
        }
        prefs.edit().putString("continue_watching", arr.toString()).apply()
        _uiState.update { it.copy(continueWatching = loadContinueWatching()) }
    }

    fun refreshContinueWatching() {
        viewModelScope.launch {
            val local = loadContinueWatching()
            val history = withContext(Dispatchers.IO) {
                runCatching { SumanMoviesApp.get().database.watchHistoryDao().getAllHistoryList() }
                    .getOrDefault(emptyList())
            }
            _uiState.update { it.copy(continueWatching = mergeWithHistory(local, history)) }
        }
    }

    fun removeContinueWatching(dramaSlug: String) {
        val remaining = loadContinueWatching().filterNot { it.dramaSlug == dramaSlug }
        val arr = JSONArray()
        remaining.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("dramaSlug", entry.dramaSlug)
                    put("title", entry.title)
                    put("coverUrl", entry.coverUrl.orEmpty())
                    put("episode", entry.episode)
                    put("updatedAt", entry.updatedAt)
                }
            )
        }
        prefs.edit().putString("continue_watching", arr.toString()).apply()
        _uiState.update { s ->
            s.copy(continueWatching = s.continueWatching.filterNot { it.dramaSlug == dramaSlug })
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val mediaId = "goodshort:$dramaSlug"
                val dao = SumanMoviesApp.get().database.watchHistoryDao()
                dao.deleteContinueWatchingByMedia(mediaId, mediaId)
            }
        }
    }

    fun selectTab(tab: GoodShortTab) {
        _uiState.update {
            it.copy(
                selectedTab = tab,
                selectedCategory = null,
                activeSection = null,
                isSearchActive = false,
                searchQuery = "",
                page = 1,
                error = null
            )
        }
        when (tab) {
            GoodShortTab.ALL -> loadHome()
            GoodShortTab.NEW_RELEASES -> loadExplore(sort = "new", genre = null, reset = true)
            GoodShortTab.POPULAR -> loadExplore(sort = null, genre = null, reset = true)
        }
    }

    fun selectCategory(category: ProviderCatalogGenre) {
        _uiState.update {
            it.copy(
                selectedCategory = category,
                activeSection = null,
                isSearchActive = false,
                searchQuery = "",
                page = 1,
                error = null
            )
        }
        loadExplore(sort = null, genre = category.filterValue, reset = true)
    }

    fun openSection(section: GoodShortSection) {
        _uiState.update {
            it.copy(
                activeSection = section,
                selectedCategory = null,
                isSearchActive = false,
                searchQuery = "",
                gridItems = section.items,
                hasMore = false,
                error = null
            )
        }
    }

    fun closeSection() {
        _uiState.update { it.copy(activeSection = null, gridItems = emptyList()) }
    }

    fun updateSearchQuery(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
    }

    fun submitSearch() {
        val q = _uiState.value.searchQuery.trim()
        if (q.isBlank()) {
            selectTab(GoodShortTab.ALL)
            return
        }
        _uiState.update {
            it.copy(
                isSearchActive = true,
                activeSection = null,
                selectedCategory = null,
                isLoading = true,
                error = null
            )
        }
        viewModelScope.launch {
            val items = runCatching { client.search(q) }.getOrElse {
                _uiState.update { s -> s.copy(isLoading = false, error = "Search failed") }
                return@launch
            }
            _uiState.update { s ->
                s.copy(
                    gridItems = items,
                    hasMore = false,
                    isLoading = false,
                    error = if (items.isEmpty()) "No dramas found for \"$q\"" else null
                )
            }
        }
    }

    fun clearSearch() {
        _uiState.update { it.copy(searchQuery = "", isSearchActive = false) }
        selectTab(GoodShortTab.ALL)
    }

    fun refresh() {
        refreshContinueWatching()
        val st = _uiState.value
        when {
            st.isSearchActive && st.searchQuery.isNotBlank() -> submitSearch()
            st.selectedCategory != null -> loadExplore(sort = null, genre = st.selectedCategory.filterValue, reset = true)
            st.activeSection != null -> loadHome()
            st.selectedTab == GoodShortTab.ALL -> loadHome()
            st.selectedTab == GoodShortTab.NEW_RELEASES -> loadExplore(sort = "new", genre = null, reset = true)
            st.selectedTab == GoodShortTab.POPULAR -> loadExplore(sort = null, genre = null, reset = true)
        }
    }

    fun loadMore() {
        val st = _uiState.value
        if (st.isLoading || st.isLoadingMore || !st.hasMore || st.activeSection != null || st.isSearchActive) return
        when {
            st.selectedCategory != null -> loadExplore(sort = null, genre = st.selectedCategory.filterValue, reset = false)
            st.selectedTab == GoodShortTab.NEW_RELEASES -> loadExplore(sort = "new", genre = null, reset = false)
            st.selectedTab == GoodShortTab.POPULAR -> loadExplore(sort = null, genre = null, reset = false)
        }
    }

    private fun loadHome() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val feed = runCatching { client.fetchHomeFeed() }.getOrElse {
                _uiState.update { s -> s.copy(isLoading = false, error = "Failed to load GoodShort") }
                return@launch
            }
            _uiState.update { s ->
                s.copy(
                    sections = feed.sections,
                    categories = feed.categories.ifEmpty { s.categories },
                    isLoading = false,
                    error = if (feed.sections.isEmpty()) "No dramas found. Check GoodShort backend domain." else null
                )
            }
            refreshContinueWatching()
        }
    }

    private fun loadExplore(sort: String?, genre: String?, reset: Boolean) {
        val nextPage = if (reset) 1 else _uiState.value.page + 1
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = reset, isLoadingMore = !reset, error = if (reset) null else it.error) }
            val res = runCatching { client.fetchExplore(sort = sort, genre = genre, page = nextPage) }.getOrElse {
                _uiState.update { s -> s.copy(isLoading = false, isLoadingMore = false, error = "Failed to load dramas") }
                return@launch
            }
            _uiState.update { s ->
                val merged = if (reset) res.items else (s.gridItems + res.items).distinctBy { it.dramaSlug }
                s.copy(
                    gridItems = merged,
                    page = nextPage,
                    hasMore = res.hasMore,
                    isLoading = false,
                    isLoadingMore = false,
                    error = if (reset && merged.isEmpty()) "No dramas found in this category" else null
                )
            }
        }
    }
}
