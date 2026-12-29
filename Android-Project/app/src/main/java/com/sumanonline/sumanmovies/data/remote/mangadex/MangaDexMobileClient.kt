package com.sumanonline.sumanmovies.data.remote.mangadex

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

class MangaDexMobileClient(
    sharedClient: OkHttpClient? = null
) : MangaCatalogClient {
    private val client: OkHttpClient = (sharedClient?.newBuilder() ?: OkHttpClient.Builder())
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val userAgent = "SumanMovies/1.0"
    private val pageSize = 24
    private var cachedGenres: List<BaeToonGenre> = emptyList()

    private val configuredBaseUrl: String
        get() = ProviderDomainManager.getBaseUrl("MangaDex").trimEnd('/')

    private suspend fun ensureBaseUrl(): String {
        val current = configuredBaseUrl
        if (current.isNotBlank()) return current
        ProviderDomainManager.syncIfNeeded(force = true)
        return configuredBaseUrl
    }

    private fun coverOriginFrom(apiOrigin: String): String {
        val scheme = apiOrigin.substringBefore("://", "https")
        val host = apiOrigin.substringAfter("://").substringBefore("/")
        val rootHost = if (host.startsWith("api.")) host.removePrefix("api.") else host
        return "$scheme://uploads.$rootHost"
    }

    private fun getJson(url: String): JSONObject? {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Accept", "application/json")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) null
                else resp.body?.string()?.let { JSONObject(it) }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun pickLocalized(obj: JSONObject?): String {
        if (obj == null) return ""
        for (lang in listOf("en", "ja-ro", "ko-ro", "zh-ro", "ja", "ko", "zh")) {
            val v = obj.optString(lang).trim()
            if (v.isNotBlank()) return v
        }
        val keys = obj.keys()
        while (keys.hasNext()) {
            val v = obj.optString(keys.next()).trim()
            if (v.isNotBlank()) return v
        }
        return ""
    }

    private fun resolveCoverUrl(relationships: JSONArray?, mangaId: String, apiOrigin: String): String? {
        if (relationships == null) return null
        val uploadsOrigin = coverOriginFrom(apiOrigin)
        for (i in 0 until relationships.length()) {
            val rel = relationships.optJSONObject(i) ?: continue
            if (rel.optString("type") == "cover_art") {
                val fileName = rel.optJSONObject("attributes")?.optString("fileName").orEmpty().trim()
                if (fileName.isNotBlank()) {
                    return "$uploadsOrigin/covers/$mangaId/$fileName.512.jpg"
                }
            }
        }
        return null
    }

    private fun parseMangaCard(obj: JSONObject, apiOrigin: String): BaeToonCard? {
        val id = obj.optString("id").trim()
        if (id.isBlank()) return null
        val attrs = obj.optJSONObject("attributes") ?: return null
        val title = pickLocalized(attrs.optJSONObject("title")).ifBlank {
            val alts = attrs.optJSONArray("altTitles")
            var found = ""
            if (alts != null) {
                for (i in 0 until alts.length()) {
                    val candidate = pickLocalized(alts.optJSONObject(i))
                    if (candidate.isNotBlank()) {
                        found = candidate
                        break
                    }
                }
            }
            found.ifBlank { "Untitled" }
        }
        val cover = resolveCoverUrl(obj.optJSONArray("relationships"), id, apiOrigin)
        val lastCh = attrs.optString("lastChapter").trim().takeIf { it.isNotBlank() && it != "null" }
            ?.let { "Ch. $it" }
        return BaeToonCard(
            id = id,
            slugPath = id,
            title = title,
            coverUrl = cover,
            latestChapter = lastCh
        )
    }

    private fun parseMangaList(json: JSONObject?, apiOrigin: String): BaeToonPage {
        val data = json?.optJSONArray("data") ?: return BaeToonPage(emptyList(), false)
        val items = buildList {
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                parseMangaCard(obj, apiOrigin)?.let { add(it) }
            }
        }
        val total = json.optInt("total", 0)
        val offset = json.optInt("offset", 0)
        val limit = json.optInt("limit", pageSize)
        return BaeToonPage(
            items = items,
            hasMore = offset + limit < total && items.isNotEmpty()
        )
    }

    private fun loadGenresInternal(apiOrigin: String): List<BaeToonGenre> {
        if (cachedGenres.isNotEmpty()) return cachedGenres
        val json = getJson("$apiOrigin/manga/tag") ?: return emptyList()
        val data = json.optJSONArray("data") ?: return emptyList()
        val genres = mutableListOf<BaeToonGenre>()
        for (i in 0 until data.length()) {
            val obj = data.optJSONObject(i) ?: continue
            val attrs = obj.optJSONObject("attributes") ?: continue
            if (attrs.optString("group") != "genre") continue
            val id = obj.optString("id").trim()
            val name = pickLocalized(attrs.optJSONObject("name"))
            if (id.isNotBlank() && name.isNotBlank()) {
                genres.add(BaeToonGenre(name = name, slug = id))
            }
        }
        cachedGenres = genres.sortedBy { it.name }
        return cachedGenres
    }

    private fun resolveTagId(slugOrName: String, apiOrigin: String): String {
        val genres = loadGenresInternal(apiOrigin)
        genres.firstOrNull { it.slug.equals(slugOrName, ignoreCase = true) }?.let { return it.slug }
        genres.firstOrNull { it.name.equals(slugOrName, ignoreCase = true) }?.let { return it.slug }
        return slugOrName
    }

    private fun ratingParams(): String =
        "contentRating[]=safe&contentRating[]=suggestive&includes[]=cover_art"

    override suspend fun fetchHomeFeed(): BaeToonHomeFeed = withContext(Dispatchers.IO) {
        val apiOrigin = ensureBaseUrl()
        if (apiOrigin.isBlank()) return@withContext BaeToonHomeFeed(emptyList(), emptyList(), emptyList())
        val genres = loadGenresInternal(apiOrigin)
        val trendingJson = getJson(
            "$apiOrigin/manga?limit=12&order[followedCount]=desc&hasAvailableChapters=true&${ratingParams()}"
        )
        val latestJson = getJson(
            "$apiOrigin/manga?limit=24&order[latestUploadedChapter]=desc&hasAvailableChapters=true&${ratingParams()}"
        )
        val trending = parseMangaList(trendingJson, apiOrigin).items
        val latest = parseMangaList(latestJson, apiOrigin).items
        BaeToonHomeFeed(
            trending = trending,
            latest = latest,
            genres = genres
        )
    }

    override suspend fun fetchLatest(page: Int): BaeToonPage = withContext(Dispatchers.IO) {
        val apiOrigin = ensureBaseUrl()
        if (apiOrigin.isBlank()) return@withContext BaeToonPage(emptyList(), false)
        val offset = ((page - 1).coerceAtLeast(0)) * pageSize
        val json = getJson(
            "$apiOrigin/manga?limit=$pageSize&offset=$offset&order[latestUploadedChapter]=desc&hasAvailableChapters=true&${ratingParams()}"
        )
        parseMangaList(json, apiOrigin)
    }

    override suspend fun fetchByGenre(genreSlug: String, page: Int): BaeToonPage = withContext(Dispatchers.IO) {
        val apiOrigin = ensureBaseUrl()
        if (apiOrigin.isBlank()) return@withContext BaeToonPage(emptyList(), false)
        val tagId = resolveTagId(genreSlug, apiOrigin)
        val offset = ((page - 1).coerceAtLeast(0)) * pageSize
        val encTag = URLEncoder.encode(tagId, "UTF-8")
        val json = getJson(
            "$apiOrigin/manga?limit=$pageSize&offset=$offset&includedTags[]=$encTag&order[followedCount]=desc&hasAvailableChapters=true&${ratingParams()}"
        )
        parseMangaList(json, apiOrigin)
    }

    override suspend fun search(query: String, page: Int): BaeToonPage = withContext(Dispatchers.IO) {
        val apiOrigin = ensureBaseUrl()
        val clean = query.trim()
        if (apiOrigin.isBlank() || clean.isBlank()) return@withContext BaeToonPage(emptyList(), false)
        val offset = ((page - 1).coerceAtLeast(0)) * pageSize
        val enc = URLEncoder.encode(clean, "UTF-8")
        val json = getJson(
            "$apiOrigin/manga?limit=$pageSize&offset=$offset&title=$enc&order[relevance]=desc&${ratingParams()}"
        )
        parseMangaList(json, apiOrigin)
    }

    private fun parseChapters(mangaId: String, apiOrigin: String): List<BaeToonChapter> {
        val seenNumbers = LinkedHashSet<String>()
        val chapters = mutableListOf<BaeToonChapter>()
        var offset = 0
        val limit = 100
        while (offset < 500) {
            val url = "$apiOrigin/manga/$mangaId/feed?translatedLanguage[]=en&order[chapter]=desc&limit=$limit&offset=$offset&contentRating[]=safe&contentRating[]=suggestive&contentRating[]=erotica&includes[]=scanlation_group"
            val json = getJson(url) ?: break
            val data = json.optJSONArray("data") ?: break
            if (data.length() == 0) break
            for (i in 0 until data.length()) {
                val obj = data.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val attrs = obj.optJSONObject("attributes") ?: continue
                if (id.isBlank()) continue
                val pagesCount = attrs.optInt("pages", 0)
                if (pagesCount <= 0) continue
                val chNumStr = attrs.optString("chapter").trim()
                val num = chNumStr.toDoubleOrNull() ?: continue
                val numKey = if (num % 1.0 == 0.0) num.toInt().toString() else num.toString()
                if (!seenNumbers.add(numKey)) continue
                val chTitle = attrs.optString("title").trim()
                val label = if (chTitle.isNotBlank() && chTitle != "null") {
                    "Chapter $numKey · $chTitle"
                } else {
                    "Chapter $numKey"
                }
                val date = attrs.optString("readableAt").take(10)
                var group = ""
                val rels = obj.optJSONArray("relationships")
                if (rels != null) {
                    for (j in 0 until rels.length()) {
                        val rel = rels.optJSONObject(j) ?: continue
                        if (rel.optString("type") == "scanlation_group") {
                            group = rel.optJSONObject("attributes")?.optString("name").orEmpty().trim()
                            break
                        }
                    }
                }
                chapters.add(
                    BaeToonChapter(
                        id = id,
                        url = id,
                        number = num,
                        label = label,
                        source = group,
                        date = date
                    )
                )
            }
            val total = json.optInt("total", 0)
            offset += limit
            if (offset >= total) break
        }
        return chapters.sortedByDescending { it.number }
    }

    override suspend fun fetchSeriesDetails(slugPathOrUrl: String): BaeToonSeriesDetails? = withContext(Dispatchers.IO) {
        val apiOrigin = ensureBaseUrl()
        val id = slugPathOrUrl.trim().trimEnd('/').substringAfterLast('/')
        if (apiOrigin.isBlank() || id.isBlank()) return@withContext null
        val json = getJson("$apiOrigin/manga/$id?includes[]=cover_art") ?: return@withContext null
        val obj = json.optJSONObject("data") ?: return@withContext null
        val attrs = obj.optJSONObject("attributes") ?: return@withContext null
        val title = pickLocalized(attrs.optJSONObject("title")).ifBlank { "Untitled" }
        val cover = resolveCoverUrl(obj.optJSONArray("relationships"), id, apiOrigin)
        val synopsis = pickLocalized(attrs.optJSONObject("description"))
            .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
            .trim()
        val status = attrs.optString("status").trim()
            .takeIf { it.isNotBlank() }
            ?.replaceFirstChar { it.uppercase() }
        val genres = mutableListOf<BaeToonGenre>()
        val tagsArr = attrs.optJSONArray("tags")
        if (tagsArr != null) {
            for (i in 0 until tagsArr.length()) {
                val tag = tagsArr.optJSONObject(i) ?: continue
                val tAttrs = tag.optJSONObject("attributes") ?: continue
                if (tAttrs.optString("group") == "genre") {
                    val tId = tag.optString("id").trim()
                    val tName = pickLocalized(tAttrs.optJSONObject("name"))
                    if (tId.isNotBlank() && tName.isNotBlank()) {
                        genres.add(BaeToonGenre(name = tName, slug = tId))
                    }
                }
            }
        }
        val chapters = parseChapters(id, apiOrigin)
        BaeToonSeriesDetails(
            id = id,
            slugPath = id,
            title = title,
            coverUrl = cover,
            synopsis = synopsis,
            status = status,
            genres = genres,
            chapters = chapters
        )
    }

    override suspend fun fetchChapterPages(chapterIdOrUrl: String): BaeToonChapterPages? = withContext(Dispatchers.IO) {
        val apiOrigin = ensureBaseUrl()
        val chapterId = chapterIdOrUrl.trim().substringBefore('?').trimEnd('/').substringAfterLast('/')
        if (apiOrigin.isBlank() || chapterId.isBlank()) return@withContext null
        val json = getJson("$apiOrigin/at-home/server/$chapterId") ?: return@withContext null
        val baseUrl = json.optString("baseUrl").trimEnd('/')
        val chObj = json.optJSONObject("chapter") ?: return@withContext null
        val hash = chObj.optString("hash").trim()
        if (baseUrl.isBlank() || hash.isBlank()) return@withContext null
        val dataArr = chObj.optJSONArray("data")
        val saverArr = chObj.optJSONArray("dataSaver")
        val (folder, files) = if (dataArr != null && dataArr.length() > 0) {
            "data" to dataArr
        } else if (saverArr != null && saverArr.length() > 0) {
            "data-saver" to saverArr
        } else {
            return@withContext null
        }
        val pages = buildList {
            for (i in 0 until files.length()) {
                val file = files.optString(i).trim()
                if (file.isNotBlank()) add("$baseUrl/$folder/$hash/$file")
            }
        }
        if (pages.isEmpty()) return@withContext null
        BaeToonChapterPages(
            chapterId = chapterId,
            chapterTitle = "Chapter",
            seriesSlugPath = null,
            pages = pages,
            prevChapterUrl = null,
            nextChapterUrl = null
        )
    }
}
