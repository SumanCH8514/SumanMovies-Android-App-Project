package com.sumanonline.sumanmovies.ui.screens.histream

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.ui.components.BaseProviderCatalogViewModel
import com.sumanonline.sumanmovies.ui.components.ProviderCatalogTab

class HiStreamViewModel(
    private val repository: MediaRepository
) : BaseProviderCatalogViewModel() {

    override val tabs: List<ProviderCatalogTab> = listOf(
        ProviderCatalogTab("all", "All"),
        ProviderCatalogTab("list:v:latest", "Hollywood"),
        ProviderCatalogTab("list:r:latest", "Bollywood"),
        ProviderCatalogTab("list:v:netflix", "Netflix"),
        ProviderCatalogTab("list:v:prime", "Prime Video"),
        ProviderCatalogTab("list:v:hotstar", "JioHotstar"),
        ProviderCatalogTab("list:v:anime", "Anime"),
        ProviderCatalogTab("list:v:korean", "K-Drama"),
        ProviderCatalogTab("list:r:mx", "MX Player")
    )

    init {
        initializeCatalog()
    }

    override suspend fun fetchGenres(): List<ProviderCatalogGenre> {
        return repository.getHiStreamGenres()
    }

    override suspend fun fetchCatalog(
        tabId: String,
        genre: ProviderCatalogGenre?,
        page: Int
    ): Pair<List<MediaItem>, Boolean> {
        return repository.getHiStreamCatalog(
            tabId = tabId,
            genre = genre,
            page = page
        )
    }

    override suspend fun performSearch(query: String): List<MediaItem> {
        return repository.searchHiStream(query)
    }
}
