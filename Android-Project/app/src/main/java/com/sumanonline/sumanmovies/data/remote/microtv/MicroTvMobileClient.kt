package com.sumanonline.sumanmovies.data.remote.microtv

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class MicroTvCatalogItem(
    val id: String,
    val slug: String,
    val title: String,
    val posterUrl: String?,
    val postUrl: String,
    val viewsCount: Long
) {
    fun toMediaItem(): MediaItem {
        return MediaItem(
            id = id,
            title = title,
            mediaType = MediaType.MOVIE,
            posterUrl = posterUrl,
            backdropUrl = posterUrl,
            provider = "microtv"
        )
    }
}

data class MicroTvPagedResult(
    val items: List<MicroTvCatalogItem>,
    val hasNextPage: Boolean
)

class MicroTvMobileClient {

    private val baseUrl: String
        get() = ProviderDomainManager.getBaseUrl("MicroTV")

    private val userAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"

    private val cookieStore = ConcurrentHashMap<String, List<Cookie>>()

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val noRedirectClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .cookieJar(object : CookieJar {
            override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
                val host = url.host
                val merged = cookieStore[host].orEmpty().associateBy { it.name }.toMutableMap()
                cookies.forEach { merged[it.name] = it }
                cookieStore[host] = merged.values.toList()
            }

            override fun loadForRequest(url: HttpUrl): List<Cookie> {
                return cookieStore[url.host].orEmpty()
            }
        })
        .build()

    private val postCardPattern = Pattern.compile(
        """<div\s+class=["']post-card["'][^>]*>(.*?)</div>""",
        Pattern.CASE_INSENSITIVE or Pattern.DOTALL
    )

    private val hrefPattern = Pattern.compile(
        """<a[^>]+href=["']([^"']+/post/[^"']+)["']""",
        Pattern.CASE_INSENSITIVE
    )

    private val imgSrcPattern = Pattern.compile(
        """<img\b[^>]*?\s+src=["']([^"']+)["']""",
        Pattern.CASE_INSENSITIVE
    )

    private val h3Pattern = Pattern.compile(
        """<h3[^>]*>(.*?)</h3>""",
        Pattern.CASE_INSENSITIVE or Pattern.DOTALL
    )

    private val viewsPattern = Pattern.compile(
        """([\d,]+)\s*views?""",
        Pattern.CASE_INSENSITIVE
    )

    private val downloadLinkPattern = Pattern.compile(
        """href=["'](https?://[^"']*download\.php\?code=[^"']+)["']""",
        Pattern.CASE_INSENSITIVE
    )

    private val fullEpisodeSuffixRegex = Regex(
        """(?i)\s*[-–|]?\s*(?:all\s+episodes?|full\s+episodes?|full\s+ep\.?|full\s+story|full\s+movie)\s*$"""
    )

    private val htmlTagRegex = Regex("""<[^>]+>""")
    private val whitespaceRegex = Regex("""\s+""")

    private suspend fun ensureBaseUrl(): String {
        val current = baseUrl
        if (current.isNotBlank()) return current
        ProviderDomainManager.syncIfNeeded(force = true)
        return baseUrl
    }

    suspend fun fetchCatalogPage(page: Int = 1, query: String = ""): MicroTvPagedResult =
        withContext(Dispatchers.IO) {
            val domain = ensureBaseUrl()
            if (domain.isBlank()) return@withContext MicroTvPagedResult(emptyList(), false)

            val safePage = page.coerceAtLeast(1)
            val trimmedQuery = query.trim()
            val url = if (trimmedQuery.isNotBlank()) {
                val encoded = URLEncoder.encode(trimmedQuery, "UTF-8")
                "$domain/?search=$encoded&page=$safePage"
            } else {
                "$domain/?page=$safePage"
            }

            val html = fetchHtml(url, referer = "$domain/") ?: return@withContext MicroTvPagedResult(emptyList(), false)
            val items = parseCatalogItems(html, domain)
            val hasNext = html.contains("?page=${safePage + 1}") ||
                html.contains("&amp;page=${safePage + 1}") ||
                html.contains("&page=${safePage + 1}") ||
                items.size >= 45
            MicroTvPagedResult(items = items, hasNextPage = hasNext && items.isNotEmpty())
        }

    suspend fun resolveStreams(
        mediaIdOrSlug: String,
        tracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val domain = ensureBaseUrl()
        if (domain.isBlank()) return@withContext emptyList()

        val slug = mediaIdOrSlug
            .removePrefix("microtv:")
            .substringAfter("/post/")
            .trim('/')
            .trim()
        if (slug.isBlank()) return@withContext emptyList()

        val postUrl = "$domain/post/$slug"
        val postHtml = fetchHtml(postUrl, referer = "$domain/") ?: return@withContext emptyList()
        tracker?.markContentMatched()
        val dlMatcher = downloadLinkPattern.matcher(postHtml)
        if (!dlMatcher.find()) return@withContext emptyList()
        val downloadPageUrl = dlMatcher.group(1)?.replace("&amp;", "&") ?: return@withContext emptyList()

        val warmupReq = Request.Builder()
            .url(downloadPageUrl)
            .header("User-Agent", userAgent)
            .header("Referer", postUrl)
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .get()
            .build()

        val pageHtml = try {
            noRedirectClient.newCall(warmupReq).execute().use { resp ->
                if (!resp.isSuccessful) "" else resp.body?.string().orEmpty()
            }
        } catch (_: Exception) {
            ""
        }

        val candidates = listOf(
            MirrorSpec("R2 Fast", "fast_cloud_r2_download", null, "FSL R2"),
            MirrorSpec("Google Direct", "download", null, "Google"),
            MirrorSpec("Pixeldrain", "pdlink_download", "pixeldrain", "Pixeldrain"),
            MirrorSpec("Gofile", "pdlink_download", "gofile", "Gofile"),
            MirrorSpec("VikingFile", "pdlink_download", "vikingfile", "VikingFile"),
            MirrorSpec("Buzzheavier", "pdlink_download", "buzzheavier", "Buzzheavier")
        )

        val resolved = mutableListOf<StreamSource>()
        for (spec in candidates) {
            if (pageHtml.isNotBlank() && !pageHtml.contains(spec.fieldName)) {
                continue
            }
            val directUrl = submitMirrorForm(downloadPageUrl, postUrl, spec) ?: continue
            val isDirectPlayable = isLikelyPlayableDirectUrl(directUrl)
            if (!isDirectPlayable) continue
            val format = detectFormatFromUrl(directUrl)
            resolved.add(
                StreamSource(
                    url = directUrl,
                    quality = "HD",
                    category = "Direct",
                    format = format,
                    provider = "microtv",
                    label = spec.label,
                    title = cleanStoryTitle(slug.replace('-', ' ')),
                    mirrorName = spec.mirrorTag,
                    headers = mapOf("User-Agent" to userAgent),
                    isOnline = true
                )
            )
            if (resolved.size >= 3 && spec.fieldName == "pdlink_download") {
                break
            }
        }
        tracker?.recordRawStreamsFound(resolved.size)
        resolved
    }

    private fun submitMirrorForm(
        downloadPageUrl: String,
        referer: String,
        spec: MirrorSpec
    ): String? {
        return try {
            val formBuilder = FormBody.Builder()
                .add(spec.fieldName, "1")
            if (!spec.mirrorValue.isNullOrBlank()) {
                formBuilder.add("mirror", spec.mirrorValue)
            }
            val req = Request.Builder()
                .url(downloadPageUrl)
                .header("User-Agent", userAgent)
                .header("Referer", downloadPageUrl)
                .header("Origin", referer.substringBefore("/post/"))
                .post(formBuilder.build())
                .build()
            noRedirectClient.newCall(req).execute().use { resp ->
                if (resp.code in 300..399) {
                    val loc = resp.header("Location")?.trim()
                    if (!loc.isNullOrBlank() && loc.startsWith("http")) loc else null
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchHtml(url: String, referer: String): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Referer", referer)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseCatalogItems(html: String, domain: String): List<MicroTvCatalogItem> {
        val result = mutableListOf<MicroTvCatalogItem>()
        val seenSlugs = mutableSetOf<String>()
        val cardMatcher = postCardPattern.matcher(html)
        while (cardMatcher.find()) {
            val cardHtml = cardMatcher.group(1).orEmpty()
            val hrefMatcher = hrefPattern.matcher(cardHtml)
            if (!hrefMatcher.find()) continue
            val rawHref = hrefMatcher.group(1)?.trim().orEmpty()
            val fullUrl = when {
                rawHref.startsWith("http") -> rawHref
                rawHref.startsWith("/") -> "$domain$rawHref"
                else -> "$domain/$rawHref"
            }
            val slug = fullUrl.substringAfter("/post/", "").substringBefore("?").substringBefore("#").trim('/')
            if (slug.isBlank() || !seenSlugs.add(slug)) continue

            val titleMatcher = h3Pattern.matcher(cardHtml)
            val rawTitle = if (titleMatcher.find()) {
                decodeHtmlEntities(titleMatcher.group(1).orEmpty().replace(htmlTagRegex, " "))
            } else {
                slug.replace('-', ' ')
            }
            val cleanTitle = cleanStoryTitle(rawTitle)

            val imgMatcher = imgSrcPattern.matcher(cardHtml)
            val rawImg = if (imgMatcher.find()) imgMatcher.group(1)?.trim() else null
            val posterUrl = rawImg?.takeIf {
                it.isNotBlank() && !it.contains("placeholder.jpg", ignoreCase = true)
            }?.let { src ->
                when {
                    src.startsWith("http") -> src
                    src.startsWith("//") -> "https:$src"
                    src.startsWith("/") -> "$domain$src"
                    else -> "$domain/$src"
                }
            }

            val viewsMatcher = viewsPattern.matcher(cardHtml)
            val viewsCount = if (viewsMatcher.find()) {
                viewsMatcher.group(1)?.replace(",", "")?.toLongOrNull() ?: 0L
            } else {
                0L
            }

            result.add(
                MicroTvCatalogItem(
                    id = "microtv:$slug",
                    slug = slug,
                    title = cleanTitle,
                    posterUrl = posterUrl,
                    postUrl = fullUrl,
                    viewsCount = viewsCount
                )
            )
        }
        return result
    }

    private fun cleanStoryTitle(raw: String): String {
        val normalized = raw.replace(whitespaceRegex, " ").trim()
        val stripped = normalized.replace(fullEpisodeSuffixRegex, "").trim()
        return stripped.ifBlank { normalized }
    }

    private fun decodeHtmlEntities(input: String): String {
        return input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
    }

    private fun isLikelyPlayableDirectUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains(".r2.dev") ||
            lower.contains("r2.cloudflarestorage.com") ||
            lower.contains("video-downloads.googleusercontent.com") ||
            lower.contains(".googleusercontent.com") ||
            lower.contains(".workers.dev") ||
            lower.contains(".mp4") ||
            lower.contains(".mkv") ||
            lower.contains(".m3u8") ||
            lower.contains(".webm")
    }

    private fun detectFormatFromUrl(url: String): String {
        val lower = url.lowercase().substringBefore("?")
        return when {
            lower.endsWith(".m3u8") -> "HLS"
            lower.endsWith(".mkv") -> "MKV"
            lower.endsWith(".webm") -> "WEBM"
            else -> "MP4"
        }
    }

    private data class MirrorSpec(
        val label: String,
        val fieldName: String,
        val mirrorValue: String?,
        val mirrorTag: String
    )
}
