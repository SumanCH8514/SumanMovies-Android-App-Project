package com.sumanonline.sumanmovies.data.remote.vegamoviez

import android.util.Base64
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.sumanonline.sumanmovies.data.models.Episode
import com.sumanonline.sumanmovies.data.models.MediaDetails
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.Season
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import com.sumanonline.sumanmovies.util.MediaMatcher
import com.sumanonline.sumanmovies.util.StreamHealthValidator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class VegaMoviezMobileClient {

    private val baseUrl: String
        get() = ProviderDomainManager.getBaseUrl("VegaMoviez", "https://vegamoviez.cv")

    private val mobileUserAgent =
        "Mozilla/5.0 (Linux; Android 13; SM-S908B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private val gson = Gson()

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private data class NexDriveEntry(
        val season: Int,
        val quality: String,
        val size: String?,
        val audioTag: String,
        val url: String
    )

    fun getGenres(): List<ProviderCatalogGenre> = listOf(
        ProviderCatalogGenre("All Latest", ""),
        ProviderCatalogGenre("Web Series", "web-series/"),
        ProviderCatalogGenre("Anime Series", "anime-series/"),
        ProviderCatalogGenre("Dual Audio", "dual-audio/"),
        ProviderCatalogGenre("Bollywood", "bollywood/"),
        ProviderCatalogGenre("Hollywood", "hollywood/"),
        ProviderCatalogGenre("4K 2160p", "2160p-uhd/"),
        ProviderCatalogGenre("Action", "movies-by-genres/action/"),
        ProviderCatalogGenre("Adventure", "movies-by-genres/adventure/"),
        ProviderCatalogGenre("Comedy", "movies-by-genres/comedy/"),
        ProviderCatalogGenre("Crime", "movies-by-genres/crime/"),
        ProviderCatalogGenre("Drama", "movies-by-genres/drama/"),
        ProviderCatalogGenre("Fantasy", "movies-by-genres/fantasy/"),
        ProviderCatalogGenre("Horror", "movies-by-genres/horror/"),
        ProviderCatalogGenre("Mystery", "movies-by-genres/mystery/"),
        ProviderCatalogGenre("Sci-Fi", "movies-by-genres/sci-fi/"),
        ProviderCatalogGenre("Thriller", "movies-by-genres/thriller/")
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
        val items = parseCatalogCards(html)
        val hasMore = html.contains("next page-numbers", ignoreCase = true) ||
            html.contains("/page/${page + 1}/", ignoreCase = true) ||
            items.size >= 12
        Pair(items, hasMore)
    }

    suspend fun search(
        query: String,
        page: Int = 1,
        probeTracker: ProviderProbeTracker? = null
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext emptyList()
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val searchUrl = "$baseUrl/ts-search.php?q=$encoded&page=$page"
        val host = ProviderDomainManager.getHost("VegaMoviez", "vegamoviez.cv")

        try {
            val req = Request.Builder()
                .url(searchUrl)
                .header("User-Agent", mobileUserAgent)
                .header("Accept", "application/json, text/plain, */*")
                .header("Referer", "$baseUrl/")
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string()
                probeTracker?.recordSearchResponse(resp.code, body, host)
                if (!resp.isSuccessful || body.isNullOrBlank()) return@withContext emptyList()
                val root = gson.fromJson(body, JsonObject::class.java)
                val hits = root.getAsJsonArray("hits") ?: return@withContext emptyList()
                val items = mutableListOf<MediaItem>()
                val seen = mutableSetOf<String>()
                for (el in hits) {
                    val doc = el.asJsonObject.getAsJsonObject("document") ?: continue
                    val permalink = doc.get("permalink")?.takeIf { !it.isJsonNull }?.asString?.trim() ?: continue
                    val slug = permalink.trim('/').substringAfterLast('/')
                    if (slug.isBlank() || !seen.add(slug)) continue
                    val rawTitle = doc.get("post_title")?.takeIf { !it.isJsonNull }?.asString ?: slug.replace("-", " ")
                    val thumb = doc.get("post_thumbnail")?.takeIf { !it.isJsonNull }?.asString
                    val cats = doc.getAsJsonArray("category")?.mapNotNull { it.takeIf { c -> !c.isJsonNull }?.asString }.orEmpty()
                    val isSeries = cats.any { it.contains("Series", ignoreCase = true) || it.contains("Season", ignoreCase = true) } ||
                        rawTitle.contains("Season", ignoreCase = true) ||
                        Regex("""\bS\d{1,2}E\d{1,2}\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawTitle)
                    val year = Regex("""\b(19\d{2}|20\d{2})\b""").find(rawTitle)?.groupValues?.get(1)
                    items.add(
                        MediaItem(
                            id = "vegamoviez:$slug",
                            title = cleanDisplayTitle(rawTitle),
                            overview = decodeHtml(rawTitle).trim(),
                            posterUrl = thumb,
                            backdropUrl = thumb,
                            year = year,
                            mediaType = if (isSeries) MediaType.SERIES else MediaType.MOVIE,
                            provider = "vegamoviez"
                        )
                    )
                }
                items
            }
        } catch (e: Exception) {
            probeTracker?.recordSearchException(e)
            emptyList()
        }
    }

    private fun parseCatalogCards(html: String): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val seen = mutableSetOf<String>()
        val host = ProviderDomainManager.getHost("VegaMoviez", "vegamoviez.cv")
        val cardRegex = Regex(
            """<a\s+href=["'](https?://${Regex.escape(host)}/([^"'/?#]+)/?)["'][^>]*>\s*<meta[^>]*>\s*<div[^>]*class="[^"]*poster-card[^"]*"[^>]*>([\s\S]*?)</div>\s*</a>""",
            RegexOption.IGNORE_CASE
        )
        val fallbackRegex = Regex(
            """<a[^>]+href=["'](https?://${Regex.escape(host)}/([^"'/?#]+)/?)["'][^>]*>([\s\S]*?<div[^>]*class="[^"]*poster-card[^"]*"[\s\S]*?)</a>""",
            RegexOption.IGNORE_CASE
        )

        val matches = cardRegex.findAll(html).toList().ifEmpty { fallbackRegex.findAll(html).toList() }
        for (m in matches) {
            val slug = m.groupValues[2].trim()
            val block = m.groupValues[3]
            if (slug.isBlank() || slug.startsWith("category") || slug.startsWith("tag") ||
                slug in setOf("web-series", "anime-series", "dual-audio", "bollywood", "hollywood", "2160p-uhd") ||
                !seen.add(slug)
            ) continue

            val rawTitle = Regex("""alt=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(block)?.groupValues?.get(1)
                ?: slug.replace("-", " ")
            val poster = Regex("""data-src=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(block)?.groupValues?.get(1)
                ?: Regex("""src=["'](https?://[^"']+\.(?:webp|jpg|jpeg|png)[^"']*)["']""", RegexOption.IGNORE_CASE)
                    .find(block)?.groupValues?.get(1)
            val rating = Regex("""class="imdb-score"[^>]*>[^0-9]*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
                .find(block)?.groupValues?.get(1)?.toFloatOrNull()
            val year = Regex("""\b(19\d{2}|20\d{2})\b""").find(rawTitle)?.groupValues?.get(1)
            val isSeries = rawTitle.contains("Season", ignoreCase = true) ||
                Regex("""\bS\d{1,2}E\d{1,2}\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawTitle) ||
                rawTitle.contains("Episode", ignoreCase = true)

            items.add(
                MediaItem(
                    id = "vegamoviez:$slug",
                    title = cleanDisplayTitle(rawTitle),
                    overview = decodeHtml(rawTitle).trim(),
                    posterUrl = poster?.takeIf { !it.startsWith("data:") },
                    backdropUrl = poster?.takeIf { !it.startsWith("data:") },
                    year = year,
                    rating = rating,
                    mediaType = if (isSeries) MediaType.SERIES else MediaType.MOVIE,
                    provider = "vegamoviez"
                )
            )
        }
        return items
    }

    suspend fun getDetails(idOrSlug: String): MediaDetails? = withContext(Dispatchers.IO) {
        val slug = idOrSlug.removePrefix("vegamoviez:").trim().trim('/')
        if (slug.isBlank()) return@withContext null
        val postUrl = "$baseUrl/$slug/"
        val html = fetchHtml(postUrl, "$baseUrl/") ?: return@withContext null

        val rawTitle = Regex("""<h1[^>]*>([\s\S]*?)</h1>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.replace(Regex("<[^>]+>"), "")
            ?: Regex("""<meta\s+property="og:title"\s+content="([^"]+)"""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)
            ?: slug.replace("-", " ")

        val title = cleanDisplayTitle(rawTitle)
        val poster = Regex("""<meta\s+property="og:image"\s+content="([^"]+)"""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
        val year = Regex("""\b(19\d{2}|20\d{2})\b""").find(rawTitle)?.groupValues?.get(1)
        val rating = Regex("""IMDb\s*Rating[^0-9]*(\d+(?:\.\d+)?)""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.toFloatOrNull()

        val entries = parseNexDriveEntries(html, rawTitle)
        val isSeries = rawTitle.contains("Season", ignoreCase = true) ||
            Regex("""\bS\d{1,2}\b""", RegexOption.IGNORE_CASE).containsMatchIn(rawTitle) ||
            html.contains("Episode", ignoreCase = true)

        val seasons = if (isSeries && entries.isNotEmpty()) {
            val seasonMap = linkedMapOf<Int, MutableSet<Int>>()
            val distinctSeasons = entries.map { it.season }.distinct().sorted()
            val sampleNex = entries.firstOrNull()?.url?.let { fetchHtml(it, postUrl) } ?: ""
            val epNumsInNex = Regex("""(?:Episode|Ep)\s*0*(\d+)""", RegexOption.IGNORE_CASE)
                .findAll(sampleNex)
                .mapNotNull { it.groupValues[1].toIntOrNull() }
                .filter { it in 1..200 }
                .toSet()

            val fallbackCount = Regex("""Episode\s*\.?\s*0*(\d+)""", RegexOption.IGNORE_CASE)
                .findAll(rawTitle + " " + html)
                .mapNotNull { it.groupValues[1].toIntOrNull() }
                .filter { it in 1..100 }
                .maxOrNull() ?: 1

            for (s in distinctSeasons) {
                val set = seasonMap.getOrPut(s) { mutableSetOf() }
                if (epNumsInNex.isNotEmpty()) {
                    set.addAll(epNumsInNex)
                } else {
                    for (e in 1..fallbackCount) set.add(e)
                }
            }
            seasonMap.entries.sortedBy { it.key }.map { (sNum, eps) ->
                val epList = eps.sorted().map { eNum ->
                    Episode(
                        id = "vegamoviez:$slug:$sNum:$eNum",
                        episodeNumber = eNum,
                        seasonNumber = sNum,
                        title = "Episode $eNum"
                    )
                }
                Season(
                    seasonNumber = sNum,
                    name = "Season $sNum",
                    episodeCount = epList.size,
                    episodes = epList
                )
            }
        } else {
            emptyList()
        }

        MediaDetails(
            id = "vegamoviez:$slug",
            title = title,
            overview = decodeHtml(rawTitle).trim(),
            posterUrl = poster,
            backdropUrl = poster,
            year = year,
            rating = rating,
            mediaType = if (seasons.isNotEmpty()) MediaType.SERIES else MediaType.MOVIE,
            seasons = seasons,
            provider = "vegamoviez"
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
        val cleaned = idOrSlug.removePrefix("vegamoviez:").trim().trim('/')
        val resolvedSlug = if (idOrSlug.startsWith("vegamoviez:") && cleaned.isNotBlank() && !cleaned.contains(":")) {
            cleaned
        } else {
            val cleanTitle = (title ?: cleaned.replace("-", " ")).trim()
            if (cleanTitle.isBlank()) return@withContext emptyList()
            val queries = MediaMatcher.buildSearchQueries(cleanTitle)
            val candidates = mutableListOf<MediaItem>()
            for (q in queries) {
                val res = search(q, probeTracker = probeTracker)
                if (res.isNotEmpty()) {
                    candidates.addAll(res)
                    break
                }
            }
            if (candidates.isEmpty()) return@withContext emptyList()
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
            match.id.removePrefix("vegamoviez:").trim().trim('/')
        }

        if (resolvedSlug.isBlank()) return@withContext emptyList()
        probeTracker?.markContentMatched()

        val postUrl = "$baseUrl/$resolvedSlug/"
        val html = fetchHtml(postUrl, "$baseUrl/", probeTracker, isSearch = false) ?: return@withContext emptyList()
        val entries = parseNexDriveEntries(html, title ?: resolvedSlug)
        if (entries.isEmpty()) return@withContext emptyList()

        val targetEntries = if (isMovie) {
            entries
        } else {
            val sTarget = season.coerceAtLeast(1)
            val exactSeason = entries.filter { it.season == sTarget }
            exactSeason.ifEmpty { entries }
        }

        val resolved = coroutineScope {
            targetEntries.map { entry ->
                async {
                    resolveNexDriveEntry(entry, postUrl, isMovie, episode.coerceAtLeast(1))
                }
            }.awaitAll().flatten()
        }

        val deduped = resolved.distinctBy { it.url }.sortedWith(
            compareByDescending<StreamSource> {
                when {
                    it.url.contains("r2.dev", ignoreCase = true) ||
                        it.url.contains("r2.cloudflarestorage.com", ignoreCase = true) ||
                        it.url.contains("workers.dev", ignoreCase = true) ||
                        (it.mirrorName?.contains("R2", ignoreCase = true) == true) ||
                        it.label.contains("R2", ignoreCase = true) -> 3
                    it.label.contains("PixelDrain", ignoreCase = true) ||
                        it.url.contains("pixeldrain", ignoreCase = true) -> 2
                    else -> 1
                }
            }.thenByDescending {
                when {
                    it.quality.contains("4K") || it.quality.contains("2160") -> 4
                    it.quality.contains("1080") -> 3
                    it.quality.contains("720") -> 2
                    else -> 1
                }
            }
        )
        if (deduped.isNotEmpty()) {
            probeTracker?.recordRawStreamsFound(deduped.size)
        }
        deduped
    }

    private fun parseNexDriveEntries(html: String, fallbackTitle: String): List<NexDriveEntry> {
        val ecMatch = Regex("""<div[^>]*class="[^"]*entry-content[^"]*"[^>]*>([\s\S]*?)</div>\s*(?:<footer|<!--)""", RegexOption.IGNORE_CASE)
            .find(html)
        val content = ecMatch?.groupValues?.get(1) ?: html

        val blockRegex = Regex("""<(h[2-5]|p)[^>]*>([\s\S]*?)</\1>""", RegexOption.IGNORE_CASE)
        val anchorRegex = Regex("""<a[^>]+href=["'](https?://[^"']*nexdrive\.[^"']+)["'][^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)

        var currentSeason = extractSeasonFromText(fallbackTitle) ?: 1
        var currentQuality = extractQualityFromText(fallbackTitle)
        var currentSize: String? = null
        var currentAudio = extractAudioTag(fallbackTitle)

        val entries = mutableListOf<NexDriveEntry>()
        val seenUrls = mutableSetOf<String>()

        for (m in blockRegex.findAll(content)) {
            val inner = m.groupValues[2]
            val plain = decodeHtml(inner.replace(Regex("<[^>]+>"), " ")).replace(Regex("\\s+"), " ").trim()
            val anchors = anchorRegex.findAll(inner).toList()

            if (anchors.isEmpty()) {
                if (plain.contains("480p", ignoreCase = true) ||
                    plain.contains("720p", ignoreCase = true) ||
                    plain.contains("1080p", ignoreCase = true) ||
                    plain.contains("2160p", ignoreCase = true) ||
                    plain.contains("4K", ignoreCase = true) ||
                    Regex("""\bSeason\s*\d+\b""", RegexOption.IGNORE_CASE).containsMatchIn(plain)
                ) {
                    extractSeasonFromText(plain)?.let { currentSeason = it }
                    currentQuality = extractQualityFromText(plain)
                    currentSize = extractSizeFromText(plain) ?: currentSize
                    currentAudio = extractAudioTag(plain)
                }
                continue
            }

            for (a in anchors) {
                val url = a.groupValues[1].trim()
                val label = decodeHtml(a.groupValues[2].replace(Regex("<[^>]+>"), " ")).trim()
                if (label.contains("Batch", ignoreCase = true) || label.contains("Zip", ignoreCase = true)) continue
                if (!seenUrls.add(url)) continue

                entries.add(
                    NexDriveEntry(
                        season = currentSeason,
                        quality = currentQuality,
                        size = currentSize,
                        audioTag = currentAudio,
                        url = url
                    )
                )
            }
        }
        return entries
    }

    private suspend fun resolveNexDriveEntry(
        entry: NexDriveEntry,
        referer: String,
        isMovie: Boolean,
        targetEpisode: Int
    ): List<StreamSource> {
        val nexHtml = fetchHtml(entry.url, referer) ?: return emptyList()
        val hostTargets = extractEpisodeOrMovieTargets(nexHtml, isMovie, targetEpisode)
        if (hostTargets.isEmpty()) return emptyList()

        return coroutineScope {
            hostTargets.map { targetUrl ->
                async {
                    when {
                        targetUrl.contains("fastdl.", ignoreCase = true) ->
                            resolveFastDlDirect(targetUrl, entry)
                        targetUrl.contains("vcloud.", ignoreCase = true) || targetUrl.contains("hubcloud.", ignoreCase = true) ->
                            resolveVCloudLinks(targetUrl, entry)
                        else -> emptyList()
                    }
                }
            }.awaitAll().flatten()
        }
    }

    private fun extractEpisodeOrMovieTargets(
        nexHtml: String,
        isMovie: Boolean,
        targetEpisode: Int
    ): List<String> {
        val targets = mutableListOf<String>()
        val anchorRegex = Regex("""<a[^>]+href=["'](https?://[^"']+)["'][^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)

        fun isSupportedHost(u: String): Boolean =
            u.contains("fastdl.", ignoreCase = true) || u.contains("vcloud.", ignoreCase = true) || u.contains("hubcloud.", ignoreCase = true)

        if (!isMovie) {
            val epBlockRegex = Regex(
                """<(?:h[2-5]|p|div)[^>]*>[\s\S]*?(?:Episode|Ep)\s*0*$targetEpisode\b[\s\S]*?</(?:h[2-5]|p|div)>([\s\S]{0,1600}?)(?=<(?:h[2-5]|p|div)[^>]*>[\s\S]*?(?:Episode|Ep)\s*0*\d+|\z)""",
                RegexOption.IGNORE_CASE
            )
            val epMatch = epBlockRegex.find(nexHtml)
            if (epMatch != null) {
                val section = epMatch.value
                for (a in anchorRegex.findAll(section)) {
                    val u = a.groupValues[1].trim()
                    if (isSupportedHost(u) && !targets.contains(u)) {
                        targets.add(u)
                    }
                }
            }
        }

        if (targets.isEmpty()) {
            for (a in anchorRegex.findAll(nexHtml)) {
                val u = a.groupValues[1].trim()
                if (isSupportedHost(u) && !targets.contains(u)) {
                    targets.add(u)
                }
            }
        }
        return targets.take(4)
    }

    private fun resolveFastDlDirect(fastDlUrl: String, entry: NexDriveEntry): List<StreamSource> {
        val html = fetchHtml(fastDlUrl, "https://nexdrive.beer/") ?: return emptyList()
        val googleUrl = Regex("""https://video-downloads\.googleusercontent\.com/[^\s"'<>]+""")
            .find(html)?.value ?: return emptyList()
        StreamHealthValidator.markHealth(googleUrl, true)
        return listOf(
            StreamSource(
                quality = entry.quality,
                format = "MKV",
                url = googleUrl,
                codec = "H264",
                label = "VegaMoviez • ${entry.quality} [Google Direct]",
                provider = "vegamoviez",
                audioLangs = entry.audioTag,
                directFile = true,
                mirrorName = "Google Direct",
                sizeFormatted = entry.size
            )
        )
    }

    private fun resolveVCloudLinks(vcUrl: String, entry: NexDriveEntry): List<StreamSource> {
        val vcHtml = fetchHtml(vcUrl, "https://nexdrive.beer/") ?: return emptyList()
        val b64Match = Regex("""atob\(\s*atob\(\s*["']([^"']+)["']\s*\)\s*\)""").find(vcHtml)?.groupValues?.get(1)
        val tokenUrl = if (!b64Match.isNullOrBlank()) {
            try {
                val first = Base64.decode(b64Match, Base64.DEFAULT)
                val second = Base64.decode(String(first, Charsets.UTF_8).trim(), Base64.DEFAULT)
                String(second, Charsets.UTF_8).trim()
            } catch (_: Exception) {
                null
            }
        } else {
            Regex("""href=["'](https?://[^"']*vcloud\.[^"']+\?token=[^"']+)["']""").find(vcHtml)?.groupValues?.get(1)
        } ?: return emptyList()

        val pageHtml = fetchHtml(tokenUrl, vcUrl) ?: return emptyList()
        val sources = mutableListOf<StreamSource>()

        val r2Url = Regex("""href=["'](https?://[^"']*(?:r2\.dev|workers\.dev)/[^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(pageHtml)?.groupValues?.get(1)
        if (!r2Url.isNullOrBlank()) {
            StreamHealthValidator.markHealth(r2Url, true)
            sources.add(
                StreamSource(
                    quality = entry.quality,
                    format = "MKV",
                    url = r2Url,
                    codec = "H264",
                    label = "VegaMoviez • ${entry.quality} [R2 Cloud]",
                    provider = "vegamoviez",
                    audioLangs = entry.audioTag,
                    directFile = true,
                    mirrorName = "R2 Cloud",
                    sizeFormatted = entry.size
                )
            )
        }

        val pixelPage = Regex("""href=["'](https?://pixeldrain\.[^"']+/u/([a-zA-Z0-9]+))["']""", RegexOption.IGNORE_CASE)
            .find(pageHtml)
        if (pixelPage != null) {
            val pid = pixelPage.groupValues[2]
            val pixelDirect = "https://pixeldrain.dev/api/file/$pid?download"
            StreamHealthValidator.markHealth(pixelDirect, true)
            sources.add(
                StreamSource(
                    quality = entry.quality,
                    format = "MKV",
                    url = pixelDirect,
                    codec = "H264",
                    label = "VegaMoviez • ${entry.quality} [PixelDrain]",
                    provider = "vegamoviez",
                    audioLangs = entry.audioTag,
                    directFile = true,
                    mirrorName = "PixelDrain",
                    sizeFormatted = entry.size
                )
            )
        }

        val googleUrl = Regex("""https://video-downloads\.googleusercontent\.com/[^\s"'<>]+""")
            .find(pageHtml)?.value
        if (!googleUrl.isNullOrBlank()) {
            StreamHealthValidator.markHealth(googleUrl, true)
            sources.add(
                StreamSource(
                    quality = entry.quality,
                    format = "MKV",
                    url = googleUrl,
                    codec = "H264",
                    label = "VegaMoviez • ${entry.quality} [Google Direct]",
                    provider = "vegamoviez",
                    audioLangs = entry.audioTag,
                    directFile = true,
                    mirrorName = "Google Direct",
                    sizeFormatted = entry.size
                )
            )
        }

        return sources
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
            val host = ProviderDomainManager.getHost("VegaMoviez", "vegamoviez.cv")
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string()
                if (isSearch) {
                    probeTracker?.recordSearchResponse(resp.code, body, host)
                } else if (url.contains(host, ignoreCase = true)) {
                    probeTracker?.recordStreamResponse(resp.code, body, host)
                }
                if (resp.isSuccessful) body else null
            }
        } catch (e: Exception) {
            if (isSearch) probeTracker?.recordSearchException(e) else probeTracker?.recordStreamException(e)
            null
        }
    }

    private fun cleanDisplayTitle(raw: String): String {
        var t = decodeHtml(raw)
        t = t.replace(Regex("""^\s*Download\s+""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""^\s*\[18\+\]\s*""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\s*\(\d{4}\).*$"""), "")
        t = t.replace(Regex("""\s*\{[^}]*\}.*$"""), "")
        t = t.replace(Regex("""\s*\[[^\]]*\].*$"""), "")
        t = t.replace(Regex("""\s*(?:Dual Audio|Hindi Dubbed|Full HD|480p|720p|1080p|2160p|4K|WEB-DL|BluRay).*$""", RegexOption.IGNORE_CASE), "")
        return t.replace(Regex("""\s{2,}"""), " ").trim().ifBlank { decodeHtml(raw).trim() }
    }

    private fun extractSeasonFromText(text: String): Int? {
        return Regex("""\bSeason\s*0*(\d{1,2})\b""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)?.toIntOrNull()
            ?: Regex("""\bS(\d{1,2})(?:E\d{1,2})?\b""", RegexOption.IGNORE_CASE).find(text)?.groupValues?.get(1)?.toIntOrNull()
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
