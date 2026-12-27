package com.sumanonline.sumanmovies.data.remote.hentaimama

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class HentaiMamaTab(val label: String) {
    ALL("All"),
    SERIES("Series"),
    RECENT("Recent"),
    TRENDING("Trending"),
    TOP_RATED("Top Rated"),
    UNCENSORED("Uncensored"),
    THREE_D("3D")
}

data class HentaiMamaTaxonomy(
    val label: String,
    val value: String
)

data class HentaiMamaHomeFeed(
    val latest: List<MediaItem>,
    val monthly: List<MediaItem>,
    val threeD: List<MediaItem>,
    val uncensored: List<MediaItem>,
    val recentlyAdded: List<MediaItem>
)

data class HentaiMamaEpisode(
    val number: Int,
    val title: String,
    val url: String,
    val thumbUrl: String? = null,
    val airDate: String = "",
    val overview: String = ""
)

data class HentaiMamaSeriesDetails(
    val id: String,
    val url: String,
    val title: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val year: String?,
    val rating: Float?,
    val studio: String?,
    val synopsis: String,
    val genres: List<String>,
    val episodes: List<HentaiMamaEpisode>
)

data class HentaiMamaPage(
    val items: List<MediaItem>,
    val hasMore: Boolean
)

class HentaiMamaMobileClient(
    sharedClient: OkHttpClient? = null
) {
    private val client: OkHttpClient = sharedClient ?: OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val userAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val configuredBaseUrl: String
        get() = ProviderDomainManager.getBaseUrl("HentaiMama").trimEnd('/')

    private suspend fun ensureBaseUrl(): String {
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
        val trimmed = raw.trim()
        return when {
            trimmed.isBlank() -> ""
            trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> "$origin$trimmed"
            else -> "$origin/$trimmed"
        }
    }

    suspend fun fetchHomeFeed(): HentaiMamaHomeFeed = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) {
            return@withContext HentaiMamaHomeFeed(
                emptyList(), emptyList(), emptyList(), emptyList(), emptyList()
            )
        }
        coroutineScope {
            val homeDeferred = async { getHtml("$origin/", "$origin/").orEmpty() }
            val recentDeferred = async { getHtml("$origin/recent-episodes/", "$origin/").orEmpty() }
            val threeDDeferred = async { getHtml("$origin/genre/3d/", "$origin/").orEmpty() }
            val uncensoredDeferred = async { getHtml("$origin/genre/uncensored/", "$origin/").orEmpty() }
            val seriesDeferred = async { getHtml("$origin/hentai-series/", "$origin/").orEmpty() }
            val trendingDeferred = async { getHtml("$origin/trending/", "$origin/").orEmpty() }

            val homeHtml = homeDeferred.await()
            val recentItems = parseArticles(recentDeferred.await(), origin)
            val threeDItems = parseArticles(threeDDeferred.await(), origin)
            val uncensoredItems = parseArticles(uncensoredDeferred.await(), origin)
            val seriesItems = parseArticles(seriesDeferred.await(), origin)
            val trendingItems = parseArticles(trendingDeferred.await(), origin)

            val monthlySectionStart = homeHtml.indexOf("data-tab=\"monthly\"", ignoreCase = true)
            val monthlyHtml = if (monthlySectionStart >= 0) {
                homeHtml.substring(monthlySectionStart).take(35000)
            } else {
                ""
            }
            val monthlyParsed = parseArticles(monthlyHtml, origin)
                .ifEmpty { trendingItems }

            HentaiMamaHomeFeed(
                latest = recentItems.take(16),
                monthly = monthlyParsed.take(16),
                threeD = threeDItems.take(16),
                uncensored = uncensoredItems.take(16),
                recentlyAdded = seriesItems.ifEmpty { parseArticles(homeHtml, origin) }
            )
        }
    }

    suspend fun fetchCatalog(
        tab: HentaiMamaTab = HentaiMamaTab.SERIES,
        genres: Set<String> = emptySet(),
        studios: Set<String> = emptySet(),
        query: String = "",
        page: Int = 1
    ): HentaiMamaPage = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext HentaiMamaPage(emptyList(), false)

        val cleanQuery = query.trim()
        val pagePath = if (page > 1) "page/$page/" else ""

        val url = when {
            cleanQuery.isNotBlank() -> {
                val enc = URLEncoder.encode(cleanQuery, "UTF-8")
                "$origin/$pagePath?s=$enc"
            }
            genres.isNotEmpty() || studios.isNotEmpty() -> {
                val params = mutableListOf<String>()
                for (g in genres) {
                    params.add("genres_filter%5B%5D=${URLEncoder.encode(g, "UTF-8")}")
                }
                for (s in studios) {
                    params.add("studios_filter%5B%5D=${URLEncoder.encode(s, "UTF-8")}")
                }
                "$origin/advance-search/$pagePath?${params.joinToString("&")}"
            }
            else -> when (tab) {
                HentaiMamaTab.ALL,
                HentaiMamaTab.SERIES -> "$origin/hentai-series/$pagePath"
                HentaiMamaTab.RECENT -> "$origin/recent-episodes/$pagePath"
                HentaiMamaTab.TRENDING -> "$origin/trending/$pagePath"
                HentaiMamaTab.TOP_RATED -> "$origin/trending/$pagePath?get=tv"
                HentaiMamaTab.UNCENSORED -> "$origin/genre/uncensored/$pagePath"
                HentaiMamaTab.THREE_D -> "$origin/genre/3d/$pagePath"
            }
        }

        val html = getHtml(url, "$origin/") ?: return@withContext HentaiMamaPage(emptyList(), false)
        val parsed = parseArticles(html, origin)
        val items = if (tab == HentaiMamaTab.TOP_RATED && genres.isEmpty() && studios.isEmpty() && cleanQuery.isBlank()) {
            parsed.sortedByDescending { it.rating ?: 0f }
        } else {
            parsed
        }
        HentaiMamaPage(items = items, hasMore = items.size >= 12)
    }

    private fun parseArticles(html: String, origin: String): List<MediaItem> {
        if (html.isBlank()) return emptyList()
        val articleRegex = Regex(
            "<article\\b[^>]*>.*?</article>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val hrefRegex = Regex("<a[^>]+href=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val imgRegex = Regex("<img[^>]+(?:data-src|src)=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val titleRegex = Regex(
            "<h3[^>]*class=\"[^\"]*title[^\"]*\"[^>]*>(.*?)</h3>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val altRegex = Regex("alt=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val yearRegex = Regex("<span>(\\d{4})</span>", RegexOption.IGNORE_CASE)
        val ratingRegex = Regex("icon-star2[^>]*></span>\\s*([0-9.]+)", RegexOption.IGNORE_CASE)

        val items = mutableListOf<MediaItem>()
        val seen = mutableSetOf<String>()

        for (match in articleRegex.findAll(html)) {
            val block = match.value
            val rawHref = hrefRegex.find(block)?.groupValues?.get(1) ?: continue
            val itemUrl = absoluteUrl(decodeHtml(rawHref), origin)
            if (itemUrl.isBlank() ||
                (!itemUrl.contains("/tvshows/", true) && !itemUrl.contains("/episodes/", true)) ||
                !seen.add(itemUrl)
            ) {
                continue
            }
            val rawTitle = titleRegex.find(block)?.groupValues?.get(1)
                ?: altRegex.find(block)?.groupValues?.get(1)
                ?: ""
            val title = decodeHtml(stripTags(rawTitle)).trim()
            if (title.isBlank()) continue
            val posterRaw = imgRegex.find(block)?.groupValues?.get(1).orEmpty()
            val posterUrl = absoluteUrl(decodeHtml(posterRaw), origin)
            val year = yearRegex.find(block)?.groupValues?.get(1)
            val rating = ratingRegex.find(block)?.groupValues?.get(1)?.toFloatOrNull()
            val isEpisode = itemUrl.contains("/episodes/", true)

            items.add(
                MediaItem(
                    id = "hentaimama:$itemUrl",
                    title = title,
                    mediaType = if (isEpisode) MediaType.MOVIE else MediaType.SERIES,
                    year = year,
                    rating = rating,
                    posterUrl = posterUrl,
                    backdropUrl = posterUrl,
                    overview = if (isEpisode) "Episode" else null,
                    provider = "hentaimama"
                )
            )
        }
        return items
    }

    suspend fun fetchTaxonomies(): Pair<List<HentaiMamaTaxonomy>, List<HentaiMamaTaxonomy>> =
        withContext(Dispatchers.IO) {
            val origin = ensureBaseUrl()
            if (origin.isBlank()) return@withContext emptyList<HentaiMamaTaxonomy>() to emptyList()
            val html = getHtml("$origin/genres-filter/", "$origin/")
                ?: return@withContext emptyList<HentaiMamaTaxonomy>() to emptyList()
            val genres = parseSelectOptions(html, "genres_filter[]")
            val studios = parseSelectOptions(html, "studios_filter[]")
            genres to studios
        }

    private fun parseSelectOptions(html: String, selectName: String): List<HentaiMamaTaxonomy> {
        val selectRegex = Regex(
            "<select[^>]+name=\"${Regex.escape(selectName)}\"[^>]*>(.*?)</select>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val inner = selectRegex.find(html)?.groupValues?.get(1).orEmpty()
        val optionRegex = Regex(
            "<option[^>]+value=\"([^\"]+)\"[^>]*>(.*?)</option>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val seen = mutableSetOf<String>()
        return optionRegex.findAll(inner).mapNotNull { m ->
            val value = decodeHtml(m.groupValues[1]).trim()
            val label = decodeHtml(stripTags(m.groupValues[2])).trim()
            if (value.isBlank() || label.isBlank() || !seen.add(value.lowercase())) null
            else HentaiMamaTaxonomy(label = label, value = value)
        }.toList().sortedBy { it.label.lowercase() }
    }

    suspend fun fetchSeriesDetails(idOrUrl: String): HentaiMamaSeriesDetails? =
        withContext(Dispatchers.IO) {
            val origin = ensureBaseUrl()
            if (origin.isBlank()) return@withContext null
            val raw = idOrUrl.trim()
                .removePrefix("hentaimama:")
                .removePrefix("HENTAIMAMA:")
                .trim()
            val url = absoluteUrl(raw, origin)
            if (url.isBlank()) return@withContext null

            val html = getHtml(url, "$origin/") ?: return@withContext null

            val title = Regex("<h1[^>]*>(.*?)</h1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .find(html)?.groupValues?.get(1)
                ?.let { decodeHtml(stripTags(it)).trim() }
                ?.ifBlank { "Series" } ?: "Series"

            val ogImage = Regex(
                "property=\"og:image\"\\s+content=\"([^\"]+)\"",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.get(1)?.let { absoluteUrl(decodeHtml(it), origin) }

            val heroEnd = html.indexOf("dt-se-list", ignoreCase = true).takeIf { it > 0 } ?: minOf(html.length, 45000)
            val heroSlice = html.substring(0, heroEnd)
            val portraitPoster = Regex(
                "<img[^>]+(?:data-src|src)=\"(https?://[^\"]*(?:500x750|300x750|poster[^\"]*-dtp)[^\"]*)\"",
                RegexOption.IGNORE_CASE
            ).find(heroSlice)?.groupValues?.get(1)?.let { absoluteUrl(decodeHtml(it), origin) }
                ?: Regex(
                    "class=\"[^\"]*poster[^\"]*\"[^>]*>.*?<img[^>]+(?:data-src|src)=\"([^\"]+)\"",
                    setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
                ).find(heroSlice)?.groupValues?.get(1)?.let { absoluteUrl(decodeHtml(it), origin) }

            val poster = portraitPoster ?: ogImage
            val backdrop = ogImage ?: portraitPoster

            val rating = Regex("class=\"dt_rating_vgs\"[^>]*>([0-9.]+)<", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)?.toFloatOrNull()

            val year = Regex("datePublished\"?\\s*[:=>]\\s*\"?(\\d{4})", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)
                ?: Regex("/release/(\\d{4})").find(html)?.groupValues?.get(1)

            val studio = Regex(
                "<a[^>]+href=\"[^\"]*/studio/[^\"]+\"[^>]*>([^<]+)</a>",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.get(1)?.let { decodeHtml(it).trim() }

            val genres = Regex(
                "<a[^>]+href=\"[^\"]*/genre/[^\"]+\"[^>]*>([^<]+)</a>",
                RegexOption.IGNORE_CASE
            ).findAll(html)
                .map { decodeHtml(it.groupValues[1]).trim() }
                .filter { it.isNotBlank() }
                .distinct()
                .toList()

            val dscSynopsis = Regex(
                "<div[^>]*class=\"[^\"]*dsc-desc[^\"]*\"[^>]*>(.*?)</div>",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
            ).find(html)?.groupValues?.get(1)
                ?.let {
                    decodeHtml(stripTags(it))
                        .replace(Regex("\\s+"), " ")
                        .replace(Regex("^\\s*Synopsis\\s*", RegexOption.IGNORE_CASE), "")
                        .trim()
                }
                .orEmpty()

            val wpContentSynopsis = Regex(
                "<div[^>]*class=\"[^\"]*wp-content[^\"]*\"[^>]*>(.*?)</div>",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
            ).find(html)?.groupValues?.get(1)
                ?.let { decodeHtml(stripTags(it)).replace(Regex("\\s+"), " ").trim() }
                .orEmpty()

            val metaSynopsis = Regex(
                "<meta[^>]+name=\"description\"[^>]+content=\"([^\"]+)\"",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.get(1)?.let { decodeHtml(it).trim() }.orEmpty()

            val synopsis = dscSynopsis
                .ifBlank { wpContentSynopsis }
                .ifBlank { metaSynopsis }

            val dtEpRegex = Regex(
                "<a[^>]*class=\"[^\"]*dt-se-item[^\"]*\"[^>]*href=\"([^\"]*/episodes/[^\"]+)\"[^>]*>(.*?)</a>",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
            )
            val fallbackEpRegex = Regex(
                "<a[^>]+href=\"([^\"]*/episodes/[^\"]+)\"[^>]*>(.*?)</a>",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
            )
            val epMatches = dtEpRegex.findAll(html).toList().ifEmpty {
                fallbackEpRegex.findAll(html).toList()
            }

            val episodes = mutableListOf<HentaiMamaEpisode>()
            val seenEpUrls = mutableSetOf<String>()
            for (m in epMatches) {
                val epUrl = absoluteUrl(decodeHtml(m.groupValues[1]), origin)
                if (!seenEpUrls.add(epUrl)) continue
                val epNum = Regex("episode-(\\d+)", RegexOption.IGNORE_CASE)
                    .find(epUrl)?.groupValues?.get(1)?.toIntOrNull()
                    ?: (episodes.size + 1)
                val inner = m.groupValues[2]
                val thumb = Regex("<img[^>]+(?:data-src|src)=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
                    .find(inner)?.groupValues?.get(1)?.let { absoluteUrl(decodeHtml(it), origin) }
                val airDate = Regex("class=\"dt-se-date\"[^>]*>(.*?)</span>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(inner)?.groupValues?.get(1)?.let { decodeHtml(stripTags(it)).trim() }.orEmpty()
                val rawTitle = Regex("class=\"dt-se-title\"[^>]*>(.*?)</span>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(inner)?.groupValues?.get(1)?.let { decodeHtml(stripTags(it)).trim() }.orEmpty()
                val rawOverview = Regex("class=\"dt-se-(?:syn|desc|overview)\"[^>]*>(.*?)</span>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                    .find(inner)?.groupValues?.get(1)?.let { decodeHtml(stripTags(it)).trim() }
                    ?.takeUnless { it.contains("no synopsis added", ignoreCase = true) }
                    .orEmpty()
                val epTitle = rawTitle
                    .ifBlank { "Episode $epNum" }
                episodes.add(
                    HentaiMamaEpisode(
                        number = epNum,
                        title = epTitle,
                        url = epUrl,
                        thumbUrl = thumb,
                        airDate = airDate,
                        overview = rawOverview
                    )
                )
            }

            HentaiMamaSeriesDetails(
                id = "hentaimama:$url",
                url = url,
                title = title,
                posterUrl = poster,
                backdropUrl = backdrop,
                year = year,
                rating = rating,
                studio = studio,
                synopsis = synopsis,
                genres = genres,
                episodes = episodes.sortedBy { it.number }
            )
        }

    suspend fun getStreams(
        idOrUrl: String,
        episodeNumber: Int = 1,
        probeTracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext emptyList()

        val raw = idOrUrl.trim()
            .removePrefix("hentaimama:")
            .removePrefix("HENTAIMAMA:")
            .trim()
        val pageUrl = absoluteUrl(raw, origin)
        if (pageUrl.isBlank()) return@withContext emptyList()

        val epUrl = if (pageUrl.contains("/tvshows/", true)) {
            val details = fetchSeriesDetails(pageUrl) ?: return@withContext emptyList()
            details.episodes.firstOrNull { it.number == episodeNumber }?.url
                ?: details.episodes.firstOrNull()?.url
                ?: return@withContext emptyList()
        } else {
            pageUrl
        }

        val epHtml = try {
            val req = Request.Builder()
                .url(epUrl)
                .header("User-Agent", userAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Referer", "$origin/")
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string()
                probeTracker?.recordStreamResponse(resp.code, body, origin)
                if (resp.isSuccessful && body != null) body else ""
            }
        } catch (e: Exception) {
            probeTracker?.recordStreamException(e)
            return@withContext emptyList()
        }
        if (epHtml.isBlank()) return@withContext emptyList()

        val postId = Regex("data-post=\"(\\d+)\"", RegexOption.IGNORE_CASE).find(epHtml)?.groupValues?.get(1)
            ?: Regex("data-post-id=\"(\\d+)\"", RegexOption.IGNORE_CASE).find(epHtml)?.groupValues?.get(1)
            ?: Regex("postid-(\\d+)", RegexOption.IGNORE_CASE).find(epHtml)?.groupValues?.get(1)
            ?: return@withContext emptyList()

        val ajaxBody = FormBody.Builder()
            .add("action", "get_player_contents")
            .add("a", postId)
            .build()

        val ajaxJson = try {
            client.newCall(
                Request.Builder()
                    .url("$origin/wp-admin/admin-ajax.php")
                    .post(ajaxBody)
                    .header("User-Agent", userAgent)
                    .header("X-Requested-With", "XMLHttpRequest")
                    .header("Origin", origin)
                    .header("Referer", epUrl)
                    .build()
            ).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext emptyList()
                resp.body?.string().orEmpty()
            }
        } catch (_: Exception) {
            return@withContext emptyList()
        }

        val iframes = try {
            val arr = JSONArray(ajaxJson)
            (0 until arr.length()).mapNotNull { i ->
                val htmlFrag = arr.optString(i).replace("\\/", "/")
                Regex("src=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
                    .find(htmlFrag)?.groupValues?.get(1)
                    ?.let { absoluteUrl(decodeHtml(it), origin) }
            }
        } catch (_: Exception) {
            emptyList()
        }
        if (iframes.isEmpty()) return@withContext emptyList()

        val orderedIframes = iframes.sortedBy { u ->
            when {
                u.contains("dt_embed=r2-mp4", true) -> 0
                u.contains("dt_embed=hls-mp4", true) -> 1
                u.contains("dt_embed=hls", true) -> 2
                u.contains("newjav.php", true) -> 3
                else -> 4
            }
        }

        val streams = mutableListOf<StreamSource>()
        val seenUrls = mutableSetOf<String>()

        for (embedUrl in orderedIframes) {
            val embedHtml = getHtml(embedUrl, epUrl) ?: continue
            val unescaped = embedHtml.replace("\\/", "/")
            val sourcesMatch = Regex("sources:\\s*(\\[.*?])", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .find(unescaped)?.groupValues?.get(1)
            if (!sourcesMatch.isNullOrBlank()) {
                try {
                    val arr = JSONArray(sourcesMatch)
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val fileUrl = obj.optString("file").trim()
                        if (!fileUrl.startsWith("http") || !seenUrls.add(fileUrl)) continue
                        val isHls = fileUrl.contains(".m3u8", true)
                        val label = obj.optString("label").ifBlank {
                            if (fileUrl.contains("1080")) "1080p"
                            else if (fileUrl.contains("720")) "720p"
                            else if (fileUrl.contains("480")) "480p"
                            else "HD"
                        }
                        streams.add(
                            StreamSource(
                                quality = label,
                                category = label,
                                format = if (isHls) "HLS" else "MP4",
                                url = fileUrl,
                                headers = mapOf(
                                    "User-Agent" to userAgent,
                                    "Referer" to "$origin/"
                                ),
                                directFile = !isHls,
                                label = "HentaiMama $label (${if (isHls) "HLS" else "MP4"})",
                                title = "HentaiMama $label ${if (isHls) "HLS" else "Direct MP4"}",
                                mirrorName = "HentaiMama",
                                provider = "hentaimama",
                                isStreamable = true
                            )
                        )
                    }
                } catch (_: Exception) {
                }
            } else {
                val rawMedia = Regex("https?://[^\"'\\s<>\\\\]+\\.(?:mp4|m3u8)[^\"'\\s<>\\\\]*", RegexOption.IGNORE_CASE)
                    .findAll(unescaped)
                    .map { decodeHtml(it.value).trim() }
                    .filter { !it.contains("snapshot", true) && seenUrls.add(it) }
                for (mediaUrl in rawMedia) {
                    val isHls = mediaUrl.contains(".m3u8", true)
                    val q = when {
                        mediaUrl.contains("1080", true) -> "1080p"
                        mediaUrl.contains("720", true) -> "720p"
                        mediaUrl.contains("480", true) -> "480p"
                        else -> "HD"
                    }
                    streams.add(
                        StreamSource(
                            quality = q,
                            category = q,
                            format = if (isHls) "HLS" else "MP4",
                            url = mediaUrl,
                            headers = mapOf(
                                "User-Agent" to userAgent,
                                "Referer" to "$origin/"
                            ),
                            directFile = !isHls,
                            label = "HentaiMama $q (${if (isHls) "HLS" else "MP4"})",
                            title = "HentaiMama $q",
                            mirrorName = "HentaiMama",
                            provider = "hentaimama",
                            isStreamable = true
                        )
                    )
                }
            }
            if (streams.size >= 3) break
        }

        val sorted = streams.sortedByDescending { qualityRank(it.quality) }
        if (sorted.isNotEmpty()) {
            probeTracker?.recordRawStreamsFound(sorted.size)
        }
        sorted
    }

    private fun qualityRank(quality: String): Int = when {
        quality.contains("1080") -> 1080
        quality.contains("720") -> 720
        quality.contains("480") -> 480
        quality.contains("360") -> 360
        else -> 500
    }

    private fun stripTags(raw: String): String = raw.replace(Regex("<[^>]+>"), " ")

    private fun decodeHtml(raw: String): String =
        raw.replace("&amp;", "&")
            .replace("&#038;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&#8211;", "-")
            .replace("&#8217;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
}
