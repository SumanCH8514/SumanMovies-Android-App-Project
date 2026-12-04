package com.sumanonline.sumanmovies.ui.screens.fourkhdhub

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.ui.components.BaseProviderCatalogViewModel
import com.sumanonline.sumanmovies.ui.components.ProviderCatalogTab

class FourKHdHubViewModel(
    private val repository: MediaRepository
) : BaseProviderCatalogViewModel() {

    override val tabs: List<ProviderCatalogTab> = listOf(
        ProviderCatalogTab("all", "All"),
        ProviderCatalogTab("/category/2160p-HDR/", "2160p HDR"),
        ProviderCatalogTab("/category/movies/", "Movies"),
        ProviderCatalogTab("/category/series/", "Series"),
        ProviderCatalogTab("/category/hindi-movies/", "Hindi"),
        ProviderCatalogTab("/category/korean-series/", "Korean"),
        ProviderCatalogTab("/category/anime/", "Anime")
    )

    init {
        initializeCatalog()
    }

    override suspend fun fetchGenres(): List<ProviderCatalogGenre> {
        return repository.getFourKHdHubGenres()
    }

    override suspend fun fetchCatalog(
        tabId: String,
        genre: ProviderCatalogGenre?,
        page: Int
    ): Pair<List<MediaItem>, Boolean> {
        val categoryPath = genre?.filterValue ?: tabId.takeUnless { it == "all" }
        return repository.getFourKHdHubCatalog(
            categoryPath = categoryPath,
            page = page
        )
    }

    override suspend fun performSearch(query: String): List<MediaItem> {
        return repository.searchFourKHdHub(query)
    }
}
