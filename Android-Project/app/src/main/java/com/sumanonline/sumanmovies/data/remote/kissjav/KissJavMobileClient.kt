package com.sumanonline.sumanmovies.data.remote.kissjav

import android.util.Base64
import com.sumanonline.sumanmovies.data.models.MediaDetails
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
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

data class KissJavHomeSection(
    val id: String,
    val title: String,
    val seeAllPath: String,
    val items: List<MediaItem>
)

data class KissJavFilterGroup(
    val id: String,
    val label: String,
    val directPath: String? = null,
    val subItems: List<ProviderCatalogGenre> = emptyList()
)

class KissJavMobileClient {

    private val baseUrl: String
        get() = ProviderDomainManager.getBaseUrl("KissJAV")

    private val mobileUserAgent =
        "Mozilla/5.0 (Linux; Android 13; SM-S908B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val noRedirectClient = client.newBuilder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    @Volatile
    private var cachedFilterGroups: List<KissJavFilterGroup>? = null

    fun getDefaultFilterGroups(): List<KissJavFilterGroup> {
        return cachedFilterGroups ?: buildBaseFilterGroups()
    }

    private fun buildBaseFilterGroups(): List<KissJavFilterGroup> = listOf(
        KissJavFilterGroup(
            id = "latest",
            label = "Latest",
            directPath = "/latest-updates/"
        ),
        KissJavFilterGroup(
            id = "hot",
            label = "HOT",
            directPath = "/most-popular/?sort_by=video_viewed_today"
        ),
        KissJavFilterGroup(
            id = "most_viewed",
            label = "Most Viewed",
            directPath = "/most-popular/?sort_by=video_viewed"
        ),
        KissJavFilterGroup(
            id = "top_rated",
            label = "Top Rated",
            directPath = "/top-rated/"
        ),
        KissJavFilterGroup(
            id = "categories",
            label = "Categories",
            subItems = listOf(
                ProviderCatalogGenre("KVIP", "/categories/vip/"),
                ProviderCatalogGenre("JVIP", "/categories/jvip/"),
                ProviderCatalogGenre("Korean Porn", "/categories/korean-porn/"),
                ProviderCatalogGenre("Korean BJ", "/categories/korean-bj/"),
                ProviderCatalogGenre("FC2PPV", "/categories/fc2ppv/"),
                ProviderCatalogGenre("Uncensored (JAV)", "/categories/jav/"),
                ProviderCatalogGenre("MyFans", "/categories/myfans/"),
                ProviderCatalogGenre("Voyeur JP", "/categories/voyeur-jp/"),
                ProviderCatalogGenre("China", "/categories/china/"),
                ProviderCatalogGenre("Asian Leak", "/categories/asian-leak/"),
                ProviderCatalogGenre("MIB", "/categories/mib/")
            )
        ),
        KissJavFilterGroup(
            id = "trending",
            label = "Sort By",
            subItems = listOf(
                ProviderCatalogGenre("Most Viewed Today", "/most-popular/?sort_by=video_viewed_today"),
                ProviderCatalogGenre("Most Viewed Week", "/most-popular/?sort_by=video_viewed_week"),
                ProviderCatalogGenre("Most Viewed Month", "/most-popular/?sort_by=video_viewed_month"),
                ProviderCatalogGenre("Most Viewed All Time", "/most-popular/?sort_by=video_viewed"),
                ProviderCatalogGenre("Top Rated", "/top-rated/"),
                ProviderCatalogGenre("Longest Duration", "/latest-updates/?sort_by=duration")
            )
        )
    )

    suspend fun getFilterGroups(): List<KissJavFilterGroup> = withContext(Dispatchers.IO) {
        cachedFilterGroups?.let { return@withContext it }
        val baseGroups = buildBaseFilterGroups()
        val html = fetchHtml("$baseUrl/categories/") ?: return@withContext baseGroups
        val scraped = parseCategoryDirectory(html)
        if (scraped.isEmpty()) return@withContext baseGroups
        val enriched = baseGroups.map { grp ->
            if (grp.id == "categories") {
                val merged = (scraped + grp.subItems).distinctBy { it.filterValue.trimEnd('/') }
                grp.copy(subItems = merged)
            } else {
                grp
            }
        }
        cachedFilterGroups = enriched
        enriched
    }

    suspend fun getHomeSections(): List<KissJavHomeSection> = withContext(Dispatchers.IO) {
        coroutineScope {
            val newDef = async { browsePaged("/latest-updates/", 1).first.take(15) }
            val hotDef = async { browsePaged("/most-popular/?sort_by=video_viewed_today", 1).first.take(15) }
            val vipDef = async { browsePaged("/categories/vip/", 1).first.take(15) }
            val jvipDef = async { browsePaged("/categories/jvip/", 1).first.take(15) }
            val koreanDef = async { browsePaged("/categories/korean-porn/", 1).first.take(15) }
            val fc2Def = async { browsePaged("/categories/fc2ppv/", 1).first.take(15) }
            val javDef = async { browsePaged("/categories/jav/", 1).first.take(15) }

            listOf(
                KissJavHomeSection("new_videos", "New Videos", "/latest-updates/", newDef.await()),
                KissJavHomeSection("hot_today", "HOT Today", "/most-popular/?sort_by=video_viewed_today", hotDef.await()),
                KissJavHomeSection("kvip", "KVIP", "/categories/vip/", vipDef.await()),
                KissJavHomeSection("jvip", "JVIP", "/categories/jvip/", jvipDef.await()),
                KissJavHomeSection("korean", "Korean Porn", "/categories/korean-porn/", koreanDef.await()),
                KissJavHomeSection("fc2ppv", "FC2PPV", "/categories/fc2ppv/", fc2Def.await()),
                KissJavHomeSection("uncensored", "Uncensored", "/categories/jav/", javDef.await())
            ).filter { it.items.isNotEmpty() }
        }
    }

    suspend fun browsePaged(
        pathOrUrl: String,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> = withContext(Dispatchers.IO) {
        val normalized = pathOrUrl.trim().let {
            if (it.startsWith("http")) it else "$baseUrl/${it.trimStart('/')}"
        }
        val targetUrl = if (page <= 1) {
            normalized
        } else if (normalized.contains("?")) {
            val basePart = normalized.substringBefore("?").trimEnd('/')
            val queryPart = normalized.substringAfter("?")
            "$basePart/$page/?$queryPart"
        } else {
            "${normalized.trimEnd('/')}/$page/"
        }
        val html = fetchHtml(targetUrl) ?: return@withContext Pair(emptyList(), false)
        val items = parseCards(html)
        val hasMore = html.contains("/${page + 1}/", ignoreCase = true) ||
            html.contains("next", ignoreCase = true) && items.size >= 24
        Pair(items, hasMore)
    }

    suspend fun searchPaged(
        query: String,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.isBlank()) return@withContext Pair(emptyList(), false)
        val encoded = URLEncoder.encode(clean, "UTF-8").replace("+", "-")
        val targetUrl = if (page <= 1) {
            "$baseUrl/search/$encoded/"
        } else {
            "$baseUrl/search/$encoded/$page/"
        }
        val html = fetchHtml(targetUrl) ?: return@withContext Pair(emptyList(), false)
        val items = parseCards(html)
        val hasMore = html.contains("/${page + 1}/", ignoreCase = true) || items.size >= 24
        Pair(items, hasMore)
    }

    suspend fun getDetails(idOrSlug: String): MediaDetails? = withContext(Dispatchers.IO) {
        val cleanSlug = idOrSlug.removePrefix("kissjav:").trim().trim('/')
        if (cleanSlug.isBlank()) return@withContext null
        val pageUrl = "$baseUrl/video/$cleanSlug/"
        val html = fetchHtml(pageUrl) ?: return@withContext null

        val rawH1 = Regex("""<h1[^>]*>([\s\S]*?)</h1>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
            ?: cleanSlug.substringAfter("/")
        val title = decodeHtml(rawH1.replace(Regex("<[^>]+>"), " "))
            .replace(Regex("\\s+"), " ")
            .trim()

        val previewUrl = Regex("""preview_url\s*:\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)?.let { normalizeAssetUrl(it) }
        val ogImage = Regex("""<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
            ?.takeIf { !it.contains("logo", ignoreCase = true) }
            ?.let { normalizeAssetUrl(it) }
        val posterUrl = previewUrl ?: ogImage

        val genres = Regex("""href=["'](?:https?://[^/]+)?/categories/[^"']+/["'][^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .map { decodeHtml(it.groupValues[1].replace(Regex("<[^>]+>"), "")).trim() }
            .filter { it.isNotBlank() && it.length <= 32 }
            .distinct()
            .take(8)
            .toList()

        val durationText = Regex("""duration\s*:\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
            ?: Regex("""<div[^>]*class="[^"]*time[^"]*"[^>]*>([^<]+)</div>""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)?.trim()
        val durationMin = durationText?.let { parseDurationMinutes(it) }

        val descMeta = Regex("""<meta[^>]+name=["']description["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
            ?.let { decodeHtml(it).trim() }
        val overview = descMeta?.takeIf { it.isNotBlank() } ?: title

        val similar = parseCards(html)
            .filter { it.id != "kissjav:$cleanSlug" }
            .take(15)

        MediaDetails(
            id = "kissjav:$cleanSlug",
            title = title,
            overview = overview,
            posterUrl = posterUrl,
            backdropUrl = posterUrl,
            releaseDate = null,
            year = durationText,
            rating = null,
            runtimeMinutes = durationMin,
            genres = genres,
            mediaType = MediaType.MOVIE,
            cast = emptyList(),
            similar = similar
        )
    }

    suspend fun resolveStreams(
        idOrSlug: String,
        probeTracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val cleanSlug = idOrSlug.removePrefix("kissjav:").trim().trim('/')
        if (cleanSlug.isBlank()) return@withContext emptyList()
        val pageUrl = "$baseUrl/video/$cleanSlug/"
        val html = fetchHtml(pageUrl, probeTracker) ?: return@withContext emptyList()
        probeTracker?.markContentMatched()

        val candidates = mutableListOf<Pair<String, String>>()
        val mainRaw = Regex("""video_url\s*:\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
        val mainLabel = Regex("""video_url_text\s*:\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1) ?: "HD"
        if (!mainRaw.isNullOrBlank()) {
            decodeVideoUrl(mainRaw)?.let { candidates.add(mainLabel to it) }
        }

        val altRegex = Regex("""(video_alt_url\d*)\s*:\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE)
        for ((idx, m) in altRegex.findAll(html).withIndex()) {
            val key = m.groupValues[1]
            val altLabel = Regex("""${Regex.escape(key)}_text\s*:\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.get(1)?.takeIf { it.isNotBlank() }
                ?: "Alt ${idx + 1}"
            decodeVideoUrl(m.groupValues[2])?.let { url ->
                candidates.add(altLabel to url)
            }
        }

        val resolvedCandidates = coroutineScope {
            candidates.distinctBy { it.second }.map { (qual, rawUrl) ->
                async {
                    val directUrl = resolveDirectStreamUrl(rawUrl)
                    qual to directUrl
                }
            }.awaitAll()
        }

        val streams = resolvedCandidates.distinctBy { it.second }.map { (qual, finalUrl) ->
            StreamHealthValidator.markHealth(finalUrl, true)
            val normQual = when {
                qual.contains("1080") -> "1080p"
                qual.contains("720") -> "720p"
                qual.contains("480") -> "480p"
                else -> "HD"
            }
            StreamSource(
                quality = normQual,
                format = if (finalUrl.contains(".m3u8", ignoreCase = true)) "HLS" else "MP4",
                url = finalUrl,
                headers = mapOf(
                    "User-Agent" to mobileUserAgent
                ),
                directFile = true,
                label = "KoreaJAV • $qual",
                provider = "kissjav",
                title = qual,
                isOnline = true,
                mirrorName = "KoreaJAV Direct"
            )
        }

        if (streams.isNotEmpty()) {
            probeTracker?.recordRawStreamsFound(streams.size)
        }
        streams
    }

    private fun resolveDirectStreamUrl(rawUrl: String): String {
        if (!rawUrl.contains("/get_file/", ignoreCase = true)) {
            return rawUrl
        }
        var current = rawUrl
        repeat(3) {
            val next = fetchRedirectLocation(current) ?: return current
            if (next.equals(current, ignoreCase = true)) return current
            current = next
            if (!current.contains("/get_file/", ignoreCase = true)) {
                return current
            }
        }
        return current
    }

    private fun fetchRedirectLocation(url: String): String? {
        for (method in listOf("HEAD", "GET")) {
            val location = try {
                val builder = Request.Builder()
                    .url(url)
                    .header("User-Agent", mobileUserAgent)
                    .header("Accept", "*/*")
                if (method == "HEAD") {
                    builder.head()
                } else {
                    builder.get().header("Range", "bytes=0-0")
                }
                noRedirectClient.newCall(builder.build()).execute().use { resp ->
                    if (resp.code in 300..399) {
                        val rawLoc = resp.header("Location")?.trim()
                        if (!rawLoc.isNullOrBlank()) {
                            when {
                                rawLoc.startsWith("http://") || rawLoc.startsWith("https://") -> rawLoc
                                rawLoc.startsWith("//") -> "https:$rawLoc"
                                rawLoc.startsWith("/") -> {
                                    val scheme = resp.request.url.scheme
                                    val host = resp.request.url.host
                                    "$scheme://$host$rawLoc"
                                }
                                else -> resp.request.url.resolve(rawLoc)?.toString()
                            }
                        } else {
                            null
                        }
                    } else {
                        null
                    }
                }
            } catch (_: Exception) {
                null
            }
            if (!location.isNullOrBlank()) return location
        }
        return null
    }

    private fun decodeVideoUrl(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed
        }
        if (trimmed.startsWith("//")) {
            return "https:$trimmed"
        }
        return try {
            val decoded = String(Base64.decode(trimmed, Base64.DEFAULT), Charsets.UTF_8).trim()
            if (decoded.startsWith("http://") || decoded.startsWith("https://")) decoded else null
        } catch (_: Exception) {
            null
        }
    }

    private fun parseCards(html: String): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val seen = mutableSetOf<String>()
        val chunks = html.split(Regex("""<div\s+class="thumb\b[^"]*"""", RegexOption.IGNORE_CASE))
        for (i in 1 until chunks.size) {
            val chunk = chunks[i].take(2000)
            val hrefMatch = Regex("""href=["'](?:https?://[^/]+)?/video/([^"'?#]+?)/?["']""", RegexOption.IGNORE_CASE)
                .find(chunk) ?: continue
            val slug = hrefMatch.groupValues[1].trim().trim('/')
            if (slug.isBlank() || !seen.add(slug)) continue

            val rawImg = Regex("""data-original=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(chunk)?.groupValues?.get(1)
                ?: Regex("""data-webp=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(chunk)?.groupValues?.get(1)
                ?: Regex("""<img[^>]+src=["']((?:https?:)?//[^"']+)["']""", RegexOption.IGNORE_CASE).find(chunk)?.groupValues?.get(1)
            val cover = rawImg?.let { normalizeAssetUrl(it) }

            val duration = Regex("""<div[^>]*class="[^"]*time[^"]*"[^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE)
                .find(chunk)?.groupValues?.get(1)?.replace(Regex("<[^>]+>"), "")?.trim()
            val rawTitle = Regex("""<a[^>]+title=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(chunk)?.groupValues?.get(1)
                ?: Regex("""<img[^>]+alt=["']([^"']+)["']""", RegexOption.IGNORE_CASE).find(chunk)?.groupValues?.get(1)
                ?: slug.substringAfter("/").replace("-", " ")
            val cleanTitle = decodeHtml(rawTitle).replace(Regex("\\s+"), " ").trim()

            items.add(
                MediaItem(
                    id = "kissjav:$slug",
                    title = cleanTitle,
                    overview = if (!duration.isNullOrBlank()) "Duration: $duration" else cleanTitle,
                    posterUrl = cover,
                    backdropUrl = cover,
                    year = duration,
                    mediaType = MediaType.MOVIE,
                    provider = "kissjav"
                )
            )
        }
        return items
    }

    private fun parseCategoryDirectory(html: String): List<ProviderCatalogGenre> {
        val list = mutableListOf<ProviderCatalogGenre>()
        val seen = mutableSetOf<String>()
        val regex = Regex("""<a[^>]+href=["'](?:https?://[^/]+)?(/categories/[^"']+/)["'][^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
        for (m in regex.findAll(html)) {
            val path = m.groupValues[1].trim()
            val inner = decodeHtml(m.groupValues[2].replace(Regex("<[^>]+>"), " "))
                .replace(Regex("\\s+"), " ")
                .trim()
            if (inner.isBlank() || inner.length > 50) continue
            val normPath = path.trimEnd('/') + "/"
            if (!seen.add(normPath)) continue
            val countMatch = Regex("""^(.*?)\s+(\d[\d.,]*[KkMm]?)\s+\d+%$""").find(inner)
            val label = if (countMatch != null) {
                "${countMatch.groupValues[1].trim()} (${countMatch.groupValues[2].trim()})"
            } else {
                inner
            }
            list.add(ProviderCatalogGenre(label, normPath))
        }
        return list
    }

    private fun normalizeAssetUrl(raw: String): String {
        val trimmed = raw.trim()
        return when {
            trimmed.startsWith("//") -> "https:$trimmed"
            trimmed.startsWith("/") -> "$baseUrl$trimmed"
            else -> trimmed
        }
    }

    private fun parseDurationMinutes(text: String): Int? {
        val hms = Regex("""(\d+):(\d{2}):(\d{2})""").find(text)
        if (hms != null) {
            return (hms.groupValues[1].toIntOrNull() ?: 0) * 60 + (hms.groupValues[2].toIntOrNull() ?: 0)
        }
        val ms = Regex("""(\d+):(\d{2})""").find(text)
        return ms?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun fetchHtml(url: String, probeTracker: ProviderProbeTracker? = null): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", mobileUserAgent)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Referer", "$baseUrl/")
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string()
                val host = ProviderDomainManager.getHost("KissJAV")
                probeTracker?.recordStreamResponse(resp.code, body, host)
                if (resp.isSuccessful) body else null
            }
        } catch (e: Exception) {
            probeTracker?.recordStreamException(e)
            null
        }
    }

    private fun decodeHtml(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
    }
}
