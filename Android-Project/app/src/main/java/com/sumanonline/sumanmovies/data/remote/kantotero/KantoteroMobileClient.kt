package com.sumanonline.sumanmovies.data.remote.kantotero

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

enum class KantoteroFilter(val label: String, val queryValue: String?, val categorySlug: String?) {
    LATEST("Latest", "latest", null),
    HOT("Hot", "most-viewed", null),
    VIRAL("Viral", null, "viral-and-trending"),
    EX_GFS("Ex GFs", null, "ex-girlfriends"),
    RAPBEH("Rapbeh", null, "rapbeh")
}

data class KantoteroTaxonomy(
    val name: String,
    val slug: String
)

data class KantoteroPage(
    val items: List<MediaItem>,
    val hasMore: Boolean
)

class KantoteroMobileClient(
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
        get() = ProviderDomainManager.getBaseUrl("Kantotero").trimEnd('/')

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
        filter: KantoteroFilter = KantoteroFilter.LATEST,
        selectedCategorySlug: String? = null,
        selectedGenreSlug: String? = null,
        query: String = "",
        page: Int = 1
    ): KantoteroPage = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext KantoteroPage(emptyList(), false)

        val cleanQuery = query.trim()
        val pagePath = if (page > 1) "page/$page/" else ""
        val activeSlug = selectedGenreSlug?.takeIf { it.isNotBlank() }
            ?: selectedCategorySlug?.takeIf { it.isNotBlank() }
            ?: filter.categorySlug

        val url = when {
            cleanQuery.isNotBlank() -> {
                val enc = URLEncoder.encode(cleanQuery, "UTF-8")
                "$origin/$pagePath?s=$enc"
            }
            !activeSlug.isNullOrBlank() -> {
                "$origin/category/${activeSlug.trim('/')}/$pagePath"
            }
            else -> {
                val q = filter.queryValue ?: "latest"
                "$origin/$pagePath?filter=$q"
            }
        }

        val html = getHtml(url, "$origin/") ?: return@withContext KantoteroPage(emptyList(), false)
        val items = parseArticles(html, origin)
        KantoteroPage(items = items, hasMore = items.size >= 16)
    }

    private fun parseArticles(html: String, origin: String): List<MediaItem> {
        val articleRegex = Regex(
            "<article\\b[^>]*>.*?</article>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val hrefRegex = Regex("<a[^>]+href=\"([^\"]+)\"[^>]*title=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val mainThumbRegex = Regex("data-main-thumb=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val imgRegex = Regex("<img[^>]+(?:data-src|src)=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val durationRegex = Regex(
            "class=\"duration\"[^>]*>(.*?)</span>",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )

        val items = mutableListOf<MediaItem>()
        val seen = mutableSetOf<String>()

        for (match in articleRegex.findAll(html)) {
            val block = match.value
            val linkMatch = hrefRegex.find(block) ?: continue
            val videoUrl = absoluteUrl(decodeHtml(linkMatch.groupValues[1]), origin)
            if (videoUrl.isBlank() ||
                videoUrl.contains("/category/", true) ||
                videoUrl.contains("/categories/", true) ||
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
                ?.replace(Regex("<[^>]+>"), "")
                ?.trim()
                ?.takeIf { it.isNotBlank() }

            items.add(
                MediaItem(
                    id = "kantotero:$videoUrl",
                    title = title,
                    mediaType = MediaType.MOVIE,
                    posterUrl = posterUrl,
                    backdropUrl = posterUrl,
                    overview = durationText,
                    provider = "kantotero"
                )
            )
        }
        return items
    }

    suspend fun fetchTaxonomies(): Pair<List<KantoteroTaxonomy>, List<KantoteroTaxonomy>> =
        withContext(Dispatchers.IO) {
            val origin = ensureBaseUrl()
            if (origin.isBlank()) return@withContext emptyList<KantoteroTaxonomy>() to emptyList()

            val homeHtml = getHtml("$origin/", "$origin/").orEmpty()
            val catsHtml = getHtml("$origin/categories/", "$origin/").orEmpty()

            val menuRegex = Regex(
                "<a[^>]+href=\"[^\"]*/category/([^/\"]+)/?\"[^>]*>([^<]{1,50})</a>",
                RegexOption.IGNORE_CASE
            )
            val articleCatRegex = Regex(
                "<article[^>]*>.*?<a[^>]+href=\"[^\"]*/category/([^/\"]+)/?\"[^>]*title=\"([^\"]+)\"",
                setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
            )

            val allCats = linkedMapOf<String, String>()
            for (m in articleCatRegex.findAll(catsHtml)) {
                val slug = m.groupValues[1].trim()
                val name = decodeHtml(m.groupValues[2]).trim()
                if (slug.isNotBlank() && name.isNotBlank()) allCats.putIfAbsent(slug, name)
            }
            for (m in menuRegex.findAll(homeHtml)) {
                val slug = m.groupValues[1].trim()
                val name = decodeHtml(m.groupValues[2]).trim()
                if (slug.isNotBlank() && name.isNotBlank()) allCats.putIfAbsent(slug, name)
            }

            val categories = allCats.entries
                .map { KantoteroTaxonomy(name = it.value, slug = it.key) }
                .sortedBy { it.name.lowercase() }

            val genreSlugs = setOf(
                "blowjob", "boso", "celebrity", "college-scandal", "home-made",
                "ibang-lahi", "leaked-scandal", "liveshow-camshow", "selfies",
                "sex-confessions", "showbiz-chikka", "teens", "virgin"
            )
            val genres = categories.filter { it.slug.lowercase() in genreSlugs }
                .ifEmpty { categories }

            categories to genres
        }

    suspend fun getStreams(
        idOrUrl: String,
        probeTracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext emptyList()

        val raw = idOrUrl.trim()
            .removePrefix("kantotero:")
            .removePrefix("KANTOTERO:")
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

        val iframeRegex = Regex("<iframe[^>]+src=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val iframeUrls = iframeRegex.findAll(html)
            .map { absoluteUrl(decodeHtml(it.groupValues[1]), origin) }
            .distinct()
            .toList()

        val streams = mutableListOf<StreamSource>()
        for ((idx, iframeUrl) in iframeUrls.withIndex()) {
            val embedHttp = iframeUrl.toHttpUrlOrNull() ?: continue
            val embedOrigin = "${embedHttp.scheme}://${embedHttp.host}"
            val filecode = Regex("/e/([a-zA-Z0-9_-]+)").find(embedHttp.encodedPath)?.groupValues?.get(1)
                ?: continue
            val resolved = resolveEmbedApiStream(embedOrigin, iframeUrl, filecode, idx + 1)
            if (resolved != null) {
                streams.add(resolved)
            }
        }

        if (streams.isNotEmpty()) {
            probeTracker?.recordRawStreamsFound(streams.size)
        }
        streams
    }

    private fun resolveEmbedApiStream(
        embedOrigin: String,
        iframeUrl: String,
        filecode: String,
        serverNumber: Int
    ): StreamSource? {
        return try {
            val payload = JSONObject().apply {
                put("filecode", filecode)
                put("codecs", JSONArray().put("avc1"))
            }.toString()

            val body = payload.toRequestBody("application/json; charset=utf-8".toMediaType())
            val req = Request.Builder()
                .url("$embedOrigin/api/stream")
                .post(body)
                .header("User-Agent", userAgent)
                .header("Origin", embedOrigin)
                .header("Referer", iframeUrl)
                .header("Accept", "application/json")
                .build()

            val jsonText = client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string().orEmpty()
            }
            val json = JSONObject(jsonText)
            val streamUrl = json.optString("streaming_url").trim()
            if (!streamUrl.startsWith("http")) return null

            val title = json.optString("title").trim().ifBlank { "Kantotero Server $serverNumber" }
            val isHls = streamUrl.contains(".m3u8", ignoreCase = true)

            StreamSource(
                quality = "HD",
                category = "HD",
                format = if (isHls) "HLS" else "MP4",
                url = streamUrl,
                headers = mapOf(
                    "User-Agent" to userAgent,
                    "Referer" to "$embedOrigin/",
                    "Origin" to embedOrigin
                ),
                directFile = !isHls,
                codec = "H264",
                label = "Kantotero Server $serverNumber (${if (isHls) "HLS" else "MP4"})",
                title = title,
                mirrorName = "Kantotero",
                provider = "kantotero",
                isStreamable = true
            )
        } catch (_: Exception) {
            null
        }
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
