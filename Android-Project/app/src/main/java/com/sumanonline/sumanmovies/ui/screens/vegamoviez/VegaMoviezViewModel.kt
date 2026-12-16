package com.sumanonline.sumanmovies.ui.screens.vegamoviez

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.ui.components.BaseProviderCatalogViewModel
import com.sumanonline.sumanmovies.ui.components.ProviderCatalogTab

class VegaMoviezViewModel(
    private val repository: MediaRepository
) : BaseProviderCatalogViewModel() {

    override val tabs: List<ProviderCatalogTab> = listOf(
        ProviderCatalogTab("all", "All"),
        ProviderCatalogTab("web-series", "Web Series"),
        ProviderCatalogTab("anime-series", "Anime"),
        ProviderCatalogTab("dual-audio", "Dual Audio"),
        ProviderCatalogTab("bollywood", "Bollywood"),
        ProviderCatalogTab("hollywood", "Hollywood"),
        ProviderCatalogTab("2160p-uhd", "4K UHD")
    )

    init {
        initializeCatalog()
    }

    override suspend fun fetchGenres(): List<ProviderCatalogGenre> {
        return repository.getVegaMoviezGenres()
    }

    override suspend fun fetchCatalog(
        tabId: String,
        genre: ProviderCatalogGenre?,
        page: Int
    ): Pair<List<MediaItem>, Boolean> {
        return repository.getVegaMoviezCatalog(
            tabId = tabId,
            genre = genre,
            page = page
        )
    }

    override suspend fun performSearch(query: String): List<MediaItem> {
        return repository.searchVegaMoviez(query)
    }
}
