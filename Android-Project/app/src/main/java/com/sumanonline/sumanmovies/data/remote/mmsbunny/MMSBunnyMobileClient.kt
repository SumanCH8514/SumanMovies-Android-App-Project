package com.sumanonline.sumanmovies.data.remote.mmsbunny

import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

enum class MMSBunnyTab(val label: String) {
    HOME("Home"),
    VIDEOS("Videos"),
    MODELS("Models"),
    CATEGORIES("Categories")
}

enum class MMSBunnyVideoSort(val label: String, val sortParam: String?) {
    MOST_RECENT("Most Recent", "post_date"),
    MOST_VIEWED("Most Viewed", "video_viewed"),
    BEST_RATED("Best Rated", "rating"),
    EXCLUSIVE("Exclusive", null)
}

enum class MMSBunnyModelFilter(val label: String, val path: String) {
    ALL("All Models", "models"),
    VERIFIED("Verified", "verified-models"),
    MALE("Male", "male-models")
}

enum class MMSBunnyModelSort(val label: String, val sortParam: String?) {
    DEFAULT("Default", null),
    MOST_VIEWED("Most Viewed", "model_viewed")
}

enum class MMSBunnyScopeType(val label: String) {
    MODEL("Model"),
    CATEGORY("Category"),
    TAG("Tag"),
    UPLOADER("Uploader")
}

data class MMSBunnyActiveScope(
    val type: MMSBunnyScopeType,
    val label: String,
    val url: String
)

data class MMSBunnyTaxonomy(
    val name: String,
    val slug: String,
    val url: String,
    val imageUrl: String? = null,
    val videoCount: String? = null
)

data class MMSBunnyActor(
    val name: String,
    val slug: String,
    val url: String,
    val avatarUrl: String? = null
)

data class MMSBunnyVideoCard(
    val id: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String?,
    val previewVideoUrl: String?,
    val duration: String?,
    val modelNames: List<String> = emptyList()
) {
    fun toMediaItem(): MediaItem = MediaItem(
        id = id,
        title = title,
        posterUrl = thumbnailUrl,
        backdropUrl = thumbnailUrl,
        overview = if (modelNames.isNotEmpty()) modelNames.joinToString(", ") else "",
        mediaType = MediaType.MOVIE,
        provider = "mmsbunny"
    )
}

data class MMSBunnyVideoDetails(
    val id: String,
    val url: String,
    val title: String,
    val thumbnailUrl: String?,
    val previewVideoUrl: String?,
    val description: String,
    val duration: String?,
    val uploadDate: String?,
    val views: String?,
    val rating: String?,
    val actors: List<MMSBunnyActor>,
    val categories: List<MMSBunnyTaxonomy>,
    val tags: List<MMSBunnyTaxonomy>,
    val uploader: MMSBunnyTaxonomy?,
    val relatedVideos: List<MMSBunnyVideoCard>
)

data class MMSBunnyVideoPage(
    val items: List<MMSBunnyVideoCard>,
    val hasMore: Boolean
)

data class MMSBunnyModelPage(
    val items: List<MMSBunnyActor>,
    val hasMore: Boolean
)

data class MMSBunnyHomeFeed(
    val latest: List<MMSBunnyVideoCard>,
    val popularModels: List<MMSBunnyActor>
)

private class MMSBunnyCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val list = store.getOrPut(url.host) { mutableListOf() }
        synchronized(list) {
            cookies.forEach { incoming ->
                list.removeAll { it.name == incoming.name }
                list.add(incoming)
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val list = store[url.host] ?: return emptyList()
        val now = System.currentTimeMillis()
        synchronized(list) {
            list.removeAll { it.expiresAt < now }
            return list.toList()
        }
    }
}

class MMSBunnyMobileClient(
    sharedClient: OkHttpClient? = null
) {
    private val cookieJar = MMSBunnyCookieJar()

    private val client: OkHttpClient = (sharedClient?.newBuilder() ?: OkHttpClient.Builder())
        .cookieJar(cookieJar)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val noRedirectClient: OkHttpClient = client.newBuilder()
        .followRedirects(false)
        .followSslRedirects(false)
        .build()

    private val userAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val configuredBaseUrl: String
        get() = ProviderDomainManager.getBaseUrl("MMSBunny").trimEnd('/')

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

    private fun resolveRedirectUrl(rawUrl: String, referer: String): String {
        return try {
            val req = Request.Builder()
                .url(rawUrl)
                .header("User-Agent", userAgent)
                .header("Referer", referer)
                .header("Range", "bytes=0-1")
                .build()
            noRedirectClient.newCall(req).execute().use { resp ->
                val location = resp.header("Location")
                if (resp.code in 301..308 && !location.isNullOrBlank()) {
                    absoluteUrl(location, originOf(rawUrl))
                } else {
                    rawUrl
                }
            }
        } catch (_: Exception) {
            rawUrl
        }
    }

    private fun originOf(url: String): String {
        return try {
            val parsed = HttpUrl.Builder().apply {
                val u = java.net.URI(url)
                scheme(u.scheme ?: "https")
                host(u.host ?: return "")
            }.build()
            parsed.toString().trimEnd('/')
        } catch (_: Exception) {
            configuredBaseUrl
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
        return raw
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun slugFromUrl(url: String): String {
        return url.trimEnd('/').substringAfterLast('/').trim()
    }

    private fun buildPagedUrl(basePathUrl: String, page: Int, sortParam: String?): String {
        val cleanBase = basePathUrl.substringBefore("?").trimEnd('/')
        val paged = if (page > 1) "$cleanBase/$page/" else "$cleanBase/"
        return if (!sortParam.isNullOrBlank()) "$paged?sort_by=$sortParam" else paged
    }

    private fun normalizeTargetUrl(idOrUrl: String, origin: String): String {
        val clean = idOrUrl.removePrefix("mmsbunny:").trim()
        return absoluteUrl(clean, origin)
    }

    private fun parseVideoCards(html: String, origin: String): List<MMSBunnyVideoCard> {
        val cardRegex = Regex(
            """<div\s+class="[^"]*ui-card-video[^"]*"[^>]*>([\s\S]*?)</a>\s*</div>\s*</div>|<a[^>]+class="[^"]*ui-card-link[^"]*"[^>]+href="([^"]*/videos/[^"]+)"[^>]*>([\s\S]{0,1600}?)</a>""",
            RegexOption.IGNORE_CASE
        )
        val linkRegex = Regex("href=\"([^\"]*/videos/[^\"]+)\"", RegexOption.IGNORE_CASE)
        val imgTagRegex = Regex("<img[^>]+>", RegexOption.IGNORE_CASE)
        val dataSrcRegex = Regex("data-src=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val dataWebpRegex = Regex("data-webp=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val dataOrigRegex = Regex("data-original=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val srcRegex = Regex("\\ssrc=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val dataPreviewRegex = Regex("data-preview=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val altRegex = Regex("alt=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val titleDivRegex = Regex("""ui-card-title[^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE)
        val durationRegex = Regex("""ui-card-duration[^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE)
        val modelRegex = Regex("""ui-card-related-models[\s\S]*?</div>""", RegexOption.IGNORE_CASE)
        val spanRegex = Regex("""<span[^>]*>([^<]+)</span>""", RegexOption.IGNORE_CASE)

        val seen = LinkedHashSet<String>()
        val results = mutableListOf<MMSBunnyVideoCard>()

        val blockStarts = Regex("class=\"[^\"]*ui-card-root[^\"]*ui-card-video[^\"]*\"", RegexOption.IGNORE_CASE)
            .findAll(html)
            .map { it.range.first }
            .toList()

        if (blockStarts.isNotEmpty()) {
            for (i in blockStarts.indices) {
                val start = blockStarts[i]
                val end = if (i + 1 < blockStarts.size) {
                    minOf(blockStarts[i + 1], start + 2600)
                } else {
                    minOf(html.length, start + 2600)
                }
                val block = html.substring(start, end)
                val hrefRaw = linkRegex.find(block)?.groupValues?.getOrNull(1) ?: continue
                val url = absoluteUrl(hrefRaw, origin)
                if (url.isBlank() || !url.contains("/videos/") || !seen.add(url)) continue

                val imgTag = imgTagRegex.find(block)?.value.orEmpty()
                val rawThumb = dataSrcRegex.find(imgTag)?.groupValues?.getOrNull(1)
                    ?: dataWebpRegex.find(imgTag)?.groupValues?.getOrNull(1)
                    ?: dataOrigRegex.find(imgTag)?.groupValues?.getOrNull(1)
                    ?: srcRegex.find(imgTag)?.groupValues?.getOrNull(1)
                        ?.takeIf { !it.contains("placeholder") && !it.endsWith(".svg") }
                val thumbUrl = rawThumb?.let { absoluteUrl(it, origin) }?.takeIf { it.isNotBlank() }

                val rawPreview = dataPreviewRegex.find(imgTag)?.groupValues?.getOrNull(1)
                    ?.takeIf { it.isNotBlank() && !it.contains("\${") }
                val previewUrl = rawPreview?.let { absoluteUrl(it, origin) }?.takeIf { it.isNotBlank() }

                val titleRaw = titleDivRegex.find(block)?.groupValues?.getOrNull(1)
                    ?: altRegex.find(imgTag)?.groupValues?.getOrNull(1)
                    ?: ""
                val title = cleanText(titleRaw)
                if (title.isBlank()) continue

                val duration = durationRegex.find(block)?.groupValues?.getOrNull(1)?.let { cleanText(it) }?.takeIf { it.isNotBlank() }
                val modelsBlock = modelRegex.find(block)?.value.orEmpty()
                val models = spanRegex.findAll(modelsBlock)
                    .map { cleanText(it.groupValues[1]) }
                    .filter { it.isNotBlank() }
                    .distinct()
                    .toList()

                results.add(
                    MMSBunnyVideoCard(
                        id = "mmsbunny:$url",
                        url = url,
                        title = title,
                        thumbnailUrl = thumbUrl,
                        previewVideoUrl = previewUrl,
                        duration = duration,
                        modelNames = models
                    )
                )
            }
            if (results.isNotEmpty()) return results
        }

        cardRegex.findAll(html).forEach { m ->
            val hrefRaw = m.groupValues[2].takeIf { it.isNotBlank() }
                ?: linkRegex.find(m.value)?.groupValues?.getOrNull(1)
                ?: return@forEach
            val url = absoluteUrl(hrefRaw, origin)
            if (url.isBlank() || !seen.add(url)) return@forEach
            val imgTag = imgTagRegex.find(m.value)?.value.orEmpty()
            val rawThumb = dataSrcRegex.find(imgTag)?.groupValues?.getOrNull(1)
                ?: dataWebpRegex.find(imgTag)?.groupValues?.getOrNull(1)
                ?: dataOrigRegex.find(imgTag)?.groupValues?.getOrNull(1)
            val thumbUrl = rawThumb?.let { absoluteUrl(it, origin) }?.takeIf { it.isNotBlank() }
            val rawPreview = dataPreviewRegex.find(imgTag)?.groupValues?.getOrNull(1)
                ?.takeIf { it.isNotBlank() && !it.contains("\${") }
            val previewUrl = rawPreview?.let { absoluteUrl(it, origin) }?.takeIf { it.isNotBlank() }
            val title = cleanText(
                titleDivRegex.find(m.value)?.groupValues?.getOrNull(1)
                    ?: altRegex.find(imgTag)?.groupValues?.getOrNull(1)
                    ?: ""
            )
            if (title.isBlank()) return@forEach
            val duration = durationRegex.find(m.value)?.groupValues?.getOrNull(1)?.let { cleanText(it) }?.takeIf { it.isNotBlank() }
            results.add(
                MMSBunnyVideoCard(
                    id = "mmsbunny:$url",
                    url = url,
                    title = title,
                    thumbnailUrl = thumbUrl,
                    previewVideoUrl = previewUrl,
                    duration = duration
                )
            )
        }
        return results
    }

    private fun parseModelCards(html: String, origin: String): List<MMSBunnyActor> {
        val blockStarts = Regex("class=\"[^\"]*ui-card-root[^\"]*ui-card-model[^\"]*\"", RegexOption.IGNORE_CASE)
            .findAll(html)
            .map { it.range.first }
            .toList()
        val linkRegex = Regex("href=\"([^\"]*/models/[^\"/]+/)\"", RegexOption.IGNORE_CASE)
        val imgTagRegex = Regex("<img[^>]+>", RegexOption.IGNORE_CASE)
        val dataSrcRegex = Regex("(?:data-src|data-original|data-webp)=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val srcRegex = Regex("\\ssrc=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val altRegex = Regex("alt=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val titleRegex = Regex("""ui-card-title[^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE)

        val seen = LinkedHashSet<String>()
        val results = mutableListOf<MMSBunnyActor>()

        for (i in blockStarts.indices) {
            val start = blockStarts[i]
            val end = if (i + 1 < blockStarts.size) {
                minOf(blockStarts[i + 1], start + 1800)
            } else {
                minOf(html.length, start + 1800)
            }
            val block = html.substring(start, end)
            val hrefRaw = linkRegex.find(block)?.groupValues?.getOrNull(1) ?: continue
            val url = absoluteUrl(hrefRaw, origin)
            if (!seen.add(url)) continue
            val imgTag = imgTagRegex.find(block)?.value.orEmpty()
            val rawImg = dataSrcRegex.find(imgTag)?.groupValues?.getOrNull(1)
                ?: srcRegex.find(imgTag)?.groupValues?.getOrNull(1)
                    ?.takeIf { !it.contains("lodingmodels") && !it.endsWith(".svg") }
            val avatar = rawImg?.let { absoluteUrl(it, origin) }?.takeIf { it.isNotBlank() }
            val name = cleanText(
                titleRegex.find(block)?.groupValues?.getOrNull(1)
                    ?: altRegex.find(imgTag)?.groupValues?.getOrNull(1)
                    ?: slugFromUrl(url).replace('-', ' ')
            )
            if (name.isBlank()) continue
            results.add(MMSBunnyActor(name = name, slug = slugFromUrl(url), url = url, avatarUrl = avatar))
        }
        return results
    }

    private fun hasNextPage(html: String, currentPage: Int): Boolean {
        val nextNum = currentPage + 1
        return html.contains("/$nextNum/\">") || html.contains("/$nextNum/?") || html.contains("data-page=\"$nextNum\"")
    }

    suspend fun fetchHomeFeed(): MMSBunnyHomeFeed = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext MMSBunnyHomeFeed(emptyList(), emptyList())
        val html = getHtml("$origin/", "$origin/") ?: return@withContext MMSBunnyHomeFeed(emptyList(), emptyList())
        val latest = parseVideoCards(html, origin)
        val models = parseModelCards(html, origin)
        MMSBunnyHomeFeed(latest = latest, popularModels = models)
    }

    suspend fun fetchVideos(
        sort: MMSBunnyVideoSort = MMSBunnyVideoSort.MOST_RECENT,
        scope: MMSBunnyActiveScope? = null,
        query: String = "",
        page: Int = 1
    ): MMSBunnyVideoPage = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext MMSBunnyVideoPage(emptyList(), false)

        val cleanQuery = query.trim()
        val url = when {
            cleanQuery.isNotBlank() -> {
                val enc = URLEncoder.encode(cleanQuery, "UTF-8").replace("+", "%20")
                val base = "$origin/search/$enc"
                buildPagedUrl(base, page, sort.sortParam)
            }
            scope != null -> {
                val base = absoluteUrl(scope.url, origin)
                if (scope.type == MMSBunnyScopeType.UPLOADER) {
                    buildPagedUrl(base, page, null)
                } else {
                    buildPagedUrl(base, page, sort.sortParam)
                }
            }
            sort == MMSBunnyVideoSort.EXCLUSIVE -> {
                buildPagedUrl("$origin/categories/exclusive", page, null)
            }
            else -> {
                buildPagedUrl("$origin/latest-updates", page, sort.sortParam)
            }
        }

        val html = getHtml(url, "$origin/") ?: return@withContext MMSBunnyVideoPage(emptyList(), false)
        val items = parseVideoCards(html, origin)
        MMSBunnyVideoPage(items = items, hasMore = items.isNotEmpty() && hasNextPage(html, page))
    }

    suspend fun fetchModels(
        filter: MMSBunnyModelFilter = MMSBunnyModelFilter.ALL,
        sort: MMSBunnyModelSort = MMSBunnyModelSort.DEFAULT,
        page: Int = 1
    ): MMSBunnyModelPage = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext MMSBunnyModelPage(emptyList(), false)
        val url = buildPagedUrl("$origin/${filter.path}", page, sort.sortParam)
        val html = getHtml(url, "$origin/") ?: return@withContext MMSBunnyModelPage(emptyList(), false)
        val items = parseModelCards(html, origin)
        MMSBunnyModelPage(items = items, hasMore = items.isNotEmpty() && hasNextPage(html, page))
    }

    suspend fun fetchCategories(): List<MMSBunnyTaxonomy> = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext emptyList()
        val html = getHtml("$origin/categories/", "$origin/") ?: return@withContext emptyList()

        val seen = LinkedHashSet<String>()
        val results = mutableListOf<MMSBunnyTaxonomy>()
        val anchorRegex = Regex("""<a[^>]+href="([^"]*/categories/([^"/]+)/)"[^>]*>([\s\S]{0,600}?)</a>""", RegexOption.IGNORE_CASE)
        val imgRegex = Regex("(?:data-src|data-original|data-webp|src)=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val titleAttrRegex = Regex("title=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val countRegex = Regex("""(\d+)\s*(?:videos?|vids?)?""", RegexOption.IGNORE_CASE)

        anchorRegex.findAll(html).forEach { m ->
            val rawUrl = m.groupValues[1]
            val slug = m.groupValues[2].trim().lowercase()
            val inner = m.groupValues[3]
            if (slug.isBlank() || !seen.add(slug)) return@forEach

            val url = absoluteUrl(rawUrl, origin)
            val rawText = cleanText(inner)
            val name = titleAttrRegex.find(inner)?.groupValues?.getOrNull(1)?.let { cleanText(it) }
                ?.takeIf { it.isNotBlank() }
                ?: rawText.replace(Regex("""\s*\d+\s*$"""), "").trim()
                    .takeIf { it.isNotBlank() }
                ?: slug.replace('-', ' ').replaceFirstChar { it.uppercase() }

            val rawImg = imgRegex.find(inner)?.groupValues?.getOrNull(1)
                ?.takeIf { !it.contains("placeholder") && !it.endsWith(".svg") }
            val imageUrl = rawImg?.let { absoluteUrl(it, origin) }?.takeIf { it.isNotBlank() }
            val count = countRegex.findAll(rawText).lastOrNull()?.groupValues?.getOrNull(1)

            results.add(
                MMSBunnyTaxonomy(
                    name = name,
                    slug = slug,
                    url = url,
                    imageUrl = imageUrl,
                    videoCount = count
                )
            )
        }
        results.sortedBy { it.name.lowercase() }
    }

    suspend fun fetchVideoDetails(videoIdOrUrl: String): MMSBunnyVideoDetails? = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext null
        val url = normalizeTargetUrl(videoIdOrUrl, origin)
        val html = getHtml(url, "$origin/") ?: return@withContext null

        val ldJson = Regex("""<script[^>]+type="application/ld\+json"[^>]*>([\s\S]*?)</script>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
            ?.let { runCatching { JSONObject(it) }.getOrNull() }

        val h1Title = Regex("""<h1[^>]*>([\s\S]*?)</h1>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let { cleanText(it) }
        val title = h1Title?.takeIf { it.isNotBlank() }
            ?: ldJson?.optString("name")?.takeIf { it.isNotBlank() }
            ?: slugFromUrl(url).replace('-', ' ')

        val previewJpg = Regex("""preview_url\s*[:=]\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
            ?: Regex("property=\"og:image\"\\s+content=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)
            ?: ldJson?.optString("thumbnailUrl")?.takeIf { it.isNotBlank() }
        val thumbnailUrl = previewJpg?.let { absoluteUrl(it, origin) }?.takeIf { it.isNotBlank() }

        val relatedIdxForPreview = html.indexOf("list_videos_related_videos")
        val playerScope = if (relatedIdxForPreview > 0) html.substring(0, relatedIdxForPreview) else html
        val previewMp4 = Regex("preview_video_url\\s*[:=]\\s*['\"](https?://[^'\"]+\\.mp4/?)['\"]", RegexOption.IGNORE_CASE)
            .find(playerScope)?.groupValues?.getOrNull(1)
            ?.takeIf { !it.contains("\${") }
            ?: Regex("data-video-preview=\"(https?://[^\"]+\\.mp4/?)\"", RegexOption.IGNORE_CASE)
                .find(playerScope)?.groupValues?.getOrNull(1)
                ?.takeIf { !it.contains("\${") }

        val descFromLd = ldJson?.optString("description")?.let { cleanText(it) }.orEmpty()
        val descFromOg = Regex("property=\"og:description\"\\s+content=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let { cleanText(it) }.orEmpty()
        val descFromBody = Regex("""pages-view-video-description[\s\S]{0,120}?>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let { cleanText(it) }.orEmpty()
        val description = listOf(descFromBody, descFromLd, descFromOg).firstOrNull { it.isNotBlank() }.orEmpty()

        val durationIso = ldJson?.optString("duration").orEmpty()
        val duration = formatIsoDuration(durationIso)

        val uploadDate = ldJson?.optString("uploadDate")?.take(10)?.takeIf { it.isNotBlank() }

        val views = Regex("""WatchAction[\s\S]{0,80}?userInteractionCount["']?\s*[:=]\s*["']?(\d+)""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let { formatCount(it.toLongOrNull()) }

        val rating = Regex("data-rating=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
            ?: Regex("""(\d{1,3}%)\s*</span>""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)

        val infoSectionStart = html.indexOf("pages-view-video-info")
        val infoScope = if (infoSectionStart >= 0) {
            html.substring(infoSectionStart, minOf(html.length, infoSectionStart + 18000))
        } else {
            html
        }

        val modelsBlock = Regex("""pages-view-video-models[\s\S]*?</ul>""", RegexOption.IGNORE_CASE)
            .find(infoScope)?.value.orEmpty()
        val actors = parseVideoActors(modelsBlock, origin)

        val relatedIdx = html.indexOf("list_videos_related_videos")
        val metaScope = if (infoSectionStart >= 0 && relatedIdx > infoSectionStart) {
            html.substring(infoSectionStart, relatedIdx)
        } else {
            infoScope
        }

        val catSeen = LinkedHashSet<String>()
        val categories = mutableListOf<MMSBunnyTaxonomy>()
        val catSection = Regex("""pages-view-video-categories[\s\S]*?</div>""", RegexOption.IGNORE_CASE)
            .find(metaScope)?.value
            ?: Regex("""Categories[\s\S]{0,2500}?</div>""", RegexOption.IGNORE_CASE)
                .find(metaScope)?.value
            ?: ""
        val catSource = if (catSection.contains("/categories/")) catSection else metaScope
        Regex("""<a[^>]+href="([^"]*/categories/([^"/]+)/)"[^>]*>([\s\S]{0,160}?)</a>""", RegexOption.IGNORE_CASE)
            .findAll(catSource).forEach { m ->
                val slug = m.groupValues[2].trim().lowercase()
                val name = cleanText(m.groupValues[3])
                if (slug.isNotBlank() && name.isNotBlank() && catSeen.add(slug)) {
                    categories.add(MMSBunnyTaxonomy(name = name, slug = slug, url = absoluteUrl(m.groupValues[1], origin)))
                }
            }

        val tagSeen = LinkedHashSet<String>()
        val tags = mutableListOf<MMSBunnyTaxonomy>()
        Regex("""<a[^>]+href="([^"]*/tags/([^"/]+)/)"[^>]*>([\s\S]{0,160}?)</a>""", RegexOption.IGNORE_CASE)
            .findAll(metaScope).forEach { m ->
                val slug = m.groupValues[2].trim().lowercase()
                val name = cleanText(m.groupValues[3])
                if (slug.isNotBlank() && name.isNotBlank() && tagSeen.add(slug)) {
                    tags.add(MMSBunnyTaxonomy(name = name, slug = slug, url = absoluteUrl(m.groupValues[1], origin)))
                }
            }

        val uploaderMatch = Regex("""<a[^>]+href="([^"]*/members/(\d+)/)"[^>]*>([\s\S]{0,160}?)</a>""", RegexOption.IGNORE_CASE)
            .find(metaScope)
        val uploader = uploaderMatch?.let { m ->
            val name = cleanText(m.groupValues[3])
            if (name.isNotBlank()) {
                MMSBunnyTaxonomy(
                    name = name,
                    slug = m.groupValues[2],
                    url = absoluteUrl(m.groupValues[1], origin)
                )
            } else null
        }

        val relatedHtml = if (relatedIdx >= 0) html.substring(relatedIdx) else ""
        val relatedVideos = if (relatedHtml.isNotBlank()) {
            parseVideoCards(relatedHtml, origin).filterNot { it.url == url }.take(16)
        } else {
            emptyList()
        }

        MMSBunnyVideoDetails(
            id = "mmsbunny:$url",
            url = url,
            title = title,
            thumbnailUrl = thumbnailUrl,
            previewVideoUrl = previewMp4,
            description = description,
            duration = duration,
            uploadDate = uploadDate,
            views = views,
            rating = rating,
            actors = actors,
            categories = categories,
            tags = tags,
            uploader = uploader,
            relatedVideos = relatedVideos
        )
    }

    private fun parseVideoActors(modelsHtml: String, origin: String): List<MMSBunnyActor> {
        if (modelsHtml.isBlank()) return emptyList()
        val seen = LinkedHashSet<String>()
        val actors = mutableListOf<MMSBunnyActor>()
        val liRegex = Regex("""<li\b[^>]*>([\s\S]*?)</li>""", RegexOption.IGNORE_CASE)
        val linkRegex = Regex("href=\"([^\"]*/models/([^\"/]+)/)\"", RegexOption.IGNORE_CASE)
        val imgRegex = Regex("<img[^>]+(?:data-src|src)=\"([^\"]+)\"[^>]*>", RegexOption.IGNORE_CASE)
        val altRegex = Regex("alt=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
        val titleLinkRegex = Regex("""pages-view-video-model-title[\s\S]*?<a[^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)

        liRegex.findAll(modelsHtml).forEach { m ->
            val block = m.groupValues[1]
            val linkMatch = linkRegex.find(block) ?: return@forEach
            val url = absoluteUrl(linkMatch.groupValues[1], origin)
            val slug = linkMatch.groupValues[2].trim()
            if (!seen.add(url)) return@forEach
            val avatar = imgRegex.find(block)?.groupValues?.getOrNull(1)
                ?.takeIf { !it.contains("lodingmodels") && !it.endsWith(".svg") }
                ?.let { absoluteUrl(it, origin) }
            val name = cleanText(
                titleLinkRegex.find(block)?.groupValues?.getOrNull(1)
                    ?: altRegex.find(block)?.groupValues?.getOrNull(1)
                    ?: slug.replace('-', ' ')
            )
            if (name.isBlank()) return@forEach
            actors.add(MMSBunnyActor(name = name, slug = slug, url = url, avatarUrl = avatar))
        }
        return actors
    }

    suspend fun getStreams(
        idOrUrl: String,
        probeTracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext emptyList()
        val pageUrl = normalizeTargetUrl(idOrUrl, origin)
        if (!pageUrl.startsWith("http")) return@withContext emptyList()

        val html = getHtml(pageUrl, "$origin/")
        if (html.isNullOrBlank()) {
            probeTracker?.recordStreamResponse(
                code = 0,
                bodyPreview = "Empty HTML",
                host = pageUrl
            )
            return@withContext emptyList()
        }

        val urlMap = LinkedHashMap<String, String>()
        Regex("""(video_(?:alt_)?url\d*)\s*[:=]\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .forEach { m ->
                val key = m.groupValues[1].lowercase()
                val value = m.groupValues[2].trim().replace("\\/", "/")
                if (value.startsWith("http") || value.startsWith("/") || value.startsWith("function/")) {
                    if (!value.startsWith("function/")) {
                        urlMap[key] = absoluteUrl(value, origin)
                    }
                }
            }

        val labelMap = LinkedHashMap<String, String>()
        Regex("""(video_(?:alt_)?url\d*_text)\s*[:=]\s*['"]([^'"]+)['"]""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .forEach { m ->
                val key = m.groupValues[1].lowercase().removeSuffix("_text")
                labelMap[key] = cleanText(m.groupValues[2])
            }

        val seenUrls = LinkedHashSet<String>()
        val streams = mutableListOf<StreamSource>()

        urlMap.forEach { (key, rawStreamUrl) ->
            val resolvedUrl = resolveRedirectUrl(rawStreamUrl, pageUrl)
            if (!seenUrls.add(resolvedUrl)) return@forEach
            val label = labelMap[key]?.takeIf { it.isNotBlank() } ?: inferQualityFromUrl(resolvedUrl)
            streams.add(
                StreamSource(
                    url = resolvedUrl,
                    quality = label,
                    format = "MP4",
                    directFile = true,
                    provider = "mmsbunny",
                    headers = mapOf(
                        "User-Agent" to userAgent,
                        "Referer" to pageUrl
                    ),
                    mirrorName = "MMSBunny CDN"
                )
            )
        }

        val sorted = streams.sortedByDescending { qualityRank(it.quality) }
        probeTracker?.recordStreamResponse(
            code = if (sorted.isNotEmpty()) 200 else 0,
            bodyPreview = if (sorted.isEmpty()) "No MP4 sources found" else null,
            host = pageUrl
        )
        sorted
    }

    private fun inferQualityFromUrl(url: String): String {
        val lower = url.lowercase()
        return when {
            lower.contains("2160") || lower.contains("_4k") -> "4K"
            lower.contains("1080") -> "1080p"
            lower.contains("720") -> "720p"
            lower.contains("480") -> "480p"
            lower.contains("360") -> "360p"
            else -> "HD"
        }
    }

    private fun qualityRank(quality: String): Int {
        val q = quality.lowercase()
        return when {
            q.contains("4k") || q.contains("2160") -> 2160
            q.contains("1080") -> 1080
            q.contains("720") -> 720
            q.contains("480") -> 480
            q.contains("360") -> 360
            else -> 500
        }
    }

    private fun formatIsoDuration(iso: String): String? {
        if (iso.isBlank()) return null
        val h = Regex("""(\d+)H""").find(iso)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val m = Regex("""(\d+)M""").find(iso)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        val s = Regex("""(\d+)S""").find(iso)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        if (h == 0 && m == 0 && s == 0) return null
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%d:%02d", m, s)
    }

    private fun formatCount(count: Long?): String? {
        if (count == null || count <= 0L) return null
        return when {
            count >= 1_000_000L -> String.format("%.1fM", count / 1_000_000.0)
            count >= 1_000L -> String.format("%.1fK", count / 1_000.0)
            else -> count.toString()
        }
    }
}
