package com.sumanonline.sumanmovies.data.remote.xprimehub

import android.util.Base64
import androidx.core.text.HtmlCompat
import com.google.gson.JsonParser
import com.sumanonline.sumanmovies.data.models.MediaDetails
import com.sumanonline.sumanmovies.data.models.MediaItem
import com.sumanonline.sumanmovies.data.models.MediaType
import com.sumanonline.sumanmovies.data.models.ProviderCatalogGenre
import com.sumanonline.sumanmovies.data.models.ProviderProbeTracker
import com.sumanonline.sumanmovies.data.models.StreamSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class XPrimeHubFilterCatalog(
    val categories: List<ProviderCatalogGenre> = emptyList(),
    val genres: List<ProviderCatalogGenre> = emptyList(),
    val qualities: List<ProviderCatalogGenre> = emptyList(),
    val years: List<ProviderCatalogGenre> = emptyList()
)

class XPrimeHubMobileClient {

    private val baseUrl: String
        get() = com.sumanonline.sumanmovies.data.remote.ProviderDomainManager.getBaseUrl("XPrimeHub", "https://xprimehub.rest")
    private val userAgent =
        "Mozilla/5.0 (Linux; Android 13; SM-S908B) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var cachedFilters: XPrimeHubFilterCatalog? = null
    private val nexdriveUrlCache = ConcurrentHashMap<String, List<String>>()

    suspend fun getFilterCatalog(): XPrimeHubFilterCatalog = withContext(Dispatchers.IO) {
        cachedFilters?.let { return@withContext it }

        val categoriesList = mutableListOf<ProviderCatalogGenre>()
        val genresList = mutableListOf<ProviderCatalogGenre>()
        val qualitiesList = mutableListOf<ProviderCatalogGenre>()
        val yearsList = mutableListOf<ProviderCatalogGenre>()

        try {
            val req = Request.Builder()
                .url("$baseUrl/wp-json/wp/v2/categories?per_page=100&orderby=count&order=desc")
                .header("User-Agent", userAgent)
                .header("Referer", "$baseUrl/")
                .build()

            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val arr = JsonParser.parseString(body).takeIf { it.isJsonArray }?.asJsonArray
                    if (arr != null) {
                        for (elem in arr) {
                            val obj = elem.takeIf { it.isJsonObject }?.asJsonObject ?: continue
                            val rawName = obj.get("name")?.takeIf { !it.isJsonNull }?.asString ?: continue
                            val name = decodeHtml(rawName).trim()
                            val link = obj.get("link")?.takeIf { !it.isJsonNull }?.asString?.trim() ?: continue
                            val count = obj.get("count")?.takeIf { !it.isJsonNull }?.asInt ?: 0
                            if (name.isBlank() || link.isBlank() || count <= 0) continue

                            val entry = ProviderCatalogGenre(name = name, filterValue = link, count = count)
                            when {
                                link.contains("/by-quality/", ignoreCase = true) -> qualitiesList.add(entry)
                                link.contains("/by-year/", ignoreCase = true) -> yearsList.add(entry)
                                link.contains("/by-genres/", ignoreCase = true) -> genresList.add(entry)
                                else -> categoriesList.add(entry)
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {}

        if (categoriesList.isEmpty()) {
            categoriesList.addAll(
                listOf(
                    ProviderCatalogGenre("English", "$baseUrl/english/"),
                    ProviderCatalogGenre("SexMex", "$baseUrl/sexmex/"),
                    ProviderCatalogGenre("Niksindian", "$baseUrl/niksindian/"),
                    ProviderCatalogGenre("Korean", "$baseUrl/korean/"),
                    ProviderCatalogGenre("Russian", "$baseUrl/russian/"),
                    ProviderCatalogGenre("Tagalog", "$baseUrl/tagalog/"),
                    ProviderCatalogGenre("OnlyFans", "$baseUrl/onlyfans/"),
                    ProviderCatalogGenre("ULLU Originals", "$baseUrl/ullu-originals/"),
                    ProviderCatalogGenre("NeonX Originals", "$baseUrl/neonx-originals/")
                )
            )
        }
        if (genresList.isEmpty()) {
            genresList.addAll(
                listOf(
                    ProviderCatalogGenre("Brazzers", "$baseUrl/by-genres/brazzers/"),
                    ProviderCatalogGenre("Erotic", "$baseUrl/by-genres/erotic/"),
                    ProviderCatalogGenre("Hot", "$baseUrl/by-genres/hot/"),
                    ProviderCatalogGenre("Romance", "$baseUrl/by-genres/romance/")
                )
            )
        }

        val sortedYears = yearsList.sortedByDescending { it.name.toIntOrNull() ?: 0 }
        val sortedQualities = qualitiesList.sortedByDescending {
            Regex("""(\d+)""").find(it.name)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
        }

        val catalog = XPrimeHubFilterCatalog(
            categories = categoriesList,
            genres = genresList,
            qualities = sortedQualities,
            years = sortedYears
        )
        cachedFilters = catalog
        catalog
    }

    suspend fun browsePaged(
        filterUrl: String? = null,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> = withContext(Dispatchers.IO) {
        val targetUrl = if (filterUrl.isNullOrBlank()) {
            if (page <= 1) "$baseUrl/" else "$baseUrl/page/$page/"
        } else {
            val clean = filterUrl.trimEnd('/')
            if (page <= 1) "$clean/" else "$clean/page/$page/"
        }

        val html = fetchHtml(targetUrl, "$baseUrl/") ?: return@withContext Pair(emptyList(), false)
        val items = parseArticlesFromHtml(html)
        val hasNext = hasNextPage(html, page)
        Pair(items, hasNext)
    }

    suspend fun searchPaged(
        query: String,
        page: Int = 1
    ): Pair<List<MediaItem>, Boolean> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext browsePaged(null, page)

        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val searchApiUrl = "$baseUrl/wp-json/wp/v2/posts?search=$encoded&per_page=15&page=$page"

        try {
            val req = Request.Builder()
                .url(searchApiUrl)
                .header("User-Agent", userAgent)
                .header("Referer", "$baseUrl/")
                .build()

            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext Pair(emptyList(), false)
                val totalPages = resp.header("X-WP-TotalPages")?.toIntOrNull() ?: 1
                val body = resp.body?.string().orEmpty()
                val arr = JsonParser.parseString(body).takeIf { it.isJsonArray }?.asJsonArray
                    ?: return@withContext Pair(emptyList(), false)

                val postLinks = mutableListOf<String>()
                for (elem in arr) {
                    val link = elem.takeIf { it.isJsonObject }?.asJsonObject
                        ?.get("link")?.takeIf { !it.isJsonNull }?.asString
                        ?.trim()
                    if (!link.isNullOrBlank()) {
                        postLinks.add(link)
                    }
                }

                val items = coroutineScope {
                    postLinks.map { link ->
                        async(Dispatchers.IO) {
                            fetchSearchCardFromPost(link)
                        }
                    }.awaitAll().filterNotNull()
                }
                Pair(items, page < totalPages)
            }
        } catch (_: Exception) {
            Pair(emptyList(), false)
        }
    }

    suspend fun getDetails(idOrSlug: String): MediaDetails? = withContext(Dispatchers.IO) {
        val slug = extractSlug(idOrSlug)
        if (slug.isBlank()) return@withContext null
        val postUrl = "$baseUrl/$slug/"
        val html = fetchHtml(postUrl, "$baseUrl/") ?: return@withContext null

        val rawTitle = Regex("""<h1[^>]*class="entry-title"[^>]*>([\s\S]*?)</h1>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
            ?.replace(Regex("<[^>]+>"), "")
            ?: Regex("""<meta\s+property="og:title"\s+content="([^"]+)"""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)
            ?: slug.replace("-", " ")

        val title = cleanTitle(rawTitle)
        val posterUrl = extractPostArtwork(html)
        val screenshots = extractScreenshots(html)
        val rawDesc = Regex("""<meta\s+property="og:description"\s+content="([^"]+)"""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
            ?.let { decodeHtml(it) }
            ?: "18+ stream available on XPrimeHub."

        val year = Regex("""\b(19\d{2}|20\d{2})\b""").find(title)?.groupValues?.getOrNull(1)
        val nexLinks = extractNexdriveLinks(html)
        if (nexLinks.isNotEmpty()) {
            nexdriveUrlCache[slug] = nexLinks
        }

        val genres = mutableListOf<String>()
        val genreRegex = Regex("""href="https?://[^"]*/by-genres/[^"]*"[^>]*>([^<]+)</a>""", RegexOption.IGNORE_CASE)
        for (m in genreRegex.findAll(html)) {
            val g = decodeHtml(m.groupValues[1]).trim()
            if (g.isNotBlank() && !genres.contains(g)) {
                genres.add(g)
            }
        }

        MediaDetails(
            id = "xprimehub:$slug",
            tmdbId = null,
            title = title,
            mediaType = MediaType.MOVIE,
            year = year,
            posterUrl = posterUrl,
            backdropUrl = posterUrl,
            overview = rawDesc,
            genres = genres.ifEmpty { listOf("18+") },
            screenshots = screenshots,
            provider = "xprimehub"
        )
    }

    suspend fun resolveStreams(
        idOrSlug: String,
        probeTracker: ProviderProbeTracker? = null
    ): List<StreamSource> = withContext(Dispatchers.IO) {
        val slug = extractSlug(idOrSlug)
        if (slug.isBlank()) return@withContext emptyList()

        val postUrl = "$baseUrl/$slug/"
        val nexLinks = nexdriveUrlCache[slug]?.takeIf { it.isNotEmpty() } ?: run {
            val html = fetchHtml(postUrl, "$baseUrl/") ?: return@withContext emptyList()
            val found = extractNexdriveLinks(html)
            if (found.isNotEmpty()) {
                nexdriveUrlCache[slug] = found
            }
            found
        }

        if (nexLinks.isEmpty()) return@withContext emptyList()

        val streams = mutableListOf<StreamSource>()
        for (nexUrl in nexLinks.take(3)) {
            val nexHtml = fetchHtml(nexUrl, postUrl) ?: continue
            val nexTitle = Regex("""<title>([\s\S]*?)</title>""", RegexOption.IGNORE_CASE)
                .find(nexHtml)?.groupValues?.getOrNull(1)
                ?.let { decodeHtml(it) }
                ?: slug
            val quality = extractQualityTag(nexTitle)
            val sizeTag = Regex("""\[(\d+(?:\.\d+)?\s*(?:MB|GB))\]""", RegexOption.IGNORE_CASE)
                .find(nexTitle)?.groupValues?.getOrNull(1)

            val fastDlLinks = Regex("""https?://fastdl\.[^"'\s<>]+embed\.php\?download=[A-Za-z0-9_-]+""", RegexOption.IGNORE_CASE)
                .findAll(nexHtml)
                .map { it.value }
                .distinct()
                .toList()

            val vcloudLinks = Regex("""https?://(?:vcloud\.|hubcloud\.)[^"'\s<>]+""", RegexOption.IGNORE_CASE)
                .findAll(nexHtml)
                .map { it.value.trimEnd('/') }
                .filter { !it.contains("signup.php", ignoreCase = true) }
                .distinct()
                .toList()

            val resolvedForNex = coroutineScope {
                val fastDeferreds = fastDlLinks.map { fastUrl ->
                    async(Dispatchers.IO) {
                        resolveFastDlUrl(fastUrl, nexUrl, quality, sizeTag, slug)
                    }
                }
                val vcloudDeferreds = vcloudLinks.map { vUrl ->
                    async(Dispatchers.IO) {
                        resolveVCloudUrls(vUrl, nexUrl, quality, sizeTag, slug)
                    }
                }
                val fastStreams = fastDeferreds.awaitAll().filterNotNull()
                val vcloudStreams = vcloudDeferreds.awaitAll().flatten()
                (vcloudStreams + fastStreams).sortedWith(
                    compareBy<StreamSource>({ serverPriority(it) }, { qualityRank(it.quality) })
                )
            }

            if (resolvedForNex.isNotEmpty()) {
                streams.addAll(resolvedForNex)
                probeTracker?.recordRawStreamsFound(streams.size)
            }
        }

        streams
            .distinctBy { it.url }
            .sortedWith(compareBy<StreamSource>({ serverPriority(it) }, { qualityRank(it.quality) }))
    }

    private fun resolveFastDlUrl(
        fastUrl: String,
        referer: String,
        quality: String,
        sizeTag: String?,
        slug: String
    ): StreamSource? {
        val fastHtml = fetchHtml(fastUrl, referer) ?: return null
        val reurl = Regex("""var\s+reurl\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
            .find(fastHtml)?.groupValues?.getOrNull(1)
            ?: return null
        val directUrl = if (reurl.contains("link=")) {
            reurl.substringAfter("link=")
        } else {
            reurl
        }.trim()
        if (!directUrl.startsWith("http")) return null

        val probed = probeDirectStream(directUrl) ?: return null
        val fileName = probed.first ?: "$slug.mkv"
        val isMp4 = fileName.endsWith(".mp4", ignoreCase = true)
        return StreamSource(
            quality = quality,
            format = if (isMp4) "MP4" else "MKV",
            url = directUrl,
            directFile = true,
            label = "$quality Direct (G-Direct)",
            provider = "xprimehub",
            sizeBytes = probed.second,
            sizeFormatted = sizeTag ?: probed.second?.let { formatBytes(it) },
            title = fileName,
            mirrorName = "G-Direct"
        )
    }

    private fun resolveVCloudUrls(
        vcloudUrl: String,
        referer: String,
        quality: String,
        sizeTag: String?,
        slug: String
    ): List<StreamSource> {
        val pageHtml = fetchHtml(vcloudUrl, referer) ?: return emptyList()
        val doubleB64 = Regex("""atob\(\s*atob\(\s*['"]([^'"]+)['"]\s*\)\s*\)""", RegexOption.IGNORE_CASE)
            .find(pageHtml)?.groupValues?.getOrNull(1)
        val singleB64 = if (doubleB64 == null) {
            Regex("""atob\(\s*['"]([^'"]+)['"]\s*\)""", RegexOption.IGNORE_CASE)
                .find(pageHtml)?.groupValues?.getOrNull(1)
        } else null
        val plainVarUrl = if (doubleB64 == null && singleB64 == null) {
            Regex("""var\s+url\s*=\s*['"](https?://[^'"]+)['"]""", RegexOption.IGNORE_CASE)
                .find(pageHtml)?.groupValues?.getOrNull(1)
        } else null

        val targetUrl = when {
            doubleB64 != null -> {
                runCatching {
                    val step1 = String(Base64.decode(doubleB64, Base64.DEFAULT), Charsets.UTF_8)
                    String(Base64.decode(step1, Base64.DEFAULT), Charsets.UTF_8).trim()
                }.getOrNull()
            }
            singleB64 != null -> {
                runCatching {
                    String(Base64.decode(singleB64, Base64.DEFAULT), Charsets.UTF_8).trim()
                }.getOrNull()
            }
            else -> plainVarUrl
        } ?: return emptyList()

        if (!targetUrl.startsWith("http")) return emptyList()
        val vcloudOrigin = Regex("""^(https?://[^/]+)""").find(vcloudUrl)?.groupValues?.getOrNull(1) ?: "https://vcloud.my"
        val mirrorsHtml = fetchHtml(targetUrl, "$vcloudOrigin/") ?: return emptyList()

        val anchorRegex = Regex("""<a[^>]*href="([^"]+)"[^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
        val candidates = mutableListOf<Pair<String, String>>()
        for (m in anchorRegex.findAll(mirrorsHtml)) {
            val href = m.groupValues[1].trim()
            val label = decodeHtml(m.groupValues[2].replace(Regex("<[^>]+>"), "")).trim()
            if (!href.startsWith("http")) continue
            val lowerLabel = label.lowercase()
            val lowerHref = href.lowercase()

            when {
                lowerHref.contains(".r2.dev") || lowerHref.contains(".r2.cloudflarestorage.com") -> {
                    val name = when {
                        lowerLabel.contains("fslv2") -> "FSLv2 (R2)"
                        lowerLabel.contains("fsl") -> "FSL Server (R2)"
                        else -> "R2 Server"
                    }
                    candidates.add(name to href)
                }
                lowerLabel.contains("r2") -> {
                    candidates.add("R2 Server" to href)
                }
                lowerLabel.contains("fslv2") || lowerHref.contains("fslv2") -> {
                    candidates.add("FSLv2" to href)
                }
                lowerLabel.contains("fsl") -> {
                    candidates.add("FSL Server" to href)
                }
                lowerLabel.contains("pixel") || lowerHref.contains("pixeldrain.") -> {
                    val apiUrl = normalizePixeldrainUrl(href)
                    if (apiUrl != null) {
                        candidates.add("PixelServer" to apiUrl)
                    }
                }
            }
        }

        val orderedCandidates = candidates
            .distinctBy { it.second }
            .sortedBy { candidatePriority(it.first, it.second) }

        val results = mutableListOf<StreamSource>()
        for ((mirrorName, directUrl) in orderedCandidates) {
            val probed = probeDirectStream(directUrl) ?: continue
            val fileName = probed.first ?: "$slug.mkv"
            val isMp4 = fileName.endsWith(".mp4", ignoreCase = true)
            results.add(
                StreamSource(
                    quality = quality,
                    format = if (isMp4) "MP4" else "MKV",
                    url = directUrl,
                    directFile = true,
                    label = "$quality Direct ($mirrorName)",
                    provider = "xprimehub",
                    sizeBytes = probed.second,
                    sizeFormatted = sizeTag ?: probed.second?.let { formatBytes(it) },
                    title = fileName,
                    mirrorName = mirrorName
                )
            )
        }
        return results
    }

    private fun candidatePriority(mirrorName: String, url: String): Int {
        val lowerUrl = url.lowercase()
        val lowerMirror = mirrorName.lowercase()
        return when {
            lowerUrl.contains(".r2.dev") ||
                lowerUrl.contains(".r2.cloudflarestorage.com") ||
                lowerMirror.contains("r2") -> 0
            lowerMirror.contains("fsl") -> 1
            lowerMirror.contains("g-direct") || lowerUrl.contains("fastdl") -> 2
            lowerMirror.contains("pixel") || lowerUrl.contains("pixeldrain") -> 3
            else -> 4
        }
    }

    private fun serverPriority(stream: StreamSource): Int {
        return candidatePriority(stream.mirrorName.orEmpty(), stream.url)
    }

    private fun qualityRank(quality: String): Int {
        val q = quality.lowercase()
        return when {
            q.contains("4k") || q.contains("2160") -> 0
            q.contains("1080") -> 1
            q.contains("720") -> 2
            q.contains("480") -> 3
            else -> 4
        }
    }

    private fun normalizePixeldrainUrl(url: String): String? {
        val m = Regex("""^(https?://pixeldrain\.[^/]+)/u/([A-Za-z0-9_-]+)""", RegexOption.IGNORE_CASE).find(url)
        if (m != null) {
            return "${m.groupValues[1]}/api/file/${m.groupValues[2]}?download"
        }
        if (url.contains("/api/file/", ignoreCase = true)) {
            return url
        }
        return null
    }

    private fun probeDirectStream(url: String): Pair<String?, Long?>? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Range", "bytes=0-1023")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful && resp.code != 206) return null
                val disp = resp.header("Content-Disposition")
                val filename = disp?.let {
                    Regex("""filename\*=(?:UTF-8'')?([^;\r\n]+)""", RegexOption.IGNORE_CASE).find(it)?.groupValues?.getOrNull(1)?.trim('"')
                        ?: Regex("""filename="?([^";]+)"?""", RegexOption.IGNORE_CASE).find(it)?.groupValues?.getOrNull(1)
                }?.let { encodedFilename ->
                    runCatching { java.net.URLDecoder.decode(encodedFilename, "UTF-8") }
                        .getOrElse { encodedFilename }
                }
                val contentRange = resp.header("Content-Range")
                val totalFromRange = contentRange?.substringAfterLast("/")?.toLongOrNull()
                val contentLength = resp.header("Content-Length")?.toLongOrNull()
                val size = totalFromRange ?: contentLength
                Pair(filename, size)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun fetchSearchCardFromPost(postUrl: String): MediaItem? {
        val html = fetchHtml(postUrl, "$baseUrl/") ?: return null
        val slug = extractSlug(postUrl)
        if (slug.isBlank()) return null

        val rawTitle = Regex("""<h1[^>]*class="entry-title"[^>]*>([\s\S]*?)</h1>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
            ?.replace(Regex("<[^>]+>"), "")
            ?: Regex("""<meta\s+property="og:title"\s+content="([^"]+)"""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)
            ?: slug.replace("-", " ")

        val title = cleanTitle(rawTitle)
        val artwork = extractPostArtwork(html)
        val year = Regex("""\b(19\d{2}|20\d{2})\b""").find(title)?.groupValues?.getOrNull(1)
        val nexLinks = extractNexdriveLinks(html)
        if (nexLinks.isNotEmpty()) {
            nexdriveUrlCache[slug] = nexLinks
        }

        return MediaItem(
            id = "xprimehub:$slug",
            title = title,
            mediaType = MediaType.MOVIE,
            year = year,
            posterUrl = artwork,
            backdropUrl = artwork,
            provider = "xprimehub"
        )
    }

    private fun parseArticlesFromHtml(html: String): List<MediaItem> {
        val items = mutableListOf<MediaItem>()
        val articleRegex = Regex("""<article\b[\s\S]*?</article>""", RegexOption.IGNORE_CASE)
        val seenSlugs = mutableSetOf<String>()

        for (match in articleRegex.findAll(html)) {
            val block = match.value
            val hrefMatch = Regex("""<h2[^>]*class="entry-title"[^>]*>[\s\S]*?<a[^>]*href="([^"]+)"""" , RegexOption.IGNORE_CASE).find(block)
                ?: Regex("""<div[^>]*class="post-image"[^>]*>[\s\S]*?<a[^>]*href="([^"]+)"""" , RegexOption.IGNORE_CASE).find(block)
                ?: continue
            val href = hrefMatch.groupValues[1].trim()
            val slug = extractSlug(href)
            if (slug.isBlank() || !seenSlugs.add(slug)) continue

            val rawTitle = Regex("""<h2[^>]*class="entry-title"[^>]*>[\s\S]*?<a[^>]*>([\s\S]*?)</a>""", RegexOption.IGNORE_CASE)
                .find(block)?.groupValues?.getOrNull(1)
                ?.replace(Regex("<[^>]+>"), "")
                ?: slug.replace("-", " ")
            val title = cleanTitle(rawTitle)
            if (title.isBlank()) continue

            val imgSrc = Regex("""<img[^>]*\ssrc="([^"]+)"""", RegexOption.IGNORE_CASE)
                .find(block)?.groupValues?.getOrNull(1)
                ?: Regex("""<img[^>]*\sdata-src="([^"]+)"""", RegexOption.IGNORE_CASE)
                    .find(block)?.groupValues?.getOrNull(1)
            val normalizedImg = imgSrc?.let {
                val clean = it.trim()
                if (clean.startsWith("http")) clean else "$baseUrl/${clean.trimStart('/')}"
            }

            val year = Regex("""\b(19\d{2}|20\d{2})\b""").find(title)?.groupValues?.getOrNull(1)
            val quality = Regex("""<span[^>]*class="poster-quality"[^>]*>([^<]+)</span>""", RegexOption.IGNORE_CASE)
                .find(block)?.groupValues?.getOrNull(1)?.trim()

            items.add(
                MediaItem(
                    id = "xprimehub:$slug",
                    title = title,
                    mediaType = MediaType.MOVIE,
                    year = year,
                    posterUrl = normalizedImg,
                    backdropUrl = normalizedImg,
                    genres = listOfNotNull(quality),
                    provider = "xprimehub"
                )
            )
        }
        return items
    }

    private fun hasNextPage(html: String, currentPage: Int): Boolean {
        if (html.contains("next page-numbers", ignoreCase = true)) return true
        val pageNums = Regex("""/page/(\d+)/""").findAll(html)
            .mapNotNull { it.groupValues[1].toIntOrNull() }
            .maxOrNull() ?: 1
        return currentPage < pageNums
    }

    private fun cleanTitle(raw: String): String {
        var t = decodeHtml(raw)
        t = t.replace(Regex("""\s*[-|–]\s*XprimeHub.*$""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\s*\|\s*Free\s+Download.*$""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\bFree\s+Download\b""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""^\s*Download\s+""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\[\s*\d+(?:\.\d+)?\s*(?:MB|GB|KB)\s*\]""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\b\d+(?:\.\d+)?\s*(?:MB|GB)\b""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\b(?:2160p|1080p|720p|480p|360p|4K|HDRip|HDR|WEB-DL|WEBRip|BluRay|DVDRip|HDTC|PreDVD|x264|x265|HEVC|10bit)\b""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\b(?:Uncut\s+)?Short\s+Film\b""", RegexOption.IGNORE_CASE), "")
        t = t.replace(Regex("""\s*\|\s*$"""), "")
        t = t.replace(Regex("""\s*[-–]\s*$"""), "")
        t = t.replace(Regex("""\s{2,}"""), " ")
        return t.trim()
    }

    private fun extractScreenshots(html: String): List<String> {
        val urls = mutableListOf<String>()
        val screenshotDivRegex = Regex("""<div[^>]*class="[^"]*xp-screenshot[^"]*"[^>]*>([\s\S]*?)</div>""", RegexOption.IGNORE_CASE)
        val scopedBlocks = screenshotDivRegex.findAll(html).map { it.groupValues[1] }.toList()
        val searchBlocks = if (scopedBlocks.isNotEmpty()) {
            scopedBlocks
        } else {
            val startIdx = html.indexOf("Screenshots", ignoreCase = true)
            if (startIdx != -1) {
                val endIdx = listOf(
                    html.indexOf("xp-download-wrap", startIdx, ignoreCase = true),
                    html.indexOf("nexdrive.", startIdx, ignoreCase = true),
                    html.indexOf("</article>", startIdx, ignoreCase = true)
                ).filter { it > startIdx }.minOrNull() ?: minOf(html.length, startIdx + 4000)
                listOf(html.substring(startIdx, endIdx))
            } else emptyList()
        }

        val imgRegex = Regex("""<img[^>]*\s(?:src|data-src)="([^"]+)"""", RegexOption.IGNORE_CASE)
        for (block in searchBlocks) {
            for (m in imgRegex.findAll(block)) {
                val rawUrl = m.groupValues[1].trim()
                if (rawUrl.isBlank() ||
                    rawUrl.startsWith("data:", ignoreCase = true) ||
                    rawUrl.contains("nlogo", ignoreCase = true) ||
                    rawUrl.contains("placeholder", ignoreCase = true)
                ) continue
                val normalized = if (rawUrl.startsWith("http")) rawUrl else "$baseUrl/${rawUrl.trimStart('/')}"
                if (!urls.contains(normalized)) {
                    urls.add(normalized)
                }
            }
        }
        return urls
    }

    private fun extractPostArtwork(html: String): String? {
        val candidate = Regex("""<meta\s+(?:property|name)="og:image"\s+content="([^"]+)"""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.trim()
            ?: Regex("""<meta\s+content="([^"]+)"\s+(?:property|name)="og:image"""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)?.trim()
            ?: Regex("""<div[^>]*class="[^"]*post-image[^"]*"[\s\S]*?<img[^>]*\s(?:src|data-src)="([^"]+)"""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)?.trim()
            ?: Regex("""<img[^>]*class="[^"]*wp-post-image[^"]*"[^>]*\s(?:src|data-src)="([^"]+)"""", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)?.trim()
        val clean = candidate?.takeIf {
            it.isNotBlank() &&
                !it.startsWith("data:", ignoreCase = true) &&
                !it.contains("placeholder", ignoreCase = true)
        } ?: return null
        return when {
            clean.startsWith("http://", ignoreCase = true) || clean.startsWith("https://", ignoreCase = true) -> clean
            clean.startsWith("//") -> "https:$clean"
            else -> "$baseUrl/${clean.trimStart('/')}"
        }
    }

    private fun extractNexdriveLinks(html: String): List<String> {
        return Regex("""https?://nexdrive\.[^"'\s<>]+""", RegexOption.IGNORE_CASE)
            .findAll(html)
            .map { it.value.trimEnd('/') + "/" }
            .distinct()
            .toList()
    }

    private fun extractQualityTag(text: String): String {
        return when {
            text.contains("2160p", ignoreCase = true) || text.contains("4k", ignoreCase = true) -> "2160p"
            text.contains("1080p", ignoreCase = true) -> "1080p"
            text.contains("720p", ignoreCase = true) -> "720p"
            text.contains("480p", ignoreCase = true) -> "480p"
            else -> "720p"
        }
    }

    private fun extractSlug(idOrUrl: String): String {
        val cleaned = idOrUrl.removePrefix("xprimehub:").trim()
        if (cleaned.startsWith("http", ignoreCase = true)) {
            return cleaned.substringAfter("://").substringAfter("/").trim('/').substringBefore("?")
        }
        return cleaned.trim('/')
    }

    private fun fetchHtml(url: String, referer: String): String? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Referer", referer)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                resp.body?.string()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeHtml(raw: String): String {
        return HtmlCompat.fromHtml(raw, HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return ""
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1024.0) {
            String.format(java.util.Locale.US, "%.2f GB", mb / 1024.0)
        } else {
            String.format(java.util.Locale.US, "%.0f MB", mb)
        }
    }
}
