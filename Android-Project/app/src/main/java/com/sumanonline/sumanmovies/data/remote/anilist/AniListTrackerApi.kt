package com.sumanonline.sumanmovies.data.remote.anilist

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.sumanonline.sumanmovies.data.tracker.TrackerCategory
import com.sumanonline.sumanmovies.data.tracker.TrackerRelationItem
import com.sumanonline.sumanmovies.data.tracker.TrackerSearchItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class AniListViewerProfile(
    val id: Int,
    val name: String,
    val avatarUrl: String?,
    val bannerUrl: String?
)

data class AniListRemoteEntry(
    val entryId: Int,
    val mediaId: Int,
    val status: String,
    val progress: Int,
    val score: Float,
    val repeat: Int,
    val notes: String,
    val media: TrackerSearchItem,
    val updatedAtSec: Long
)

data class AniListAnimeDetails(
    val item: TrackerSearchItem,
    val studio: String,
    val relations: List<TrackerRelationItem>,
    val recommendations: List<TrackerSearchItem>
)

private fun JsonObject.optObject(key: String): JsonObject? =
    get(key)?.takeIf { it.isJsonObject }?.asJsonObject

private fun JsonObject.optArray(key: String): JsonArray? =
    get(key)?.takeIf { it.isJsonArray }?.asJsonArray

private fun JsonObject.optString(key: String): String? =
    get(key)?.takeIf { it.isJsonPrimitive }?.asString

private fun JsonObject.optInt(key: String): Int? =
    get(key)?.takeIf { it.isJsonPrimitive }?.asInt

private fun JsonObject.optLong(key: String): Long? =
    get(key)?.takeIf { it.isJsonPrimitive }?.asLong

private fun JsonObject.optFloat(key: String): Float? =
    get(key)?.takeIf { it.isJsonPrimitive }?.asFloat

class AniListTrackerApi {
    private val endpoint = "https://graphql.anilist.co"
    private val jsonType = "application/json; charset=utf-8".toMediaType()
    private val userAgent = "SumanMovies/1.3.0 (Android)"
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    @Volatile
    var lastError: String? = null
        private set

    private fun execute(
        query: String,
        variables: JsonObject = JsonObject(),
        accessToken: String? = null
    ): JsonObject? {
        lastError = null
        val bodyObj = JsonObject().apply {
            addProperty("query", query)
            if (variables.size() > 0) add("variables", variables)
        }
        val reqBuilder = Request.Builder()
            .url(endpoint)
            .post(bodyObj.toString().toRequestBody(jsonType))
            .header("Content-Type", "application/json")
            .header("Accept", "application/json")
            .header("User-Agent", userAgent)
        val cleanToken = accessToken?.trim()
        if (!cleanToken.isNullOrBlank()) {
            reqBuilder.header("Authorization", "Bearer $cleanToken")
        }
        return try {
            client.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    lastError = "HTTP ${resp.code}"
                    return null
                }
                if (raw.isBlank()) {
                    lastError = "Empty response"
                    return null
                }
                val parsed = JsonParser.parseString(raw)
                val root = if (parsed.isJsonObject) parsed.asJsonObject else null
                val data = root?.optObject("data")
                if (data != null) {
                    data
                } else {
                    lastError = "No data"
                    null
                }
            }
        } catch (e: Exception) {
            lastError = e.message ?: "Network error"
            null
        }
    }

    suspend fun searchAnime(query: String, page: Int = 1, format: String? = null): List<TrackerSearchItem> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isBlank()) return@withContext emptyList()
            val gql = """
                query (${'$'}search: String, ${'$'}page: Int, ${'$'}format: MediaFormat) {
                  Page(page: ${'$'}page, perPage: 20) {
                    media(search: ${'$'}search, type: ANIME, format: ${'$'}format, sort: [SEARCH_MATCH, POPULARITY_DESC]) {
                      id idMal format status seasonYear episodes duration averageScore
                      title { english romaji native }
                      coverImage { extraLarge large }
                      bannerImage
                      genres
                      description(asHtml: false)
                      nextAiringEpisode { episode airingAt }
                    }
                  }
                }
            """.trimIndent()
            val vars = JsonObject().apply {
                addProperty("search", clean)
                addProperty("page", page)
                if (!format.isNullOrBlank()) addProperty("format", format)
            }
            val arr = execute(gql, vars)?.optObject("Page")?.optArray("media") ?: return@withContext emptyList()
            parseMediaArray(arr)
        }

    suspend fun discoverAnime(sort: String = "TRENDING_DESC", status: String? = null, format: String? = null): List<TrackerSearchItem> =
        withContext(Dispatchers.IO) {
            val gql = """
                query (${'$'}sort: [MediaSort], ${'$'}status: MediaStatus, ${'$'}format: MediaFormat) {
                  Page(page: 1, perPage: 16) {
                    media(type: ANIME, isAdult: false, status: ${'$'}status, format: ${'$'}format, sort: ${'$'}sort) {
                      id idMal format status seasonYear episodes duration averageScore
                      title { english romaji native }
                      coverImage { extraLarge large }
                      bannerImage
                      genres
                      description(asHtml: false)
                      nextAiringEpisode { episode airingAt }
                    }
                  }
                }
            """.trimIndent()
            val vars = JsonObject().apply {
                add("sort", JsonArray().apply { add(sort) })
                if (!status.isNullOrBlank()) addProperty("status", status)
                if (!format.isNullOrBlank()) addProperty("format", format)
            }
            val arr = execute(gql, vars)?.optObject("Page")?.optArray("media") ?: return@withContext emptyList()
            parseMediaArray(arr)
        }

    internal fun recentEpisodes(ids: List<Int>, start: Long, end: Long): Map<Int, Int> {
        if (ids.isEmpty()) return emptyMap()
        val query = """
            { Page(perPage: 50) {
                airingSchedules(mediaId_in: [${ids.joinToString()}], airingAt_greater: $start,
                    airingAt_lesser: $end, sort: TIME_DESC) { mediaId episode }
            } }
        """.trimIndent()
        val rows = execute(query)?.optObject("Page")?.optArray("airingSchedules") ?: return emptyMap()
        return buildMap {
            for (row in rows) {
                val obj = row.asJsonObject
                val id = obj.optInt("mediaId") ?: continue
                val number = obj.optInt("episode") ?: continue
                if (id !in this) put(id, number)
            }
        }
    }

    suspend fun getAnimeDetails(anilistId: Int): AniListAnimeDetails? = withContext(Dispatchers.IO) {
        val gql = """
            query (${'$'}id: Int) {
              Media(id: ${'$'}id, type: ANIME) {
                id idMal format status seasonYear episodes duration averageScore
                title { english romaji native }
                coverImage { extraLarge large }
                bannerImage
                genres
                description(asHtml: false)
                nextAiringEpisode { episode airingAt }
                studios(isMain: true) { nodes { name } }
                relations {
                  edges {
                    relationType
                    node {
                      id type format seasonYear
                      title { english romaji }
                      coverImage { large }
                    }
                  }
                }
                recommendations(page: 1, perPage: 10, sort: [RATING_DESC]) {
                  nodes {
                    mediaRecommendation {
                      id idMal format status seasonYear episodes duration averageScore
                      title { english romaji native }
                      coverImage { extraLarge large }
                      bannerImage
                      genres
                      description(asHtml: false)
                    }
                  }
                }
              }
            }
        """.trimIndent()
        val vars = JsonObject().apply { addProperty("id", anilistId) }
        val media = execute(gql, vars)?.optObject("Media") ?: return@withContext null
        val item = parseSingleMedia(media) ?: return@withContext null
        val studio = media.optObject("studios")
            ?.optArray("nodes")
            ?.firstOrNull { it.isJsonObject }
            ?.asJsonObject
            ?.optString("name")
            .orEmpty()
        val relations = buildList {
            val edges = media.optObject("relations")?.optArray("edges") ?: return@buildList
            for (el in edges) {
                if (!el.isJsonObject) continue
                val edge = el.asJsonObject
                val node = edge.optObject("node") ?: continue
                if (node.optString("type") != "ANIME") continue
                val tObj = node.optObject("title")
                val t = tObj?.optString("english")?.takeIf { it.isNotBlank() }
                    ?: tObj?.optString("romaji").orEmpty()
                val cover = node.optObject("coverImage")?.optString("large")
                add(
                    TrackerRelationItem(
                        anilistId = node.optInt("id"),
                        category = TrackerCategory.ANIME,
                        title = t,
                        relationType = edge.optString("relationType").orEmpty()
                            .replace("_", " ").lowercase().replaceFirstChar { it.uppercase() },
                        posterUrl = cover,
                        releaseYear = node.optInt("seasonYear")?.toString().orEmpty()
                    )
                )
            }
        }
        val recs = buildList {
            val nodes = media.optObject("recommendations")?.optArray("nodes") ?: return@buildList
            for (el in nodes) {
                if (!el.isJsonObject) continue
                val rec = el.asJsonObject.optObject("mediaRecommendation") ?: continue
                parseSingleMedia(rec)?.let { add(it) }
            }
        }
        AniListAnimeDetails(item = item, studio = studio, relations = relations, recommendations = recs)
    }

    suspend fun fetchViewer(accessToken: String): AniListViewerProfile? = withContext(Dispatchers.IO) {
        val gql = "query { Viewer { id name avatar { large } bannerImage } }"
        val data = execute(gql, accessToken = accessToken) ?: return@withContext null
        val v = data.optObject("Viewer") ?: run {
            lastError = "Viewer unavailable"
            return@withContext null
        }
        val id = v.optInt("id") ?: run {
            lastError = "Invalid viewer id"
            return@withContext null
        }
        val name = v.optString("name")?.takeIf { it.isNotBlank() } ?: run {
            lastError = "Invalid viewer name"
            return@withContext null
        }
        val avatarUrl = v.optObject("avatar")?.optString("large")
        val bannerUrl = v.optString("bannerImage")
        AniListViewerProfile(
            id = id,
            name = name,
            avatarUrl = avatarUrl,
            bannerUrl = bannerUrl
        )
    }

    suspend fun fetchUserLibrary(userId: Int, accessToken: String): List<AniListRemoteEntry> = withContext(Dispatchers.IO) {
        val gql = """
            query (${'$'}userId: Int) {
              MediaListCollection(userId: ${'$'}userId, type: ANIME) {
                lists {
                  entries {
                    id mediaId status progress score repeat notes updatedAt
                    media {
                      id idMal format status seasonYear episodes duration averageScore
                      title { english romaji native }
                      coverImage { extraLarge large }
                      bannerImage
                      genres
                      description(asHtml: false)
                      nextAiringEpisode { episode airingAt }
                    }
                  }
                }
              }
            }
        """.trimIndent()
        val vars = JsonObject().apply { addProperty("userId", userId) }
        val lists = execute(gql, vars, accessToken)
            ?.optObject("MediaListCollection")
            ?.optArray("lists")
            ?: return@withContext emptyList()
        val out = mutableListOf<AniListRemoteEntry>()
        for (listEl in lists) {
            if (!listEl.isJsonObject) continue
            val entries = listEl.asJsonObject.optArray("entries") ?: continue
            for (el in entries) {
                if (!el.isJsonObject) continue
                val e = el.asJsonObject
                val entryId = e.optInt("id") ?: continue
                val mediaId = e.optInt("mediaId") ?: continue
                val mediaObj = e.optObject("media") ?: continue
                val mediaItem = parseSingleMedia(mediaObj) ?: continue
                out.add(
                    AniListRemoteEntry(
                        entryId = entryId,
                        mediaId = mediaId,
                        status = e.optString("status") ?: "PLANNING",
                        progress = e.optInt("progress") ?: 0,
                        score = e.optFloat("score") ?: 0f,
                        repeat = e.optInt("repeat") ?: 0,
                        notes = e.optString("notes").orEmpty(),
                        media = mediaItem,
                        updatedAtSec = e.optLong("updatedAt") ?: 0L
                    )
                )
            }
        }
        out
    }

    suspend fun saveMediaListEntry(
        accessToken: String,
        mediaId: Int,
        status: String,
        progress: Int,
        score: Float?,
        repeat: Int
    ): Int? = withContext(Dispatchers.IO) {
        val gql = """
            mutation (${'$'}mediaId: Int, ${'$'}status: MediaListStatus, ${'$'}progress: Int, ${'$'}score: Float, ${'$'}repeat: Int) {
              SaveMediaListEntry(mediaId: ${'$'}mediaId, status: ${'$'}status, progress: ${'$'}progress, score: ${'$'}score, repeat: ${'$'}repeat) {
                id
              }
            }
        """.trimIndent()
        val vars = JsonObject().apply {
            addProperty("mediaId", mediaId)
            addProperty("status", status)
            addProperty("progress", progress.coerceAtLeast(0))
            if (score != null && score > 0f) addProperty("score", score)
            addProperty("repeat", repeat.coerceAtLeast(0))
        }
        execute(gql, vars, accessToken)
            ?.optObject("SaveMediaListEntry")
            ?.optInt("id")
    }

    private fun parseMediaArray(arr: JsonArray): List<TrackerSearchItem> {
        return buildList {
            for (el in arr) {
                if (!el.isJsonObject) continue
                parseSingleMedia(el.asJsonObject)?.let { add(it) }
            }
        }
    }

    private fun parseSingleMedia(obj: JsonObject): TrackerSearchItem? {
        val id = obj.optInt("id") ?: return null
        val tObj = obj.optObject("title")
        val english = tObj?.optString("english")?.trim().orEmpty()
        val romaji = tObj?.optString("romaji")?.trim().orEmpty()
        val native = tObj?.optString("native")?.trim().orEmpty()
        val title = english.ifBlank { romaji.ifBlank { native.ifBlank { "Anime #$id" } } }
        val coverObj = obj.optObject("coverImage")
        val poster = coverObj?.optString("extraLarge") ?: coverObj?.optString("large")
        val banner = obj.optString("bannerImage")
        val totalEps = obj.optInt("episodes") ?: 0
        val nextObj = obj.optObject("nextAiringEpisode")
        val nextEp = nextObj?.optInt("episode")
        val nextAtMs = nextObj?.optLong("airingAt")?.let { it * 1000L }
        val releasedEps = when {
            nextEp != null && nextEp > 1 -> nextEp - 1
            totalEps > 0 -> totalEps
            else -> 0
        }
        val genres = obj.optArray("genres")
            ?.mapNotNull { it.takeIf { g -> g.isJsonPrimitive }?.asString }
            ?: emptyList()
        val avgScore = obj.optInt("averageScore")?.let { it / 10f } ?: 0f
        val overview = obj.optString("description").orEmpty()
            .replace(Regex("""<[^>]+>"""), "")
            .trim()
        return TrackerSearchItem(
            canonicalKey = "anilist:$id",
            category = TrackerCategory.ANIME,
            anilistId = id,
            malId = obj.optInt("idMal"),
            title = title,
            originalTitle = if (romaji != title) romaji else native,
            posterUrl = poster,
            backdropUrl = banner ?: poster,
            overview = overview,
            genres = genres,
            releaseYear = obj.optInt("seasonYear")?.toString().orEmpty(),
            airingStatus = obj.optString("status").orEmpty(),
            mediaFormat = obj.optString("format").orEmpty(),
            runtimeMinutes = obj.optInt("duration") ?: 0,
            totalEpisodes = totalEps,
            releasedEpisodes = releasedEps,
            communityRating = avgScore,
            nextAiringEpisode = nextEp,
            nextAiringAtMs = nextAtMs
        )
    }
}
