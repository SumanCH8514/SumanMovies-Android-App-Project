package com.sumanonline.sumanmovies.data.remote.goojam

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import com.sumanonline.sumanmovies.util.MediaMatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class GoojaMContentType(val label: String, val pathSegment: String) {
    ALL("All", "trends"),
    MOVIE("Movie", "movies"),
    SERIES("Series", "series")
}

data class GoojaMFilterOption(
    val label: String,
    val value: String
)

data class GoojaMCatalogPage(
    val items: List<MediaItem>,
    val hasMore: Boolean
)

data class GoojaMEpisode(
    val number: Int,
    val season: Int,
    val title: String,
    val code: String,
    val airDate: String = "",
    val overview: String = ""
)

data class GoojaMSeriesDetails(
    val seriesCode: String,
    val title: String,
    val currentSeason: Int,
    val seasons: List<Int>,
    val episodes: List<GoojaMEpisode>
)

private class GoojaMCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val host = url.host.lowercase()
        val list = store.getOrPut(host) { mutableListOf() }
        synchronized(list) {
            for (cookie in cookies) {
                list.removeAll { it.name == cookie.name && it.path == cookie.path }
                list.add(cookie)
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val host = url.host.lowercase()
        val collected = mutableListOf<Cookie>()
        for ((storedHost, list) in store) {
            if (host == storedHost || host.endsWith(".$storedHost") || storedHost.endsWith(".$host")) {
                synchronized(list) {
                    collected.addAll(list)
                }
            }
        }
        return collected
    }

    fun putManualCookie(url: HttpUrl, name: String, value: String) {
        val cookie = Cookie.Builder()
            .name(name)
            .value(value)
            .domain(url.host)
            .path("/")
            .secure()
            .build()
        saveFromResponse(url, listOf(cookie))
    }

    fun hasCookie(host: String, name: String): Boolean {
        val normalized = host.lowercase()
        return store.entries.any { (storedHost, list) ->
            (normalized == storedHost || normalized.endsWith(".$storedHost")) &&
                synchronized(list) { list.any { it.name == name } }
        }
    }

    fun cookieHeaderFor(url: HttpUrl): String {
        val cookies = loadForRequest(url)
        if (cookies.isEmpty()) return ""
        return cookies.joinToString("; ") { "${it.name}=${it.value}" }
    }
}

class GoojaMMobileClient {

    private val cookieJar = GoojaMCookieJar()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val noRedirectClient: OkHttpClient = client.newBuilder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    @Volatile
    private var resolvedOrigin: String = ""

    @Volatile
    private var sessionInitialized: Boolean = false

    private val seriesDetailsCache = ConcurrentHashMap<String, GoojaMSeriesDetails>()
    private val titleCodeCache = ConcurrentHashMap<String, String>()
    private val azIndexCache = ConcurrentHashMap<String, List<MediaItem>>()

    private val userAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val configuredBaseUrl: String
        get() = ProviderDomainManager.getBaseUrl("GoojaM").trimEnd('/')

    private suspend fun ensureBaseUrl(): String {
        if (resolvedOrigin.isNotBlank() && sessionInitialized) {
            return resolvedOrigin
        }
        var base = configuredBaseUrl
        if (base.isBlank()) {
            ProviderDomainManager.syncIfNeeded(force = true)
            base = configuredBaseUrl
        }
        if (base.isBlank()) return ""
        initSession(base)
        return resolvedOrigin.ifBlank { base }
    }

    @Synchronized
    private fun initSession(base: String) {
        if (sessionInitialized && resolvedOrigin.isNotBlank()) return
        try {
            val req = Request.Builder()
                .url("$base/")
                .header("User-Agent", userAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
            client.newCall(req).execute().use { resp ->
                val finalUrl = resp.request.url
                resolvedOrigin = "${finalUrl.scheme}://${finalUrl.host}"
                val body = resp.body?.string().orEmpty()
                val cookieMatch = Regex("""_3chk\('([^']+)','([^']+)'\)""").find(body)
                if (cookieMatch != null) {
                    cookieJar.putManualCookie(
                        finalUrl,
                        cookieMatch.groupValues[1],
                        cookieMatch.groupValues[2]
                    )
                }
                if (resp.isSuccessful) {
                    sessionInitialized = true
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun getHtml(url: String, referer: String? = null): String? {
        return try {
            val builder = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
            if (!referer.isNullOrBlank()) {
                builder.header("Referer", referer)
            }
            client.newCall(builder.build()).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val finalUrl = resp.request.url
                val body = resp.body?.string().orEmpty()
                val cookieMatch = Regex("""_3chk\('([^']+)','([^']+)'\)""").find(body)
                if (cookieMatch != null && !cookieJar.hasCookie(finalUrl.host, cookieMatch.groupValues[1])) {
                    cookieJar.putManualCookie(
                        finalUrl,
                        cookieMatch.groupValues[1],
                        cookieMatch.groupValues[2]
                    )
                }
                body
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

    suspend fun fetchCatalog(
        type: GoojaMContentType = GoojaMContentType.ALL,
        popularOnly: Boolean = false,
        genres: Set<String> = emptySet(),
        year: String? = null,
        page: Int = 1
    ): GoojaMCatalogPage = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext GoojaMCatalogPage(emptyList(), false)

        val cleanGenres = genres.map { it.trim() }.filter { it.isNotBlank() && !it.equals("all", true) }.toSet()
        val cleanYear = year?.trim()?.takeIf { it.isNotBlank() && !it.equals("all", true) }

        when {
            cleanGenres.isNotEmpty() && popularOnly -> {
                val results = coroutineScope {
                    val popularDeferred = async { fetchPopularPool(origin, type, page) }
                    val genreDeferred = cleanGenres.map { genre ->
                        async { fetchGenreItems(origin, type, genre, page) }
                    }
                    val popularPool = popularDeferred.await()
                    val genreItems = deduplicateItems(genreDeferred.awaitAll().flatten())
                    val filteredGenre = applyYearFilter(genreItems, cleanYear)
                    val popularIds = popularPool.map { it.id }.toSet()
                    val intersected = filteredGenre.filter { it.id in popularIds }
                    if (intersected.isNotEmpty()) {
                        val order = popularPool.mapIndexed { idx, item -> item.id to idx }.toMap()
                        intersected.sortedBy { order[it.id] ?: Int.MAX_VALUE }
                    } else {
                        filteredGenre
                    }
                }
                GoojaMCatalogPage(results, results.size >= 12)
            }

            cleanGenres.isNotEmpty() -> {
                val collected = mutableListOf<MediaItem>()
                var currentPage = page
                var anyRaw = false
                val maxAttempts = if (cleanYear != null) 3 else 1
                repeat(maxAttempts) {
                    val batch = coroutineScope {
                        cleanGenres.map { genre ->
                            async { fetchGenreItems(origin, type, genre, currentPage) }
                        }.awaitAll().flatten()
                    }
                    if (batch.isNotEmpty()) anyRaw = true
                    val filtered = applyYearFilter(deduplicateItems(batch), cleanYear)
                    collected.addAll(filtered)
                    if (collected.size >= 21 || batch.isEmpty()) return@repeat
                    currentPage++
                }
                val finalItems = deduplicateItems(collected)
                GoojaMCatalogPage(finalItems, anyRaw && finalItems.isNotEmpty())
            }

            cleanYear != null && popularOnly -> {
                val popularPool = fetchPopularPool(origin, type, page)
                val yearItems = fetchYearItems(origin, type, cleanYear, page)
                val popularIds = popularPool.map { it.id }.toSet()
                val intersected = yearItems.filter { it.id in popularIds }
                val finalItems = if (intersected.isNotEmpty()) intersected else applyYearFilter(popularPool, cleanYear).ifEmpty { yearItems }
                GoojaMCatalogPage(deduplicateItems(finalItems), yearItems.size >= 20)
            }

            cleanYear != null -> {
                val yearItems = fetchYearItems(origin, type, cleanYear, page)
                GoojaMCatalogPage(yearItems, yearItems.size >= 20)
            }

            popularOnly -> {
                val items = fetchPopularSinglePage(origin, type, page)
                GoojaMCatalogPage(items, items.size >= 20)
            }

            else -> {
                val items = when (type) {
                    GoojaMContentType.ALL -> coroutineScope {
                        val movies = async { fetchPathItems(origin, "/watch-movies?p=$page", MediaType.MOVIE) }
                        val series = async { fetchPathItems(origin, "/watch-series?p=$page", MediaType.SERIES) }
                        interleave(movies.await(), series.await())
                    }
                    GoojaMContentType.MOVIE -> fetchPathItems(origin, "/watch-movies?p=$page", MediaType.MOVIE)
                    GoojaMContentType.SERIES -> fetchPathItems(origin, "/watch-series?p=$page", MediaType.SERIES)
                }
                GoojaMCatalogPage(deduplicateItems(items), items.size >= 20)
            }
        }
    }

    private suspend fun fetchPopularPool(
        origin: String,
        type: GoojaMContentType,
        page: Int
    ): List<MediaItem> = coroutineScope {
        val pages = if (page <= 1) listOf(1, 2) else listOf(page)
        val combined = pages.map { p ->
            async { fetchPopularSinglePage(origin, type, p) }
        }.awaitAll().flatten()
        deduplicateItems(combined)
    }

    private suspend fun fetchPopularSinglePage(
        origin: String,
        type: GoojaMContentType,
        page: Int
    ): List<MediaItem> {
        return when (type) {
            GoojaMContentType.ALL -> coroutineScope {
                val m = async { fetchPathItems(origin, "/watch-movies-popular?p=$page", MediaType.MOVIE) }
                val s = async { fetchPathItems(origin, "/watch-series-popular?p=$page", MediaType.SERIES) }
                interleave(m.await(), s.await())
            }
            GoojaMContentType.MOVIE -> fetchPathItems(origin, "/watch-movies-popular?p=$page", MediaType.MOVIE)
            GoojaMContentType.SERIES -> fetchPathItems(origin, "/watch-series-popular?p=$page", MediaType.SERIES)
        }
    }

    private suspend fun fetchGenreItems(
        origin: String,
        type: GoojaMContentType,
        genre: String,
        page: Int
    ): List<MediaItem> {
        val encodedGenre = genre.replace(" ", "-")
        return when (type) {
            GoojaMContentType.ALL -> coroutineScope {
                val trends = async { fetchPathItems(origin, "/watch-trends-genre-$encodedGenre?p=$page", null, useSecondGridFirst = true) }
                val movies = async { fetchPathItems(origin, "/watch-movies-genre-$encodedGenre?p=$page", MediaType.MOVIE) }
                val series = async { fetchPathItems(origin, "/watch-series-genre-$encodedGenre?p=$page", MediaType.SERIES) }
                deduplicateItems(trends.await() + interleave(movies.await(), series.await()))
            }
            GoojaMContentType.MOVIE -> fetchPathItems(origin, "/watch-movies-genre-$encodedGenre?p=$page", MediaType.MOVIE)
            GoojaMContentType.SERIES -> fetchPathItems(origin, "/watch-series-genre-$encodedGenre?p=$page", MediaType.SERIES)
        }
    }

    private suspend fun fetchYearItems(
        origin: String,
        type: GoojaMContentType,
        year: String,
        page: Int
    ): List<MediaItem> {
        return when (type) {
            GoojaMContentType.ALL -> coroutineScope {
                val movies = async { fetchPathItems(origin, "/watch-movies-year-$year?p=$page", MediaType.MOVIE) }
                val series = async { fetchPathItems(origin, "/watch-series-year-$year?p=$page", MediaType.SERIES) }
                interleave(movies.await(), series.await())
            }
            GoojaMContentType.MOVIE -> fetchPathItems(origin, "/watch-movies-year-$year?p=$page", MediaType.MOVIE)
            GoojaMContentType.SERIES -> fetchPathItems(origin, "/watch-series-year-$year?p=$page", MediaType.SERIES)
        }
    }

    private fun fetchPathItems(
        origin: String,
        path: String,
        forcedType: MediaType?,
        useSecondGridFirst: Boolean = true
    ): List<MediaItem> {
        val html = getHtml("$origin$path", referer = "$origin/") ?: return emptyList()
        return parseListingHtml(html, origin, forcedType, useSecondGridFirst)
    }

    private fun parseListingHtml(
        html: String,
        origin: String,
        forcedType: MediaType?,
        useSecondGridFirst: Boolean
    ): List<MediaItem> {
        val gridMarker = Regex("""<div[^>]*class="dflex"[^>]*>""", RegexOption.IGNORE_CASE)
        val matches = gridMarker.findAll(html).toList()
        val sliceStart = when {
            useSecondGridFirst && matches.size >= 2 -> matches[1].range.first
            matches.isNotEmpty() -> matches[0].range.first
            else -> 0
        }
        val section = html.substring(sliceStart)
        val cardRegex = Regex(
            """<a[^>]+href="(?:https?://[^"]+)?(/([met][a-zA-Z0-9]{4,12}))"[^>]*title="([^"]+)"[^>]*>.*?<img[^>]+(?:data-src|src)="([^"]+)"[^>]*>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        val items = mutableListOf<MediaItem>()
        val seen = mutableSetOf<String>()
        for (match in cardRegex.findAll(section)) {
            val code = match.groupValues[2].trim()
            if (code.isBlank() || !seen.add(code)) continue
            val rawTitle = decodeHtml(match.groupValues[3]).trim()
            if (rawTitle.isBlank()) continue
            val rawPoster = match.groupValues[4].trim()
            val posterUrl = if (rawPoster.contains("noimg", ignoreCase = true)) "" else absoluteUrl(rawPoster, origin)

            val yearMatch = Regex("""\((\d{4})\)""").find(rawTitle)
            val yearStr = yearMatch?.groupValues?.get(1)
            val dotEpMatch = Regex("""\((\d+)\.(\d+)\)\s*$""").find(rawTitle)
            val wordEpMatch = Regex("""\(S(\d+),\s*Ep(\d+)\)\s*$""", RegexOption.IGNORE_CASE).find(rawTitle)
            val badgeText = when {
                dotEpMatch != null -> "S${dotEpMatch.groupValues[1]} E${dotEpMatch.groupValues[2]}"
                wordEpMatch != null -> "S${wordEpMatch.groupValues[1]} E${wordEpMatch.groupValues[2]}"
                else -> null
            }
            val cleanTitle = rawTitle
                .replace(Regex("""\s*\(\d{4}\)\s*$"""), "")
                .replace(Regex("""\s*\(\d+\.\d+\)\s*$"""), "")
                .replace(Regex("""\s*\(S\d+,\s*Ep\d+\)\s*$""", RegexOption.IGNORE_CASE), "")
                .trim()
                .ifBlank { rawTitle }

            val inferredType = forcedType ?: when {
                code.startsWith("m", ignoreCase = true) -> MediaType.MOVIE
                else -> MediaType.SERIES
            }

            items.add(
                MediaItem(
                    id = "goojam:$code",
                    title = cleanTitle,
                    mediaType = inferredType,
                    posterUrl = posterUrl,
                    year = yearStr,
                    overview = badgeText,
                    provider = "goojam"
                )
            )
        }
        return items
    }

    private fun applyYearFilter(items: List<MediaItem>, year: String?): List<MediaItem> {
        if (year.isNullOrBlank()) return items
        return items.filter { it.year == year }
    }

    private fun interleave(first: List<MediaItem>, second: List<MediaItem>): List<MediaItem> {
        val out = mutableListOf<MediaItem>()
        val max = maxOf(first.size, second.size)
        for (i in 0 until max) {
            if (i < first.size) out.add(first[i])
            if (i < second.size) out.add(second[i])
        }
        return out
    }

    private fun deduplicateItems(items: List<MediaItem>): List<MediaItem> {
        val seen = mutableSetOf<String>()
        return items.filter { seen.add(it.id) }
    }

    suspend fun fetchSeriesDetails(
        idOrCode: String,
        season: Int? = null
    ): GoojaMSeriesDetails? = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext null

        val rawCode = extractCode(idOrCode) ?: return@withContext null
        var seriesCode = rawCode

        if (rawCode.startsWith("e", ignoreCase = true)) {
            val epHtml = getHtml("$origin/$rawCode", referer = "$origin/") ?: return@withContext null
            val refMatch = Regex("href=\"(?:https?://[^\"]+)?/(t[a-zA-Z0-9]{4,12})(?:\\?s=\\d+)?\"").find(epHtml)
            if (refMatch != null) {
                seriesCode = refMatch.groupValues[1]
            }
        }

        val cacheKey = "$seriesCode:${season ?: 0}"
        seriesDetailsCache[cacheKey]?.let { return@withContext it }

        val targetUrl = if (season != null && season > 0) {
            "$origin/$seriesCode?s=$season"
        } else {
            "$origin/$seriesCode"
        }
        val html = getHtml(targetUrl, referer = "$origin/") ?: return@withContext null

        val title = Regex("""<h1[^>]*>(.*?)</h1>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.get(1)
            ?.let { decodeHtml(stripTags(it)).trim() }
            ?.ifBlank { "Series" } ?: "Series"

        val seasonsBlock = Regex("""<div[^>]*id="sesh"[^>]*>(.*?)</div>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.get(1).orEmpty()

        val seasons = Regex("data-season=\"(\\d+)\"")
            .findAll(seasonsBlock)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .distinct()
            .sortedDescending()
            .toList()
            .ifEmpty { listOf(season ?: 1) }

        val activeSeason = Regex("""data-season="(\d+)"[^>]*disabled""", RegexOption.IGNORE_CASE)
            .find(seasonsBlock)?.groupValues?.get(1)?.toIntOrNull()
            ?: season
            ?: seasons.firstOrNull()
            ?: 1

        val seonStart = html.indexOf("id=\"seon\"", ignoreCase = true)
        val seonHtml = if (seonStart >= 0) html.substring(seonStart) else html
        val epRegex = Regex(
            """<div class="seho">.*?<span class="sea">\s*(\d+)\s*</span>.*?<a href="(?:https?://[^"]+)?/([e][a-zA-Z0-9]{4,12})">(.*?)</a>(?:\s*</h1>)?(?:\s*<div class="date">(.*?)</div>)?(?:\s*<p>(.*?)</p>)?""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        val episodes = mutableListOf<GoojaMEpisode>()
        val seenCodes = mutableSetOf<String>()
        for (match in epRegex.findAll(seonHtml)) {
            val epNum = match.groupValues[1].toIntOrNull() ?: continue
            val epCode = match.groupValues[2].trim()
            if (!seenCodes.add(epCode)) continue
            val epTitle = decodeHtml(stripTags(match.groupValues[3])).trim().ifBlank { "Episode $epNum" }
            val airDate = decodeHtml(stripTags(match.groupValues[4])).trim()
            val overview = decodeHtml(stripTags(match.groupValues[5])).trim()
            episodes.add(
                GoojaMEpisode(
                    number = epNum,
                    season = activeSeason,
                    title = epTitle,
                    code = epCode,
                    airDate = airDate,
                    overview = overview
                )
            )
        }

        val details = GoojaMSeriesDetails(
            seriesCode = seriesCode,
            title = title,
            currentSeason = activeSeason,
            seasons = seasons,
            episodes = episodes.sortedBy { it.number }
        )
        seriesDetailsCache["$seriesCode:${season ?: 0}"] = details
        seriesDetailsCache["$seriesCode:$activeSeason"] = details
        details
    }

    suspend fun getStreams(
        idOrUrl: String?,
        season: Int = 1,
        episode: Int = 1,
        titleHint: String? = null,
        probeTracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) {
            return@withContext emptyList()
        }

        var targetCode = idOrUrl?.let { extractCode(it) }

        if (targetCode.isNullOrBlank() && !titleHint.isNullOrBlank()) {
            val isSeries = season > 0 && episode > 0
            targetCode = findCodeByTitle(origin, titleHint, isSeries, probeTracker)
        }

        if (targetCode.isNullOrBlank()) {
            return@withContext emptyList()
        }

        if (targetCode.startsWith("t", ignoreCase = true)) {
            val details = fetchSeriesDetails(targetCode, season = if (season > 0) season else 1)
            val ep = details?.episodes?.firstOrNull { it.number == episode }
                ?: return@withContext emptyList()
            targetCode = ep.code
        }

        var pageUrl = "$origin/$targetCode"
        var html = getHtml(pageUrl, referer = "$origin/")
        if (html.isNullOrBlank()) {
            return@withContext emptyList()
        }

        if (targetCode.startsWith("e", ignoreCase = true) && season > 0 && episode > 0) {
            val pageTitle = Regex("""<title>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .find(html)?.groupValues?.get(1).orEmpty()
            val seMatch = Regex("""Season\s+(\d+)\s+Episode\s+(\d+)""", RegexOption.IGNORE_CASE).find(pageTitle)
            val pageSeason = seMatch?.groupValues?.get(1)?.toIntOrNull()
            val pageEpisode = seMatch?.groupValues?.get(2)?.toIntOrNull()
            if (pageSeason != null && pageEpisode != null && (pageSeason != season || pageEpisode != episode)) {
                val seriesRef = Regex("href=\"(?:https?://[^\"]+)?/(t[a-zA-Z0-9]{4,12})(?:\\?s=\\d+)?\"")
                    .find(html)?.groupValues?.get(1)
                if (!seriesRef.isNullOrBlank()) {
                    val details = fetchSeriesDetails(seriesRef, season = season)
                    val targetEp = details?.episodes?.firstOrNull { it.number == episode }
                    if (targetEp != null && !targetEp.code.equals(targetCode, ignoreCase = true)) {
                        targetCode = targetEp.code
                        pageUrl = "$origin/$targetCode"
                        html = getHtml(pageUrl, referer = "$origin/")
                        if (html.isNullOrBlank()) {
                            return@withContext emptyList()
                        }
                    } else if (targetEp == null) {
                        return@withContext emptyList()
                    }
                }
            }
        }

        probeTracker?.recordStreamResponse(200, html, origin)

        val goRegex = Regex(
            """<a[^>]+href="((?:https?://[^"]+)?/go\.php\?url=[^"]+)"[^>]*>(.*?)</a>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        val candidates = goRegex.findAll(html).map { match ->
            val goUrl = absoluteUrl(decodeHtml(match.groupValues[1]), origin)
            val rawLabel = decodeHtml(stripTags(match.groupValues[2])).replace(Regex("""\s+"""), " ").trim()
            val qualityBadge = Regex("""(4K|2160p|1080p|720p|480p|HDTV|WEB-?DL|BluRay|DVD|CAM)""", RegexOption.IGNORE_CASE)
                .find(rawLabel)?.groupValues?.get(1)?.uppercase() ?: "HD"
            Triple(goUrl, rawLabel, qualityBadge)
        }.toList()

        if (candidates.isEmpty()) {
            return@withContext emptyList()
        }

        val wootlyCandidates = candidates.filter { it.second.contains("wootly", ignoreCase = true) }
        val av1Candidates = candidates.filter {
            !it.second.contains("wootly", ignoreCase = true) &&
                (it.second.contains("av1", ignoreCase = true) || it.second.contains("opus", ignoreCase = true))
        }

        val streams = mutableListOf<StreamSource>()
        for ((goUrl, _, badge) in wootlyCandidates) {
            val resolved = resolveWootlyStream(goUrl, pageUrl, badge, mirrorLabel = "Wootly")
            if (resolved != null) {
                streams.add(resolved)
                break
            }
        }
        for ((goUrl, _, badge) in av1Candidates) {
            val resolved = resolveWootlyStream(goUrl, pageUrl, badge, mirrorLabel = "AV1.Opus")
            if (resolved != null) {
                streams.add(resolved)
                break
            }
        }

        streams
    }

    private fun azBucketForTitle(title: String): String {
        val stripped = title.trim()
            .replace(Regex("^(?:the|a|an)\\s+", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { title.trim() }
        val first = stripped.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() ?: return "0"
        return when {
            first in 'A'..'Z' -> first.toString()
            first in '0'..'9' -> first.toString()
            else -> "0"
        }
    }

    private suspend fun fetchAzBucket(
        origin: String,
        isSeries: Boolean,
        bucket: String
    ): Pair<List<MediaItem>, Boolean> {
        val prefix = if (isSeries) "watch-series-az" else "watch-movies-az"
        val cacheKey = "$origin|$prefix|$bucket"
        azIndexCache[cacheKey]?.let { return it to true }

        val forcedType = if (isSeries) MediaType.SERIES else MediaType.MOVIE
        val collected = mutableListOf<MediaItem>()
        val seenIds = mutableSetOf<String>()
        var reachable = false

        var page = 1
        val maxPages = 6
        while (page <= maxPages) {
            val path = if (page == 1) "/$prefix-$bucket" else "/$prefix-$bucket?p=$page"
            val html = getHtml("$origin$path", referer = "$origin/") ?: break
            reachable = true
            val pageItems = parseListingHtml(html, origin, forcedType, useSecondGridFirst = false)
            if (pageItems.isEmpty()) break
            for (item in pageItems) {
                if (seenIds.add(item.id)) {
                    collected.add(item)
                }
            }
            val nextPageMarker = "$prefix-$bucket?p=${page + 1}"
            if (!html.contains(nextPageMarker, ignoreCase = true)) break
            page++
        }

        if (collected.isNotEmpty()) {
            azIndexCache[cacheKey] = collected
        }
        return collected to reachable
    }

    private suspend fun findCodeByTitle(
        origin: String,
        titleHint: String,
        preferSeries: Boolean,
        probeTracker: ProviderProbeTracker? = null
    ): String? {
        val cacheKey = "${titleHint.trim().lowercase()}:$preferSeries"
        titleCodeCache[cacheKey]?.let {
            probeTracker?.recordSearchResponse(200, "cache-hit", origin)
            return it
        }

        val bucket = azBucketForTitle(titleHint)
        val (primaryAz, primaryReachable) = fetchAzBucket(origin, preferSeries, bucket)
        if (primaryReachable) {
            probeTracker?.recordSearchResponse(200, "az-ok", origin)
        }
        val primaryAzMatch = MediaMatcher.findBestMatch(
            candidates = primaryAz,
            targetTitle = titleHint,
            isSeries = preferSeries
        )
        if (primaryAzMatch != null) {
            val code = extractCode(primaryAzMatch.id)
            if (code != null) {
                titleCodeCache[cacheKey] = code
                return code
            }
        }

        val (secondaryAz, secondaryReachable) = fetchAzBucket(origin, !preferSeries, bucket)
        if (secondaryReachable) {
            probeTracker?.recordSearchResponse(200, "az-ok", origin)
        }
        val secondaryAzMatch = MediaMatcher.findBestMatch(
            candidates = secondaryAz,
            targetTitle = titleHint,
            isSeries = !preferSeries
        )
        if (secondaryAzMatch != null) {
            val code = extractCode(secondaryAzMatch.id)
            if (code != null) {
                titleCodeCache[cacheKey] = code
                return code
            }
        }

        if (primaryAz.isEmpty() && secondaryAz.isEmpty()) {
            val primaryPaths = if (preferSeries) {
                listOf("/watch-series-popular", "/watch-series")
            } else {
                listOf("/watch-movies-popular", "/watch-movies")
            }
            val primaryPool = coroutineScope {
                primaryPaths.map { path ->
                    async { fetchPathItems(origin, path, null) }
                }.awaitAll().flatten()
            }
            if (primaryPool.isNotEmpty()) {
                probeTracker?.recordSearchResponse(200, "catalog-ok", origin)
            }
            val primaryBest = MediaMatcher.findBestMatch(
                candidates = primaryPool,
                targetTitle = titleHint,
                isSeries = preferSeries
            )
            if (primaryBest != null) {
                val code = extractCode(primaryBest.id)
                if (code != null) {
                    titleCodeCache[cacheKey] = code
                    return code
                }
            }
        }

        return null
    }

    private fun resolveWootlyStream(
        goUrl: String,
        referer: String,
        fallbackBadge: String,
        mirrorLabel: String = "Wootly"
    ): StreamSource? {
        return try {
            val wootlyReq = Request.Builder()
                .url(goUrl)
                .header("User-Agent", userAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Referer", referer)
                .build()

            val (wootlyPageUrl, wootlyHtml) = client.newCall(wootlyReq).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.request.url.toString() to resp.body?.string().orEmpty()
            }

            val fileTitle = Regex("""<title>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
                .find(wootlyHtml)?.groupValues?.get(1)?.trim().orEmpty()

            val iframeUrl = Regex("<iframe[^>]+src=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
                .find(wootlyHtml)?.groupValues?.get(1)?.trim().orEmpty()
            if (iframeUrl.isBlank()) return null

            val iframeHttpUrl = iframeUrl.toHttpUrlOrNull() ?: return null
            val iframeOrigin = "${iframeHttpUrl.scheme}://${iframeHttpUrl.host}"

            val iframeHtml = fetchWithRetry(iframeUrl, referer = wootlyPageUrl) ?: return null
            val formInputs = Regex("<input[^>]+name=\"([^\"]+)\"[^>]*value=\"([^\"]*)\"", RegexOption.IGNORE_CASE)
                .findAll(iframeHtml)
                .associate { it.groupValues[1] to it.groupValues[2] }
                .ifEmpty { mapOf("qdfx" to "1") }

            val formBody = FormBody.Builder().apply {
                for ((k, v) in formInputs) add(k, v)
            }.build()

            val postHtml = postWithRetry(iframeUrl, formBody, iframeOrigin) ?: return null

            val tk = Regex("""tk\s*=\s*['"]([^'"]+)['"]""").find(postHtml)?.groupValues?.get(1).orEmpty()
            val vd = Regex("""vd\s*=\s*['"]([^'"]+)['"]""").find(postHtml)?.groupValues?.get(1).orEmpty()
            if (tk.isBlank() || vd.isBlank()) return null

            val grabUrl = "$iframeOrigin/grabm?t=${URLEncoder.encode(tk, "UTF-8")}&id=${URLEncoder.encode(vd, "UTF-8")}"
            val sourceUrl = fetchWithRetry(grabUrl, referer = iframeUrl)?.trim().orEmpty()
            if (!sourceUrl.startsWith("http")) return null

            val resolvedCdnUrl = resolveRedirectLocation(sourceUrl, referer = "$iframeOrigin/")
            val finalUrl = resolvedCdnUrl ?: sourceUrl
            val isDirectCdn = resolvedCdnUrl != null && !resolvedCdnUrl.contains("wootly.ch", ignoreCase = true)

            val detectedQuality = when {
                fileTitle.contains("2160p", true) || fileTitle.contains("4k", true) -> "2160p"
                fileTitle.contains("1080p", true) -> "1080p"
                fileTitle.contains("720p", true) -> "720p"
                fileTitle.contains("480p", true) -> "480p"
                fallbackBadge == "1080P" -> "1080p"
                fallbackBadge == "720P" -> "720p"
                else -> "HD"
            }
            val isWebm = fileTitle.contains(".webm", true) ||
                finalUrl.contains(".webm", true) ||
                mirrorLabel.contains("av1", true)
            val detectedFormat = if (isWebm) "WEBM" else "MP4"
            val detectedCodec = when {
                fileTitle.contains("av1", true) || mirrorLabel.contains("av1", true) -> "AV1"
                fileTitle.contains("x265", true) || fileTitle.contains("hevc", true) -> "HEVC"
                fileTitle.contains("x264", true) || fileTitle.contains("h264", true) -> "H264"
                else -> null
            }
            val displayLabel = fileTitle.ifBlank { "$mirrorLabel Direct $detectedFormat ($detectedQuality)" }
            val playbackHeaders = if (isDirectCdn) {
                mapOf("User-Agent" to userAgent)
            } else {
                val mp4HttpUrl = finalUrl.toHttpUrlOrNull()
                val cookieHeader = if (mp4HttpUrl != null) cookieJar.cookieHeaderFor(mp4HttpUrl) else ""
                buildMap {
                    put("User-Agent", userAgent)
                    put("Referer", "$iframeOrigin/")
                    put("Origin", iframeOrigin)
                    if (cookieHeader.isNotBlank()) {
                        put("Cookie", cookieHeader)
                    }
                }
            }

            StreamSource(
                quality = detectedQuality,
                category = detectedQuality,
                format = detectedFormat,
                url = finalUrl,
                headers = playbackHeaders,
                directFile = true,
                codec = detectedCodec,
                label = "$mirrorLabel • $detectedQuality $detectedFormat",
                title = displayLabel,
                mirrorName = mirrorLabel,
                provider = "goojam",
                isStreamable = true
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveRedirectLocation(url: String, referer: String, maxHops: Int = 3): String? {
        var current = url
        var resolved: String? = null
        repeat(maxHops) {
            val location = try {
                noRedirectClient.newCall(
                    Request.Builder()
                        .url(current)
                        .header("User-Agent", userAgent)
                        .header("Referer", referer)
                        .header("Range", "bytes=0-1")
                        .build()
                ).execute().use { resp ->
                    if (resp.code in 301..308) {
                        resp.header("Location")?.trim()
                    } else {
                        null
                    }
                }
            } catch (_: Exception) {
                null
            }
            if (location.isNullOrBlank()) return resolved
            val next = current.toHttpUrlOrNull()?.resolve(location)?.toString() ?: return resolved
            resolved = next
            current = next
        }
        return resolved
    }

    private fun fetchWithRetry(url: String, referer: String, attempts: Int = 2): String? {
        repeat(attempts) { idx ->
            val html = getHtml(url, referer = referer)
            if (!html.isNullOrBlank()) return html
            if (idx + 1 < attempts) {
                try {
                    Thread.sleep(450L)
                } catch (_: InterruptedException) {
                    return null
                }
            }
        }
        return null
    }

    private fun postWithRetry(
        url: String,
        formBody: FormBody,
        origin: String,
        attempts: Int = 2
    ): String? {
        repeat(attempts) { idx ->
            val body = try {
                client.newCall(
                    Request.Builder()
                        .url(url)
                        .post(formBody)
                        .header("User-Agent", userAgent)
                        .header("Referer", url)
                        .header("Origin", origin)
                        .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                        .build()
                ).execute().use { resp ->
                    if (!resp.isSuccessful) null else resp.body?.string()
                }
            } catch (_: Exception) {
                null
            }
            if (!body.isNullOrBlank()) return body
            if (idx + 1 < attempts) {
                try {
                    Thread.sleep(450L)
                } catch (_: InterruptedException) {
                    return null
                }
            }
        }
        return null
    }

    private fun extractCode(idOrUrl: String): String? {
        val cleaned = idOrUrl.trim()
        if (cleaned.startsWith("goojam:", ignoreCase = true)) {
            return cleaned.removePrefix("goojam:").removePrefix("GOOJAM:").trim('/').takeIf { it.isNotBlank() }
        }
        val match = Regex("""/([met][a-zA-Z0-9]{4,12})(?:\?|$|/)""").find(cleaned)
        if (match != null) return match.groupValues[1]
        if (Regex("""^[met][a-zA-Z0-9]{4,12}$""").matches(cleaned)) return cleaned
        return null
    }

    private fun stripTags(raw: String): String =
        raw.replace(Regex("""<[^>]+>"""), " ")

    private fun decodeHtml(raw: String): String =
        raw.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")

    companion object {
        val GENRES: List<GoojaMFilterOption> = listOf(
            "Action", "Adventure", "Animation", "Biography", "Comedy",
            "Crime", "Documentary", "Drama", "Family", "Fantasy",
            "Film-Noir", "Game-Show", "History", "Horror", "Music",
            "Musical", "Mystery", "News", "Reality-TV", "Romance",
            "Sci-Fi", "Short", "Sport", "Talk-Show", "Thriller",
            "War", "Western"
        ).map { GoojaMFilterOption(label = it, value = it) }

        val YEARS: List<GoojaMFilterOption> = (2026 downTo 1990).map {
            GoojaMFilterOption(label = it.toString(), value = it.toString())
        }
    }
}
