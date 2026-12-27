package com.sumanonline.sumanmovies.data.remote.xmela

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class XmelaFilter(val label: String, val queryValue: String) {
    LATEST("Latest", "latest"),
    MOST_VIEWED("Most View", "most-viewed"),
    LONGEST("Longest", "longest"),
    POPULAR("Popular", "popular")
}

data class XmelaTaxonomyItem(
    val name: String,
    val slug: String,
    val url: String
)

data class XmelaPage(
    val items: List<MediaItem>,
    val hasMore: Boolean
)

class XmelaMobileClient(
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
        get() = ProviderDomainManager.getBaseUrl("Xmela").trimEnd('/')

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

    suspend fun fetchVideos(
        filter: XmelaFilter = XmelaFilter.LATEST,
        categorySlug: String? = null,
        actorSlug: String? = null,
        query: String = "",
        page: Int = 1
    ): XmelaPage = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext XmelaPage(emptyList(), false)

        val cleanQuery = query.trim()
        val pagePath = if (page > 1) "page/$page/" else ""
        val url = when {
            cleanQuery.isNotBlank() -> {
                val enc = URLEncoder.encode(cleanQuery, "UTF-8")
                "$origin/$pagePath?s=$enc&filter=${filter.queryValue}"
            }
            !categorySlug.isNullOrBlank() -> {
                "$origin/category/${categorySlug.trim('/')}/$pagePath?filter=${filter.queryValue}"
            }
            !actorSlug.isNullOrBlank() -> {
                "$origin/actor/${actorSlug.trim('/')}/$pagePath?filter=${filter.queryValue}"
            }
            else -> {
                "$origin/$pagePath?filter=${filter.queryValue}"
            }
        }

        val html = getHtml(url, "$origin/") ?: return@withContext XmelaPage(emptyList(), false)
        val items = parseArticles(html, origin)
        XmelaPage(items = items, hasMore = items.size >= 18)
    }

    private fun parseArticles(html: String, origin: String): List<MediaItem> {
        val articleRegex = Regex("""<article\b[^>]*>.*?</article>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val hrefRegex = Regex("<a[^>]+href=\"([^\"]+)\"[^>]*title=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val mainThumbRegex = Regex("data-main-thumb=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val imgRegex = Regex("<img[^>]+(?:data-src|src)=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val durationRegex = Regex("""class="duration"[^>]*>(.*?)</span>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

        val items = mutableListOf<MediaItem>()
        val seen = mutableSetOf<String>()

        for (match in articleRegex.findAll(html)) {
            val block = match.value
            val linkMatch = hrefRegex.find(block) ?: continue
            val videoUrl = absoluteUrl(decodeHtml(linkMatch.groupValues[1]), origin)
            if (videoUrl.isBlank() ||
                videoUrl.contains("/category/", true) ||
                videoUrl.contains("/actor/", true) ||
                !seen.add(videoUrl)
            ) {
                continue
            }
            val title = decodeHtml(linkMatch.groupValues[2]).trim()
            if (title.isBlank()) continue
            val thumbRaw = mainThumbRegex.find(block)?.groupValues?.get(1)
                ?: imgRegex.find(block)?.groupValues?.get(1)
                ?: ""
            val posterUrl = absoluteUrl(decodeHtml(thumbRaw), origin)
            val durationText = durationRegex.find(block)?.groupValues?.get(1)
                ?.replace(Regex("""<[^>]+>"""), "")
                ?.trim()
                ?.takeIf { it.isNotBlank() }

            items.add(
                MediaItem(
                    id = "xmela:$videoUrl",
                    title = title,
                    mediaType = MediaType.MOVIE,
                    posterUrl = posterUrl,
                    backdropUrl = posterUrl,
                    overview = durationText,
                    provider = "xmela"
                )
            )
        }
        return items
    }

    suspend fun fetchCategories(): List<XmelaTaxonomyItem> = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext emptyList()
        val html = getHtml("$origin/categories/", "$origin/") ?: return@withContext emptyList()
        val regex = Regex(
            "<article[^>]*>.*?<a[^>]+href=\"([^\"]*/category/([^/\"]+)/?)\"[^>]*title=\"([^\"]+)\"",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val seen = mutableSetOf<String>()
        regex.findAll(html).mapNotNull { m ->
            val slug = m.groupValues[2].trim()
            if (slug.isBlank() || !seen.add(slug)) return@mapNotNull null
            val name = decodeHtml(m.groupValues[3]).trim().ifBlank { slug }
            XmelaTaxonomyItem(name = name, slug = slug, url = absoluteUrl(m.groupValues[1], origin))
        }.toList().sortedBy { it.name.lowercase() }
    }

    suspend fun fetchActors(page: Int = 1): List<XmelaTaxonomyItem> = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext emptyList()
        val path = if (page > 1) "/actors/page/$page/" else "/actors/"
        val html = getHtml("$origin$path", "$origin/") ?: return@withContext emptyList()
        val regex = Regex(
            "<article[^>]*>.*?<a[^>]+href=\"([^\"]*/actor/([^/\"]+)/?)\"[^>]*title=\"([^\"]+)\"",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val seen = mutableSetOf<String>()
        regex.findAll(html).mapNotNull { m ->
            val slug = m.groupValues[2].trim()
            if (slug.isBlank() || !seen.add(slug)) return@mapNotNull null
            val name = decodeHtml(m.groupValues[3]).trim().ifBlank { slug }
            XmelaTaxonomyItem(name = name, slug = slug, url = absoluteUrl(m.groupValues[1], origin))
        }.toList()
    }

    suspend fun getStreams(
        idOrUrl: String,
        probeTracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext emptyList()

        val raw = idOrUrl.trim()
            .removePrefix("xmela:")
            .removePrefix("XMELA:")
            .trim()
        if (raw.isBlank()) return@withContext emptyList()
        val pageUrl = absoluteUrl(raw, origin)

        val html = try {
            val req = Request.Builder()
                .url(pageUrl)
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
        if (html.isBlank()) return@withContext emptyList()

        val metaMatch = Regex("content=\"(https?://[^\"]+\\.(?:mp4|m3u8)[^\"]*)\"", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.get(1)
        val regexUrls = Regex("""https?://[^\s"'<>\\]+\.(?:mp4|m3u8)[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .map { decodeHtml(it.value).replace("&quot;", "").trimEnd('"', '\'', ';', ',') }
            .distinct()
            .toList()

        val candidates = buildList {
            if (!metaMatch.isNullOrBlank()) add(decodeHtml(metaMatch).trim())
            addAll(regexUrls)
        }.distinct()

        val streams = candidates.mapIndexed { idx, mediaUrl ->
            val isHls = mediaUrl.contains(".m3u8", ignoreCase = true)
            val quality = when {
                mediaUrl.contains("1080", true) -> "1080p"
                mediaUrl.contains("720", true) -> "720p"
                mediaUrl.contains("480", true) -> "480p"
                mediaUrl.contains("360", true) -> "360p"
                else -> "HD"
            }
            StreamSource(
                quality = quality,
                category = quality,
                format = if (isHls) "HLS" else "MP4",
                url = mediaUrl,
                headers = mapOf(
                    "User-Agent" to userAgent,
                    "Referer" to "$origin/"
                ),
                directFile = !isHls,
                label = "Xmela Server ${idx + 1} ($quality ${if (isHls) "HLS" else "MP4"})",
                title = "Xmela Direct ${if (isHls) "HLS" else "MP4"}",
                mirrorName = "Xmela",
                provider = "xmela",
                isStreamable = true
            )
        }

        if (streams.isNotEmpty()) {
            probeTracker?.recordRawStreamsFound(streams.size)
        }
        streams
    }

    private fun decodeHtml(raw: String): String =
        raw.replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&#8211;", "-")
            .replace("&#8217;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
}
