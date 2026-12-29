package com.sumanonline.sumanmovies.data.remote.comicland

import com.sumanonline.sumanmovies.data.remote.ProviderDomainManager
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonCard
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonChapter
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonChapterPages
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonGenre
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonHomeFeed
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonPage
import com.sumanonline.sumanmovies.data.remote.baetoon.BaeToonSeriesDetails
import com.sumanonline.sumanmovies.data.remote.baetoon.MangaCatalogClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class ComicLandMobileClient(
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
    private val pageSize = 24

    private val defaultGenres = listOf(
        "Action", "Adult", "Adventure", "BL", "Comedy", "Drama", "Ecchi",
        "Fantasy", "GL", "Harem", "Historical", "Horror", "Isekai",
        "Josei", "Martial Arts", "Mature", "Mystery", "Psychological",
        "Romance", "School Life", "Sci-Fi", "Seinen", "Shoujo", "Shounen",
        "Slice of Life", "Smut", "Sports", "Supernatural", "Thriller",
        "Yaoi", "Yuri"
    ).map { BaeToonGenre(name = it, slug = it) }

    private val siteTabs = listOf(
        BaeToonGenre(name = "Ongoing", slug = "ongoing"),
        BaeToonGenre(name = "Popular", slug = "popular"),
        BaeToonGenre(name = "Official", slug = "official"),
        BaeToonGenre(name = "Recommend", slug = "recommend"),
        BaeToonGenre(name = "Uncensored", slug = "uncensored")
    )

    override fun customTabs(): List<BaeToonGenre> = siteTabs

    override suspend fun fetchByTab(tabKey: String, page: Int): BaeToonPage = withContext(Dispatchers.IO) {
        val origin = ensureOrigin()
        if (origin.isBlank()) return@withContext BaeToonPage(emptyList(), false)
        val api = apiBaseFrom(origin)
        val offset = ((page - 1).coerceAtLeast(0)) * pageSize
        when (tabKey.lowercase()) {
            "ongoing" -> {
                val json = getJson("$api/comics?offset=$offset&limit=$pageSize&status=ongoing", origin)
                val items = parseCardArray(json?.optJSONObject("data")?.optJSONArray("list"))
                BaeToonPage(items = items, hasMore = items.size >= pageSize)
            }
            "popular" -> {
                if (page > 1) return@withContext BaeToonPage(emptyList(), false)
                val json = getJson("$api/comics/popular", origin)
                val items = parseCardArray(json?.optJSONObject("data")?.optJSONArray("list"))
                BaeToonPage(items = items, hasMore = false)
            }
            "official" -> {
                val json = getJson("$api/comics/official?offset=$offset&limit=$pageSize", origin)
                val data = json?.optJSONObject("data")
                val arr = data?.optJSONArray("items") ?: data?.optJSONArray("list")
                val items = parseCardArray(arr)
                BaeToonPage(items = items, hasMore = items.size >= pageSize)
            }
            "uncensored" -> {
                val json = getJson("$api/comic/search?q=uncensored&offset=$offset&limit=$pageSize", origin)
                val data = json?.optJSONObject("data")
                val arr = data?.optJSONArray("items") ?: data?.optJSONArray("list")
                val items = parseCardArray(arr)
                val hasMore = data?.optBoolean("has_more", items.size >= pageSize) ?: false
                BaeToonPage(items = items, hasMore = hasMore)
            }
            else -> {
                val json = getJson("$api/comics?offset=$offset&limit=$pageSize", origin)
                val items = parseCardArray(json?.optJSONObject("data")?.optJSONArray("list"))
                BaeToonPage(items = items, hasMore = items.size >= pageSize)
            }
        }
    }

    private val configuredBaseUrl: String
        get() = ProviderDomainManager.getBaseUrl("ComicLand").trimEnd('/')

    private suspend fun ensureOrigin(): String {
        val current = configuredBaseUrl
        if (current.isNotBlank()) return current
        ProviderDomainManager.syncIfNeeded(force = true)
        return configuredBaseUrl
    }

    private fun apiBaseFrom(origin: String): String {
        val scheme = origin.substringBefore("://", "https")
        val host = origin.substringAfter("://").substringBefore("/")
        val rootHost = host.removePrefix("www.").removePrefix("api.")
        return if (host.startsWith("api.")) "$scheme://$host/api" else "$scheme://api.$rootHost/api"
    }

    private fun getJson(url: String, origin: String): JSONObject? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Accept", "application/json")
                .header("Referer", "$origin/")
                .header("Origin", origin)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null
                else resp.body?.string()?.let { JSONObject(it) }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseCard(obj: JSONObject): BaeToonCard? {
        val slug = obj.optString("slug").trim()
        if (slug.isBlank()) return null
        val title = obj.optString("title").trim().ifBlank { slug }
        val cover = obj.optString("cover_url").trim().takeIf { it.isNotBlank() && it != "null" }
        val latestCh = obj.optInt("latest_chapter", 0)
            .takeIf { it > 0 }?.let { "Ch. $it" }
            ?: obj.optInt("chapter_count", 0).takeIf { it > 0 }?.let { "$it ch" }
        return BaeToonCard(
            id = obj.optString("id").ifBlank { slug },
            slugPath = slug,
            title = title,
            coverUrl = cover,
            latestChapter = latestCh
        )
    }

    private fun parseCardArray(arr: JSONArray?): List<BaeToonCard> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                parseCard(obj)?.let { add(it) }
            }
        }
    }

    override suspend fun fetchHomeFeed(): BaeToonHomeFeed = withContext(Dispatchers.IO) {
        val origin = ensureOrigin()
        if (origin.isBlank()) return@withContext BaeToonHomeFeed(emptyList(), emptyList(), emptyList())
        val api = apiBaseFrom(origin)
        val popularJson = getJson("$api/comics/popular", origin)
        val latestJson = getJson("$api/comics?offset=0&limit=$pageSize", origin)
        val popular = parseCardArray(popularJson?.optJSONObject("data")?.optJSONArray("list"))
        val latest = parseCardArray(latestJson?.optJSONObject("data")?.optJSONArray("list"))
        BaeToonHomeFeed(
            trending = popular.take(15),
            latest = latest.ifEmpty { popular.drop(15) },
            genres = defaultGenres
        )
    }

    override suspend fun fetchLatest(page: Int): BaeToonPage = withContext(Dispatchers.IO) {
        val origin = ensureOrigin()
        if (origin.isBlank()) return@withContext BaeToonPage(emptyList(), false)
        val api = apiBaseFrom(origin)
        val offset = ((page - 1).coerceAtLeast(0)) * pageSize
        val json = getJson("$api/comics?offset=$offset&limit=$pageSize", origin)
        val items = parseCardArray(json?.optJSONObject("data")?.optJSONArray("list"))
        BaeToonPage(items = items, hasMore = items.size >= pageSize)
    }

    override suspend fun fetchByGenre(genreSlug: String, page: Int): BaeToonPage = withContext(Dispatchers.IO) {
        val origin = ensureOrigin()
        if (origin.isBlank()) return@withContext BaeToonPage(emptyList(), false)
        val api = apiBaseFrom(origin)
        val offset = ((page - 1).coerceAtLeast(0)) * pageSize
        val enc = URLEncoder.encode(genreSlug.trim(), "UTF-8")
        val json = getJson("$api/comics_by_genre?name=$enc&offset=$offset&limit=$pageSize", origin)
        val items = parseCardArray(json?.optJSONObject("data")?.optJSONArray("list"))
        BaeToonPage(items = items, hasMore = items.size >= pageSize)
    }

    override suspend fun search(query: String, page: Int): BaeToonPage = withContext(Dispatchers.IO) {
        val origin = ensureOrigin()
        val clean = query.trim()
        if (origin.isBlank() || clean.isBlank()) return@withContext BaeToonPage(emptyList(), false)
        val api = apiBaseFrom(origin)
        val offset = ((page - 1).coerceAtLeast(0)) * pageSize
        val enc = URLEncoder.encode(clean, "UTF-8")
        val json = getJson("$api/comic/search?q=$enc&offset=$offset&limit=$pageSize", origin)
        val data = json?.optJSONObject("data")
        val arr = data?.optJSONArray("items") ?: data?.optJSONArray("list")
        val items = parseCardArray(arr)
        val hasMore = data?.optBoolean("has_more", items.size >= pageSize) ?: false
        BaeToonPage(items = items, hasMore = hasMore)
    }

    override suspend fun fetchSeriesDetails(slugPathOrUrl: String): BaeToonSeriesDetails? = withContext(Dispatchers.IO) {
        val origin = ensureOrigin()
        val slug = slugPathOrUrl.trim().trimEnd('/').substringAfterLast('/')
        if (origin.isBlank() || slug.isBlank()) return@withContext null
        val api = apiBaseFrom(origin)
        val enc = URLEncoder.encode(slug, "UTF-8")
        val json = getJson("$api/comic/detail?slug=$enc", origin) ?: return@withContext null
        val data = json.optJSONObject("data") ?: return@withContext null
        val resolvedSlug = data.optString("slug").ifBlank { slug }
        val title = data.optString("title").trim().ifBlank { resolvedSlug }
        val cover = data.optString("cover_url").trim().takeIf { it.isNotBlank() && it != "null" }
        val synopsis = data.optString("description").trim()
        val genres = mutableListOf<BaeToonGenre>()
        val gArr = data.optJSONArray("genres")
        if (gArr != null) {
            for (i in 0 until gArr.length()) {
                val raw = gArr.opt(i)
                val name = when (raw) {
                    is JSONObject -> raw.optString("name").trim()
                    is String -> raw.trim()
                    else -> ""
                }
                if (name.isNotBlank()) genres.add(BaeToonGenre(name = name, slug = name))
            }
        }
        val chapters = mutableListOf<BaeToonChapter>()
        val chArr = data.optJSONArray("chapters")
        if (chArr != null) {
            for (i in 0 until chArr.length()) {
                val ch = chArr.optJSONObject(i) ?: continue
                val idx = ch.optInt("chapter_index", i + 1)
                val label = ch.optString("title").trim().ifBlank { "Chapter $idx" }
                val compositeId = "${resolvedSlug}__${idx}"
                chapters.add(
                    BaeToonChapter(
                        id = compositeId,
                        url = compositeId,
                        number = idx.toDouble(),
                        label = label,
                        source = "ComicLand",
                        date = ch.optInt("page_count", 0).takeIf { it > 0 }?.let { "$it pages" }.orEmpty()
                    )
                )
            }
        }
        BaeToonSeriesDetails(
            id = data.optString("id").ifBlank { resolvedSlug },
            slugPath = resolvedSlug,
            title = title,
            coverUrl = cover,
            synopsis = synopsis,
            status = null,
            genres = genres,
            chapters = chapters.sortedByDescending { it.number }
        )
    }

    override suspend fun fetchChapterPages(chapterIdOrUrl: String): BaeToonChapterPages? = withContext(Dispatchers.IO) {
        val origin = ensureOrigin()
        val cleaned = chapterIdOrUrl.trim().substringBefore('?').trimEnd('/').substringAfterLast('/')
        if (origin.isBlank() || cleaned.isBlank() || !cleaned.contains("__")) return@withContext null
        val slug = cleaned.substringBeforeLast("__")
        val idx = cleaned.substringAfterLast("__").toIntOrNull() ?: return@withContext null
        val api = apiBaseFrom(origin)
        val enc = URLEncoder.encode(slug, "UTF-8")
        val json = getJson("$api/chapter/pages_by_index?slug=$enc&index=$idx", origin) ?: return@withContext null
        val data = json.optJSONObject("data") ?: return@withContext null
        val pArr = data.optJSONArray("pages") ?: return@withContext null
        val pages = buildList {
            for (i in 0 until pArr.length()) {
                val raw = pArr.opt(i)
                val url = when (raw) {
                    is JSONObject -> raw.optString("url").ifBlank { raw.optString("image_url") }.trim()
                    is String -> raw.trim()
                    else -> ""
                }
                if (url.startsWith("http://") || url.startsWith("https://")) add(url)
            }
        }
        if (pages.isEmpty()) return@withContext null
        val totalChapters = data.optInt("chapter_count", 0)
        val prevId = if (idx > 1) "${slug}__${idx - 1}" else null
        val nextId = if (totalChapters > 0 && idx < totalChapters) "${slug}__${idx + 1}" else null
        BaeToonChapterPages(
            chapterId = cleaned,
            chapterTitle = data.optString("title").trim().ifBlank { "Chapter $idx" },
            seriesSlugPath = slug,
            pages = pages,
            prevChapterUrl = prevId,
            nextChapterUrl = nextId
        )
    }
}
