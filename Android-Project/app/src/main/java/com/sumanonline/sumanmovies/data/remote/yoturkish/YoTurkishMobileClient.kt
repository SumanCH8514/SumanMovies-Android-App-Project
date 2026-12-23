package com.sumanonline.sumanmovies.data.remote.yoturkish

import android.util.Base64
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
import okhttp3.ConnectionPool
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import java.net.URLEncoder
import java.util.Locale
import java.util.concurrent.TimeUnit

data class YoTurkishActor(
    val name: String,
    val slug: String,
    val photoUrl: String? = null
)

data class YoTurkishEpisode(
    val number: Int,
    val title: String,
    val slug: String,
    val url: String
)

data class YoTurkishShowItem(
    val id: String,
    val slug: String,
    val title: String,
    val posterUrl: String?,
    val quality: String?,
    val url: String,
    val isEpisodeCard: Boolean = false,
    val episodeNumber: Int? = null
) {
    fun toMediaItem(): MediaItem {
        return MediaItem(
            id = id,
            title = title,
            mediaType = MediaType.SERIES,
            posterUrl = posterUrl,
            backdropUrl = posterUrl,
            provider = "yoturkish"
        )
    }
}

data class YoTurkishShowDetails(
    val slug: String,
    val title: String,
    val posterUrl: String?,
    val backdropUrl: String?,
    val overview: String,
    val year: String?,
    val status: String? = null,
    val genres: List<String>,
    val actors: List<YoTurkishActor>,
    val episodes: List<YoTurkishEpisode>
)

data class YoTurkishPagedResult(
    val items: List<YoTurkishShowItem>,
    val hasNextPage: Boolean
)

class YoTurkishMobileClient {

    companion object {
        const val PREFIX = "yoturkish:"

        val GENRES = listOf(
            "action" to "Action",
            "adventure" to "Adventure",
            "comedy" to "Comedy",
            "crime" to "Crime",
            "drama" to "Drama",
            "family" to "Family",
            "history" to "History",
            "horror" to "Horror",
            "mystery" to "Mystery",
            "romance" to "Romance",
            "thriller" to "Thriller",
            "war" to "War"
        )

        val YEARS = (2026 downTo 2009).map { it.toString() }

        private val XOR_KEY = "Vn3HjW8f".toByteArray(Charsets.ISO_8859_1)
        private val actorPhotoCache = java.util.concurrent.ConcurrentHashMap<String, String>()
        private val completedStatusCache = java.util.concurrent.ConcurrentHashMap<String, Boolean>()
        @Volatile
        private var cachedAllSeriesList: List<YoTurkishShowItem>? = null
        private val statusRegex = Regex("""(?is)Status:.*?<span[^>]*class=["']statuse["'][^>]*>(.*?)</span>""")
        private val overviewWatermarkRegex = Regex(
            """(?i)\s*(?:watch\s+(?:online\s+)?(?:free\s+)?)?(?:only\s+)?(?:at|on)\s+yoturkish(?:\s*(?:&|and|,|/)\s*turkish123)?\.?\s*$|\s*(?:yoturkish|turkish123)(?:\.[a-z]{2,6})?\b"""
        )
    }

    private fun cleanOverview(raw: String): String {
        return raw
            .replace(overviewWatermarkRegex, "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .trimEnd('&', ',', '-')
            .trim()
    }

    private fun toAsciiSearchString(raw: String): String {
        return MediaMatcher.toAsciiSearchTitle(raw)
    }

    private fun normalizeTitleKey(raw: String): String {
        return toAsciiSearchString(raw)
            .lowercase(Locale.ROOT)
            .replace(Regex("""[^a-z0-9]"""), "")
    }

    private fun buildSearchQueries(rawTitle: String): List<String> {
        val cleaned = rawTitle
            .replace(Regex("""\[[^]]*]"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*s\d+.*$"""), "")
            .replace(Regex("""(?i)\s*[-–]?\s*ep(?:isode)?\s*\d+.*$"""), "")
            .replace(Regex("""\s*\(\d{4}\)"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        if (cleaned.isBlank()) return emptyList()

        val ascii = toAsciiSearchString(cleaned)
        val queries = linkedSetOf<String>()
        if (ascii.isNotBlank()) queries.add(ascii)
        queries.add(cleaned)

        val mainPart = ascii.substringBefore(":").substringBefore(" - ").trim()
        if (mainPart.length >= 3) queries.add(mainPart)

        val words = ascii.split(' ').filter { it.isNotBlank() }
        if (words.size >= 3) {
            queries.add(words.take(2).joinToString(" "))
        }
        return queries.toList()
    }

    private fun findBestShowMatch(items: List<YoTurkishShowItem>, targetTitle: String): YoTurkishShowItem? {
        if (items.isEmpty()) return null
        val targetKey = normalizeTitleKey(targetTitle)
        if (targetKey.isBlank()) return null

        val targetTokens = toAsciiSearchString(targetTitle)
            .lowercase(Locale.ROOT)
            .split(Regex("""[^a-z0-9]+"""))
            .filter { it.length >= 2 }

        var bestItem: YoTurkishShowItem? = null
        var bestScore = 0

        for (item in items) {
            val fullKey = normalizeTitleKey(item.title)
            val primaryKey = normalizeTitleKey(item.title.substringBefore("(").trim())
            val slugKey = normalizeTitleKey(item.slug.replace('-', ' '))
            val candLower = toAsciiSearchString(item.title).lowercase(Locale.ROOT)

            val score = when {
                fullKey == targetKey || primaryKey == targetKey || slugKey == targetKey -> 100
                primaryKey.startsWith(targetKey) || fullKey.startsWith(targetKey) -> 90
                fullKey.contains(targetKey) || slugKey.contains(targetKey) -> 80
                targetKey.contains(primaryKey) && primaryKey.length >= 4 -> 75
                targetTokens.isNotEmpty() && targetTokens.all { candLower.contains(it) } -> 65
                else -> 0
            }

            if (score > bestScore) {
                bestScore = score
                bestItem = item
            }
        }
        return if (bestScore >= 60) bestItem else null
    }

    private fun fetchActorPhotoUrl(actorName: String): String? {
        val key = actorName.trim().lowercase()
        if (key.isBlank()) return null
        actorPhotoCache[key]?.let { return it.ifBlank { null } }
        return try {
            val encoded = URLEncoder.encode(actorName.trim(), "UTF-8")
            val req = Request.Builder()
                .url("https://proxy.tmdb.sumanonline.com/3/search/person?query=$encoded&page=1")
                .header("Accept", "application/json")
                .get()
                .build()
            val photoUrl = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val body = resp.body?.string().orEmpty()
                val results = org.json.JSONObject(body).optJSONArray("results") ?: return@use null
                var found: String? = null
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val path = obj.optString("profile_path", "").trim()
                    if (path.isNotBlank() && path != "null") {
                        found = "https://proxy.tmdb.sumanonline.com/t/p/w185$path"
                        break
                    }
                }
                found
            }
            actorPhotoCache[key] = photoUrl.orEmpty()
            photoUrl
        } catch (_: Exception) {
            null
        }
    }

    private val baseUrl: String
        get() = ProviderDomainManager.getBaseUrl("YoTurkish")

    private val userAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    private val client = OkHttpClient.Builder()
        .connectTimeout(14, TimeUnit.SECONDS)
        .readTimeout(22, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val episodeNumRegex = Regex("""(?i)episode[-_\s]*(\d+)""")
    private val dataTokenRegex = Regex("""data-(s\d+)=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
    private val iframeSrcRegex = Regex("""src=["'](https?://[^"']+)["']""", RegexOption.IGNORE_CASE)
    private val m3u8Regex = Regex("""https?://[^\s"'<>]+\.m3u8[^\s"'<>]*""", RegexOption.IGNORE_CASE)
    private val mp4Regex = Regex("""https?://[^\s"'<>]+\.mp4[^\s"'<>]*""", RegexOption.IGNORE_CASE)
    private val packedJsRegex = Regex(
        """return p\}\('(.*?)',(\d+),(\d+),'(.*?)'\.split\('\|'\)""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )
    private val base62Digits = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ"

    private suspend fun ensureBaseUrl(): String {
        val current = baseUrl
        if (current.isNotBlank()) return current
        ProviderDomainManager.syncIfNeeded(force = true)
        return baseUrl
    }

    suspend fun fetchEpisodesPage(page: Int = 1): YoTurkishPagedResult = withContext(Dispatchers.IO) {
        val domain = ensureBaseUrl()
        if (domain.isBlank()) return@withContext YoTurkishPagedResult(emptyList(), false)
        val safePage = page.coerceAtLeast(1)
        val url = if (safePage > 1) "$domain/episodes/page/$safePage/" else "$domain/episodes/"
        val html = fetchHtml(url, referer = "$domain/") ?: return@withContext YoTurkishPagedResult(emptyList(), false)
        val items = parseEpisodeCards(html, domain)
        val hasNext = html.contains("/episodes/page/${safePage + 1}/") ||
            html.contains("/page/${safePage + 1}/") ||
            html.contains("rel=\"next\"")
        YoTurkishPagedResult(items = items, hasNextPage = hasNext && items.isNotEmpty())
    }

    suspend fun fetchCompletedPage(page: Int = 1, targetCount: Int = 15): YoTurkishPagedResult =
        withContext(Dispatchers.IO) {
            val domain = ensureBaseUrl()
            if (domain.isBlank()) return@withContext YoTurkishPagedResult(emptyList(), false)
            val allSeries = cachedAllSeriesList ?: run {
                val html = fetchHtml("$domain/series/", referer = "$domain/") ?: return@withContext YoTurkishPagedResult(emptyList(), false)
                parseShowCards(html, domain).also { cachedAllSeriesList = it }
            }
            if (allSeries.isEmpty()) return@withContext YoTurkishPagedResult(emptyList(), false)

            val batchSize = 30
            val startIndex = ((page.coerceAtLeast(1) - 1) * batchSize)
            if (startIndex >= allSeries.size) {
                return@withContext YoTurkishPagedResult(emptyList(), false)
            }
            val endIndex = (startIndex + batchSize).coerceAtMost(allSeries.size)
            val slice = allSeries.subList(startIndex, endIndex)

            val checked = coroutineScope {
                slice.map { item ->
                    async(Dispatchers.IO) {
                        val isCompleted = isSeriesCompleted(item.slug, domain)
                        if (isCompleted) item else null
                    }
                }.awaitAll().filterNotNull()
            }

            YoTurkishPagedResult(
                items = checked.take(targetCount.coerceAtLeast(checked.size)),
                hasNextPage = endIndex < allSeries.size
            )
        }

    private fun isSeriesCompleted(slug: String, domain: String): Boolean {
        completedStatusCache[slug]?.let { return it }
        val html = fetchHtml("$domain/$slug/", referer = "$domain/") ?: return false
        val statusText = statusRegex.find(html)?.groupValues?.get(1)?.replace(Regex("""<[^>]+>"""), "")?.trim().orEmpty()
        val completed = statusText.contains("completed", ignoreCase = true)
        completedStatusCache[slug] = completed
        return completed
    }

    suspend fun fetchCatalog(
        page: Int = 1,
        query: String = "",
        genreSlug: String? = null,
        year: String? = null,
        actorSlug: String? = null,
        tracker: ProviderProbeTracker? = null
    ): YoTurkishPagedResult = withContext(Dispatchers.IO) {
        val domain = ensureBaseUrl()
        if (domain.isBlank()) return@withContext YoTurkishPagedResult(emptyList(), false)

        val safePage = page.coerceAtLeast(1)
        val trimmedQuery = query.trim()
        val url = when {
            trimmedQuery.isNotBlank() -> {
                val enc = URLEncoder.encode(trimmedQuery, "UTF-8")
                if (safePage > 1) "$domain/page/$safePage/?s=$enc" else "$domain/?s=$enc"
            }
            !actorSlug.isNullOrBlank() -> {
                if (safePage > 1) "$domain/actor/$actorSlug/page/$safePage/" else "$domain/actor/$actorSlug/"
            }
            !genreSlug.isNullOrBlank() -> {
                if (safePage > 1) "$domain/genre/$genreSlug/page/$safePage/" else "$domain/genre/$genreSlug/"
            }
            !year.isNullOrBlank() -> {
                if (safePage > 1) "$domain/year/$year/page/$safePage/" else "$domain/year/$year/"
            }
            else -> {
                if (safePage > 1) "$domain/page/$safePage/" else "$domain/home/"
            }
        }

        val html = fetchHtml(url, referer = "$domain/", tracker = tracker, isStreamRequest = false)
            ?: return@withContext YoTurkishPagedResult(emptyList(), false)
        val items = parseShowCards(html, domain)
        if (items.isEmpty() && trimmedQuery.isNotBlank() && safePage == 1) {
            val asciiQuery = toAsciiSearchString(trimmedQuery)
            if (asciiQuery.isNotBlank() && asciiQuery != trimmedQuery) {
                val asciiEnc = URLEncoder.encode(asciiQuery, "UTF-8")
                val asciiUrl = "$domain/?s=$asciiEnc"
                val asciiHtml = fetchHtml(asciiUrl, referer = "$domain/", tracker = tracker, isStreamRequest = false)
                if (asciiHtml != null) {
                    val asciiItems = parseShowCards(asciiHtml, domain)
                    val asciiHasNext = asciiHtml.contains("/page/2/") ||
                        asciiHtml.contains("rel=\"next\"") ||
                        asciiHtml.contains("class=\"next")
                    return@withContext YoTurkishPagedResult(
                        items = asciiItems,
                        hasNextPage = asciiHasNext && asciiItems.isNotEmpty()
                    )
                }
            }
        }
        val hasNext = html.contains("/page/${safePage + 1}/") ||
            html.contains("rel=\"next\"") ||
            html.contains("class=\"next")
        YoTurkishPagedResult(items = items, hasNextPage = hasNext && items.isNotEmpty())
    }

    suspend fun getShowDetails(showIdOrSlug: String): YoTurkishShowDetails? = withContext(Dispatchers.IO) {
        val domain = ensureBaseUrl()
        if (domain.isBlank()) return@withContext null

        val slug = showIdOrSlug
            .removePrefix(PREFIX)
            .substringBefore(":ep:")
            .trim('/')
            .trim()
        if (slug.isBlank()) return@withContext null

        val showUrl = "$domain/$slug/"
        val html = fetchHtml(showUrl, referer = "$domain/") ?: return@withContext null
        val doc = Jsoup.parse(html, showUrl)

        val title = doc.selectFirst("h1, .info .name, .entry-title")?.text()?.trim()
            ?.ifBlank { null }
            ?: slug.replace('-', ' ').replaceFirstChar { it.uppercase() }

        val posterUrl = doc.selectFirst(".thumb img, .poster img, meta[property=og:image]")?.let { el ->
            when (el.tagName()) {
                "meta" -> el.attr("content")
                else -> el.absUrl("src").ifBlank { el.attr("data-src") }
            }
        }?.takeIf { it.isNotBlank() }

        val backdropUrl = doc.selectFirst("meta[property=og:image]")?.attr("content")?.takeIf { it.isNotBlank() }
            ?: posterUrl

        val overview = cleanOverview(
            doc.selectFirst(".desc, .description, .synopsis, .entry-content p")?.text()?.trim().orEmpty()
        )
        val year = doc.selectFirst("a[href*=/year/]")?.text()?.trim()?.takeIf { it.matches(Regex("""\d{4}""")) }
        val status = statusRegex.find(html)?.groupValues?.get(1)?.replace(Regex("""<[^>]+>"""), "")?.trim()?.takeIf { it.isNotBlank() }
        if (!status.isNullOrBlank()) {
            completedStatusCache[slug] = status.contains("completed", ignoreCase = true)
        }
        val genres = doc.select("a[href*=/genre/]").mapNotNull { it.text().trim().takeIf(String::isNotBlank) }.distinct()

        val rawActors = doc.select("a[href*=/actor/]").mapNotNull { el ->
            val href = el.attr("href")
            val actorSlug = href.substringAfter("/actor/", "").trim('/').substringBefore("/").trim()
            val actorName = el.text().trim()
            if (actorSlug.isNotBlank() && actorName.isNotBlank()) {
                YoTurkishActor(name = actorName, slug = actorSlug)
            } else {
                null
            }
        }.distinctBy { it.slug }

        val actors = coroutineScope {
            rawActors.map { actor ->
                async(Dispatchers.IO) {
                    actor.copy(photoUrl = fetchActorPhotoUrl(actor.name))
                }
            }.awaitAll()
        }

        val episodes = doc.select("a[href*=episode-]").mapNotNull { el ->
            val href = el.absUrl("href").ifBlank { el.attr("href") }.trim()
            if (href.isBlank()) return@mapNotNull null
            val epSlug = href.substringAfter(domain).trim('/').substringBefore("?").substringBefore("#")
            val epNum = episodeNumRegex.find(epSlug)?.groupValues?.get(1)?.toIntOrNull()
                ?: episodeNumRegex.find(el.text())?.groupValues?.get(1)?.toIntOrNull()
                ?: return@mapNotNull null
            YoTurkishEpisode(
                number = epNum,
                title = "Episode $epNum",
                slug = epSlug,
                url = if (href.startsWith("http")) href else "$domain/$epSlug/"
            )
        }.distinctBy { it.number }.sortedBy { it.number }

        YoTurkishShowDetails(
            slug = slug,
            title = title,
            posterUrl = posterUrl,
            backdropUrl = backdropUrl,
            overview = overview,
            year = year,
            status = status,
            genres = genres,
            actors = actors,
            episodes = episodes
        )
    }

    suspend fun resolveEpisodeStreams(
        mediaIdOrSlug: String,
        episodeNumber: Int = 1,
        mediaTitle: String = "",
        tracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val domain = ensureBaseUrl()
        if (domain.isBlank()) return@withContext emptyList()

        val hasExplicitSlug = mediaIdOrSlug.startsWith(PREFIX, ignoreCase = true)
        val targetEp = episodeNumber.coerceAtLeast(1)
        val (showSlug, epSlug) = if (hasExplicitSlug) {
            val cleanId = mediaIdOrSlug.removePrefix(PREFIX).trim('/')
            val sSlug = cleanId.substringBefore(":ep:")
            val eSlug = if (cleanId.contains(":ep:")) {
                cleanId.substringAfter(":ep:")
            } else {
                "$sSlug-episode-$targetEp"
            }
            sSlug to eSlug
        } else {
            val queries = buildSearchQueries(mediaTitle)
            if (queries.isEmpty()) return@withContext emptyList()

            var matchedShow: YoTurkishShowItem? = null
            for (q in queries) {
                val searchRes = fetchCatalog(page = 1, query = q, tracker = tracker)
                val best = findBestShowMatch(searchRes.items, queries.first())
                if (best != null) {
                    matchedShow = best
                    break
                }
            }
            val best = matchedShow ?: return@withContext emptyList()
            best.slug to "${best.slug}-episode-$targetEp"
        }

        val epUrl = "$domain/$epSlug/"
        var epHtml = fetchHtml(epUrl, referer = "$domain/$showSlug/", tracker = tracker, isStreamRequest = false)
        var decodedEmbeds = epHtml?.let { html ->
            dataTokenRegex.findAll(html).mapNotNull { match ->
                val decoded = decodeServerToken(match.groupValues[2]) ?: return@mapNotNull null
                iframeSrcRegex.find(decoded)?.groupValues?.get(1)
            }.distinct().toList()
        } ?: emptyList()

        if (decodedEmbeds.isEmpty() && showSlug.isNotBlank()) {
            val details = getShowDetails(showSlug)
            val matchedEp = details?.episodes?.firstOrNull { it.number == targetEp }
            if (matchedEp != null && matchedEp.slug != epSlug) {
                epHtml = fetchHtml(matchedEp.url, referer = "$domain/$showSlug/", tracker = tracker, isStreamRequest = false)
                decodedEmbeds = epHtml?.let { html ->
                    dataTokenRegex.findAll(html).mapNotNull { match ->
                        val decoded = decodeServerToken(match.groupValues[2]) ?: return@mapNotNull null
                        iframeSrcRegex.find(decoded)?.groupValues?.get(1)
                    }.distinct().toList()
                } ?: emptyList()
            }
        }

        if (epHtml == null) return@withContext emptyList()
        tracker?.markContentMatched()

        val engifuosiEmbed = decodedEmbeds.firstOrNull { it.contains("/f/", ignoreCase = true) && it.endsWith(".html") }
            ?: return@withContext emptyList()

        val embedBase = engifuosiEmbed.substringBefore("/f/")
        val fileId = engifuosiEmbed.substringAfter("/f/").substringBefore(".html").trim()
        if (fileId.isBlank()) return@withContext emptyList()

        val displayTitle = mediaTitle.ifBlank {
            showSlug.replace('-', ' ').replaceFirstChar { it.uppercase() }
        }

        val (hlsStreams, mp4Streams) = coroutineScope {
            val hlsJob = async {
                extractHlsStream(
                    embedUrl = engifuosiEmbed,
                    referer = "$domain/",
                    title = "$displayTitle - EP$episodeNumber",
                    tracker = tracker
                )
            }
            val dlJob = async {
                extractDirectMp4Downloads(
                    downloadPageUrl = "$embedBase/d/$fileId.html",
                    fileId = fileId,
                    referer = "$domain/",
                    title = "$displayTitle - EP$episodeNumber",
                    tracker = tracker
                )
            }
            hlsJob.await() to dlJob.await()
        }

        val combined = buildList {
            addAll(hlsStreams)
            addAll(mp4Streams)
        }.distinctBy { it.url }

        tracker?.recordRawStreamsFound(combined.size)
        combined
    }

    private fun extractHlsStream(
        embedUrl: String,
        referer: String,
        title: String,
        tracker: ProviderProbeTracker? = null
    ): List<StreamSource> {
        val html = fetchHtml(embedUrl, referer = referer, tracker = tracker, isStreamRequest = true) ?: return emptyList()
        val unpacked = unpackDeanEdwards(html) ?: html
        val masterUrl = m3u8Regex.find(unpacked)?.value ?: return emptyList()

        val masterPlaylist = try {
            val req = Request.Builder()
                .url(masterUrl)
                .header("User-Agent", userAgent)
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string() else null
            }
        } catch (_: Exception) {
            null
        }

        val parsedVariants = if (!masterPlaylist.isNullOrBlank()) {
            parseHlsVariants(masterPlaylist, title)
        } else {
            emptyList()
        }

        return if (parsedVariants.isNotEmpty()) {
            parsedVariants.sortedByDescending { qualityRank(it.quality) }
        } else {
            listOf(
                StreamSource(
                    url = masterUrl,
                    quality = "Auto",
                    category = "HLS",
                    format = "HLS",
                    provider = "yoturkish",
                    label = "HLS Adaptive",
                    title = title,
                    mirrorName = "HLS Stream",
                    headers = mapOf("User-Agent" to userAgent),
                    isOnline = true
                )
            )
        }
    }

    private fun parseHlsVariants(playlist: String, title: String): List<StreamSource> {
        val lines = playlist.lines().map { it.trim() }
        val resolutionRegex = Regex("""RESOLUTION=\d+x(\d+)""", RegexOption.IGNORE_CASE)
        val out = mutableListOf<StreamSource>()
        var i = 0
        while (i < lines.size) {
            val line = lines[i]
            if (line.startsWith("#EXT-X-STREAM-INF", ignoreCase = true)) {
                val height = resolutionRegex.find(line)?.groupValues?.get(1)?.toIntOrNull()
                var j = i + 1
                while (j < lines.size && (lines[j].isBlank() || lines[j].startsWith("#"))) {
                    j++
                }
                val variantUrl = lines.getOrNull(j)
                if (!variantUrl.isNullOrBlank() && variantUrl.startsWith("http")) {
                    val qualityLabel = when {
                        height == null -> "Auto"
                        height >= 2000 -> "4K"
                        height >= 1000 -> "1080p"
                        height >= 700 -> "720p"
                        height >= 450 -> "480p"
                        height >= 340 -> "360p"
                        else -> "${height}p"
                    }
                    out.add(
                        StreamSource(
                            url = variantUrl,
                            quality = qualityLabel,
                            category = qualityLabel,
                            format = "HLS",
                            provider = "yoturkish",
                            label = "HLS $qualityLabel",
                            title = title,
                            mirrorName = "HLS Stream",
                            headers = mapOf("User-Agent" to userAgent),
                            isOnline = true
                        )
                    )
                }
                i = j
            }
            i++
        }
        return out.distinctBy { it.quality }
    }

    private fun qualityRank(quality: String): Int {
        return when {
            quality.contains("4K", true) || quality.contains("2160") -> 5
            quality.contains("1080") -> 4
            quality.contains("720") -> 3
            quality.contains("480") -> 2
            quality.contains("360") -> 1
            else -> 0
        }
    }

    private suspend fun extractDirectMp4Downloads(
        downloadPageUrl: String,
        fileId: String,
        referer: String,
        title: String,
        tracker: ProviderProbeTracker? = null
    ): List<StreamSource> = coroutineScope {
        val dHtml = fetchHtml(downloadPageUrl, referer = referer, tracker = tracker, isStreamRequest = true) ?: return@coroutineScope emptyList()
        val doc = Jsoup.parse(dHtml, downloadPageUrl)
        val mirrorTargets = doc.select("a[href*=/d/]").mapNotNull { el ->
            val href = el.absUrl("href").trim()
            if (!href.startsWith("http") || href == downloadPageUrl) return@mapNotNull null
            val text = el.text().trim()
            val mode = if (href.endsWith("_n") || text.contains("normal", true) || text.contains("480", true)) "n" else "h"
            val quality = if (mode == "h") "720p" else "480p"
            Triple(href, mode, quality)
        }.distinctBy { it.first }

        mirrorTargets.map { (targetUrl, mode, quality) ->
            async(Dispatchers.IO) {
                resolveTokvoyDirectMp4(
                    tokvoyUrl = targetUrl,
                    fileId = fileId,
                    mode = mode,
                    quality = quality,
                    referer = downloadPageUrl,
                    title = title
                )
            }
        }.awaitAll().filterNotNull()
    }

    private fun resolveTokvoyDirectMp4(
        tokvoyUrl: String,
        fileId: String,
        mode: String,
        quality: String,
        referer: String,
        title: String
    ): StreamSource? {
        return try {
            val pageHtml = fetchHtml(tokvoyUrl, referer = referer) ?: return null
            val doc = Jsoup.parse(pageHtml, tokvoyUrl)
            val hash = doc.selectFirst("input[name=hash]")?.attr("value")?.trim().orEmpty()
            if (hash.isBlank()) return null

            val form = FormBody.Builder()
                .add("op", "download_orig")
                .add("id", fileId)
                .add("mode", mode)
                .add("hash", hash)
                .build()

            val req = Request.Builder()
                .url(tokvoyUrl)
                .header("User-Agent", userAgent)
                .header("Referer", tokvoyUrl)
                .post(form)
                .build()

            val resultHtml = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string().orEmpty()
            }
            val mp4Url = mp4Regex.find(resultHtml)?.value ?: return null
            val sizeMatch = Regex("""(?i)\b(\d+(?:\.\d+)?\s*(?:GB|MB))\b""").find(pageHtml)?.groupValues?.get(1)?.uppercase()
            StreamSource(
                url = mp4Url,
                quality = quality,
                category = quality,
                format = "MP4",
                provider = "yoturkish",
                label = "Direct Download ($quality)",
                title = title,
                sizeFormatted = sizeMatch,
                mirrorName = "Direct MP4",
                headers = mapOf("User-Agent" to userAgent),
                isOnline = true
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun parseEpisodeCards(html: String, domain: String): List<YoTurkishShowItem> {
        val doc = Jsoup.parse(html, domain)
        val seen = mutableSetOf<String>()
        val items = mutableListOf<YoTurkishShowItem>()
        for (card in doc.select(".item")) {
            val link = card.selectFirst("a.poster[href], a[href]") ?: continue
            val href = link.absUrl("href").trim()
            if (!href.startsWith("http") || !href.contains("-episode-")) continue
            val epSlug = href.substringAfter(domain).trim('/').substringBefore("/").substringBefore("?")
            if (epSlug.isBlank() || !seen.add(epSlug)) continue
            val epNum = episodeNumRegex.find(epSlug)?.groupValues?.get(1)?.toIntOrNull()
                ?: card.selectFirst(".mli-eps i")?.text()?.trim()?.toIntOrNull()
                ?: 1
            val showSlug = epSlug.substringBefore("-episode-").trim('-')
            val title = link.attr("title").trim()
                .ifBlank { card.selectFirst(".name, h3, h2")?.text()?.trim().orEmpty() }
                .ifBlank { epSlug.replace('-', ' ').replaceFirstChar { it.uppercase() } }
            val poster = card.selectFirst("img")?.let { img ->
                img.absUrl("src").ifBlank { img.attr("data-src") }
            }?.takeIf { it.isNotBlank() }
            val quality = card.selectFirst(".quality")?.text()?.trim()?.takeIf { it.isNotBlank() }

            items.add(
                YoTurkishShowItem(
                    id = "$PREFIX$showSlug:ep:$epSlug",
                    slug = showSlug,
                    title = title,
                    posterUrl = poster,
                    quality = quality,
                    url = href,
                    isEpisodeCard = true,
                    episodeNumber = epNum
                )
            )
        }
        return items
    }

    private fun parseShowCards(html: String, domain: String): List<YoTurkishShowItem> {
        val doc = Jsoup.parse(html, domain)
        val seen = mutableSetOf<String>()
        val items = mutableListOf<YoTurkishShowItem>()
        for (card in doc.select(".item")) {
            val link = card.selectFirst("a.poster[href], a[href]") ?: continue
            val href = link.absUrl("href").trim()
            if (!href.startsWith("http") || href.contains("-episode-")) continue
            val slug = href.substringAfter(domain).trim('/').substringBefore("/").substringBefore("?")
            if (slug.isBlank() || slug in setOf("home", "genre", "year", "actor", "tag", "page")) continue
            if (!seen.add(slug)) continue

            val title = link.attr("title").trim()
                .ifBlank { card.selectFirst(".name, h3, h2")?.text()?.trim().orEmpty() }
                .ifBlank { slug.replace('-', ' ').replaceFirstChar { it.uppercase() } }

            val poster = card.selectFirst("img")?.let { img ->
                img.absUrl("src").ifBlank { img.attr("data-src") }
            }?.takeIf { it.isNotBlank() }

            val quality = card.selectFirst(".quality")?.text()?.trim()?.takeIf { it.isNotBlank() }

            items.add(
                YoTurkishShowItem(
                    id = "$PREFIX$slug",
                    slug = slug,
                    title = title,
                    posterUrl = poster,
                    quality = quality,
                    url = href
                )
            )
        }
        return items
    }

    private fun fetchHtml(
        url: String,
        referer: String,
        tracker: ProviderProbeTracker? = null,
        isStreamRequest: Boolean = false
    ): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Referer", referer)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .get()
                .build()
            val host = req.url.host
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string()
                if (isStreamRequest) {
                    tracker?.recordStreamResponse(resp.code, body, host)
                } else {
                    tracker?.recordSearchResponse(resp.code, body, host)
                }
                if (!resp.isSuccessful) return null
                body
            }
        } catch (e: Exception) {
            if (isStreamRequest) {
                tracker?.recordStreamException(e)
            } else {
                tracker?.recordSearchException(e)
            }
            null
        }
    }

    private fun decodeServerToken(token: String): String? {
        return try {
            val clean = token.replace("|", "")
            val decoded = Base64.decode(clean, Base64.DEFAULT)
            val rev = decoded.reversedArray()
            val out = ByteArray(rev.size)
            for (i in rev.indices) {
                val shifted = ((rev[i].toInt() and 0xFF) - 5 + 256) % 256
                out[i] = (shifted xor (XOR_KEY[i % XOR_KEY.size].toInt() and 0xFF)).toByte()
            }
            String(out, Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun unpackDeanEdwards(html: String): String? {
        val match = packedJsRegex.find(html) ?: return null
        var payload = match.groupValues[1]
        val radix = match.groupValues[2].toIntOrNull() ?: return null
        var count = match.groupValues[3].toIntOrNull() ?: return null
        val symtab = match.groupValues[4].split('|')
        while (count > 0) {
            count--
            val replacement = symtab.getOrNull(count)
            if (!replacement.isNullOrEmpty()) {
                val key = encodeRadix(count, radix)
                payload = Regex("""\b${Regex.escape(key)}\b""").replace(payload) {
                    Regex.escapeReplacement(replacement)
                }
            }
        }
        return payload
    }

    private fun encodeRadix(value: Int, radix: Int): String {
        if (value == 0) return "0"
        var n = value
        val sb = StringBuilder()
        while (n > 0) {
            sb.append(base62Digits[n % radix])
            n /= radix
        }
        return sb.reverse().toString()
    }
}
