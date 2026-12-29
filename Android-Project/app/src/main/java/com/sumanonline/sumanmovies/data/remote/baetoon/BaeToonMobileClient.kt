package com.sumanonline.sumanmovies.data.remote.baetoon

import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class BaeToonGenre(
    val name: String,
    val slug: String
)

data class BaeToonCard(
    val id: String,
    val slugPath: String,
    val title: String,
    val coverUrl: String?,
    val latestChapter: String? = null,
    val latestChapterUrl: String? = null,
    val genreHint: String? = null
)

data class BaeToonChapter(
    val id: String,
    val url: String,
    val number: Double,
    val label: String,
    val source: String = "",
    val date: String = "",
    val thumbnail: String? = null
)

data class BaeToonSeriesDetails(
    val id: String,
    val slugPath: String,
    val title: String,
    val coverUrl: String?,
    val synopsis: String,
    val status: String?,
    val genres: List<BaeToonGenre>,
    val chapters: List<BaeToonChapter>
)

data class BaeToonChapterPages(
    val chapterId: String,
    val chapterTitle: String,
    val seriesSlugPath: String?,
    val pages: List<String>,
    val prevChapterUrl: String?,
    val nextChapterUrl: String?
)

data class BaeToonHomeFeed(
    val trending: List<BaeToonCard>,
    val latest: List<BaeToonCard>,
    val genres: List<BaeToonGenre>
)

data class BaeToonPage(
    val items: List<BaeToonCard>,
    val hasMore: Boolean
)

class BaeToonMobileClient(
    sharedClient: OkHttpClient? = null
) : MangaCatalogClient {
    private val client: OkHttpClient = (sharedClient?.newBuilder() ?: OkHttpClient.Builder())
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val userAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val configuredBaseUrl: String
        get() = ProviderDomainManager.getBaseUrl("BaeToon").trimEnd('/')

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
        val basic = raw
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&#x27;", "'", ignoreCase = true)
            .replace("&#039;", "'")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
        val hexDecoded = Regex("&#x([0-9a-fA-F]+);").replace(basic) { m ->
            val code = m.groupValues[1].toIntOrNull(16)
            if (code != null && code in 1..0x10FFFF) String(Character.toChars(code)) else m.value
        }
        val decDecoded = Regex("&#(\\d+);").replace(hexDecoded) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null && code in 1..0x10FFFF) String(Character.toChars(code)) else m.value
        }
        return decDecoded
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun titleFromSlug(slugPath: String): String {
        val slug = slugPath.trimEnd('/').substringAfterLast('/')
            .replace(Regex("-[a-f0-9]{16,32}$"), "")
        return slug.split("-")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part ->
                part.replaceFirstChar { it.uppercase() }
            }
            .ifBlank { slug }
    }

    private fun extractRscArray(html: String, key: String): JSONArray? {
        val marker = "\\\"$key\\\":["
        val markerIdx = html.indexOf(marker)
        val rawMarker = "\"$key\":["
        val startBracket = when {
            markerIdx >= 0 -> markerIdx + marker.length - 1
            else -> {
                val idx = html.indexOf(rawMarker)
                if (idx >= 0) idx + rawMarker.length - 1 else return null
            }
        }
        val escaped = markerIdx >= 0
        var depth = 0
        var inString = false
        var i = startBracket
        while (i < html.length) {
            val ch = html[i]
            if (escaped) {
                if (ch == '\\' && i + 1 < html.length && html[i + 1] == '"') {
                    inString = !inString
                    i += 2
                    continue
                }
                if (inString && ch == '\\' && i + 1 < html.length) {
                    i += 2
                    continue
                }
            } else {
                if (ch == '\\' && inString && i + 1 < html.length) {
                    i += 2
                    continue
                }
                if (ch == '"') {
                    inString = !inString
                    i++
                    continue
                }
            }
            if (!inString) {
                if (ch == '[') depth++
                else if (ch == ']') {
                    depth--
                    if (depth == 0) {
                        val raw = html.substring(startBracket, i + 1)
                        val normalized = if (escaped) {
                            raw.replace("\\\"", "\"").replace("\\\\", "\\")
                        } else raw
                        return runCatching { JSONArray(normalized) }.getOrNull()
                    }
                }
            }
            i++
        }
        return null
    }

    private fun parseChaptersFromRsc(html: String, origin: String): List<BaeToonChapter> {
        val arr = extractRscArray(html, "chapters") ?: return emptyList()
        val seenNumbers = LinkedHashSet<String>()
        val chapters = mutableListOf<BaeToonChapter>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id").trim()
            if (id.isBlank()) continue
            val numStr = obj.optString("number").trim()
            val num = numStr.toDoubleOrNull() ?: continue
            val numKey = if (num % 1.0 == 0.0) num.toInt().toString() else num.toString()
            if (!seenNumbers.add(numKey)) continue
            val href = obj.optString("href").ifBlank { "/chapter-detail/$id" }
            val title = obj.optString("title").trim().ifBlank { "Chapter $numKey" }
            val timeText = obj.optString("timeText").trim()
            val sourceName = obj.optString("sourceName").trim()
                .replaceFirstChar { it.uppercase() }
            chapters.add(
                BaeToonChapter(
                    id = id,
                    url = absoluteUrl(href, origin),
                    number = num,
                    label = title,
                    source = sourceName,
                    date = timeText,
                    thumbnail = sequenceOf("thumbnail", "thumbnailUrl", "imageUrl")
                        .map { obj.optString(it).trim() }
                        .firstOrNull { it.startsWith("/") || it.startsWith("https://") || it.startsWith("http://") }
                        ?.let { absoluteUrl(it, origin) }
                )
            )
        }
        return chapters
    }

    private fun parsePagesFromRsc(html: String): List<String> {
        val arr = extractRscArray(html, "pages") ?: return emptyList()
        val list = LinkedHashSet<String>()
        for (i in 0 until arr.length()) {
            val url = arr.optString(i).trim()
            if (url.startsWith("http://") || url.startsWith("https://")) {
                list.add(url)
            }
        }
        return list.toList()
    }

    private fun parseChaptersFromHtml(html: String, origin: String): List<BaeToonChapter> {
        val chSeen = LinkedHashSet<String>()
        val seenNumbers = LinkedHashSet<String>()
        val chapters = mutableListOf<BaeToonChapter>()
        val chRegex = Regex("href=\"(/chapter-detail/([a-f0-9]+))\"[^>]*>([\\s\\S]{0,600}?)</a>", RegexOption.IGNORE_CASE)
        val chNumRegex = Regex("(?:Chapter|Ch\\.?|C\\.)\\s*(\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)
        val dateRegex = Regex("(Today|Yesterday|\\d{1,2}\\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\\s+\\d{4}|\\d+\\s*(?:min|h|hr|d|w|mo|y|hour|day|week|month|year)s?\\s+ago)", RegexOption.IGNORE_CASE)
        val knownSources = listOf("mangahub", "mangakatana", "comix", "atsu", "comick")

        chRegex.findAll(html).forEach { m ->
            val path = m.groupValues[1]
            val id = m.groupValues[2]
            if (!chSeen.add(id)) return@forEach
            val inner = cleanText(m.groupValues[3])
            val num = chNumRegex.find(inner)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: return@forEach
            val numLabel = if (num % 1.0 == 0.0) num.toInt().toString() else num.toString()
            if (!seenNumbers.add(numLabel)) return@forEach
            val label = "Chapter $numLabel"
            val date = dateRegex.find(inner)?.groupValues?.getOrNull(1).orEmpty()
            val src = knownSources.firstOrNull { inner.contains(it, ignoreCase = true) }
                ?.replaceFirstChar { it.uppercase() }
                .orEmpty()
            chapters.add(
                BaeToonChapter(
                    id = id,
                    url = absoluteUrl(path, origin),
                    number = num,
                    label = label,
                    source = src,
                    date = date,
                    thumbnail = Regex("""<img[^>]*?\s(?:data-src|src)=["']([^"']+)""", RegexOption.IGNORE_CASE)
                        .find(m.groupValues[3])?.groupValues?.get(1)
                        ?.takeUnless { it.startsWith("data:") }?.let { absoluteUrl(it, origin) }
                )
            )
        }
        return chapters
    }

    private fun extractSeriesId(slugPath: String): String {
        val tail = slugPath.trimEnd('/').substringAfterLast('/')
        return Regex("([a-f0-9]{16,32})$").find(tail)?.groupValues?.getOrNull(1) ?: tail
    }

    private fun parseGenres(html: String): List<BaeToonGenre> {
        val seen = LinkedHashSet<String>()
        val list = mutableListOf<BaeToonGenre>()
        Regex("href=\"/genre/([a-z0-9-]+)\"", RegexOption.IGNORE_CASE).findAll(html).forEach { m ->
            val slug = m.groupValues[1].lowercase().trim()
            if (slug.isBlank() || !seen.add(slug)) return@forEach
            val name = slug.split("-")
                .filter { it.isNotBlank() }
                .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
            list.add(BaeToonGenre(name = name, slug = slug))
        }
        return list.sortedBy { it.name }
    }

    private fun parseCards(html: String, origin: String): List<BaeToonCard> {
        val cardMap = LinkedHashMap<String, BaeToonCard>()
        val titleLinkRegex = Regex("href=\"(/title-detail/([a-z0-9-]+))\"", RegexOption.IGNORE_CASE)
        val coverRegex = Regex("(https?://[^\"'\\s<>\\\\]+/covers/[^\"'\\s<>\\\\]+\\.(?:webp|jpg|jpeg|png))", RegexOption.IGNORE_CASE)
        val imgTagSrcRegex = Regex("<img[^>]+src=\"([^\"]+\\.(?:webp|jpg|jpeg|png)(?:\\?[^\"]*)?)\"", RegexOption.IGNORE_CASE)
        val altRegex = Regex("alt=\"([^\"]{2,140})\"", RegexOption.IGNORE_CASE)
        val chapterRegex = Regex("href=\"(/chapter-detail/[a-f0-9]+)\"[^>]*>([\\s\\S]{0,200}?)</a>", RegexOption.IGNORE_CASE)
        val chapterNumRegex = Regex("(?:Chapter|Ch\\.?|C\\.)\\s*(\\d+(?:\\.\\d+)?)", RegexOption.IGNORE_CASE)

        val matches = titleLinkRegex.findAll(html).toList()
        for (i in matches.indices) {
            val m = matches[i]
            val slugPath = m.groupValues[1]
            val existing = cardMap[slugPath]

            val start = maxOf(0, m.range.first - 60)
            val end = if (i + 1 < matches.size) {
                minOf(matches[i + 1].range.first, m.range.last + 1100)
            } else {
                minOf(html.length, m.range.last + 1100)
            }
            val block = html.substring(start, end)

            val rawCover = coverRegex.find(block)?.groupValues?.getOrNull(1)
                ?: imgTagSrcRegex.find(block)?.groupValues?.getOrNull(1)
                    ?.takeIf { !it.contains("favicon") && !it.contains("logo") }
            val coverUrl = rawCover?.let { absoluteUrl(it, origin) }?.takeIf { it.isNotBlank() }

            val altTitle = altRegex.find(block)?.groupValues?.getOrNull(1)
                ?.let { cleanText(it) }
                ?.replace(Regex("\\s+(?:cover|poster|thumbnail)$", RegexOption.IGNORE_CASE), "")
                ?.trim()
                ?.takeIf { it.length in 2..120 && !it.equals("cover", true) }
            val title = altTitle ?: titleFromSlug(slugPath)

            val chMatch = chapterRegex.find(block)
            val chUrl = chMatch?.groupValues?.getOrNull(1)?.let { absoluteUrl(it, origin) }
            val chText = chMatch?.groupValues?.getOrNull(2)?.let { cleanText(it) }.orEmpty()
            val chLabel = chapterNumRegex.find(chText)?.groupValues?.getOrNull(1)?.let { "Ch. $it" }
                ?: chText.takeIf { it.length in 2..20 && it.contains("ch", true) }

            if (existing == null) {
                cardMap[slugPath] = BaeToonCard(
                    id = extractSeriesId(slugPath),
                    slugPath = slugPath,
                    title = title,
                    coverUrl = coverUrl,
                    latestChapter = chLabel,
                    latestChapterUrl = chUrl
                )
            } else {
                cardMap[slugPath] = existing.copy(
                    title = if (existing.coverUrl == null && altTitle != null) altTitle else existing.title,
                    coverUrl = existing.coverUrl ?: coverUrl,
                    latestChapter = existing.latestChapter ?: chLabel,
                    latestChapterUrl = existing.latestChapterUrl ?: chUrl
                )
            }
        }
        return cardMap.values.toList()
    }

    override suspend fun fetchHomeFeed(): BaeToonHomeFeed = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext BaeToonHomeFeed(emptyList(), emptyList(), emptyList())
        val html = getHtml("$origin/", "$origin/")
            ?: return@withContext BaeToonHomeFeed(emptyList(), emptyList(), emptyList())
        val allCards = parseCards(html, origin)
        val genres = parseGenres(html)
        val trending = allCards.take(10)
        val latest = if (allCards.size > 10) allCards.drop(10) else allCards
        BaeToonHomeFeed(
            trending = trending,
            latest = latest,
            genres = genres
        )
    }

    override suspend fun fetchLatest(page: Int): BaeToonPage = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext BaeToonPage(emptyList(), false)
        val url = if (page <= 1) "$origin/latest-updates" else "$origin/latest-updates?page=$page"
        val html = getHtml(url, "$origin/") ?: return@withContext BaeToonPage(emptyList(), false)
        val items = parseCards(html, origin)
        val hasMore = items.size >= 16 && (html.contains("page=${page + 1}") || html.contains("Next"))
        BaeToonPage(items = items, hasMore = hasMore)
    }

    override suspend fun fetchByGenre(genreSlug: String, page: Int): BaeToonPage = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext BaeToonPage(emptyList(), false)
        val cleanSlug = genreSlug.trim().lowercase()
        val url = if (page <= 1) "$origin/genre/$cleanSlug" else "$origin/genre/$cleanSlug?page=$page"
        val html = getHtml(url, "$origin/") ?: return@withContext BaeToonPage(emptyList(), false)
        val items = parseCards(html, origin)
        val hasMore = items.size >= 16 && (html.contains("page=${page + 1}") || html.contains("Next"))
        BaeToonPage(items = items, hasMore = hasMore)
    }

    override suspend fun search(query: String, page: Int): BaeToonPage = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        val cleanQuery = query.trim()
        if (origin.isBlank() || cleanQuery.isBlank()) return@withContext BaeToonPage(emptyList(), false)
        val enc = URLEncoder.encode(cleanQuery, "UTF-8")
        val url = if (page <= 1) "$origin/search?q=$enc" else "$origin/search?q=$enc&page=$page"
        val html = getHtml(url, "$origin/") ?: return@withContext BaeToonPage(emptyList(), false)
        val items = parseCards(html, origin)
        val hasMore = items.size >= 16 && html.contains("page=${page + 1}")
        BaeToonPage(items = items, hasMore = hasMore)
    }

    override suspend fun fetchSeriesDetails(slugPathOrUrl: String): BaeToonSeriesDetails? = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext null
        val url = absoluteUrl(slugPathOrUrl, origin)
        val slugPath = if (slugPathOrUrl.startsWith("http")) {
            "/" + slugPathOrUrl.substringAfter("://").substringAfter("/")
        } else {
            if (slugPathOrUrl.startsWith("/")) slugPathOrUrl else "/$slugPathOrUrl"
        }
        val html = getHtml(url, "$origin/") ?: return@withContext null

        val h1 = Regex("<h1[^>]*>([\\s\\S]*?)</h1>", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let { cleanText(it) }
        val title = h1?.takeIf { it.isNotBlank() } ?: titleFromSlug(slugPath)

        val ogImg = Regex("property=\"og:image\"\\s+content=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)
            ?: Regex("(https?://[^\"'\\s<>\\\\]+/covers/[^\"'\\s<>\\\\]+\\.(?:webp|jpg|jpeg|png))", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)
        val coverUrl = ogImg?.let { absoluteUrl(it, origin) }?.takeIf { it.isNotBlank() }

        val ogDesc = Regex("property=\"og:description\"\\s+content=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let { cleanText(it) }.orEmpty()
        val synopsis = ogDesc
            .replace(Regex("^Read\\s+.+?\\s+online\\s+free\\s+on\\s+BaeToon\\.?\\s*", RegexOption.IGNORE_CASE), "")
            .trim()
            .ifBlank { ogDesc }

        val status = Regex("\\b(Ongoing|Completed|Hiatus|Cancelled)\\b", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.replaceFirstChar { it.uppercase() }

        val genres = parseGenres(html)

        val parsedChapters = parseChaptersFromRsc(html, origin)
            .ifEmpty { parseChaptersFromHtml(html, origin) }
        val sortedChapters = parsedChapters.sortedByDescending { it.number }

        BaeToonSeriesDetails(
            id = extractSeriesId(slugPath),
            slugPath = slugPath,
            title = title,
            coverUrl = coverUrl,
            synopsis = synopsis,
            status = status,
            genres = genres,
            chapters = sortedChapters
        )
    }

    override suspend fun fetchChapterPages(chapterIdOrUrl: String): BaeToonChapterPages? = withContext(Dispatchers.IO) {
        val origin = ensureBaseUrl()
        if (origin.isBlank()) return@withContext null
        val url = if (chapterIdOrUrl.startsWith("http")) {
            chapterIdOrUrl
        } else if (chapterIdOrUrl.startsWith("/")) {
            "$origin$chapterIdOrUrl"
        } else {
            "$origin/chapter-detail/$chapterIdOrUrl"
        }
        val chapterId = url.trimEnd('/').substringAfterLast('/')
        val html = getHtml(url, "$origin/") ?: return@withContext null

        val pages = parsePagesFromRsc(html).ifEmpty {
            val pageSeen = LinkedHashSet<String>()
            val storageRegex = Regex("https?://[^\"'\\s<>\\\\]+/storage/[^\"'\\s<>\\\\]+\\.(?:webp|jpg|jpeg|png)", RegexOption.IGNORE_CASE)
            storageRegex.findAll(html).forEach { m ->
                val img = m.value.trim()
                if (img.contains(chapterId, ignoreCase = true)) {
                    pageSeen.add(img)
                }
            }
            if (pageSeen.isEmpty()) {
                storageRegex.findAll(html).forEach { m ->
                    pageSeen.add(m.value.trim())
                }
            }
            pageSeen.toList()
        }

        val h1 = Regex("<h1[^>]*>([\\s\\S]*?)</h1>", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let { cleanText(it) }
        val chTitle = h1?.takeIf { it.isNotBlank() }
            ?: Regex("<title[^>]*>([\\s\\S]*?)</title>", RegexOption.IGNORE_CASE)
                .find(html)?.groupValues?.getOrNull(1)?.let { cleanText(it).substringBefore(" - BaeToon") }
            ?: "Chapter"

        val seriesSlug = Regex("href=\"(/title-detail/[a-z0-9-]+)\"", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)

        val navLinks = Regex("href=\"(/chapter-detail/([a-f0-9]+))\"[^>]*>([\\s\\S]{0,160}?)</a>", RegexOption.IGNORE_CASE)
            .findAll(html)
            .map { Triple(it.groupValues[1], it.groupValues[2], cleanText(it.groupValues[3]).lowercase()) }
            .filter { it.second != chapterId }
            .toList()

        val prev = navLinks.firstOrNull { it.third.contains("prev") }?.first?.let { absoluteUrl(it, origin) }
        val next = navLinks.firstOrNull { it.third.contains("next") }?.first?.let { absoluteUrl(it, origin) }

        BaeToonChapterPages(
            chapterId = chapterId,
            chapterTitle = chTitle,
            seriesSlugPath = seriesSlug,
            pages = pages,
            prevChapterUrl = prev,
            nextChapterUrl = next
        )
    }
}
