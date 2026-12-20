package com.sumanonline.sumanmovies.ui.screens.allmovieshub

import androidx.lifecycle.viewModelScope
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.remote.allmovieshub.AllMoviesHubClient
import com.sumanonline.sumanmovies.data.remote.histream.HiStreamPlatform
import com.sumanonline.sumanmovies.data.repository.MediaRepository
import com.sumanonline.sumanmovies.ui.components.BaseProviderCatalogViewModel
import com.sumanonline.sumanmovies.ui.components.ProviderCatalogTab
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

internal object AllMoviesFilters {
    val languages = linkedMapOf(
        "hindi-dubbed" to "Hindi Dubbed", "hindi-dubbed-web-series" to "Hindi Series",
        "english" to "English", "tamil-movies" to "Tamil", "telugu" to "Telugu",
        "malayalam" to "Malayalam", "kannada" to "Kannada", "bengali" to "Bengali",
        "punjabi" to "Punjabi", "marathi" to "Marathi", "gujarati" to "Gujarati",
        "odia" to "Odia", "urdu-movies" to "Urdu", "korean-movies" to "Korean",
        "japanese" to "Japanese", "chinese-movies" to "Chinese", "thai-movies" to "Thai",
        "spanish" to "Spanish", "italian" to "Italian",
        "dual-audio-movies" to "Dual Audio Movies", "dual-audio-series" to "Dual Audio Series"
    )
    val platforms = listOf(
        HiStreamPlatform("netflix-original", "Netflix Original", null, "N"),
        HiStreamPlatform("netflix-movies", "Netflix Movies", null, "N"),
        HiStreamPlatform("netflix-series", "Netflix Series", null, "N"),
        HiStreamPlatform("amazon-original", "Amazon Original", null, "A"),
        HiStreamPlatform("amazon-prime-series", "Prime Video Series", null, "PV"),
        HiStreamPlatform("disney-hotstar", "Disney+ Hotstar", null, "D+"),
        HiStreamPlatform("hotstar-special", "Hotstar Special", null, "HS"),
        HiStreamPlatform("jiocinema-original", "JioCinema", null, "Jio", 0xFFB60E77),
        HiStreamPlatform("zee5", "ZEE5", null, "Z5"),
        HiStreamPlatform("mx-player", "MX Player", null, "MX"),
        HiStreamPlatform("apple-tv", "Apple TV", null, "TV"),
        HiStreamPlatform("hbo-original", "HBO Original", null, "HBO", 0xFF5023AB),
        HiStreamPlatform("hoichoi-original", "Hoichoi", null, "H"),
        HiStreamPlatform("altbalaji", "ALTBalaji", null, "ALT"),
        HiStreamPlatform("tvf-series", "TVF", null, "TVF", 0xFFEFAE29, 0xFF111111),
        HiStreamPlatform("hungama", "Hungama", null, "HU", 0xFF006896),
        HiStreamPlatform("uplay", "UPlay", null, "UP", 0xFF15559A),
        HiStreamPlatform("ullu-originals", "ULLU", null, "U")
    )

    fun logoKey(slug: String) = when (slug) {
        "amazon-original", "amazon-prime-series" -> "prime"
        "hotstar-special", "disney-hotstar" -> "hotstar"
        "apple-tv" -> "appletv"
        "mx-player" -> "mxplayer"
        else -> slug.substringBefore('-')
    }

    fun groups(paths: Set<String>): Map<String, List<ProviderCatalogGenre>> = linkedMapOf(
        "Language" to languages.filterKeys { it in paths }.map { (path, label) -> ProviderCatalogGenre(label, path) },
        "Providers" to platforms.filter { it.key in paths }.map { ProviderCatalogGenre(it.name, it.key) },
        "Years" to paths.filter { it.matches(Regex("(19|20)[0-9]{2}")) }
            .sortedDescending().map { ProviderCatalogGenre(it, it) }
    )
}

class AllMoviesHubViewModel(private val repository: MediaRepository) : BaseProviderCatalogViewModel() {
    override val tabs = listOf(
        ProviderCatalogTab("all", "All"),
        ProviderCatalogTab("movies", "Movies"),
        ProviderCatalogTab("series", "Series")
    )
    internal val menu = AllMoviesHubClient.menu
    internal val logos = MutableStateFlow<Map<String, HiStreamPlatform>>(emptyMap())
    private var nextSourcePage = 1

    init {
        viewModelScope.launch { logos.value = repository.getHiStreamPlatforms().associateBy { it.key } }
        initializeCatalog()
    }

    override suspend fun fetchGenres() = emptyList<ProviderCatalogGenre>()

    override suspend fun fetchCatalog(
        tabId: String, genre: ProviderCatalogGenre?, page: Int
    ): Pair<List<MediaItem>, Boolean> {
        // The site mixes movies and shows on its homepage. A picker selects its own category.
        val type = when {
            genre != null -> null
            tabId == "movies" -> MediaType.MOVIE
            tabId == "series" -> MediaType.SERIES
            else -> null
        }
        var sourcePage = if (page == 1) 1 else nextSourcePage
        var items: List<MediaItem>
        var more: Boolean
        do {
            val result = AllMoviesHubClient.catalog(genre?.filterValue ?: "all", sourcePage++)
            currentCoroutineContext().ensureActive()
            items = result.first.filter { type == null || it.mediaType == type }
            more = result.second && result.first.isNotEmpty()
        } while (items.isEmpty() && more && sourcePage <= page + 5)
        nextSourcePage = sourcePage
        items.forEach(repository::cacheItem)
        return items to more
    }

    override suspend fun performSearch(query: String) =
        AllMoviesHubClient.catalog(query = query).first.onEach(repository::cacheItem)
}
