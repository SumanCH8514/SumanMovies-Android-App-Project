package com.sumanonline.sumanmovies.ui.screens.uhdmovies

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.ui.components.BaseProviderCatalogViewModel
import com.sumanonline.sumanmovies.ui.components.ProviderCatalogTab

class UHDMoviesViewModel(
    private val repository: MediaRepository
) : BaseProviderCatalogViewModel() {

    override val tabs: List<ProviderCatalogTab> = listOf(
        ProviderCatalogTab("all", "All"),
        ProviderCatalogTab("movies", "Movies"),
        ProviderCatalogTab("tv-shows", "TV Series"),
        ProviderCatalogTab("4k-hdr", "4K HDR"),
        ProviderCatalogTab("2160p-hevc", "2160p HEVC"),
        ProviderCatalogTab("1080p-10bit", "1080p 10Bit"),
        ProviderCatalogTab("movies/dual-audio-movies", "Dual Audio"),
        ProviderCatalogTab("movies/english-movies", "English")
    )

    init {
        initializeCatalog()
    }

    override suspend fun fetchGenres(): List<ProviderCatalogGenre> {
        return repository.getUHDMoviesGenres()
    }

    override suspend fun fetchCatalog(
        tabId: String,
        genre: ProviderCatalogGenre?,
        page: Int
    ): Pair<List<MediaItem>, Boolean> {
        return repository.getUHDMoviesCatalog(
            tabId = tabId,
            genre = genre,
            page = page
        )
    }

    override suspend fun performSearch(query: String): List<MediaItem> {
        return repository.searchUHDMovies(query)
    }
}
