package com.sumanonline.sumanmovies.ui.screens.dramachi

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.ui.components.BaseProviderCatalogViewModel
import com.sumanonline.sumanmovies.ui.components.ProviderCatalogTab

class DramachiViewModel(
    private val repository: MediaRepository
) : BaseProviderCatalogViewModel() {

    override val tabs: List<ProviderCatalogTab> = listOf(
        ProviderCatalogTab("all", "All"),
        ProviderCatalogTab("k-drama", "K-Drama"),
        ProviderCatalogTab("c-drama", "C-Drama"),
        ProviderCatalogTab("drama", "Drama"),
        ProviderCatalogTab("series", "Series"),
        ProviderCatalogTab("movies", "Movies"),
        ProviderCatalogTab("hollywood", "Hollywood"),
        ProviderCatalogTab("bollywood", "Bollywood")
    )

    init {
        initializeCatalog()
    }

    override suspend fun fetchGenres(): List<ProviderCatalogGenre> {
        return repository.getDramachiGenres()
    }

    override suspend fun fetchCatalog(
        tabId: String,
        genre: ProviderCatalogGenre?,
        page: Int
    ): Pair<List<MediaItem>, Boolean> {
        val (contentFilter, genreFilter) = when {
            genre != null && genre.filterValue.startsWith("filter:") ->
                genre.filterValue.removePrefix("filter:") to null
            genre != null ->
                "all" to genre.filterValue
            else ->
                tabId to null
        }
        return repository.getDramachiCatalog(
            contentFilter = contentFilter,
            genreFilter = genreFilter,
            page = page
        )
    }

    override suspend fun performSearch(query: String): List<MediaItem> {
        return repository.searchDramachi(query)
    }
}
