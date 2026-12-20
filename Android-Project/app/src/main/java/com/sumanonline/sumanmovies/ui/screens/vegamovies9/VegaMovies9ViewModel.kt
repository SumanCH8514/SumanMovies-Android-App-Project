package com.sumanonline.sumanmovies.ui.screens.vegamovies9

import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.remote.histream.HiStreamPlatform
import com.sumanonline.sumanmovies.data.remote.vegamovies9.VegaMovies9Client
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.ui.components.BaseProviderCatalogViewModel
import com.sumanonline.sumanmovies.ui.components.ProviderCatalogTab
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class VegaMovies9ViewModel(repository: MediaRepository) : BaseProviderCatalogViewModel() {
    override val allowSparsePages = true
    override val tabs = listOf(
        ProviderCatalogTab("all", "All"),
        ProviderCatalogTab("movies", "Movies"),
        ProviderCatalogTab("series", "Series")
    )
    private val pages = linkedMapOf<Pair<String?, Int>, VegaMovies9Client.Page>()
    private var source = ""
    private var nextPage = 1
    internal val groups = MutableStateFlow(filters())
    internal val logos = MutableStateFlow<Map<String, HiStreamPlatform>>(emptyMap())

    init {
        initializeCatalog()
        viewModelScope.launch {
            logos.value = repository.getHiStreamPlatforms().associateBy { it.key }
        }
    }

    private fun filters(): Map<String, List<ProviderCatalogGenre>> {
        val tags = pages.values.flatMap { it.entries }.flatMap { it.tags }.toSet()
        return linkedMapOf(
            "Language" to tags.filter { it.startsWith("lang:") }.sorted()
                .map { ProviderCatalogGenre(it.substringAfter(':'), it) },
            "Providers" to VegaMovies9Client.platforms.filterKeys { "provider:$it" in tags }
                .map { (key, name) -> ProviderCatalogGenre(name, "provider:$key") },
            "Years" to pages.values.flatMap { it.years }.distinct().sortedDescending()
                .map { ProviderCatalogGenre(it, "year:$it") }
        )
    }

    override suspend fun fetchGenres() = emptyList<ProviderCatalogGenre>()

    override suspend fun fetchCatalog(
        tabId: String, genre: ProviderCatalogGenre?, page: Int
    ): Pair<List<MediaItem>, Boolean> {
        val base = VegaMovies9Client.base()
        currentCoroutineContext().ensureActive()
        if (source != base.toString()) {
            pages.clear()
            source = base.toString()
        }
        val tag = genre?.filterValue
        val year = tag?.takeIf { it.startsWith("year:") }?.substringAfter(':')
        var number = if (page == 1 || pages.isEmpty()) 1 else nextPage
        val start = number
        var more: Boolean
        var matches: List<MediaItem>
        do {
            val key = year to number
            val result = pages[key] ?: VegaMovies9Client.page(base, number, year)
            currentCoroutineContext().ensureActive()
            pages[key] = result
            if (pages.size > 64) pages.remove(pages.keys.first())
            matches = result.entries.filter {
                when {
                    year != null -> true
                    tag != null -> tag in it.tags
                    tabId == "movies" -> it.item.mediaType == MediaType.MOVIE
                    tabId == "series" -> it.item.mediaType == MediaType.SERIES
                    else -> true
                }
            }.map { it.item }
            more = result.more && result.entries.isNotEmpty()
            number++
            // Bound network work for sparse tags while allowing cached pages to be scanned.
        } while (matches.isEmpty() && more && (number - start < 5 || (year to number) in pages))
        groups.value = filters()
        nextPage = number
        return matches to more
    }

    override fun refresh() {
        if (uiState.value.query.isBlank()) pages.clear()
        super.refresh()
    }

    override suspend fun performSearch(query: String): List<MediaItem> =
        pages.values.flatMap { it.entries }.map { it.item }
            .filter { it.title.contains(query, ignoreCase = true) }
}
