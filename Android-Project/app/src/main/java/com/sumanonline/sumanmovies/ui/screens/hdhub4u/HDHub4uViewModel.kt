package com.sumanonline.sumanmovies.ui.screens.hdhub4u

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.ui.components.BaseProviderCatalogViewModel
import com.sumanonline.sumanmovies.ui.components.ProviderCatalogTab

class HDHub4uViewModel(
    private val repository: MediaRepository
) : BaseProviderCatalogViewModel() {

    override val tabs: List<ProviderCatalogTab> = listOf(
        ProviderCatalogTab("all", "All"),
        ProviderCatalogTab("WEB-Series", "Series"),
        ProviderCatalogTab("BollyWood", "Bollywood"),
        ProviderCatalogTab("HollyWood", "Hollywood"),
        ProviderCatalogTab("South Hindi Movies", "South Hindi"),
        ProviderCatalogTab("Dual Audio", "Dual Audio"),
        ProviderCatalogTab("Hindi Dubbed", "Hindi Dubbed")
    )

    init {
        initializeCatalog()
    }

    override suspend fun fetchGenres(): List<ProviderCatalogGenre> {
        return repository.getHDHub4uGenres()
    }

    override suspend fun fetchCatalog(
        tabId: String,
        genre: ProviderCatalogGenre?,
        page: Int
    ): Pair<List<MediaItem>, Boolean> {
        val categoryFilter = genre?.filterValue ?: tabId.takeUnless { it == "all" }
        val (items, totalPages) = repository.getHDHub4uCatalog(
            categoryFilter = categoryFilter,
            sortBy = "sort_by_date:desc",
            page = page,
            limit = 24
        )
        return items to (page < totalPages)
    }

    override suspend fun performSearch(query: String): List<MediaItem> {
        return repository.searchHDHub4u(query)
    }
}
