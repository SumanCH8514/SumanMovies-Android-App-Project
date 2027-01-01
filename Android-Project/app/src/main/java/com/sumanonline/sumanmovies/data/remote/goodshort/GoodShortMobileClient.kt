package com.sumanonline.sumanmovies.data.remote.goodshort

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class GoodShortItem(
    val id: String,
    val dramaSlug: String,
    val episodePath: String,
    val title: String,
    val coverUrl: String?,
    val categoryHint: String? = null
) {
    fun toMediaItem(episode: Int = 1): MediaItem = MediaItem(
        id = "goodshort:$dramaSlug",
        title = title,
        posterUrl = coverUrl,
        backdropUrl = coverUrl,
        mediaType = MediaType.SERIES,
        provider = "goodshort",
        genres = listOfNotNull(categoryHint?.takeIf { it.isNotBlank() })
    )
}

data class GoodShortSection(
    val id: String,
    val title: String,
    val items: List<GoodShortItem>
)

data class GoodShortEpisode(
    val number: Int,
    val path: String,
    val label: String
)

data class GoodShortHomeFeed(
    val sections: List<GoodShortSection>,
    val categories: List<ProviderCatalogGenre>
)

data class GoodShortPage(
    val items: List<GoodShortItem>,
    val hasMore: Boolean
)

class GoodShortMobileClient(
    sharedClient: OkHttpClient? = null
) {
    private val client: OkHttpClient = (sharedClient?.newBuilder() ?: OkHttpClient.Builder())
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val userAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val fallbackCategories = listOf(
        "Action", "Adult", "Adventure", "Ancient", "Anime", "Billionaire",
        "Comedy", "Drama", "Family", "Fantasy", "Historical", "Horror",
        "Mafia", "Marriage", "Mystery", "Reincarnation", "Revenge", "Romance",
        "School", "Sci-Fi", "Sports", "Superpower", "Suspense", "Thriller",
        "Time Travel", "Urban", "Vampire", "Werewolf", "Wolf in Disguise"
    ).map { ProviderCatalogGenre(name = it, filterValue = it) }

    private val orderedSectionMap = listOf(
        "Most Trending" to "Most Trending",
        "Top in GoodShort" to "Top in the Platform",
        "Top in the Platform" to "Top in the Platform",
        "New Release" to "New Release",
        "Hot List" to "Hot List",
        "Binge-Worthy" to "Binge-worthy",
        "Short & Sweet" to "Short and Sweet",
        "Short and Sweet" to "Short and Sweet",
        "Epic Sagas" to "Epic Saga",
        "Epic Saga" to "Epic Saga",
        "Fresh Picks" to "Fresh Picks",
        "Latest Updates" to "Latest Updates"
    )

    private val dramaToFirstEpisodeCache = HashMap<String, String>()
    private var cachedCategories: List<ProviderCatalogGenre> = emptyList()

    private val configuredBaseUrl: String
        get() = ProviderDomainManager.getBaseUrl("GoodShort").trimEnd('/')

    private suspend fun ensureOrigin(): String {
        val current = configuredBaseUrl
        if (current.isNotBlank()) return current
        ProviderDomainManager.syncIfNeeded(force = true)
        return configuredBaseUrl
    }

    private fun getHtml(url: String, referer: String): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .header("Referer", referer)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null else resp.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun absoluteUrl(raw: String, origin: String): String {
        val trimmed = raw.trim().replace("&amp;", "&")
        return when {
            trimmed.isBlank() -> ""
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> "$origin$trimmed"
            else -> "$origin/$trimmed"
        }
    }

    private fun cleanText(raw: String): String {
        val basic = raw
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#x27;", "'", ignoreCase = true)
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
        val hexDecoded = Regex("&#x([0-9a-fA-F]+);").replace(basic) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            if (code != null && code in 1..0x10FFFF) String(Character.toChars(code)) else m.value
        }
        val decDecoded = Regex("&#(\\d+);").replace(hexDecoded) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null && code in 1..0x10FFFF) String(Character.toChars(code)) else m.value
        }
        return decDecoded.replace(Regex("\\s+"), " ").trim()
    }

    private fun titleFromSlug(dramaSlug: String): String {
        return dramaSlug.replace(Regex("^\\d+-"), "")
            .split("-")
            .filter { it.isNotBlank() }
            .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
            .ifBlank { dramaSlug }
    }

    private fun cleanTitle(raw: String): String {
        return cleanText(raw)
            .replace(Regex("^(?:poster|cover|thumbnail)(?:\\s*[:\\-|]\\s*|\\s+)", RegexOption.IGNORE_CASE), "")
            .replace(Regex("(?:\\s*[:\\-|]\\s*|\\s+)(?:poster|cover|thumbnail)$", RegexOption.IGNORE_CASE), "")
            .trim()
    }

    private fun parseCardsFromBlock(html: String, origin: String): List<GoodShortItem> {
        val map = LinkedHashMap<String, GoodShortItem>()
        val linkRegex = Regex("href=\"(/(\\d+-[a-z0-9-]+)/(\\d+-episode-\\d+))\"", RegexOption.IGNORE_CASE)
        val imgRegex = Regex("<img[^>]+src=\"([^\"]+/media/mcov/[^\"]+|[^\"]+\\.(?:webp|jpg|jpeg|png)(?:\\?[^\"]*)?)\"", RegexOption.IGNORE_CASE)
        val altRegex = Regex("alt=\"([^\"]{2,160})\"", RegexOption.IGNORE_CASE)
        val h3Regex = Regex("<h3[^>]*>([\\s\\S]{1,160}?)</h3>", RegexOption.IGNORE_CASE)

        val matches = linkRegex.findAll(html).toList()
        for (i in matches.indices) {
            val m = matches[i]
            val epPath = m.groupValues[1]
            val dramaSlug = m.groupValues[2]
            dramaToFirstEpisodeCache[dramaSlug] = epPath

            val start = maxOf(0, m.range.first - 60)
            val end = if (i + 1 < matches.size) {
                minOf(matches[i + 1].range.first, m.range.last + 700)
            } else {
                minOf(html.length, m.range.last + 700)
            }
            val block = html.substring(start, end)

            val rawCover = imgRegex.find(block)?.groupValues?.getOrNull(1)
            val coverUrl = rawCover?.let { absoluteUrl(it, origin) }?.takeIf { it.isNotBlank() }
            val h3Title = h3Regex.find(block)?.groupValues?.getOrNull(1)?.let { cleanTitle(it) }
                ?.takeIf { it.length in 2..140 }
            val altTitle = altRegex.find(block)?.groupValues?.getOrNull(1)?.let { cleanTitle(it) }
                ?.takeIf { it.length in 2..140 && !it.equals("poster", true) && !it.equals("cover", true) }
            val title = h3Title ?: altTitle ?: titleFromSlug(dramaSlug)

            val existing = map[dramaSlug]
            if (existing == null) {
                map[dramaSlug] = GoodShortItem(
                    id = dramaSlug.substringBefore("-"),
                    dramaSlug = dramaSlug,
                    episodePath = epPath,
                    title = title,
                    coverUrl = coverUrl
                )
            } else {
                map[dramaSlug] = existing.copy(
                    coverUrl = existing.coverUrl ?: coverUrl,
                    title = if (existing.coverUrl == null && h3Title != null) h3Title else existing.title
                )
            }
        }
        return map.values.toList()
    }

    private fun parseCategories(html: String): List<ProviderCatalogGenre> {
        val found = LinkedHashSet<String>()
        Regex("\"([A-Za-z &/-]{3,32}) \\(\\d[\\d,]*\\)\"").findAll(html).forEach { m ->
            val name = m.groupValues[1].trim()
            if (name.isNotBlank()) found.add(name)
        }
        if (found.isEmpty()) return fallbackCategories
        return found.sorted().map { ProviderCatalogGenre(name = it, filterValue = it) }
    }

    private fun parseHomeSections(html: String, origin: String): List<GoodShortSection> {
        val h2Matches = Regex("<h2[^>]*>([\\s\\S]{1,120}?)</h2>", RegexOption.IGNORE_CASE)
            .findAll(html)
            .toList()
        if (h2Matches.isEmpty()) return emptyList()

        val sections = mutableListOf<GoodShortSection>()
        val seenIds = HashSet<String>()

        for (i in h2Matches.indices) {
            val rawHeading = cleanText(h2Matches[i].groupValues[1])
            val displayHeading = orderedSectionMap.firstOrNull { (key, _) ->
                rawHeading.equals(key, ignoreCase = true) || rawHeading.contains(key, ignoreCase = true)
            }?.second ?: continue

            val sectionId = displayHeading.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_')
            if (!seenIds.add(sectionId)) continue

            val start = h2Matches[i].range.last + 1
            val end = if (i + 1 < h2Matches.size) h2Matches[i + 1].range.first else minOf(html.length, start + 35000)
            val block = html.substring(start, end)
            val items = parseCardsFromBlock(block, origin)
            if (items.isNotEmpty()) {
                sections.add(
                    GoodShortSection(
                        id = sectionId,
                        title = displayHeading,
                        items = items
                    )
                )
            }
        }
        return sections
    }

    suspend fun fetchHomeFeed(): GoodShortHomeFeed = withContext(Dispatchers.IO) {
        val origin = ensureOrigin()
        if (origin.isBlank()) return@withContext GoodShortHomeFeed(emptyList(), fallbackCategories)
        val html = getHtml("$origin/", "$origin/")
            ?: return@withContext GoodShortHomeFeed(emptyList(), fallbackCategories)
        val sections = parseHomeSections(html, origin)
        if (cachedCategories.isEmpty()) {
            val expHtml = getHtml("$origin/explore", "$origin/")
            if (!expHtml.isNullOrBlank()) {
                cachedCategories = parseCategories(expHtml)
            }
        }
        val categories = cachedCategories.ifEmpty { fallbackCategories }
        GoodShortHomeFeed(sections = sections, categories = categories)
    }

    suspend fun fetchExplore(
        sort: String? = null,
        genre: String? = null,
        page: Int = 1
    ): GoodShortPage = withContext(Dispatchers.IO) {
        val origin = ensureOrigin()
        if (origin.isBlank()) return@withContext GoodShortPage(emptyList(), false)
        val params = buildList {
            if (!genre.isNullOrBlank()) add("genre=${URLEncoder.encode(genre.trim(), "UTF-8")}")
            if (!sort.isNullOrBlank()) add("sort=${URLEncoder.encode(sort.trim(), "UTF-8")}")
            if (page > 1) add("page=$page")
        }
        val query = if (params.isEmpty()) "" else "?" + params.joinToString("&")
        val html = getHtml("$origin/explore$query", "$origin/")
            ?: return@withContext GoodShortPage(emptyList(), false)
        val items = parseCardsFromBlock(html, origin)
        val hasMore = items.size >= 24 && (html.contains("Load More", true) || html.contains("page=${page + 1}"))
        GoodShortPage(items = items, hasMore = hasMore)
    }

    suspend fun search(query: String): List<GoodShortItem> = withContext(Dispatchers.IO) {
        val origin = ensureOrigin()
        val clean = query.trim()
        if (origin.isBlank() || clean.isBlank()) return@withContext emptyList()
        val enc = URLEncoder.encode(clean, "UTF-8")
        val html = getHtml("$origin/search?q=$enc", "$origin/") ?: return@withContext emptyList()
        parseCardsFromBlock(html, origin)
    }

    suspend fun fetchEpisodes(dramaSlugOrId: String): List<GoodShortEpisode> = withContext(Dispatchers.IO) {
        val origin = ensureOrigin()
        val slug = dramaSlugOrId.removePrefix("goodshort:").trim().trim('/')
        if (origin.isBlank() || slug.isBlank()) return@withContext emptyList()
        val firstPath = dramaToFirstEpisodeCache[slug]
            ?: run {
                val searchHtml = getHtml("$origin/search?q=${URLEncoder.encode(titleFromSlug(slug), "UTF-8")}", "$origin/")
                searchHtml?.let { parseCardsFromBlock(it, origin) }
                    ?.firstOrNull { it.dramaSlug == slug }?.episodePath
            }
            ?: return@withContext emptyList()
        val html = getHtml("$origin$firstPath", "$origin/") ?: return@withContext emptyList()
        parseEpisodesFromHtml(html, slug)
    }

    private fun parseEpisodesFromHtml(html: String, dramaSlug: String): List<GoodShortEpisode> {
        val escapedSlug = Regex.escape(dramaSlug)
        val regex = Regex("href=\"(/$escapedSlug/(\\d+-episode-(\\d+)))\"", RegexOption.IGNORE_CASE)
        val map = LinkedHashMap<Int, GoodShortEpisode>()
        regex.findAll(html).forEach { m ->
            val path = m.groupValues[1]
            val num = m.groupValues[3].toIntOrNull() ?: return@forEach
            if (!map.containsKey(num)) {
                map[num] = GoodShortEpisode(number = num, path = path, label = "Episode $num")
            }
        }
        return map.values.sortedBy { it.number }
    }

    suspend fun resolveStreams(
        mediaIdOrSlug: String,
        episode: Int = 1,
        tracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val origin = ensureOrigin()
        val cleanSlug = mediaIdOrSlug.removePrefix("goodshort:").trim().trim('/')
        if (origin.isBlank() || cleanSlug.isBlank()) return@withContext emptyList()
        val targetEp = episode.coerceAtLeast(1)

        val firstPath = dramaToFirstEpisodeCache[cleanSlug]
            ?: run {
                val sHtml = getHtml("$origin/search?q=${URLEncoder.encode(titleFromSlug(cleanSlug), "UTF-8")}", "$origin/")
                sHtml?.let { parseCardsFromBlock(it, origin) }
                    ?.firstOrNull { it.dramaSlug == cleanSlug }?.episodePath
            }
            ?: run {
                val hHtml = getHtml("$origin/", "$origin/")
                hHtml?.let { parseCardsFromBlock(it, origin) }
                    ?.firstOrNull { it.dramaSlug == cleanSlug }?.episodePath
            }
            ?: return@withContext emptyList()

        val firstHtml = getHtml("$origin$firstPath", "$origin/") ?: run {
            tracker?.recordStreamResponse(503)
            return@withContext emptyList()
        }
        val epList = parseEpisodesFromHtml(firstHtml, cleanSlug)
        val matchedEpPath = epList.firstOrNull { it.number == targetEp }?.path ?: firstPath
        val epHtml = if (matchedEpPath == firstPath) firstHtml else getHtml("$origin$matchedEpPath", "$origin/")
        if (epHtml.isNullOrBlank()) return@withContext emptyList()

        val m3u8Urls = LinkedHashSet<String>()
        Regex("https?://[^\"'\\s<>\\\\]+\\.m3u8(?:\\?[^\"'\\s<>\\\\]*)?", RegexOption.IGNORE_CASE)
            .findAll(epHtml)
            .forEach { m ->
                m3u8Urls.add(m.value.replace("\\/", "/").replace("&amp;", "&"))
            }
        if (m3u8Urls.isEmpty()) {
            tracker?.recordStreamResponse(404)
            return@withContext emptyList()
        }
        tracker?.recordStreamResponse(200)
        tracker?.recordRawStreamsFound(m3u8Urls.size)

        val headers = mapOf(
            "Referer" to "$origin/",
            "Origin" to origin,
            "User-Agent" to userAgent
        )
        m3u8Urls.mapIndexed { idx, url ->
            StreamSource(
                url = url,
                quality = if (idx == 0) "Auto HD" else "HD ${idx + 1}",
                format = "HLS",
                provider = "goodshort",
                label = "GoodShort · Episode $targetEp",
                headers = headers,
                directFile = false
            )
        }
    }
}
