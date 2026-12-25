package com.sumanonline.sumanmovies.ui.screens.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.StreamingServer
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal val genres = listOf("Action", "Adventure", "Animation", "Comedy", "Crime", "Documentary",
    "Drama", "Fantasy", "Horror", "Mystery", "Romance", "Science Fiction", "Family", "Thriller",
    "History", "Music", "Western", "War")
internal val providers = listOf(StreamingServer.HISTREAM, StreamingServer.HDHUB4U,
    StreamingServer.MOVIEBOX, StreamingServer.REANIME)
internal val sorts = listOf("Relevance", "Newest first", "Oldest first", "Highest rated", "Title A–Z")

internal data class SearchFilters(
    val type: String = "All",
    val genre: String? = null,
    val from: Int? = null,
    val to: Int? = null,
    val language: String? = null,
    val provider: StreamingServer? = null,
    val sort: String = sorts.first()
) : java.io.Serializable

internal data class SearchRow(val item: MediaItem, val sources: List<String>) {
    val kind = when {
        item.mediaType == MediaType.ANIME || (item.originalLanguage == "ja" && "Animation" in item.genres) -> "Anime"
        item.mediaType == MediaType.MOVIE -> "Movie"
        else -> "Series"
    }
}

internal data class CatalogUiState(
    val query: String = "",
    val history: List<String> = emptyList(),
    val filters: SearchFilters = SearchFilters(),
    val rows: List<SearchRow> = emptyList(),
    val loading: Boolean = true,
    val failed: Boolean = false
)

class CatalogViewModel(private val repository: MediaRepository) : ViewModel() {
    private val state = MutableStateFlow(CatalogUiState())
    internal val uiState = state.asStateFlow()
    private var job: Job? = null
    private var started = false
    private val catalogs = mutableMapOf<StreamingServer, List<MediaItem>>()

    private fun matches(a: MediaItem, b: MediaItem): Boolean {
        if ((a.mediaType == MediaType.MOVIE) != (b.mediaType == MediaType.MOVIE)) return false
        if (a.tmdbId != null && b.tmdbId != null) return a.tmdbId == b.tmdbId
        return !a.year.isNullOrBlank() && a.year == b.year && a.title.trim().equals(b.title.trim(), true)
    }

    private suspend fun catalog(server: StreamingServer): List<MediaItem> = when (server) {
        StreamingServer.HISTREAM -> repository.getHiStreamCatalog().first
        StreamingServer.HDHUB4U -> repository.getHDHub4uCatalog().first
        StreamingServer.MOVIEBOX -> repository.getMovieBoxCatalog().first
        StreamingServer.REANIME -> repository.getReAnimeCatalog().first
        else -> emptyList()
    }

    // Publish trending immediately. Provider catalog requests never block the first rows.
    private suspend fun enrichTrending() = coroutineScope {
        providers.filterNot { it in catalogs }.forEach { server ->
            launch {
                val items = try {
                    withTimeoutOrNull(10_000) { withContext(Dispatchers.IO) { catalog(server) } }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    null
                }
                ensureActive()
                if (!items.isNullOrEmpty()) {
                    catalogs[server] = items
                    state.update { current ->
                        current.copy(rows = current.rows.map { row ->
                            if (items.any { matches(row.item, it) })
                                row.copy(sources = (row.sources + server.displayName).distinct())
                            else row
                        })
                    }
                }
            }
        }
    }

    fun open() {
        history()
        if (!started) {
            started = true
            refresh()
        }
    }

    private fun history() = state.update { it.copy(history = repository.getSearchHistory()) }

    fun remove(term: String) {
        repository.removeSearchQuery(term)
        history()
    }

    fun clearHistory() {
        repository.clearSearchHistory()
        history()
    }

    fun query(text: String, submit: Boolean = false) {
        val clean = text.replace('\n', ' ').replace('\r', ' ')
        state.update { it.copy(query = clean) }
        refresh(debounce = !submit && clean.isNotBlank())
    }

    internal fun apply(filters: SearchFilters) {
        state.update { it.copy(filters = filters) }
        refresh()
    }

    fun refresh(debounce: Boolean = false) {
        job?.cancel()
        val query = state.value.query.trim()
        val filters = state.value.filters
        state.update { it.copy(loading = true, failed = false, rows = emptyList()) }
        job = viewModelScope.launch {
            if (debounce) delay(400)
            try {
                val snapshot = catalogs.toMap()
                val rows = withContext(Dispatchers.IO) { fetch(query, filters, snapshot) }
                ensureActive()
                if (query.length >= 2 && rows.isNotEmpty()) repository.addSearchQuery(query)
                state.update { it.copy(rows = rows, loading = false, history = repository.getSearchHistory(),
                    failed = rows.isEmpty() && query.isEmpty() && filters == SearchFilters()) }
                if (query.isEmpty() && filters == SearchFilters() && rows.isNotEmpty()) enrichTrending()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ensureActive()
                state.update { it.copy(loading = false, failed = true) }
            }
        }
    }

    private suspend fun fetch(
        query: String, filters: SearchFilters, snapshot: Map<StreamingServer, List<MediaItem>>
    ): List<SearchRow> {
        val provider = filters.provider
        val items = if (query.isEmpty() && provider != null) snapshot[provider] ?: catalog(provider) else when (provider) {
            StreamingServer.HISTREAM -> repository.searchHiStream(query)
            StreamingServer.HDHUB4U -> repository.searchHDHub4u(query)
            StreamingServer.MOVIEBOX -> repository.searchMovieBox(query)
            StreamingServer.REANIME -> repository.searchReAnime(query).first
            else -> when {
                query.isNotEmpty() -> repository.searchAll(query)
                filters.genre != null -> repository.getCategoryMedia("genre_" + filters.genre.lowercase().replace(' ', '_')).first
                filters.type == "Anime" -> repository.getTrendingAnime()
                filters.type == "Movies" -> repository.getTrendingMovies()
                filters.type == "Series" -> repository.getTrendingTv()
                else -> repository.getTrending()
            }
        }
        val metadata = if (provider != null && (filters.language != null || filters.genre != null)) {
            if (query.isNotEmpty()) repository.searchAll(query)
            else if (filters.genre != null) repository.getCategoryMedia("genre_" + filters.genre.lowercase().replace(' ', '_')).first
            else repository.getTrending()
        } else emptyList()
        val rows = items.distinctBy { it.id to it.mediaType }.map { original ->
            val match = metadata.firstOrNull { matches(original, it) }
            val item = if (match == null) original else original.copy(
                originalLanguage = original.originalLanguage ?: match.originalLanguage,
                genres = original.genres.ifEmpty { match.genres }
            )
            val episode = if (item.mediaType == MediaType.MOVIE) 0 else 1
            val sources = providers.filter { server ->
                server == provider || server.id.equals(item.provider, true) ||
                    snapshot[server]?.any { matches(item, it) } == true ||
                    repository.getCachedServerState(server, item.title, episode, episode, item.id, item.year) != null
            }.map { it.displayName }
            SearchRow(item, sources)
        }.filter { row ->
            val item = row.item
            val year = item.year?.take(4)?.toIntOrNull()
            val typeMatches = when (filters.type) {
                "Movies" -> item.mediaType == MediaType.MOVIE
                "Series" -> item.mediaType in listOf(MediaType.SERIES, MediaType.DRAMA)
                "Anime" -> row.kind == "Anime"
                else -> true
            }
            typeMatches && (filters.from == null || year != null && year >= filters.from) &&
                (filters.to == null || year != null && year <= filters.to) &&
                (filters.language == null || filters.language == item.originalLanguage) &&
                (filters.genre == null || (query.isEmpty() && provider == null) ||
                    item.genres.any { it.contains(filters.genre, true) ||
                        (filters.genre == "Science Fiction" && it.contains("Sci-Fi", true)) })
        }
        return when (filters.sort) {
            "Highest rated" -> rows.sortedByDescending { it.item.rating }
            "Newest first" -> rows.sortedByDescending { it.item.year?.take(4)?.toIntOrNull() }
            "Oldest first" -> rows.sortedBy { it.item.year?.take(4)?.toIntOrNull() ?: Int.MAX_VALUE }
            "Title A–Z" -> rows.sortedBy { it.item.title.lowercase() }
            else -> rows
        }
    }
}
