package com.sumanonline.sumanmovies.data.remote.uhdmovies

import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaDetails
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.Season
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.util.MediaMatcher
import com.sumanonline.sumanmovies.util.StreamHealthValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class UHDMoviesMobileClient {

    private val baseUrl: String
        get() = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("UHDMovies", "https://uhdmovies.forum")
    private val mobileUserAgent =
        "Mozilla/5.0 (Linux; Android 13; SM-S908B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private val cookieStore = ConcurrentHashMap<String, MutableList<Cookie>>()
    private val cookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val list = cookieStore.getOrPut(url.host) { mutableListOf() }
            synchronized(list) {
                for (c in cookies) {
                    list.removeAll { it.name == c.name }
                    list.add(c)
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val now = System.currentTimeMillis()
            val result = mutableListOf<Cookie>()
            for ((domain, list) in cookieStore) {
                if (url.host == domain || url.host.endsWith(".$domain")) {
                    synchronized(list) {
                        list.removeAll { it.expiresAt < now }
                        result.addAll(list)
                    }
                }
            }
            return result
        }
    }

    private val client = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val noRedirectClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(4, 5, TimeUnit.MINUTES))
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val sitemapMutex = Mutex()
    @Volatile
    private var cachedSitemapSlugs: List<String> = emptyList()
    @Volatile
    private var cachedSitemapAt: Long = 0L
    private val sitemapCacheTtlMs = 30L * 60L * 1000L

    private data class ReleaseEntry(
        val season: Int,
        val episode: Int,
        val quality: String,
        val size: String?,
        val releaseTitle: String,
        val url: String
    )

    fun getGenres(): List<ProviderCatalogGenre> = listOf(
        ProviderCatalogGenre("All Latest", ""),
        ProviderCatalogGenre("4K HDR", "4k-hdr/"),
        ProviderCatalogGenre("2160p HEVC", "2160p-hevc/"),
        ProviderCatalogGenre("1080p 10Bit", "1080p-10bit/"),
        ProviderCatalogGenre("Movies", "movies/"),
        ProviderCatalogGenre("TV Shows", "tv-shows/"),
        ProviderCatalogGenre("Dual Audio Movies", "movies/dual-audio-movies/"),
        ProviderCatalogGenre("English Movies", "movies/english-movies/"),
        ProviderCatalogGenre("Hollywood Collection", "movies/collection-movies/")
    )

    suspend fun getCatalog(
        tabId: String = "all",
        genre: ProviderCatalogGenre? = null,
        page: Int = 1,
        probeTracker: ProviderProbeTracker? = null
    ): Pair<List<MediaItem>, Boolean> = withContext(Dispatchers.IO) {
        val pathSegment = (genre?.filterValue ?: if (tabId == "all") "" else tabId).trimStart('/')
        val url = buildString {
            append(baseUrl)
            append("/")
            if (pathSegment.isNotBlank()) {
                append(pathSegment.trimEnd('/'))
                append("/")
            }
            if (page > 1) {
                append("page/$page/")
            }
        }
        val html = fetchHtml(url, "$baseUrl/", probeTracker, isSearch = false) ?: return@withContext Pair(emptyList(), false)
        val items = parseArticleCards(html)
        val hasMore = html.contains("next page-numbers", ignoreCase = true) ||
            html.contains("/page/${page + 1}/", ignoreCase = true) ||
            items.size >= 10
        Pair(items, hasMore)
    }

    suspend fun search(
        query: String,
        page: Int = 1,
        probeTracker: ProviderProbeTracker? = null
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val uhdHost = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getHost("UHDMovies", "uhdmovies.forum")
        val slugs = getOrLoadSitemapSlugs(probeTracker)
        if (slugs.isEmpty()) return@withContext emptyList()
        probeTracker?.recordSearchResponse(200, "ok", uhdHost)

        val queryTokens = clean.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .split(Regex("\\s+"))
            .filter { it.length >= 2 || it.all { ch -> ch.isDigit() } }
            .distinct()
        if (queryTokens.isEmpty()) return@withContext emptyList()

        val phraseSlug = queryTokens.joinToString("-")
        val scored = slugs.mapNotNull { slug ->
            val lowSlug = slug.lowercase()
            val slugWords = lowSlug.split("-")
            var matched = 0
            for (tok in queryTokens) {
                if (slugWords.contains(tok) || lowSlug.contains(tok)) {
                    matched++
                }
            }
            if (matched == 0) return@mapNotNull null
            if (queryTokens.size >= 2 && matched < queryTokens.size) return@mapNotNull null
            var score = matched * 100
            if (lowSlug.contains(phraseSlug)) score += 250
            if (lowSlug.startsWith("download-$phraseSlug")) score += 150
            score -= slug.length / 5
            slug to score
        }.sortedByDescending { it.second }

        val pageSize = 15
        val offset = ((page - 1).coerceAtLeast(0)) * pageSize
        scored.drop(offset).take(pageSize).map { (slug, _) ->
            sitemapSlugToMediaItem(slug)
        }
    }

    private suspend fun getOrLoadSitemapSlugs(probeTracker: ProviderProbeTracker? = null): List<String> {
        val now = System.currentTimeMillis()
        if (cachedSitemapSlugs.isNotEmpty() && (now - cachedSitemapAt) < sitemapCacheTtlMs) {
            return cachedSitemapSlugs
        }
        return sitemapMutex.withLock {
            val recheckNow = System.currentTimeMillis()
            if (cachedSitemapSlugs.isNotEmpty() && (recheckNow - cachedSitemapAt) < sitemapCacheTtlMs) {
                return@withLock cachedSitemapSlugs
            }
            val uhdHost = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getHost("UHDMovies", "uhdmovies.forum")
            val indexXml = fetchHtml("$baseUrl/sitemap_index.xml", "$baseUrl/", probeTracker, isSearch = true)
                ?: fetchHtml("$baseUrl/wp-sitemap.xml", "$baseUrl/", probeTracker, isSearch = true)
            val sitemapUrls = if (!indexXml.isNullOrBlank()) {
                Regex("""<loc>(https?://${Regex.escape(uhdHost)}/post-sitemap\d*\.xml)</loc>""", RegexOption.IGNORE_CASE)
                    .findAll(indexXml)
                    .map { it.groupValues[1] }
                    .toList()
            } else {
                emptyList()
            }

            val allSlugs = if (sitemapUrls.isNotEmpty()) {
                val slugRegex = Regex("""<loc>https?://${Regex.escape(uhdHost)}/([^/<\s]+)/?</loc>""", RegexOption.IGNORE_CASE)
                coroutineScope {
                    sitemapUrls.map { smUrl ->
                        async(Dispatchers.IO) {
                            val xml = fetchHtml(smUrl, "$baseUrl/") ?: return@async emptyList()
                            slugRegex.findAll(xml).map { it.groupValues[1].trim() }.toList()
                        }
                    }.awaitAll().flatten()
                }
            } else {
                val feedXml = fetchHtml("$baseUrl/feed/", "$baseUrl/", probeTracker, isSearch = true) ?: ""
                Regex("""<link>https?://${Regex.escape(uhdHost)}/([^/<\s]+)/?</link>""", RegexOption.IGNORE_CASE)
                    .findAll(feedXml)
                    .map { it.groupValues[1].trim() }
                    .toList()
            }

            val cleaned = allSlugs
                .filter { it.isNotBlank() && !it.startsWith("category") && !it.startsWith("tag") }
                .distinct()
            if (cleaned.isNotEmpty()) {
                cachedSitemapSlugs = cleaned
                cachedSitemapAt = System.currentTimeMillis()
            }
            cleaned
        }
    }

    private fun sitemapSlugToMediaItem(slug: String): MediaItem {
        val rawWords = slug
            .removePrefix("download-")
            .replace("-", " ")
        val title = cleanDisplayTitle(rawWords)
        val year = Regex("""\b(19\d{2}|20\d{2})\b""").find(slug)?.groupValues?.get(1)
        val isSeries = slug.contains("season-", ignoreCase = true) ||
            Regex("""(?:^|-)s\d{1,2}(?:-|$)""", RegexOption.IGNORE_CASE).containsMatchIn(slug) ||
            slug.contains("tv-series", ignoreCase = true)
        return MediaItem(
            id = "uhdmovies:$slug",
            title = title,
            overview = rawWords.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() },
            posterUrl = null,
            backdropUrl = null,
            year = year,
            mediaType = if (isSeries) MediaType.SERIES else MediaType.MOVIE,
            provider = "uhdmovies"
        )
    }

    private fun parseArticleCards(html: String): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val seen = mutableSetOf<String>()
        val uhdHost = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getHost("UHDMovies", "uhdmovies.forum")
        val articleRegex = Regex("""<article[^>]*class="([^"]*)"[^>]*>([\s\S]*?)</article>""", RegexOption.IGNORE_CASE)
        val linkRegex = Regex("""<a[^>]+href=["'](https?://${Regex.escape(uhdHost)}/([^"'/?#]+)/?)["'][^>]*>""", RegexOption.IGNORE_CASE)

        for (m in articleRegex.findAll(html)) {
            val classes = m.groupValues[1].lowercase()
            val block = m.groupValues[2]

            val linkMatch = linkRegex.find(block) ?: continue
            val slug = linkMatch.groupValues[2].trim()
            if (slug.isBlank() || slug.startsWith("category") || slug.startsWith("tag") || !seen.add(slug)) continue

            val rawTitle = Regex("""title=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(linkMatch.groupValues[0])?.groupValues?.get(1)
                ?: Regex("""<h2[^>]*class="[^"]*entry-title[^"]*"[^>]*>[\s\S]*?<a[^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
                    .find(block)?.groupValues?.get(1)?.replace(Regex("<[^>]+>"), "")
                ?: slug.replace("-", " ")

            val title = cleanDisplayTitle(rawTitle)
            val poster = extractCardImage(block)
            val year = Regex("""\b(19\d{2}|20\d{2})\b""").find(rawTitle)?.groupValues?.get(1)
            val isSeries = classes.contains("category-tv-series") ||
                classes.contains("category-tv-shows") ||
                classes.contains("1080p-series") ||
                rawTitle.contains("Season", ignoreCase = true) ||
                Regex("""\bS\d{1,2}E\d{1,2}\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawTitle)

            items.add(
                MediaItem(
                    id = "uhdmovies:$slug",
                    title = title,
                    overview = decodeHtml(rawTitle).trim(),
                    posterUrl = poster,
                    backdropUrl = poster,
                    year = year,
                    mediaType = if (isSeries) MediaType.SERIES else MediaType.MOVIE,
                    provider = "uhdmovies"
                )
            )
        }
        return items
    }

    suspend fun getDetails(idOrSlug: String): MediaDetails? = withContext(Dispatchers.IO) {
        val slug = idOrSlug.removePrefix("uhdmovies:").trim().trim('/')
        if (slug.isBlank()) return@withContext null
        val postUrl = "$baseUrl/$slug/"
        val html = fetchHtml(postUrl, "$baseUrl/") ?: return@withContext null

        val rawTitle = Regex("""<h1[^>]*class="[^"]*entry-title[^"]*"[^>]*>([\s\S]*?)</h1>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.replace(Regex("<[^>]+>"), "")
            ?: Regex("""<meta\s+property="og:title"\s+content="([^"]+)"""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)
            ?: slug.replace("-", " ")

        val title = cleanDisplayTitle(rawTitle)
        val year = Regex("""\b(19\d{2}|20\d{2})\b""").find(rawTitle)?.groupValues?.get(1)
        val poster = Regex("""<meta\s+property="og:image"\s+content="([^"]+)"""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.trim()
            ?: extractCardImage(html)
        val overview = Regex("""<meta\s+property="og:description"\s+content="([^"]+)"""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.let { decodeHtml(it) }?.trim()
            ?: decodeHtml(rawTitle).trim()

        val releaseEntries = parseReleaseEntries(html, rawTitle)
        val isSeries = releaseEntries.any { it.episode > 0 } ||
            rawTitle.contains("Season", ignoreCase = true) ||
            Regex("""\bS\d{1,2}E\d{1,2}\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawTitle)

        val seasonsList = mutableListOf<Season>()
        if (isSeries) {
            val groupedBySeason = releaseEntries.filter { it.episode > 0 }.groupBy { it.season.coerceAtLeast(1) }
            for ((sNum, entries) in groupedBySeason.toSortedMap()) {
                val epNumbers = entries.map { it.episode }.distinct().sorted()
                val episodes = epNumbers.map { epNum ->
                    val epEntries = entries.filter { it.episode == epNum }
                    val quals = epEntries.map { it.quality }.distinct().joinToString(" / ")
                    Episode(
                        id = "uhdmovies:$slug-S${sNum}E$epNum",
                        seasonNumber = sNum,
                        episodeNumber = epNum,
                        title = if (quals.isNotBlank()) "Episode $epNum ($quals)" else "Episode $epNum",
                        overview = epEntries.firstOrNull()?.releaseTitle ?: overview,
                        stillUrl = poster
                    )
                }
                seasonsList.add(
                    Season(
                        seasonNumber = sNum,
                        name = "Season $sNum",
                        episodeCount = episodes.size,
                        episodes = episodes
                    )
                )
            }
        }

        MediaDetails(
            id = "uhdmovies:$slug",
            title = title,
            overview = overview,
            posterUrl = poster,
            backdropUrl = poster,
            year = year,
            mediaType = if (isSeries) MediaType.SERIES else MediaType.MOVIE,
            provider = "uhdmovies",
            genres = listOf(if (isSeries) "TV Series" else "4K / UHD"),
            seasons = seasonsList
        )
    }

    suspend fun resolveStreams(
        idOrSlug: String,
        season: Int = 1,
        episode: Int = 1,
        title: String? = null,
        releaseYear: String? = null,
        isMovie: Boolean = false,
        probeTracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val cleanId = idOrSlug.removePrefix("uhdmovies:").trim().trim('/')
        val isDirectSlug = idOrSlug.startsWith("uhdmovies:", ignoreCase = true) ||
            (cleanId.isNotBlank() && cleanId.contains("-") && !cleanId.startsWith("tt"))

        val resolvedSlug = if (isDirectSlug && cleanId.isNotBlank()) {
            cleanId
        } else {
            val cleanTitle = (title ?: "").trim()
            if (cleanTitle.isBlank()) return@withContext emptyList()
            val queries = MediaMatcher.buildSearchQueries(cleanTitle)
            val candidates = mutableListOf<MediaItem>()
            for (q in queries) {
                val res = search(q, 1, probeTracker)
                if (res.isNotEmpty()) {
                    candidates.addAll(res)
                    break
                }
            }
            val filtered = if (isMovie) {
                candidates.filter { it.mediaType == MediaType.MOVIE }
            } else {
                candidates.filter { it.mediaType != MediaType.MOVIE }
            }.ifEmpty { candidates }
            val match = MediaMatcher.findBestMatch(
                filtered,
                targetTitle = cleanTitle,
                targetYear = releaseYear,
                season = season,
                isSeries = !isMovie
            ) ?: return@withContext emptyList()
            match.id.removePrefix("uhdmovies:").trim().trim('/')
        }

        if (resolvedSlug.isBlank()) return@withContext emptyList()
        probeTracker?.markContentMatched()

        val postUrl = "$baseUrl/$resolvedSlug/"
        val html = fetchHtml(postUrl, "$baseUrl/", probeTracker, isSearch = false) ?: return@withContext emptyList()
        val entries = parseReleaseEntries(html, title ?: resolvedSlug)
        if (entries.isEmpty()) return@withContext emptyList()

        val targetEntries = if (isMovie) {
            entries.filter { it.episode == 0 }.ifEmpty { entries }
        } else {
            val exact = entries.filter { it.season == season.coerceAtLeast(1) && it.episode == episode.coerceAtLeast(1) }
            if (exact.isNotEmpty()) {
                exact
            } else {
                entries.filter { it.episode == episode.coerceAtLeast(1) }
            }
        }

        if (targetEntries.isEmpty()) return@withContext emptyList()

        val resolved = coroutineScope {
            targetEntries.map { entry ->
                async {
                    resolveEntryToStreams(entry)
                }
            }.awaitAll().flatten()
        }

        val deduped = resolved.distinctBy { it.url }
        if (deduped.isNotEmpty()) {
            probeTracker?.recordRawStreamsFound(deduped.size)
        }
        deduped
    }

    private fun parseReleaseEntries(html: String, fallbackTitle: String): List<ReleaseEntry> {
        val ecMatch = Regex("""<div[^>]*class="[^"]*entry-content[^"]*"[^>]*>([\s\S]*?)</div>\s*(?:<footer|<!--)""", RegexOption.IGNORE_CASE)
            .find(html)
        val content = ecMatch?.groupValues?.get(1) ?: html

        val entries = mutableListOf<ReleaseEntry>()
        var currentSeason = extractSeasonFromText(fallbackTitle) ?: 1
        var currentQuality = extractQualityFromText(fallbackTitle)
        var currentSize: String? = null
        var currentReleaseTitle = decodeHtml(fallbackTitle).trim()

        val blockRegex = Regex("""<(p|h[1-6])[^>]*>([\s\S]*?)</\1>""", RegexOption.IGNORE_CASE)
        val anchorRegex = Regex("""<a[^>]+href=["'](https?://[^"']+)["'][^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)

        for (m in blockRegex.findAll(content)) {
            val inner = m.groupValues[2]
            val plainText = decodeHtml(inner.replace(Regex("<[^>]+>"), " "))
                .replace(Regex("\\s+"), " ")
                .trim()

            val anchors = anchorRegex.findAll(inner).toList()
            val dlAnchors = anchors.filter { a ->
                val href = a.groupValues[1]
                val label = decodeHtml(a.groupValues[2].replace(Regex("<[^>]+>"), " ")).trim()
                val isZip = label.contains("zip", ignoreCase = true) || label.contains("pack", ignoreCase = true)
                val uhdHost = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getHost("UHDMovies", "uhdmovies.forum")
                val isNav = href.contains("$uhdHost/", ignoreCase = true) ||
                    href.contains("t.me/", ignoreCase = true) ||
                    href.contains("moviesmod.", ignoreCase = true)
                val lowLabel = label.lowercase()
                val isCategoryBadge = lowLabel in setOf(
                    "hevc", "uhdmovies", "3d movies", "4k hdr", "4k 2160p",
                    "1080p uhd", "1080p 60fps", "1080p x264 uhd", "1080p x265 10bit"
                )
                val isSupportedLink = !isCategoryBadge && (
                    href.contains("thenaukriadda.in", ignoreCase = true) ||
                        href.contains("driveseed.", ignoreCase = true) ||
                        href.contains("driveleech.", ignoreCase = true) ||
                        href.contains("hubcloud.", ignoreCase = true) ||
                        label.contains("Episode", ignoreCase = true) ||
                        label.contains("G-Drive", ignoreCase = true) ||
                        label.contains("Download", ignoreCase = true)
                    )
                !isZip && !isNav && isSupportedLink
            }

            if (dlAnchors.isEmpty()) {
                if (plainText.isNotBlank() && (
                        plainText.contains("1080p", ignoreCase = true) ||
                            plainText.contains("2160p", ignoreCase = true) ||
                            plainText.contains("720p", ignoreCase = true) ||
                            plainText.contains("480p", ignoreCase = true) ||
                            plainText.contains("4K", ignoreCase = true) ||
                            plainText.contains("WEB-DL", ignoreCase = true) ||
                            plainText.contains("BluRay", ignoreCase = true) ||
                            Regex("""\bS\d{1,2}\b""", RegexOption.IGNORE_CASE).containsMatchIn(plainText) ||
                            Regex("""\bSeason\s*\d+\b""", RegexOption.IGNORE_CASE).containsMatchIn(plainText)
                    ) && !plainText.contains("Here you can download", ignoreCase = true)
                ) {
                    extractSeasonFromText(plainText)?.let { currentSeason = it }
                    currentQuality = extractQualityFromText(plainText)
                    currentSize = extractSizeFromText(plainText) ?: currentSize
                    currentReleaseTitle = plainText
                }
                continue
            }

            for (a in dlAnchors) {
                val href = a.groupValues[1].trim()
                val label = decodeHtml(a.groupValues[2].replace(Regex("<[^>]+>"), " "))
                    .replace(Regex("\\s+"), " ")
                    .trim()

                val epFromLabel = Regex("""(?:Episode|Ep|E)\s*0*(\d+)""", RegexOption.IGNORE_CASE)
                    .find(label)?.groupValues?.get(1)?.toIntOrNull()
                val seasonFromLabel = extractSeasonFromText(label) ?: currentSeason
                val qualFromLabel = if (label.contains("2160") || label.contains("4K", ignoreCase = true) ||
                    label.contains("1080") || label.contains("720") || label.contains("480")
                ) {
                    extractQualityFromText(label)
                } else {
                    currentQuality
                }

                entries.add(
                    ReleaseEntry(
                        season = seasonFromLabel,
                        episode = epFromLabel ?: 0,
                        quality = qualFromLabel,
                        size = currentSize,
                        releaseTitle = currentReleaseTitle,
                        url = href
                    )
                )
            }
        }
        return entries
    }

    private fun resolveEntryToStreams(entry: ReleaseEntry): List<StreamSource> {
        val targetLockerUrl = unwrapToFileHost(entry.url) ?: return emptyList()
        val (r2Url, googleInstantUrl, resumeCloudUrl) = resolveDriveSeedLinks(targetLockerUrl)

        val streams = mutableListOf<StreamSource>()
        val isMp4 = entry.releaseTitle.contains(".mp4", ignoreCase = true)
        val format = if (isMp4) "MP4" else "MKV"
        val sizeTag = if (!entry.size.isNullOrBlank()) " [${entry.size}]" else ""
        val audioTag = extractAudioTag(entry.releaseTitle)

        val r2Candidates = listOfNotNull(r2Url, resumeCloudUrl).distinct()
        for (url in r2Candidates) {
            StreamHealthValidator.markHealth(url, true)
            streams.add(
                StreamSource(
                    quality = entry.quality,
                    format = format,
                    url = url,
                    headers = mapOf("User-Agent" to mobileUserAgent),
                    directFile = true,
                    label = "[${entry.quality}] R2 Cloud$sizeTag",
                    provider = "uhdmovies",
                    audioLangs = audioTag,
                    title = entry.releaseTitle,
                    sizeFormatted = entry.size,
                    mirrorName = "R2 Cloud"
                )
            )
        }

        if (!googleInstantUrl.isNullOrBlank()) {
            StreamHealthValidator.markHealth(googleInstantUrl, true)
            streams.add(
                StreamSource(
                    quality = entry.quality,
                    format = format,
                    url = googleInstantUrl,
                    headers = mapOf("User-Agent" to mobileUserAgent),
                    directFile = true,
                    label = "[${entry.quality}] Google Direct$sizeTag",
                    provider = "uhdmovies",
                    audioLangs = audioTag,
                    title = entry.releaseTitle,
                    sizeFormatted = entry.size,
                    mirrorName = "Google Direct"
                )
            )
        }

        return streams
    }

    private fun unwrapToFileHost(startUrl: String): String? {
        if (startUrl.contains("driveseed.", ignoreCase = true) ||
            startUrl.contains("driveleech.", ignoreCase = true) ||
            startUrl.contains("hubcloud.", ignoreCase = true)
        ) {
            return startUrl
        }
        if (!startUrl.contains("thenaukriadda.in", ignoreCase = true)) {
            return startUrl
        }

        return try {
            val html1 = fetchHtml(startUrl, "$baseUrl/") ?: return null
            val lpHttp = Regex("""name="_lp_http"\s+value="([^"]+)"""").find(html1)?.groupValues?.get(1)
                ?: return extractHostRedirectFromHtml(html1)

            val hostBase = "https://en.thenaukriadda.in"
            val req2 = Request.Builder()
                .url("$hostBase/")
                .post(FormBody.Builder().add("_lp_http", lpHttp).build())
                .header("User-Agent", mobileUserAgent)
                .header("Referer", startUrl)
                .build()
            val html2 = client.newCall(req2).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string() ?: ""
            }

            var currentHtml = html2
            var currentReferer = "$hostBase/"
            var hopCount = 0
            while (hopCount < 4) {
                val formMatch = Regex("""<form[^>]*id="lp-s1-form"[\s\S]*?</form>""", RegexOption.IGNORE_CASE).find(currentHtml)
                    ?: break
                val formHtml = formMatch.value
                val actionUrl = Regex("""action="([^"]+)"""").find(formHtml)?.groupValues?.get(1) ?: return null
                val formBuilder = FormBody.Builder()
                for (inp in Regex("""<input[^>]*name="([^"]+)"[^>]*value="([^"]*)"""", RegexOption.IGNORE_CASE).findAll(formHtml)) {
                    formBuilder.add(inp.groupValues[1], inp.groupValues[2])
                }
                val nextReq = Request.Builder()
                    .url(actionUrl)
                    .post(formBuilder.build())
                    .header("User-Agent", mobileUserAgent)
                    .header("Referer", currentReferer)
                    .build()
                currentHtml = client.newCall(nextReq).execute().use { resp ->
                    if (!resp.isSuccessful) return null
                    resp.body?.string() ?: ""
                }
                currentReferer = actionUrl
                hopCount++
                if (Regex("""sc\(\s*["']lp-[^"']+["']\s*,\s*["'][^"']+["']""").containsMatchIn(currentHtml)) {
                    break
                }
            }

            val scMatch = Regex("""sc\(\s*["'](lp-[^"']+)["']\s*,\s*["']([^"']+)["']""").find(currentHtml)
                ?: return extractHostRedirectFromHtml(currentHtml)
            val goId = scMatch.groupValues[1]
            val goVal = scMatch.groupValues[2].replace("\\/", "/")
            val goUrl = "$hostBase/?lp_go=$goId"

            val req4 = Request.Builder()
                .url(goUrl)
                .header("User-Agent", mobileUserAgent)
                .header("Referer", currentReferer)
                .header("Cookie", "$goId=$goVal")
                .build()
            val html4 = client.newCall(req4).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string() ?: ""
            }
            extractHostRedirectFromHtml(html4)
        } catch (_: Exception) {
            null
        }
    }

    private fun extractHostRedirectFromHtml(html: String): String? {
        return Regex("""window\.location\.replace\(["'](https?[^"']+)["']\)""")
            .find(html)?.groupValues?.get(1)?.replace("\\/", "/")
            ?: Regex("""href=["'](https?://(?:driveseed|driveleech|hubcloud)\.[^"']+)["']""")
                .find(html)?.groupValues?.get(1)
    }

    private fun resolveDriveSeedLinks(dsUrl: String): Triple<String?, String?, String?> {
        return try {
            val dsHtml = fetchHtml(dsUrl, "https://en.thenaukriadda.in/") ?: return Triple(null, null, null)
            val filePathMatch = Regex("""window\.location\.replace\(["'](/file/[^"']+)["']\)""").find(dsHtml)
                ?: Regex("""href="([^"]*/file/[^"]+)"""").find(dsHtml)

            val dsHost = Regex("""(https?://[^/]+)""").find(dsUrl)?.groupValues?.get(1) ?: "https://driveseed.org"
            val fileHtml = if (filePathMatch != null) {
                val path = filePathMatch.groupValues[1]
                val fullFileUrl = if (path.startsWith("http")) path else "$dsHost$path"
                fetchHtml(fullFileUrl, "$dsHost/") ?: ""
            } else {
                dsHtml
            }
            if (fileHtml.isBlank()) return Triple(null, null, null)

            val r2Direct = Regex("""href="(https?://pub-[^"]+\.r2\.dev/[^"]+\.(?:mkv|mp4)[^"]*)"""").find(fileHtml)?.groupValues?.get(1)
                ?: Regex("""href="(https?://[^"]*(?:r2\.dev|workers\.dev)/[^"]+\.(?:mkv|mp4)[^"]*)"""").find(fileHtml)?.groupValues?.get(1)

            val instantMatches = Regex("""href="(https?://(?:cdn|instant)\.video-gen\.xyz/[^"]+)"""").findAll(fileHtml)
                .map { it.groupValues[1] }
                .toList()
            var googleInstantUrl: String? = null
            for (instUrl in instantMatches) {
                val resolved = resolveInstantUrl(instUrl, dsHost)
                if (!resolved.isNullOrBlank()) {
                    googleInstantUrl = resolved
                    break
                }
            }

            val zfileMatch = Regex("""href="([^"]*/zfile/[^"]+)"""").find(fileHtml)?.groupValues?.get(1)
            val resumeCloudUrl = if (!zfileMatch.isNullOrBlank()) {
                resolveResumeCloudUrl(zfileMatch, dsHost, dsUrl)
            } else {
                null
            }

            Triple(r2Direct, googleInstantUrl, resumeCloudUrl)
        } catch (_: Exception) {
            Triple(null, null, null)
        }
    }

    private fun resolveResumeCloudUrl(zfileMatch: String, dsHost: String, refererUrl: String): String? {
        return try {
            val zUrl = if (zfileMatch.startsWith("http")) zfileMatch else "$dsHost$zfileMatch"
            val zHtml = fetchHtml(zUrl, refererUrl) ?: return null

            val directWorker = Regex("""href="(https?://[^"]*(?:workers\.dev|r2\.dev)[^"]+)"""").find(zHtml)?.groupValues?.get(1)
            if (!directWorker.isNullOrBlank()) return directWorker

            val key = Regex("""formData\.append\(["']key["'],\s*["']([^"']+)["']\)""").find(zHtml)?.groupValues?.get(1)
            if (!key.isNullOrBlank()) {
                val postBody = FormBody.Builder()
                    .add("action", "cloud")
                    .add("key", key)
                    .add("action_token", "")
                    .build()
                val dsDomain = dsHost.removePrefix("https://").removePrefix("http://")
                val postReq = Request.Builder()
                    .url(zUrl)
                    .post(postBody)
                    .header("User-Agent", mobileUserAgent)
                    .header("Referer", zUrl)
                    .header("Origin", dsHost)
                    .header("x-token", dsDomain)
                    .header("X-Requested-With", "XMLHttpRequest")
                    .build()
                val postJson = client.newCall(postReq).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() ?: "" else ""
                }
                val tokenUrl = Regex(""""url"\s*:\s*"([^"]+)"""").find(postJson)?.groupValues?.get(1)?.replace("\\/", "/")
                    ?: Regex(""""visit_url"\s*:\s*"([^"]+)"""").find(postJson)?.groupValues?.get(1)?.replace("\\/", "/")
                if (!tokenUrl.isNullOrBlank()) {
                    val tHtml = fetchHtml(tokenUrl, zUrl) ?: return null
                    val tokenWorker = Regex("""href="(https?://[^"]*(?:workers\.dev|r2\.dev)[^"]+)"""").find(tHtml)?.groupValues?.get(1)
                    if (!tokenWorker.isNullOrBlank()) return tokenWorker
                    val dlMatch = Regex("""<a[^>]+href="([^"]+)"[^>]*>[\s\S]*?(?:Download|Resume|Cloud)[\s\S]*?</a>""", RegexOption.IGNORE_CASE)
                        .find(tHtml)?.groupValues?.get(1)
                    if (!dlMatch.isNullOrBlank() && dlMatch.startsWith("http")) return dlMatch
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveInstantUrl(instantUrl: String, refererHost: String): String? {
        return try {
            val req = Request.Builder()
                .url(instantUrl)
                .header("User-Agent", mobileUserAgent)
                .header("Referer", "$refererHost/")
                .build()
            noRedirectClient.newCall(req).execute().use { resp ->
                val loc = resp.header("Location")
                if (!loc.isNullOrBlank()) {
                    val urlParam = Regex("""[?&]url=([^&]+)""").find(loc)?.groupValues?.get(1)
                    if (!urlParam.isNullOrBlank()) {
                        val decoded = URLDecoder.decode(urlParam, "UTF-8")
                        if (decoded.isNotBlank()) return decoded
                    }
                    if (loc.contains("video-downloads.googleusercontent.com") || loc.contains(".mkv") || loc.contains(".mp4")) {
                        return loc
                    }
                }
            }
            client.newCall(req).execute().use { resp ->
                val finalUrl = resp.request.url.toString()
                val urlParam = Regex("""[?&]url=([^&]+)""").find(finalUrl)?.groupValues?.get(1)
                if (!urlParam.isNullOrBlank()) {
                    val decoded = URLDecoder.decode(urlParam, "UTF-8")
                    if (decoded.isNotBlank()) return decoded
                }
                if (finalUrl.contains("video-downloads.googleusercontent.com") || finalUrl.contains(".mkv") || finalUrl.contains(".mp4")) {
                    return finalUrl
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchHtml(
        url: String,
        referer: String,
        probeTracker: ProviderProbeTracker? = null,
        isSearch: Boolean = false
    ): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", mobileUserAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Referer", referer)
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string()
                val uhdHost = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getHost("UHDMovies", "uhdmovies.forum")
                if (isSearch) {
                    probeTracker?.recordSearchResponse(resp.code, body, uhdHost)
                } else {
                    probeTracker?.recordStreamResponse(resp.code, body, uhdHost)
                }
                if (resp.isSuccessful) body else null
            }
        } catch (e: Exception) {
            if (isSearch) probeTracker?.recordSearchException(e) else probeTracker?.recordStreamException(e)
            null
        }
    }

    private fun extractCardImage(block: String): String? {
        val raw = Regex("""data-src=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(block)?.groupValues?.get(1)
            ?: Regex("""src=["'](https?://[^"']+\.(?:webp|jpg|jpeg|png)[^"']*)["']""", RegexOption.IGNORE_CASE)
                .find(block)?.groupValues?.get(1)
            ?: return null
        return raw.trim().takeIf { it.isNotBlank() && !it.startsWith("data:") }
    }

    private fun cleanDisplayTitle(raw: String): String {
        var t = decodeHtml(raw)
        t = t.replace(Regex("""^\s*Download\s+""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\s*\(\d{4}\).*$"""), "")
        t = t.replace(Regex("""\s*\[[^\]]*\].*$"""), "")
        t = t.replace(Regex("""\s*(?:Dual Audio|Multi Audio|English Audio|Hindi|English|1080p|2160p|4K|720p|480p|WEB-DL|BluRay).*$""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\s*[\(\[]\s*Season\s*\d+.*$""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\s*[-–|]\s*$"""), "")
        return t.replace(Regex("""\s{2,}"""), " ").trim().ifBlank { decodeHtml(raw).trim() }
    }

    private fun extractSeasonFromText(text: String): Int? {
        return Regex("""\bS(\d{1,2})(?:E\d{1,2})?\b""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)?.toIntOrNull()
            ?: Regex("""\bSeason\s*0*(\d{1,2})\b""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun extractQualityFromText(text: String): String {
        val low = text.lowercase()
        return when {
            low.contains("2160p") || low.contains("4k") -> "4K"
            low.contains("1080p") -> "1080p"
            low.contains("720p") -> "720p"
            low.contains("480p") -> "480p"
            else -> "1080p"
        }
    }

    private fun extractSizeFromText(text: String): String? {
        return Regex("""\[\s*(\d+(?:\.\d+)?\s*(?:GB|MB)(?:\s*/\s*E)?)\s*\]""", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)?.replace(Regex("""\s*/\s*E""", RegexOption.IGNORE_CASE), "")?.trim()
    }

    private fun extractAudioTag(text: String): String {
        val low = text.lowercase()
        return when {
            low.contains("multi") -> "Multi Audio"
            low.contains("dual") || (low.contains("hindi") && low.contains("english")) -> "Hindi + English"
            low.contains("hindi") -> "Hindi"
            low.contains("english") -> "English"
            else -> "Original Audio"
        }
    }

    private fun decodeHtml(input: String): String {
        return input
            .replace("&#8211;", "-")
            .replace("&#8217;", "'")
            .replace("&#038;", "&")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&nbsp;", " ")
    }
}
